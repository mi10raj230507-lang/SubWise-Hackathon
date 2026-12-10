package subwise.manager;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/**
 * Stores the user's monthly budget in a small text file
 * (~/.subwise/budget.txt) so it survives restarting the application.
 * A missing file means the budget is NOT set yet (no RM200 default) - the
 * dashboard then shows "Budget not set" and offers to set one.
 * Plain Java I/O only - no collections, no external libraries.
 */
public class BudgetManager {

    private static final String DEFAULT_BUDGET_FILE = "budget.txt";

    // -1 means "not set". There is no hardcoded default budget.
    private double monthlyBudget = -1;
    private boolean loaded = false;

    /**
     * Returns the currently stored monthly budget, or -1 when not set.
     */
    public double getMonthlyBudget() {
        return monthlyBudget;
    }

    /**
     * True when the user has set a budget (or this session set one).
     */
    public boolean isBudgetSet() {
        return monthlyBudget > 0;
    }

    /**
     * True once the budget file has been read from disk this session.
     */
    public boolean isLoaded() {
        return loaded;
    }

    /**
     * Changes the monthly budget and immediately persists it.
     * Invalid values (<= 0, NaN, infinite) are ignored.
     */
    public void setMonthlyBudget(double newBudget) {
        if (newBudget <= 0 || Double.isNaN(newBudget) || Double.isInfinite(newBudget)) {
            return;
        }
        monthlyBudget = newBudget;
        saveBudget();
    }

    /**
     * Loads the budget from ~/.subwise/budget.txt at startup.
     * A missing file leaves the budget unset (-1); the dashboard shows
     * "Budget not set" and can prompt the user.
     */
    public void loadBudget() {
        loaded = true;
        File file = budgetFile();
        if (!file.exists()) {
            return; // first run - budget stays unset
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            if (line != null) {
                double value = Double.parseDouble(line.trim());
                if (value > 0 && !Double.isNaN(value) && !Double.isInfinite(value)) {
                    monthlyBudget = value;
                }
            }
        } catch (IOException | NumberFormatException e) {
            // Corrupt file: keep unset; the user can set a budget again.
            System.out.println("BudgetManager: could not read budget file: " + e.getMessage());
        }
    }

    /**
     * Writes the current budget to ~/.subwise/budget.txt.
     */
    private void saveBudget() {
        File file = budgetFile();
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(String.valueOf(monthlyBudget));
        } catch (IOException e) {
            System.out.println("BudgetManager: could not save budget: " + e.getMessage());
        }
    }

    /**
     * The budget file lives next to the subscriptions file (~/.subwise).
     */
    private File budgetFile() {
        String home = System.getProperty("user.home");
        return new File(home + File.separator + ".subwise"
                + File.separator + DEFAULT_BUDGET_FILE);
    }
}
