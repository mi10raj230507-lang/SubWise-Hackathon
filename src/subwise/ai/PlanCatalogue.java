package subwise.ai;

import java.io.File;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

/**
 * Loads alternative plans from data/alternative_plans.txt and lets other
 * classes search them by service name or category.
 * Uses a plain array with an integer counter, growing the array when full.
 * A missing file simply means an empty catalogue - the app must not crash.
 *
 * Expected file format (one plan per line, exactly seven pipe-separated columns):
 * SERVICE|PLAN|CATEGORY|BILLING_AMOUNT|BILLING_TYPE|FEATURES|LIMITATIONS
 */
public class PlanCatalogue {

    private static final String DEFAULT_FILE_PATH = "data" + File.separator + "alternative_plans.txt";

    private AlternativePlan[] plans; // plain array storage
    private int count;               // how many slots are actually used

    public PlanCatalogue() {
        this(DEFAULT_FILE_PATH);
    }

    /**
     * Allows a custom file path, useful for testing.
     */
    public PlanCatalogue(String filePath) {
        plans = new AlternativePlan[10];
        count = 0;
        loadFromFile(filePath);
    }

    /**
     * Reads the catalogue file line by line using try-with-resources so the
     * reader is always closed. Missing file or folder = empty catalogue,
     * no exception thrown. Bad lines are skipped.
     */
    private void loadFromFile(String filePath) {
        File file = new File(filePath);
        if (!file.exists()) {
            // Catalogue stays empty; the app continues normally.
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            while (line != null) {
                parseAndAddLine(line);
                line = reader.readLine();
            }
        } catch (IOException e) {
            // Reading failed halfway: keep whatever was loaded so far.
            System.out.println("PlanCatalogue: could not read catalogue file: " + e.getMessage());
        }
    }

    /**
     * Splits one catalogue line into its columns and adds a plan.
     * Blank lines and comment lines starting with # are ignored.
     * A line must contain exactly seven columns and a valid Monthly/Yearly
     * billing type, otherwise it is rejected.
     */
    private void parseAndAddLine(String line) {
        String trimmed = line.trim();
        if (trimmed.length() == 0 || trimmed.startsWith("#")) {
            return;
        }
        String[] parts = trimmed.split("\\|");
        if (parts.length != 7) {
            System.out.println("PlanCatalogue: rejected line with "
                    + parts.length + " columns (expected 7): " + trimmed);
            return;
        }
        try {
            double amount = Double.parseDouble(parts[3].trim());
            AlternativePlan plan = new AlternativePlan(
                    parts[0].trim(), parts[1].trim(), parts[2].trim(),
                    amount, parts[4].trim(), parts[5].trim(), parts[6].trim());
            addPlan(plan);
        } catch (NumberFormatException e) {
            System.out.println("PlanCatalogue: rejected line with invalid amount: " + trimmed);
        } catch (IllegalArgumentException e) {
            // Constructor rejected the billing type (not Monthly/Yearly)
            System.out.println("PlanCatalogue: rejected line: " + e.getMessage());
        }
    }

    /**
     * Adds a plan to the catalogue, growing the internal array when full.
     * Public so other parts of the AI module can add plans at runtime.
     */
    public void addPlan(AlternativePlan plan) {
        if (plan == null) {
            return;
        }
        if (count >= plans.length) {
            AlternativePlan[] bigger = new AlternativePlan[plans.length * 2];
            for (int i = 0; i < count; i++) {
                bigger[i] = plans[i];
            }
            plans = bigger;
        }
        plans[count] = plan;
        count++;
    }

    /**
     * Finds alternative plans offered by the same service provider.
     * Comparison ignores upper/lower case differences and also accepts
     * names where one is a prefix of the other, so the subscription
     * "Netflix Premium" matches the catalogue service "Netflix".
     */
    public AlternativePlan[] findAlternatives(String serviceName) {
        if (serviceName == null) {
            return new AlternativePlan[0];
        }
        String wanted = serviceName.trim().toLowerCase();
        int matches = 0;
        for (int i = 0; i < count; i++) {
            if (isSameService(plans[i].getServiceName(), wanted)) {
                matches++;
            }
        }
        AlternativePlan[] result = new AlternativePlan[matches];
        int index = 0;
        for (int i = 0; i < count; i++) {
            if (isSameService(plans[i].getServiceName(), wanted)) {
                result[index] = plans[i];
                index++;
            }
        }
        return result;
    }

    /**
     * True when the catalogue service name and the wanted name refer to
     * the same provider: equal after trimming/lower-casing, or one name
     * being the start of the other (e.g. "Netflix" and "Netflix Premium").
     */
    private boolean isSameService(String catalogueName, String wantedLowerCase) {
        if (catalogueName == null) {
            return false;
        }
        String catalogue = catalogueName.trim().toLowerCase();
        return catalogue.equals(wantedLowerCase)
                || catalogue.startsWith(wantedLowerCase)
                || wantedLowerCase.startsWith(catalogue);
    }

    /**
     * Finds all plans in a given category (case-insensitive).
     * A null category safely returns an empty array.
     */
    public AlternativePlan[] findByCategory(String category) {
        if (category == null) {
            return new AlternativePlan[0];
        }
        int matches = 0;
        for (int i = 0; i < count; i++) {
            if (plans[i].getCategory().equalsIgnoreCase(category)) {
                matches++;
            }
        }
        AlternativePlan[] result = new AlternativePlan[matches];
        int index = 0;
        for (int i = 0; i < count; i++) {
            if (plans[i].getCategory().equalsIgnoreCase(category)) {
                result[index] = plans[i];
                index++;
            }
        }
        return result;
    }

    /**
     * Number of plans currently loaded in the catalogue.
     */
    public int getPlanCount() {
        return count;
    }

    /**
     * True if the catalogue contains no plans (e.g. file was missing).
     */
    public boolean isEmpty() {
        return count == 0;
    }

    /**
     * All loaded plans in a right-sized array.
     */
    public AlternativePlan[] getAllPlans() {
        AlternativePlan[] result = new AlternativePlan[count];
        for (int i = 0; i < count; i++) {
            result[i] = plans[i];
        }
        return result;
    }
}
