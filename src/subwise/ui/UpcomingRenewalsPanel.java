package subwise.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import subwise.manager.SubscriptionManager;
import subwise.model.Subscription;

/**
 * Dashboard card listing upcoming renewals sorted by nearest date:
 * service icon, subscription name, renewal date, days remaining and the
 * cost in its original billing cycle. Rows are real components so the card
 * expands with the number of renewals (nothing clipped).
 */
public class UpcomingRenewalsPanel extends JPanel {

    private static final Color CARD_BG = Color.WHITE;
    private static final Color TEXT_DARK = new Color(40, 48, 60);
    private static final Color TEXT_MUTED = new Color(120, 130, 145);
    private static final Color WARN_RED = new Color(229, 57, 53);
    private static final Color WARN_AMBER = new Color(230, 145, 0);
    private static final Color OK_TEAL = new Color(76, 175, 160);

    private SubscriptionManager manager;
    private JPanel rowsPanel;
    private JLabel emptyLabel;

    public UpcomingRenewalsPanel(SubscriptionManager manager) {
        this.manager = manager;

        setLayout(new BorderLayout());
        setBackground(CARD_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)));

        JLabel title = new JLabel("Upcoming Renewals");
        title.setFont(new Font("SansSerif", Font.BOLD, 14));
        title.setForeground(TEXT_DARK);
        add(title, BorderLayout.NORTH);

        rowsPanel = new JPanel();
        rowsPanel.setOpaque(false);
        rowsPanel.setLayout(new BoxLayout(rowsPanel, BoxLayout.Y_AXIS));
        add(rowsPanel, BorderLayout.CENTER);

        emptyLabel = new JLabel("No renewal dates set yet.");
        emptyLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        emptyLabel.setForeground(TEXT_MUTED);
        emptyLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        rowsPanel.add(emptyLabel);
    }

    /**
     * Rebuilds the rows from the manager: subscriptions with a renewal date,
     * sorted by nearest date first (selection sort on plain arrays).
     * Called from DashboardPanel.refresh() whenever data changes.
     */
    public void refreshRenewals() {
        rowsPanel.removeAll();

        // Collect subscriptions that have a renewal date.
        int count = manager.getCount();
        Subscription[] withDates = new Subscription[count];
        int withCount = 0;
        for (int i = 0; i < count; i++) {
            Subscription s = manager.getSubscription(i);
            if (s != null && s.getRenewalDate() != null) {
                withDates[withCount] = s;
                withCount++;
            }
        }

        // Selection sort by days remaining (nearest first).
        for (int i = 0; i < withCount - 1; i++) {
            int minIdx = i;
            for (int j = i + 1; j < withCount; j++) {
                if (withDates[j].getRenewalDate()
                        .isBefore(withDates[minIdx].getRenewalDate())) {
                    minIdx = j;
                }
            }
            Subscription tmp = withDates[i];
            withDates[i] = withDates[minIdx];
            withDates[minIdx] = tmp;
        }

        if (withCount == 0) {
            emptyLabel.setText("No renewal dates set yet. Add one when creating a subscription.");
            rowsPanel.add(emptyLabel);
        } else {
            for (int i = 0; i < withCount; i++) {
                rowsPanel.add(buildRenewalRow(withDates[i]));
            }
        }

        rowsPanel.revalidate();
        rowsPanel.repaint();
    }

    /**
     * One renewal row: icon, name, date + billing info, days remaining.
     */
    private JPanel buildRenewalRow(Subscription s) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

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
        // Date formatted as DD/MM/YYYY for display.
        java.time.LocalDate d = s.getRenewalDate();
        String dateText = String.format("%02d/%02d/%04d", d.getDayOfMonth(),
                d.getMonthValue(), d.getYear());
        JLabel dateLabel = new JLabel(dateText + " - " + s.getBillingType()
                + " - RM" + String.format("%.2f", s.getBaseCost()));
        dateLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        dateLabel.setForeground(TEXT_MUTED);
        texts.add(nameLabel);
        texts.add(dateLabel);
        left.add(texts, BorderLayout.CENTER);
        row.add(left, BorderLayout.CENTER);

        // Right: days remaining with a colour indicating urgency.
        long days = s.getDaysUntilRenewal();
        String daysText;
        Color daysColor = OK_TEAL;
        if (days <= 0) {
            daysText = "Due today";
            daysColor = WARN_RED;
        } else if (days == 1) {
            daysText = "1 day";
            daysColor = WARN_RED;
        } else if (days <= 3) {
            daysText = days + " days";
            daysColor = WARN_AMBER;
        } else {
            daysText = days + " days";
            daysColor = OK_TEAL;
        }
        JLabel daysLabel = new JLabel(daysText);
        daysLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        daysLabel.setForeground(daysColor);
        daysLabel.setHorizontalAlignment(JLabel.RIGHT);
        row.add(daysLabel, BorderLayout.EAST);

        return row;
    }
}
