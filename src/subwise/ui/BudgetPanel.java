package subwise.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import subwise.manager.BudgetManager;

/**
 * Monthly budget card: a horizontal progress bar showing current monthly
 * spending against the user's budget, with a "Change Budget" button.
 * Over-budget spending turns the bar red and shows the exceeded amount.
 * Custom-painted bar (Java2D) so the styling matches the SubWise theme.
 */
public class BudgetPanel extends JPanel {

    private static final Color CARD_BG = Color.WHITE;
    private static final Color ACCENT = new Color(76, 175, 160);
    private static final Color WARN_RED = new Color(229, 57, 53);
    private static final Color TRACK_GREY = new Color(225, 230, 238);
    private static final Color TEXT_DARK = new Color(40, 48, 60);
    private static final Color TEXT_MUTED = new Color(120, 130, 145);

    private BudgetManager budgetManager;
    private BudgetBar budgetBar;
    private JLabel detailLabel;

    public BudgetPanel(BudgetManager budgetManager) {
        this.budgetManager = budgetManager;
        this.budgetManager.loadBudget(); // persisted value, or "not set" on first run

        setLayout(new BorderLayout(8, 8));
        setBackground(CARD_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)));

        // Header row: title on the left, change button on the right.
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Monthly Budget");
        title.setFont(new Font("SansSerif", Font.BOLD, 14));
        title.setForeground(TEXT_DARK);
        header.add(title, BorderLayout.WEST);

        // Custom-painted button: the macOS Aqua look-and-feel ignores
        // setBackground()/setOpaque() on JButton (same problem as the AI
        // Advisor refresh button), so we paint the teal rounded background
        // and the white label ourselves for guaranteed visibility.
        JButton changeButton = new JButton("Change Budget") {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                java.awt.FontMetrics fm = g2.getFontMetrics();
                String text = getText();
                int textX = (getWidth() - fm.stringWidth(text)) / 2;
                int textY = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(text, textX, textY);
                g2.dispose();
            }
        };
        changeButton.setOpaque(false);
        changeButton.setContentAreaFilled(false);
        changeButton.setBorderPainted(false);
        changeButton.setFocusPainted(false);
        changeButton.setPreferredSize(new Dimension(130, 30));
        changeButton.addActionListener(e -> changeBudget());
        header.add(changeButton, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // The custom progress bar (no fixed preferred width; height only).
        budgetBar = new BudgetBar();
        budgetBar.setPreferredSize(new Dimension(
                budgetBar.getPreferredSize().width, 22));
        add(budgetBar, BorderLayout.CENTER);

        // Detail line: spent / budget / remaining or exceeded.
        detailLabel = new JLabel(" ");
        detailLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        detailLabel.setForeground(TEXT_MUTED);
        add(detailLabel, BorderLayout.SOUTH);
    }

    /**
     * Shows a dialog asking for a new monthly budget and stores it.
     */
    private void changeBudget() {
        String input = JOptionPane.showInputDialog(this,
                "Enter your monthly budget (RM):",
                budgetManager.isBudgetSet()
                        ? String.format("%.2f", budgetManager.getMonthlyBudget())
                        : "");
        if (input == null) {
            return; // user cancelled
        }
        if (input.trim().length() == 0) {
            JOptionPane.showMessageDialog(this,
                    "Please enter a budget amount, or close this dialog to keep "
                    + "the budget unset.",
                    "No Amount Entered", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            double value = Double.parseDouble(input.trim());
            if (value <= 0) {
                JOptionPane.showMessageDialog(this,
                        "The budget must be greater than zero.",
                        "Invalid Budget", JOptionPane.WARNING_MESSAGE);
                return;
            }
            budgetManager.setMonthlyBudget(value); // persisted immediately
            updateSpending(lastKnownSpending); // redraw with the new budget
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Please enter a valid number, e.g. 200",
                    "Invalid Budget", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Remembers the last spending value so the budget dialog can redraw
    // without needing the manager again.
    private double lastKnownSpending = 0.0;

    /**
     * Updates the bar with the current monthly spending. Called from
     * DashboardPanel.refresh() whenever subscriptions change.
     */
    public void updateSpending(double monthlySpending) {
        lastKnownSpending = monthlySpending;

        // Budget not set: show an empty track and a "Budget not set" hint.
        if (!budgetManager.isBudgetSet()) {
            budgetBar.setNotSet();
            detailLabel.setForeground(TEXT_MUTED);
            detailLabel.setText("Budget not set - click \"Change Budget\" to set one.");
            return;
        }

        budgetBar.setValues(monthlySpending, budgetManager.getMonthlyBudget());

        double budget = budgetManager.getMonthlyBudget();
        if (monthlySpending > budget) {
            double exceeded = monthlySpending - budget;
            detailLabel.setForeground(WARN_RED);
            detailLabel.setText("Over budget by RM" + String.format("%.2f", exceeded));
        } else {
            double remaining = budget - monthlySpending;
            detailLabel.setForeground(TEXT_MUTED);
            detailLabel.setText("Spent RM" + String.format("%.2f", monthlySpending)
                    + " of RM" + String.format("%.2f", budget)
                    + " - RM" + String.format("%.2f", remaining) + " remaining");
        }
    }

    /**
     * Called once after startup when no budget is stored: offers to set a
     * budget. The user may skip - the card then just shows "Budget not set".
     */
    public void promptForBudgetIfNeeded() {
        if (budgetManager.isBudgetSet()) {
            return; // already set (this launch or a previous one)
        }
        String input = JOptionPane.showInputDialog(this,
                "Welcome to SubWise!\n\nSet your monthly budget (RM).\n"
                + "Leave empty or press Cancel to skip for now:",
                "");
        if (input == null || input.trim().length() == 0) {
            return; // skipped - stays "not set"
        }
        try {
            double value = Double.parseDouble(input.trim());
            if (value <= 0) {
                JOptionPane.showMessageDialog(this,
                        "The budget must be greater than zero.",
                        "Invalid Budget", JOptionPane.WARNING_MESSAGE);
                return;
            }
            budgetManager.setMonthlyBudget(value); // persisted immediately
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Please enter a valid number, e.g. 200",
                    "Invalid Budget", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Custom-painted horizontal progress bar: grey track, teal (or red when
     * over budget) fill, and a percentage label on the right.
     */
    private static class BudgetBar extends JPanel {
        private double spent = 0.0;
        private double budget = 1.0;
        private boolean notSet = false;

        void setValues(double spent, double budget) {
            this.spent = spent;
            this.budget = budget > 0 ? budget : 1.0;
            this.notSet = false;
            repaint();
        }

        /**
         * Shows an empty track when no budget has been set.
         */
        void setNotSet() {
            this.notSet = true;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int barHeight = 14;
            int y = (height - barHeight) / 2;
            int barWidth = width - 60; // leave space for the percentage text

            // Track (rounded grey background).
            g2.setColor(TRACK_GREY);
            g2.fillRoundRect(0, y, barWidth, barHeight, 10, 10);

            if (notSet) {
                g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                g2.setColor(TEXT_MUTED);
                g2.drawString("Budget not set", 8, y + barHeight - 3);
                g2.dispose();
                return;
            }

            // Fill portion (capped at 100% of the track).
            double fraction = spent / budget;
            boolean over = fraction > 1.0;
            int fillWidth = (int) (Math.min(1.0, fraction) * barWidth);
            g2.setColor(over ? WARN_RED : ACCENT);
            if (fillWidth > 0) {
                g2.fillRoundRect(0, y, Math.max(fillWidth, barHeight), barHeight, 10, 10);
            }

            // Percentage text on the right.
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.setColor(over ? WARN_RED : TEXT_DARK);
            String percent = String.format("%.1f%%", fraction * 100.0);
            g2.drawString(percent, barWidth + 8, y + barHeight - 3);
            g2.dispose();
        }
    }
}
