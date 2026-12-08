package subwise.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

/**
 * Placeholder panel for the teammate's AI recommendation module.
 * Will later call AIRecommendation[] generateRecommendations(Subscription[] subscriptions).
 */
public class AIAdvisorPanel extends JPanel {

    private static final Color CARD_BG = Color.WHITE;
    private static final Color ACCENT = new Color(76, 175, 160);
    private static final Color TEXT_DARK = new Color(40, 48, 60);

    public AIAdvisorPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(245, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("AI Savings Advisor");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(TEXT_DARK);
        add(title, BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(24, 24, 24, 24)));

        JTextArea placeholder = new JTextArea(
                "Coming soon.\n\n"
                + "This panel will display personalised recommendations from the "
                + "AI module, such as cheaper alternative plans and estimated "
                + "monthly savings.\n\n"
                + "Integration point: the AI module will receive your subscriptions "
                + "through SubscriptionManager.getSubscriptionsForAdvisor().");
        placeholder.setEditable(false);
        placeholder.setFont(new Font("SansSerif", Font.PLAIN, 14));
        placeholder.setBackground(CARD_BG);
        placeholder.setForeground(TEXT_DARK);
        placeholder.setLineWrap(true);
        placeholder.setWrapStyleWord(true);
        card.add(placeholder, BorderLayout.CENTER);

        add(card, BorderLayout.CENTER);
    }
}
