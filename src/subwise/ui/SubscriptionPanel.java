package subwise.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import subwise.exception.InvalidSubscriptionException;
import subwise.exception.SubscriptionFileException;
import subwise.manager.SubscriptionFileManager;
import subwise.manager.SubscriptionManager;
import subwise.model.MonthlySubscription;
import subwise.model.Subscription;
import subwise.model.YearlySubscription;

/**
 * My Subscriptions page: table view plus an add/remove form.
 */
public class SubscriptionPanel extends JPanel {

    private SubscriptionManager manager;
    private SubscriptionFileManager fileManager;
    private MainFrame mainFrame;

    private JTable table;
    private DefaultTableModel tableModel;

    private JTextField nameField;
    private JTextField categoryField;
    private JTextField costField;
    private JTextField renewalField; // DD/MM/YYYY
    private JComboBox<String> billingCombo;

    private static final Color CARD_BG = Color.WHITE;
    private static final Color ACCENT = new Color(76, 175, 160);
    private static final Color TEXT_DARK = new Color(40, 48, 60);

    public SubscriptionPanel(SubscriptionManager manager, SubscriptionFileManager fileManager,
            MainFrame mainFrame) {
        this.manager = manager;
        this.fileManager = fileManager;
        this.mainFrame = mainFrame;

        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(245, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildForm(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("My Subscriptions");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(TEXT_DARK);
        header.add(title, BorderLayout.WEST);
        return header;
    }

    /**
     * Table showing name, category, billing type and cost for each subscription.
     */
    private JScrollPane buildTable() {
        tableModel = new DefaultTableModel(
                new Object[] { "Name", "Category", "Billing", "Cost" }, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(34); // taller rows so the 32px icons fit nicely
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        // Show a branded circular service icon before each name.
        table.getColumnModel().getColumn(0).setCellRenderer(
                new ServiceIcon.ServiceIconRenderer());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)));
        return scroll;
    }

