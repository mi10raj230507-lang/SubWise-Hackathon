package subwise;

import java.awt.Image;
import java.awt.Taskbar;
import java.awt.Toolkit;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import subwise.ui.MainFrame;

/**
 * SubWise - application entry point.
 * Loads saved subscriptions, then shows the main window.
 */
public class Main {

    public static void main(String[] args) {
        // Set the macOS application name shown in the menu bar ("Main" -> "SubWise").
        // Must be done before any AWT/Swing UI is created.
        System.setProperty("apple.laf.useScreenMenuBar", "true");
        System.setProperty("apple.awt.application.name", "SubWise");

        // Use a cleaner look and feel where available
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Fall back to the default Java look and feel
        }

        // Set the macOS Dock icon via the Taskbar API using the existing
        // SubWise logo. Handled safely when the platform does not support it.
        setDockIcon();

        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                MainFrame frame = new MainFrame();
                frame.setVisible(true);
            }
        });
    }

    /**
     * Sets the Dock/taskbar icon from /assets/subwise-icon.png when the
     * running platform supports the java.awt.Taskbar API (macOS does).
     * Silently skips on unsupported systems.
     */
    private static void setDockIcon() {
        try {
            if (!Taskbar.isTaskbarSupported()) {
                return;
            }
            Taskbar taskbar = Taskbar.getTaskbar();
            if (!taskbar.isSupported(Taskbar.Feature.ICON_IMAGE)) {
                return;
            }
            Image icon = Toolkit.getDefaultToolkit().getImage(
                    Main.class.getResource("/assets/subwise-icon.png"));
            if (icon != null) {
                taskbar.setIconImage(icon);
            }
        } catch (Exception e) {
            // Dock icon is cosmetic only - never block app startup.
            System.out.println("Dock icon could not be set: " + e.getMessage());
        }
    }
}
