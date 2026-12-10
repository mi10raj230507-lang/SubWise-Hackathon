package subwise.manager;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;

import subwise.exception.InvalidSubscriptionException;
import subwise.exception.SubscriptionFileException;
import subwise.model.MonthlySubscription;
import subwise.model.Subscription;
import subwise.model.YearlySubscription;

/**
 * Validates subscriptions and saves/loads them using a plain text file.
 * Uses arrays and integer counters only - no Java Collections.
 *
 * File format (one subscription per line):
 *   Monthly,name,category,cost
 *   Yearly,name,category,cost
 */
public class SubscriptionFileManager {

    private static final String OLD_DATA_FILE = "data" + File.separator + "subscriptions.txt";
    private static final String DATA_FOLDER = ".subwise";
    private static final String DATA_FILE_NAME = "subscriptions.txt";
    private static final int MAX_FIELDS = 4;

    /**
     * Returns the absolute path of the data file, always anchored to the
     * user's home directory, so data is saved and loaded from the same
     * location no matter which folder the application is started from.
     * Example (macOS): /Users/<name>/.subwise/subscriptions.txt
     */
    public String getDataFilePath() {
        String home = System.getProperty("user.home");
        return home + File.separator + DATA_FOLDER + File.separator + DATA_FILE_NAME;
    }

    /**
     * If an old relative-path data file exists and the new one does not,
     * move the old file to the new location so existing data is not lost.
     */
    private void migrateOldDataFile() {
        File newData = new File(getDataFilePath());
        File oldData = new File(OLD_DATA_FILE);
        if (oldData.exists() && !newData.exists()) {
            File newFolder = newData.getParentFile();
            if (newFolder != null) {
                newFolder.mkdirs();
            }
            if (oldData.renameTo(newData)) {
                System.out.println("Moved saved subscriptions to " + getDataFilePath());
            }
        }
    }

    /**
     * Validates one subscription before it is accepted.
     * Throws InvalidSubscriptionException with a clear message if invalid.
     */
    public void validateSubscription(String name, String category, double cost)
            throws InvalidSubscriptionException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidSubscriptionException("Subscription name cannot be empty.");
        }
        if (cost <= 0) {
            throw new InvalidSubscriptionException("Cost must be greater than zero.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new InvalidSubscriptionException("Category cannot be empty.");
        }
    }

    /**
     * Validates a billing type string ("Monthly" or "Yearly").
     */
    public void validateBillingType(String billingType) throws InvalidSubscriptionException {
        if (!billingType.equals("Monthly") && !billingType.equals("Yearly")) {
            throw new InvalidSubscriptionException(
                    "Invalid billing type: " + billingType + " (must be Monthly or Yearly)");
        }
    }

    /**
     * Saves all subscriptions from the manager to data/subscriptions.txt.
     */
    public void saveSubscriptions(SubscriptionManager manager) throws SubscriptionFileException {
        File file = new File(getDataFilePath());
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new FileWriter(file));
            Subscription[] subs = manager.getSubscriptionsForAdvisor();
            for (int i = 0; i < subs.length; i++) {
                Subscription s = subs[i];
                String line = s.getBillingType() + "," + s.getName() + ","
                        + s.getCategory() + "," + s.getBaseCost();
                // Fifth optional column: next renewal date (ISO yyyy-MM-dd).
                // Written only when set, so the line stays backward compatible.
                if (s.getRenewalDate() != null) {
                    line += "," + s.getRenewalDate().toString();
                }
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new SubscriptionFileException("Could not save subscriptions to " + getDataFilePath(), e);
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException e) {
                    throw new SubscriptionFileException("Could not close save file.", e);
                }
            }
        }
    }

    /**
     * Loads subscriptions from data/subscriptions.txt into the manager.
     * Invalid lines are skipped and counted; a missing file is treated as
     * first run (no error thrown).
     */
    public int loadSubscriptions(SubscriptionManager manager) throws SubscriptionFileException {
        migrateOldDataFile();
        File file = new File(getDataFilePath());
        if (!file.exists()) {
            return 0; // first run - nothing saved yet
        }

        BufferedReader reader = null;
        int loadedCount = 0;
        int skippedCount = 0;
        try {
            reader = new BufferedReader(new FileReader(file));
            String line = reader.readLine();
            while (line != null) {
                if (!line.trim().isEmpty()) {
                    Subscription s = parseLine(line);
                    if (s != null && manager.addSubscription(s)) {
                        loadedCount++;
                    } else {
                        skippedCount++;
                    }
                }
                line = reader.readLine();
            }
        } catch (IOException e) {
            throw new SubscriptionFileException("Could not load subscriptions from " + getDataFilePath(), e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    throw new SubscriptionFileException("Could not close load file.", e);
                }
            }
        }

        if (skippedCount > 0) {
            System.out.println("Warning: skipped " + skippedCount + " invalid line(s) in " + getDataFilePath());
        }
        return loadedCount;
    }

    /**
     * Parses one line of the text file into a Subscription object.
     * Returns null (and counts as skipped) if the line is invalid.
     */
    private Subscription parseLine(String line) {
        // Manual split on commas - no Collections. The renewal date is the
        // optional 5th column, so the first 3 commas are split normally and
        // the LAST comma (before the date) is treated as the date separator.
        // This handles both old 4-column lines and new 5-column lines.
        int firstComma = line.indexOf(',');
        int secondComma = line.indexOf(',', firstComma + 1);
        int thirdComma = line.indexOf(',', secondComma + 1);
        int fourthComma = line.indexOf(',', thirdComma + 1); // optional

        if (firstComma < 0 || secondComma < 0 || thirdComma < 0) {
            return null; // fewer than 4 columns
        }

        String billingType = line.substring(0, firstComma).trim();
        String name = line.substring(firstComma + 1, secondComma).trim();
        String category = line.substring(secondComma + 1, thirdComma).trim();

        String costText;
        String renewalText = null;
        if (fourthComma > thirdComma) {
            // 5-column line: cost then renewal date.
            costText = line.substring(thirdComma + 1, fourthComma).trim();
            renewalText = line.substring(fourthComma + 1).trim();
        } else {
            // Old 4-column line without a renewal date.
            costText = line.substring(thirdComma + 1).trim();
        }

        double cost;
        try {
            cost = Double.parseDouble(costText);
        } catch (NumberFormatException e) {
            return null;
        }

        try {
            validateSubscription(name, category, cost);
            validateBillingType(billingType);
        } catch (InvalidSubscriptionException e) {
            return null;
        }

        Subscription sub;
        if (billingType.equals("Monthly")) {
            sub = new MonthlySubscription(name, category, cost);
        } else {
            sub = new YearlySubscription(name, category, cost);
        }
        if (renewalText != null && renewalText.length() > 0) {
            try {
                sub.setRenewalDate(LocalDate.parse(renewalText));
            } catch (Exception e) {
                // Unparseable date: keep the subscription without one.
            }
        }
        return sub;
    }
}