    /**
     * Add Subscription form + Remove button at the bottom of the page.
     */
    private JPanel buildForm() {
        JPanel formCard = new JPanel(new BorderLayout());
        formCard.setBackground(CARD_BG);
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)));

        // --- form fields: labels in a left column, inputs in a right column ---
        nameField = new JTextField(22);
        categoryField = new JTextField(22);
        costField = new JTextField(10);
        renewalField = new JTextField(10);
        renewalField.setToolTipText("Next renewal date, DD/MM/YYYY (required)");
        billingCombo = new JComboBox<String>(new String[] { "Monthly", "Yearly" });
        billingCombo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        ((JLabel) billingCombo.getRenderer()).setHorizontalAlignment(JLabel.LEFT);

        Font labelFont = new Font("SansSerif", Font.BOLD, 13);
        Color labelColor = new Color(70, 80, 95);

        JPanel inputs = new JPanel(new GridBagLayout());
        inputs.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 12); // consistent spacing everywhere
        gbc.anchor = GridBagConstraints.WEST;

        JLabel nameLabel = new JLabel("Subscription Name");
        nameLabel.setFont(labelFont);
        nameLabel.setForeground(labelColor);
        JLabel categoryLabel = new JLabel("Category");
        categoryLabel.setFont(labelFont);
        categoryLabel.setForeground(labelColor);
        JLabel costLabel = new JLabel("Cost (RM per cycle)");
        costLabel.setFont(labelFont);
        costLabel.setForeground(labelColor);
        JLabel billingLabel = new JLabel("Billing Cycle");
        billingLabel.setFont(labelFont);
        billingLabel.setForeground(labelColor);
        JLabel renewalLabel = new JLabel("Next Renewal (DD/MM/YYYY)");
        renewalLabel.setFont(labelFont);
        renewalLabel.setForeground(labelColor);

        // Row 1: name
        gbc.gridx = 0; gbc.gridy = 0;
        inputs.add(nameLabel, gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        inputs.add(nameField, gbc);

        // Row 2: category
        gbc.gridx = 0; gbc.gridy = 1;
        gbc.weightx = 0.0;
        inputs.add(categoryLabel, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        inputs.add(categoryField, gbc);

        // Row 3: cost and billing side by side
        gbc.gridx = 0; gbc.gridy = 2;
        gbc.weightx = 0.0;
        inputs.add(costLabel, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        inputs.add(costField, gbc);
        gbc.gridx = 2;
        gbc.weightx = 0.0;
        inputs.add(billingLabel, gbc);
        gbc.gridx = 3;
        inputs.add(billingCombo, gbc);

        // Row 4: mandatory next renewal date (DD/MM/YYYY).
        gbc.gridx = 0; gbc.gridy = 3;
        gbc.weightx = 0.0;
        inputs.add(renewalLabel, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        inputs.add(renewalField, gbc);

        // --- action buttons ---
        JButton addButton = new JButton("Add Subscription");
        addButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        addButton.setBackground(ACCENT);
        addButton.setForeground(Color.WHITE);
        addButton.setOpaque(true);
        addButton.setBorderPainted(false);
        addButton.setFocusPainted(false);
        addButton.setPreferredSize(new Dimension(180, 38));
        addButton.addActionListener(e -> addSubscription());

        JButton removeButton = new JButton("Remove Selected");
        removeButton.setFont(new Font("SansSerif", Font.PLAIN, 13));
        removeButton.setFocusPainted(false);
        removeButton.addActionListener(e -> removeSelectedSubscription());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        buttons.setOpaque(false);
        buttons.add(removeButton);
        buttons.add(addButton);

        formCard.add(inputs, BorderLayout.CENTER);
        formCard.add(buttons, BorderLayout.SOUTH);
        return formCard;
    }

    /**
     * Reads the form, validates it and adds a new subscription.
     * Saves to file and refreshes the dashboard immediately.
     */
    private void addSubscription() {
        String name = nameField.getText().trim();
        String category = categoryField.getText().trim();
        String costText = costField.getText().trim();
        String billingType = (String) billingCombo.getSelectedItem();

        double cost = 0.0;
        boolean costValid = true;
        try {
            cost = Double.parseDouble(costText);
        } catch (NumberFormatException e) {
            costValid = false;
        }

        // Validate using the shared file manager (throws custom exceptions)
        try {
            fileManager.validateSubscription(name, category, costValid ? cost : -1);
            fileManager.validateBillingType(billingType);
        } catch (InvalidSubscriptionException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Invalid Subscription", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Renewal date is mandatory: must be DD/MM/YYYY and a real calendar
        // date. LocalDate.of rejects impossible dates like 31/02/2026.
        java.time.LocalDate renewalDate;
        try {
            renewalDate = parseDateDDMMYYYY(renewalField.getText().trim());
        } catch (java.time.format.DateTimeParseException e) {
            JOptionPane.showMessageDialog(this,
                    "Please enter a valid renewal date as DD/MM/YYYY "
                    + "(e.g. 25/12/2026). Day and month must exist.",
                    "Invalid Renewal Date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Automatic company recognition (offline catalogue). If no brand
        // matched, optionally ask the ILMU AI for a suggestion that the user
        // must confirm - an AI guess never overwrites a catalogue match.
        if (BrandCatalogue.recognise(name) == null) {
            String suggestion = BrandCatalogue.suggestCompanyWithAI(name);
            if (suggestion != null) {
                int answer = JOptionPane.showConfirmDialog(this,
                        "No logo matched \"" + name + "\".\n"
                        + "The AI thinks this might be: " + suggestion + "\n\n"
                        + "Keep the AI suggestion? (No = use a generic icon)",
                        "Company Suggestion", JOptionPane.YES_NO_OPTION);
                // Either way the subscription is added normally; the user's
                // choice only affects the fallback explanation shown below.
                if (answer == JOptionPane.YES_OPTION) {
                    JOptionPane.showMessageDialog(this,
                            "Noted: \"" + name + "\" recorded as " + suggestion
                            + ". A matching logo will appear once that company "
                            + "is added to the local catalogue.",
                            "Suggestion Saved", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        }

        Subscription newSub;
        if (billingType.equals("Monthly")) {
            newSub = new MonthlySubscription(name, category, cost);
        } else {
            newSub = new YearlySubscription(name, category, cost);
        }

        if (!manager.addSubscription(newSub)) {
            JOptionPane.showMessageDialog(this,
                    "Cannot add subscription: the maximum of "
                            + manager.getCapacity() + " subscriptions has been reached.",
                    "Storage Full", JOptionPane.WARNING_MESSAGE);
            return;
        }
        newSub.setRenewalDate(renewalDate);

        saveToFile();
        refreshTable();
        mainFrame.refreshDashboard();

        nameField.setText("");
        categoryField.setText("");
        costField.setText("");
        renewalField.setText("");
        JOptionPane.showMessageDialog(this,
                "Subscription added and saved successfully.",
                "Saved", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Parses a DD/MM/YYYY string into a LocalDate. Throws
     * DateTimeParseException for malformed text or impossible dates
     * (e.g. 31/02/2026), which the caller turns into a friendly message.
     */
    private java.time.LocalDate parseDateDDMMYYYY(String text)
            throws java.time.format.DateTimeParseException {
        String[] bits = text.split("/");
        if (bits.length != 3) {
            throw new java.time.format.DateTimeParseException(
                    "Expected DD/MM/YYYY", text, 0);
        }
        int day = Integer.parseInt(bits[0].trim());
        int month = Integer.parseInt(bits[1].trim());
        int year = Integer.parseInt(bits[2].trim());
        return java.time.LocalDate.of(year, month, day);
    }

    /**
     * Removes the currently selected table row, saves and refreshes.
     */
    private void removeSelectedSubscription() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select a subscription in the table first.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Remove this subscription?",
                "Confirm Removal", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        if (manager.removeSubscription(modelRow)) {
            saveToFile();
            refreshTable();
            mainFrame.refreshDashboard();
        }
    }

    /**
     * Writes the current subscriptions to the text file, showing an
     * error dialog if saving fails.
     */
    private void saveToFile() {
        try {
            fileManager.saveSubscriptions(manager);
        } catch (SubscriptionFileException e) {
            JOptionPane.showMessageDialog(this,
                    "Could not save subscriptions to file: " + e.getMessage(),
                    "Save Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Rebuilds the table rows from the manager.
     */
    public void refreshTable() {
        tableModel.setRowCount(0);
        int count = manager.getCount();
        for (int i = 0; i < count; i++) {
            Subscription s = manager.getSubscription(i);
            String costText;
            if (s.getBillingType().equals("Monthly")) {
                costText = "RM" + String.format("%.2f", s.getBaseCost()) + " / month";
            } else {
                costText = "RM" + String.format("%.2f", s.getBaseCost()) + " / year";
            }
            tableModel.addRow(new Object[] {
                    s.getName(), s.getCategory(), s.getBillingType(), costText
            });
        }
    }
}
