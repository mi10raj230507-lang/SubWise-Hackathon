package subwise.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

import subwise.manager.SubscriptionManager;

/**
 * Dashboard: total monthly spending, active subscription count and
 * a simple list of the current subscriptions.
 */
public class DashboardPanel extends JPanel {

    private SubscriptionManager manager;

    private JLabel totalLabel;
    private JLabel countLabel;
    private JTextArea overviewArea;

    private static final Color CARD_BG = Color.WHITE;
    private static final Color ACCENT = new Color(76, 175, 160);
    private static final Color TEXT_DARK = new Color(40, 48, 60);

    public DashboardPanel(SubscriptionManager manager) {
        this.manager = manager;
        setLayout(new GridLayout(3, 1, 10, 10));
        setBackground(new Color(245, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        add(buildStatCard("Total Monthly Spending", "RM0.00", true));
        add(buildStatCard("Active Subscriptions", "0", false));
        add(buildOverviewCard());
    }

    /**
     * A white rounded card showing one headline statistic.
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

        totalLabel = value.equals("RM0.00") ? new JLabel(value) : null;
        countLabel = value.equals("0") ? new JLabel(value) : null;
        JLabel valueLabel = (totalLabel != null) ? totalLabel : countLabel;

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        valueLabel.setForeground(accentValue ? ACCENT : TEXT_DARK);
        gbc.gridy = 1;
        card.add(valueLabel, gbc);

        return card;
    }

    /**
     * A card listing each subscription in plain text form.
     */
    private JPanel buildOverviewCard() {
        JPanel card = new JPanel(new java.awt.BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JLabel titleLabel = new JLabel("Subscription Overview");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        titleLabel.setForeground(TEXT_DARK);
        card.add(titleLabel, java.awt.BorderLayout.NORTH);

        overviewArea = new JTextArea();
        overviewArea.setEditable(false);
        overviewArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        overviewArea.setBackground(CARD_BG);
        overviewArea.setForeground(TEXT_DARK);
        overviewArea.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        card.add(overviewArea, java.awt.BorderLayout.CENTER);

        return card;
    }

    /**
     * Recalculates totals from the manager. Called whenever data changes.
     */
    public void refresh() {
        double total = manager.getTotalMonthlyCost();
        int count = manager.getCount();

        if (totalLabel != null) {
            totalLabel.setText("RM" + String.format("%.2f", total) + " / month");
        }
        if (countLabel != null) {
            countLabel.setText(String.valueOf(count));
        }

        StringBuilder sb = new StringBuilder();
        if (count == 0) {
            sb.append("No subscriptions yet. Add one from 'My Subscriptions'.");
        } else {
            for (int i = 0; i < count; i++) {
                sb.append("  - ").append(manager.getSubscription(i).toString()).append("\n");
            }
            sb.append("\n  Yearly-equivalent spending: RM")
              .append(String.format("%.2f", total * 12.0));
        }
        overviewArea.setText(sb.toString());
    }
}
