package subwise.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import subwise.manager.BudgetManager;
import subwise.manager.SubscriptionManager;
import subwise.model.Subscription;

/**
 * Dashboard: total monthly spending, active subscription count, a budget
 * progress bar, a spending-by-category donut chart and the subscription
 * overview with service icons. The whole page is scrollable.
 */
public class DashboardPanel extends JPanel {

    private SubscriptionManager manager;
    private BudgetPanel budgetPanel;
    private SpendingDonutChart donutChart;
    private UpcomingRenewalsPanel renewalsPanel;
    private subwise.manager.RenewalReminderManager reminderManager
            = new subwise.manager.RenewalReminderManager();

    private JLabel totalLabel;
    private JLabel countLabel;
    private JPanel overviewRows;     // one row per subscription (expands)
    private JLabel overviewSummary;  // yearly-equivalent total line
    private JPanel contentColumn;    // the scrolling column (revalidate target)

    private static final Color CARD_BG = Color.WHITE;
    private static final Color ACCENT = new Color(76, 175, 160);
    private static final Color TEXT_DARK = new Color(40, 48, 60);

    public DashboardPanel(SubscriptionManager manager, BudgetManager budgetManager) {
        this.manager = manager;

        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(245, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // --- one main vertical BoxLayout column; all children stretch to
        // full width. Key fix: the column itself must be LEFT-aligned,
        // because BoxLayout positions children relative to the CONTAINER's
        // alignmentX. The old default (CENTER) centred narrow children and
        // produced the empty space on the left.
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Row 1: the two stat cards side by side (balanced two columns).
        JPanel statRow = new JPanel(new GridLayout(1, 2, 10, 10));
        statRow.setOpaque(false);
        statRow.add(buildStatCard("Total Monthly Spending", "RM0.00", true));
        statRow.add(buildStatCard("Active Subscriptions", "0", false));
        statRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        // Stretch the row to the full width of the column.
        statRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, statRow.getPreferredSize().height));
        column.add(statRow);

