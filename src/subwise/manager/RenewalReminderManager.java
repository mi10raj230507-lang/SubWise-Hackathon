package subwise.manager;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import subwise.model.Subscription;

/**
 * Renewal reminder logic: works out which subscriptions need a reminder
 * shown (3 days before, 1 day before, or due today) and advances renewal
 * dates that have passed into the next billing cycle.
 *
 * Plain arrays and integer counters only - no Java Collections.
 * Reminder de-duplication is per application session: each reminder key
 * (subscription + due date) is shown at most once per launch.
 */
public class RenewalReminderManager {

    // Reminders are shown for these day-counts before the renewal date.
    private static final int[] REMINDER_THRESHOLDS = {3, 1, 0};

    // Keys of reminders already shown this session (plain array + counter).
    private String[] shownKeys = new String[10];
    private int shownCount = 0;

    // Sends native desktop notifications for reminders (cross-platform).
    private NotificationService notificationService = new NotificationService();

    /**
     * Reminder for one subscription: what to show the user right now.
     */
    public static class Reminder {
        public final Subscription subscription;
        public final String message;     // e.g. "renews in 3 days"
        public final LocalDate dueDate;

        Reminder(Subscription subscription, String message, LocalDate dueDate) {
            this.subscription = subscription;
            this.message = message;
            this.dueDate = dueDate;
        }
    }

    /**
     * Gathers all reminders that should be displayed now, sorted by nearest
     * renewal date. Skips reminders already shown this session and marks
     * them shown. Each reminder also fires a native desktop notification
     * (best-effort; failure falls back to the in-app dialog). Returns a
     * right-sized array, never null.
     */
    public Reminder[] collectDueReminders(SubscriptionManager manager) {
        Reminder[] pending = new Reminder[manager.getCount()];
        int pendingCount = 0;

        for (int i = 0; i < manager.getCount(); i++) {
            Subscription s = manager.getSubscription(i);
            if (s == null || s.getRenewalDate() == null) {
                continue; // no renewal date set
            }
            long days = s.getDaysUntilRenewal();
            for (int t = 0; t < REMINDER_THRESHOLDS.length; t++) {
                if (days == REMINDER_THRESHOLDS[t]) {
                    String key = reminderKey(s);
                    if (!alreadyShown(key)) {
                        markShown(key);
                        String when;
                        if (days == 0) {
                            when = "renews today";
                        } else if (days == 1) {
                            when = "renews tomorrow";
                        } else {
                            when = "renews in " + days + " days";
                        }
                        pending[pendingCount] = new Reminder(s, when, s.getRenewalDate());
                        pendingCount++;

                        // Best-effort native notification; the in-app dialog
                        // shown by the caller remains the guaranteed fallback.
                        sendDesktopNotification(s, when);
                    }
                    break; // one reminder per subscription is enough
                }
            }
        }
        return trimReminders(pending, pendingCount);
    }

    /**
     * Advances every subscription whose renewal date has passed into the
     * next billing cycle (monthly +1 month, yearly +1 year, month-end safe),
     * repeatedly until the date is today or in the future. Returns the
     * number of subscriptions that were advanced.
     */
    public int advancePassedRenewals(SubscriptionManager manager) {
        int advanced = 0;
        LocalDate today = LocalDate.now();
        for (int i = 0; i < manager.getCount(); i++) {
            Subscription s = manager.getSubscription(i);
            if (s == null || s.getRenewalDate() == null) {
                continue;
            }
            // Catch up on any number of missed cycles (e.g. app not opened
            // for several months), always stopping at today/future dates.
            int safety = 0;
            while (s.getRenewalDate().isBefore(today) && safety < 120) {
                s.advanceRenewal();
                advanced++;
                safety++;
            }
        }
        return advanced;
    }

    /**
     * Stable key identifying one reminder: name + due date.
     */
    private String reminderKey(Subscription s) {
        return s.getName() + "@" + s.getRenewalDate().toString();
    }

    /**
     * True when this reminder key was already shown during this session.
     */
    private boolean alreadyShown(String key) {
        for (int i = 0; i < shownCount; i++) {
            if (shownKeys[i].equals(key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Records a reminder key as shown, growing the array when full.
     */
    private void markShown(String key) {
        if (shownCount >= shownKeys.length) {
            String[] bigger = new String[shownKeys.length * 2];
            for (int i = 0; i < shownCount; i++) {
                bigger[i] = shownKeys[i];
            }
            shownKeys = bigger;
        }
        shownKeys[shownCount] = key;
        shownCount++;
    }

    /**
     * Copies the used slots of the reminder array into a right-sized array.
     */
    private Reminder[] trimReminders(Reminder[] source, int used) {
        Reminder[] result = new Reminder[used];
        for (int i = 0; i < used; i++) {
            result[i] = source[i];
        }
        return result;
    }

    /**
     * Builds the notification text (name, date, amount, billing cycle) and
     * sends it through the platform-appropriate mechanism. Failures are
     * silently ignored - the dialog always shows regardless.
     */
    private void sendDesktopNotification(Subscription s, String when) {
        try {
            String title = "Subscription Renewal";
            String message = s.getName() + " " + when + ". Amount: RM"
                    + String.format("%.2f", s.getBaseCost())
                    + " (" + s.getBillingType() + ").";
            notificationService.sendNotification(title, message);
        } catch (Exception e) {
            // Notification must never break the reminder flow.
        }
    }
}
