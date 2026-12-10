package subwise.manager;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * Sends native desktop notifications for subscription renewals.
 *
 * Cross-platform: detects the OS via System.getProperty("os.name") and uses
 * the best available mechanism per platform - AppleScript notification on
 * macOS, PowerShell toast notification on Windows, notify-send on Linux.
 * Never crashes the app: any failure (missing command, denied permission,
 * unsupported OS) is swallowed and reported as "not sent" so the in-app
 * reminder dialog remains the guaranteed fallback.
 *
 * No external Java dependencies. No macOS-only paths hardcoded. Notifications
 * only work while SubWise is running (no background services yet).
 */
public class NotificationService {

    // OS families
    private static final int OS_MAC = 0;
    private static final int OS_WINDOWS = 1;
    private static final int OS_LINUX = 2;
    private static final int OS_UNKNOWN = 3;

    private static final String APP_NAME = "SubWise";

    private final int osFamily;
    private final boolean supported;

    public NotificationService() {
        this.osFamily = detectOs();
        this.supported = osFamily != OS_UNKNOWN;
    }

    /**
     * Detects the operating system family from os.name.
     */
    private static int detectOs() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("mac") || os.contains("darwin")) {
            return OS_MAC;
        }
        if (os.contains("win")) {
            return OS_WINDOWS;
        }
        if (os.contains("nux") || os.contains("nix") || os.contains("linux")) {
            return OS_LINUX;
        }
        return OS_UNKNOWN;
    }

    /**
     * True when the current platform has a known notification mechanism.
     */
    public boolean isSupported() {
        return supported;
    }

    /**
     * Sends a desktop notification. Returns true when the notification was
     * dispatched successfully; false when unavailable/failed (the caller
     * then relies on the in-app dialog).
     *
     * @param title   notification title (e.g. "Subscription Renewal")
     * @param message body text (name, date, amount, billing cycle)
     */
    public boolean sendNotification(String title, String message) {
        if (!supported) {
            return false;
        }
        try {
            switch (osFamily) {
                case OS_MAC:
                    return sendMacNotification(title, message);
                case OS_WINDOWS:
                    return sendWindowsNotification(title, message);
                case OS_LINUX:
                    return sendLinuxNotification(title, message);
                default:
                    return false;
            }
        } catch (Exception e) {
            // Never let a notification failure break the application.
            System.out.println("NotificationService: could not send notification: "
                    + e.getMessage());
            return false;
        }
    }

    /**
     * macOS: AppleScript display notification (no external libraries, no
     * hardcoded paths; osascript ships with every macOS installation).
     */
    private boolean sendMacNotification(String title, String message) throws Exception {
        // Escape double quotes so the AppleScript string stays valid.
        String safeTitle = title.replace("\"", "\\\"");
        String safeMessage = message.replace("\"", "\\\"");
        String script = "display notification \"" + safeMessage
                + "\" with title \"" + APP_NAME + "\" subtitle \"" + safeTitle + "\"";
        ProcessBuilder pb = new ProcessBuilder(
                "osascript", "-e", script);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        int exit = waitFor(process);
        return exit == 0;
    }

    /**
     * Windows: PowerShell toast notification via the Windows.UI.Notifications
     * API (works on Windows 10/11 without extra dependencies). Falls back to
     * reporting failure if PowerShell is unavailable.
     */
    private boolean sendWindowsNotification(String title, String message) throws Exception {
        // Escape single quotes and double quotes for the PowerShell string.
        String safeTitle = title.replace("'", "''").replace("\"", "\\\"");
        String safeMessage = message.replace("'", "''").replace("\"", "\\\"");
        String script =
            "[Windows.UI.Notifications.ToastNotificationManager, Windows.UI.Notifications, "
            + "ContentType = WindowsRuntime] | Out-Null; "
            + "$template = [Windows.UI.Notifications.ToastNotificationManager]::GetTemplateContent("
            + "[Windows.UI.Notifications.ToastTemplateType]::ToastText02); "
            + "$texts = $template.GetElementsByTagName('text'); "
            + "$texts.Item(0).AppendChild($template.CreateTextNode('" + APP_NAME + " - " + safeTitle + "')) | Out-Null; "
            + "$texts.Item(1).AppendChild($template.CreateTextNode('" + safeMessage + "')) | Out-Null; "
            + "$toast = [Windows.UI.Notifications.ToastNotification]::new($template); "
            + "[Windows.UI.Notifications.ToastNotificationManager]::CreateToastNotifier('" + APP_NAME + "').Show($toast)";
        ProcessBuilder pb = new ProcessBuilder(
                "powershell", "-NoProfile", "-NonInteractive", "-Command", script);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        int exit = waitFor(process);
        return exit == 0;
    }

    /**
     * Linux: notify-send (freedesktop.org standard). Returns false when the
     * command is not installed so the app falls back to in-app dialogs.
     */
    private boolean sendLinuxNotification(String title, String message) throws Exception {
        // Check availability first - do not rely on exit codes alone.
        ProcessBuilder check = new ProcessBuilder("which", "notify-send");
        check.redirectErrorStream(true);
        Process checkProcess = check.start();
        int checkExit = waitFor(checkProcess);
        if (checkExit != 0) {
            return false; // notify-send not installed
        }
        ProcessBuilder pb = new ProcessBuilder(
                "notify-send", "--app-name=" + APP_NAME, title, message);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        int exit = waitFor(process);
        return exit == 0;
    }

    /**
     * Waits for a process to finish with a timeout so a hung notification
     * command cannot freeze the GUI. Output is drained to avoid pipe stalls.
     */
    private int waitFor(Process process) throws Exception {
        // Drain output in a daemon thread to prevent buffer-blocked processes.
        Thread drainer = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                while (reader.readLine() != null) {
                    // discard
                }
            } catch (Exception ignored) {
                // draining is best-effort
            }
        });
        drainer.setDaemon(true);
        drainer.start();
        long deadline = System.currentTimeMillis() + 5000; // 5 second cap
        while (true) {
            try {
                if (process.waitFor(200, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                    return process.exitValue();
                }
            } catch (InterruptedException e) {
                process.destroyForcibly();
                throw e;
            }
            if (System.currentTimeMillis() > deadline) {
                process.destroyForcibly();
                return -1; // treat as failure
            }
        }
    }

    /**
     * Small helper used by tests to show which mechanism is active.
     */
    public String describeMechanism() {
        switch (osFamily) {
            case OS_MAC: return "macOS (osascript)";
            case OS_WINDOWS: return "Windows (PowerShell toast)";
            case OS_LINUX: return "Linux (notify-send)";
            default: return "unsupported OS";
        }
    }
}
