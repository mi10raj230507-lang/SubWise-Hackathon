package subwise.ui;

import java.util.Scanner;

import subwise.exception.InvalidSubscriptionException;
import subwise.exception.SubscriptionFileException;
import subwise.manager.SubscriptionFileManager;
import subwise.manager.SubscriptionManager;
import subwise.model.MonthlySubscription;
import subwise.model.Subscription;
import subwise.model.YearlySubscription;

/**
 * Text-based menu for demonstrating the java.util.Scanner requirement.
 * Separately runnable with:  java -cp out subwise.ui.ConsoleMenu
 *
 * It shares the SAME SubscriptionManager and SubscriptionFileManager as the
 * Swing GUI - no duplicate subscription data or storage is created. The
 * Swing GUI (subwise.Main) remains the main application interface and is
 * never replaced by this menu.
 *
 * Plain arrays and integer counters only - no Java Collections.
 */
public class ConsoleMenu {

    private SubscriptionManager manager;   // shared backend (no duplication)
    private SubscriptionFileManager fileManager;
    private Scanner scanner;

    public ConsoleMenu() {
        manager = new SubscriptionManager();
        fileManager = new SubscriptionFileManager();
        scanner = new Scanner(System.in);
    }

    /**
     * Entry point for the separately runnable text menu. Loads existing
     * subscription data, shows the menu loop, then saves changes on exit.
     * Does NOT launch or interfere with the Swing GUI.
     */
    public static void main(String[] args) {
        ConsoleMenu menu = new ConsoleMenu();
        menu.run();
    }

    /**
     * Loads saved data, then loops the menu until the user exits.
     */
    public void run() {
        loadSavedSubscriptions();

        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    viewAllSubscriptions();
                    break;
                case "2":
                    addSubscription();
                    break;
                case "3":
                    deleteSubscription();
                    break;
                case "4":
                    viewTotalMonthlySpending();
                    break;
                case "5":
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Please enter 1-5.");
            }
        }

        saveSubscriptions();
        System.out.println("Changes saved. Goodbye!");
    }

    /**
     * Loads subscriptions from the shared file using the existing manager.
     */
    private void loadSavedSubscriptions() {
        try {
            int loaded = fileManager.loadSubscriptions(manager);
            System.out.println("Loaded " + loaded + " subscription(s) from "
                    + fileManager.getDataFilePath());
        } catch (SubscriptionFileException e) {
            System.out.println("Could not load saved subscriptions: " + e.getMessage());
            System.out.println("Starting with an empty list instead.");
        }
    }

    /**
     * Saves all subscriptions through the existing SubscriptionFileManager.
     */
    private void saveSubscriptions() {
        try {
            fileManager.saveSubscriptions(manager);
        } catch (SubscriptionFileException e) {
            System.out.println("Could not save subscriptions: " + e.getMessage());
        }
    }

    /**
     * Prints the menu options.
     */
    private void printMenu() {
        System.out.println();
        System.out.println("===== SubWise Console Menu =====");
        System.out.println("1. View all subscriptions");
        System.out.println("2. Add a subscription");
        System.out.println("3. Delete a subscription");
        System.out.println("4. View total monthly spending");
        System.out.println("5. Exit");
        System.out.print("Enter your choice (1-5): ");
    }

    /**
     * Option 1: lists every subscription with its index.
     */
    private void viewAllSubscriptions() {
        int count = manager.getCount();
        if (count == 0) {
            System.out.println("No subscriptions yet. Add one with option 2.");
            return;
        }
        System.out.println("\nYour subscriptions (" + count + " of "
                + manager.getCapacity() + " slots used):");
        for (int i = 0; i < count; i++) {
            Subscription s = manager.getSubscription(i);
            System.out.println("  " + (i + 1) + ". " + s.toString());
        }
    }

    /**
     * Option 2: reads billing type, name, category and cost from the user,
     * validates with the existing InvalidSubscriptionException checks, and
     * adds a MonthlySubscription or YearlySubscription via the manager.
     */
    private void addSubscription() {
        try {
            System.out.print("Billing type - Monthly or Yearly: ");
            String billingType = scanner.nextLine().trim();
            // Normalise capitalisation to match the file format ("Monthly"/"Yearly").
            if (billingType.equalsIgnoreCase("monthly")) {
                billingType = "Monthly";
            } else if (billingType.equalsIgnoreCase("yearly")) {
                billingType = "Yearly";
            }
            fileManager.validateBillingType(billingType); // throws InvalidSubscriptionException

            System.out.print("Subscription name: ");
            String name = scanner.nextLine().trim();

            System.out.print("Category (e.g. Entertainment, Music, Productivity): ");
            String category = scanner.nextLine().trim();

            System.out.print("Cost per billing cycle (RM): ");
            String costText = scanner.nextLine().trim();
            double cost = Double.parseDouble(costText); // may throw NumberFormatException

            // Reuse the existing validation (empty name, cost > 0, category).
            fileManager.validateSubscription(name, category, cost);

            Subscription newSub;
            if (billingType.equals("Monthly")) {
                newSub = new MonthlySubscription(name, category, cost);
            } else {
                newSub = new YearlySubscription(name, category, cost);
            }

            if (manager.addSubscription(newSub)) {
                System.out.println("Added: " + newSub.toString());
                saveSubscriptions(); // persist immediately, same file as the GUI
            } else {
                System.out.println("Could not add: the subscription list is full ("
                        + manager.getCapacity() + " maximum).");
            }
        } catch (InvalidSubscriptionException e) {
            System.out.println("Invalid subscription: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Invalid cost: please enter a number, e.g. 19.90");
        }
    }

    /**
     * Option 3: deletes a subscription by its list number. Invalid or
     * out-of-range input is handled without crashing.
     */
    private void deleteSubscription() {
        int count = manager.getCount();
        if (count == 0) {
            System.out.println("There are no subscriptions to delete.");
            return;
        }
        System.out.print("Enter the number of the subscription to delete (1-"
                + count + "): ");
        String line = scanner.nextLine().trim();
        try {
            int number = Integer.parseInt(line);
            // Convert 1-based menu numbering to the 0-based manager index.
            if (manager.removeSubscription(number - 1)) {
                System.out.println("Subscription deleted.");
                saveSubscriptions();
            } else {
                System.out.println("No subscription has that number. Please enter 1-"
                        + count + ".");
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid number: please enter a whole number between 1 and "
                    + count + ".");
        }
    }

    /**
     * Option 4: shows the total monthly spending from the manager.
     */
    private void viewTotalMonthlySpending() {
        double total = manager.getTotalMonthlyCost();
        System.out.println("Total monthly spending: RM"
                + String.format("%.2f", total) + " / month (RM"
                + String.format("%.2f", total * 12.0) + " / year).");
    }
}