        // Row 2: budget progress bar (full-width card).
        budgetPanel = new BudgetPanel(budgetManager);
        budgetPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        budgetPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                budgetPanel.getPreferredSize().height));
        column.add(budgetPanel);

        // Row 3: donut chart card (full width; the chart itself resizes
        // dynamically - no fixed preferred width anywhere).
        JPanel chartCard = new JPanel(new BorderLayout());
        chartCard.setBackground(CARD_BG);
        chartCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)));
        JLabel chartTitle = new JLabel("Spending by Category (monthly)");
        chartTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        chartTitle.setForeground(TEXT_DARK);
        chartCard.add(chartTitle, BorderLayout.NORTH);
        donutChart = new SpendingDonutChart(manager);
        donutChart.setPreferredSize(new Dimension(10, 240)); // height hint; width stretches
        chartCard.add(donutChart, BorderLayout.CENTER);
        chartCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(chartCard);

        // Row 4: subscription overview with service icons (full width).
        JPanel overviewCard = buildOverviewCard();
        overviewCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(overviewCard);

        // Row 5: upcoming renewals (sorted nearest first).
        renewalsPanel = new UpcomingRenewalsPanel(manager);
        renewalsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(renewalsPanel);

        // Wrap the column in a scroll pane. Vertical only: horizontal
        // overflow is impossible because every child now stretches to the
        // viewport width instead of reporting its own fixed width.
        JScrollPane scroll = new JScrollPane(column,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(new Color(245, 247, 250));
        add(scroll, BorderLayout.CENTER);
    }

    /**
     * A white card showing one headline statistic.
     */
    private JPanel buildStatCard(String title, String value, boolean accentValue) {
        JPanel card = new JPanel();
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(18, 24, 18, 24)));
        card.setLayout(new java.awt.GridBagLayout());

        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        titleLabel.setForeground(new Color(120, 130, 145));
        gbc.gridy = 0;
        card.add(titleLabel, gbc);

        JLabel valueLabel = new JLabel(value);
        if ("Total Monthly Spending".equals(title)) {
            totalLabel = valueLabel;
        } else if ("Active Subscriptions".equals(title)) {
            countLabel = valueLabel;
        }

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        valueLabel.setForeground(accentValue ? ACCENT : TEXT_DARK);
        gbc.gridy = 1;
        card.add(valueLabel, gbc);

        return card;
    }

    /**
     * A card listing every subscription as its own row: service icon, name,
     * category, billing cycle and cost. Rows are real components, so the
     * card grows vertically with the number of subscriptions and nothing is
     * clipped (the outer dashboard scroll pane handles overflow).
     */
    private JPanel buildOverviewCard() {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)));

        JLabel titleLabel = new JLabel("Subscription Overview");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        titleLabel.setForeground(TEXT_DARK);
        card.add(titleLabel, BorderLayout.NORTH);

        // Rows container: vertical stack, one row per subscription.
        overviewRows = new JPanel();
        overviewRows.setOpaque(false);
        overviewRows.setLayout(new BoxLayout(overviewRows, BoxLayout.Y_AXIS));
        card.add(overviewRows, BorderLayout.CENTER);

        // Summary line at the bottom (yearly-equivalent spending).
        overviewSummary = new JLabel(" ");
        overviewSummary.setFont(new Font("SansSerif", Font.PLAIN, 12));
        overviewSummary.setForeground(new Color(120, 130, 145));
        overviewSummary.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        card.add(overviewSummary, BorderLayout.SOUTH);

        return card;
    }

    /**
     * Builds one overview row: icon + name + category + billing cycle + cost.
     * Yearly subscriptions show their original yearly price (not divided).
     */
    private JPanel buildOverviewRow(Subscription s) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        // Left: service icon + name/category.
        JPanel left = new JPanel(new BorderLayout(10, 0));
        left.setOpaque(false);
        JLabel iconLabel = new JLabel(ServiceIcon.createIcon(s.getName()));
        iconLabel.setPreferredSize(new Dimension(32, 32));
        left.add(iconLabel, BorderLayout.WEST);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel nameLabel = new JLabel(s.getName());
        nameLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        nameLabel.setForeground(TEXT_DARK);
        JLabel detailLabel = new JLabel(s.getCategory() + " - " + s.getBillingType());
        detailLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        detailLabel.setForeground(new Color(120, 130, 145));
        texts.add(nameLabel);
        texts.add(detailLabel);
        left.add(texts, BorderLayout.CENTER);
        row.add(left, BorderLayout.CENTER);

        // Right: cost in its original billing cycle.
        String costText;
        if (s.getBillingType().equals("Yearly")) {
            costText = "RM" + String.format("%.2f", s.getBaseCost()) + " / year";
        } else {
            costText = "RM" + String.format("%.2f", s.getBaseCost()) + " / month";
        }
        JLabel costLabel = new JLabel(costText);
        costLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        costLabel.setForeground(TEXT_DARK);
        row.add(costLabel, BorderLayout.EAST);

        return row;
    }

    /**
     * Recalculates all dashboard data from the manager. Called whenever
     * subscriptions change (add, delete, startup).
     */
    public void refresh() {
        double total = manager.getTotalMonthlyCost();

        if (totalLabel != null) {
            totalLabel.setText("RM" + String.format("%.2f", total) + " / month");
        }
        if (countLabel != null) {
            countLabel.setText(String.valueOf(manager.getCount()));
        }

        // Budget bar and donut chart update with the same data.
        budgetPanel.updateSpending(total);
        donutChart.refreshData();

        // Renewal tracking: advance passed renewals into the next cycle,
        // then show any due reminders (3 days / 1 day / today), each once
        // per session.
        reminderManager.advancePassedRenewals(manager);
        subwise.manager.RenewalReminderManager.Reminder[] reminders
                = reminderManager.collectDueReminders(manager);
        for (int i = 0; i < reminders.length; i++) {
            javax.swing.JOptionPane.showMessageDialog(this,
                    reminders[i].subscription.getName() + " (RM"
                    + String.format("%.2f", reminders[i].subscription.getBaseCost())
                    + ") " + reminders[i].message + " ("
                    + reminders[i].dueDate.getDayOfMonth() + "/"
                    + reminders[i].dueDate.getMonthValue() + "/"
                    + reminders[i].dueDate.getYear() + ").",
                    "Subscription Renewal Reminder",
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
        }
        renewalsPanel.refreshRenewals();

        // Rebuild the overview rows: one row per active subscription.
        overviewRows.removeAll();
        int count = manager.getCount();
        if (count == 0) {
            JLabel empty = new JLabel("No subscriptions yet. Add one from 'My Subscriptions'.");
            empty.setFont(new Font("SansSerif", Font.PLAIN, 13));
            empty.setForeground(new Color(120, 130, 145));
            empty.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
            overviewRows.add(empty);
            overviewSummary.setText(" ");
        } else {
            for (int i = 0; i < count; i++) {
                Subscription s = manager.getSubscription(i);
                if (s == null) {
                    continue;
                }
                overviewRows.add(buildOverviewRow(s));
            }
            overviewSummary.setText("Yearly-equivalent spending: RM"
                    + String.format("%.2f", total * 12.0));
        }
        // Let the layout system pick up the new row heights immediately.
        overviewRows.revalidate();
        overviewRows.repaint();
        revalidate();
        repaint();
    }

    /**
     * Gives MainFrame access to the budget card so it can trigger the
     * first-launch "set your budget" prompt.
     */
    public BudgetPanel getBudgetPanel() {
        return budgetPanel;
    }
}
