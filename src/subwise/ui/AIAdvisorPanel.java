package subwise.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import subwise.ai.AIAdvisor;
import subwise.ai.AIHelper;
import subwise.ai.AIRecommendation;
import subwise.ai.AIServiceException;
import subwise.manager.SubscriptionManager;

/**
 * Displays personalised recommendations produced by the AI module
 * (subwise.ai.AIAdvisor). Receives the shared SubscriptionManager from
 * MainFrame and regenerates recommendations via refresh() whenever the
 * panel is shown or the user clicks the refresh button.
 */
public class AIAdvisorPanel extends JPanel {

    private static final Color CARD_BG = Color.WHITE;
    private static final Color ACCENT = new Color(76, 175, 160);
    private static final Color TEXT_DARK = new Color(40, 48, 60);

    private SubscriptionManager manager; // shared subscription storage (no duplication)
    private AIAdvisor advisor;           // AI module from subwise.ai

    private JTextArea recommendationsArea;

    public AIAdvisorPanel(SubscriptionManager manager) {
        this.manager = manager;
        this.advisor = new AIAdvisor();

        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(245, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("AI Savings Advisor");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(TEXT_DARK);
        add(title, BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(24, 24, 24, 24)));

        recommendationsArea = new JTextArea();
        recommendationsArea.setEditable(false);
        recommendationsArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
        recommendationsArea.setBackground(CARD_BG);
        recommendationsArea.setForeground(TEXT_DARK);
        recommendationsArea.setLineWrap(true);
        recommendationsArea.setWrapStyleWord(true);
        // Scrollable content: long recommendations and AI replies stay fully
        // readable via a vertical scrollbar and mouse-wheel scrolling.
        JScrollPane scrollPane = new JScrollPane(recommendationsArea);
        scrollPane.setBorder(null);
        scrollPane.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        card.add(scrollPane, BorderLayout.CENTER);

        // NOTE: the macOS Aqua look-and-feel (set in Main.java) paints its own
        // light button chrome and ignores setBackground(), which rendered the
        // white label invisible. The combination below forces this button to
        // paint its own ACCENT background on every platform.
        // Custom-painted button: the macOS Aqua look-and-feel ignores
        // setBackground()/setOpaque() on JButton, so we paint the teal
        // rounded background and the white label ourselves.
        JButton refreshButton = new JButton("Refresh Recommendations") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                // Solid teal rounded-rectangle background.
                g2.setColor(ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                // Bold white label, centred.
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                String text = getText();
                int textX = (getWidth() - fm.stringWidth(text)) / 2;
                int textY = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(text, textX, textY);
                g2.dispose();
            }
        };
        refreshButton.setOpaque(false);
        refreshButton.setContentAreaFilled(false);
        refreshButton.setBorderPainted(false);
        refreshButton.setFocusPainted(false);
        refreshButton.setPreferredSize(new Dimension(260, 44));
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refresh();
            }
        });

        JPanel buttonRow = new JPanel();
        buttonRow.setOpaque(false);
        buttonRow.setLayout(new BoxLayout(buttonRow, BoxLayout.X_AXIS));
        buttonRow.add(Box.createHorizontalGlue());
        buttonRow.add(refreshButton);
        // Button sits OUTSIDE the scrollable area so it is always visible.
        add(buttonRow, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
    }

    /**
     * Regenerates recommendations and tips from the shared SubscriptionManager
     * and displays them. Called by MainFrame.showAdvisor() before the card is
     * shown, and by the refresh button.
     */
    public void refresh() {
        AIRecommendation[] recommendations =
                advisor.generateRecommendations(manager.getSubscriptionsForAdvisor());
        String[] tips = advisor.generateTips(manager.getSubscriptionsForAdvisor(), recommendations);
        // Hybrid AI: local calculation first, then ILMU for a natural-language
        // summary. A failure of the external AI never blocks the local results.
        String aiReply = askExternalAI(recommendations, tips);
        recommendationsArea.setText(buildDisplayText(recommendations, tips, aiReply));
        recommendationsArea.setCaretPosition(0);
    }

    /**
     * Formats the recommendations and tips into readable text, including
     * monthly and yearly savings for each recommendation.
     */
    private String buildDisplayText(AIRecommendation[] recommendations, String[] tips,
            String aiReply) {
        StringBuilder result = new StringBuilder();
        result.append(buildRecommendationsText(recommendations));
        result.append(buildTipsSection(tips));
        result.append(buildAiReplySection(aiReply));
        return result.toString();
    }

    /**
     * Formats the recommendations, including monthly and yearly savings.
     */
    private String buildRecommendationsText(AIRecommendation[] recommendations) {
        if (recommendations.length == 0) {
            return "No cheaper alternatives found right now.\n\n"
                    + "The AI advisor checks every subscription for a cheaper plan from "
                    + "the same service provider. Add more subscriptions or check back "
                    + "after your data changes.\n\n";
        }

        double totalMonthlySavings = 0.0;
        StringBuilder text = new StringBuilder();
        text.append("Personalised recommendations for you:\n\n");
        for (int i = 0; i < recommendations.length; i++) {
            AIRecommendation r = recommendations[i];
            double monthlySavings = r.getEstimatedMonthlySavings();
            totalMonthlySavings += monthlySavings;
            text.append(i + 1).append(". ").append(r.getTitle()).append('\n');
            text.append(r.getDescription()).append('\n');
            text.append("Estimated savings: RM")
                    .append(String.format("%.2f", monthlySavings))
                    .append("/month (RM")
                    .append(String.format("%.2f", monthlySavings * 12.0))
                    .append("/year)\n\n");
        }
        text.append("Total potential savings: RM")
                .append(String.format("%.2f", totalMonthlySavings))
                .append("/month (RM")
                .append(String.format("%.2f", totalMonthlySavings * 12.0))
                .append("/year)\n\n");
        return text.toString();
    }

    /**
     * Builds the personalised saving tips section.
     */
    private String buildTipsSection(String[] tips) {
        if (tips.length == 0) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        text.append("--- Personalised saving tips ---\n\n");
        for (int i = 0; i < tips.length; i++) {
            text.append("* ").append(tips[i]).append('\n');
        }
        return text.toString();
    }

    /**
     * Formats the external ILMU AI reply section, including the fallback
     * message when the service is unavailable.
     */
    private String buildAiReplySection(String aiReply) {
        if (aiReply == null || aiReply.length() == 0) {
            return "";
        }
        return "--- AI Advisor says (ILMU) ---\n\n" + aiReply + "\n";
    }

    /**
     * Builds a compact prompt from the calculated data and asks the external
     * ILMU AI for a natural-language explanation and extra advice.
     * Returns the AI reply, or null when the service is unavailable
     * (the existing calculated recommendations still display normally).
     */
    private String askExternalAI(AIRecommendation[] recommendations, String[] tips) {
        try {
            AIHelper helper = new AIHelper();
            String prompt = buildPrompt(recommendations, tips);
            return helper.ask(prompt);
        } catch (AIServiceException e) {
            return "External AI is currently unavailable: " + e.getMessage()
                    + "\n\nThe recommendations and tips above were calculated locally "
                    + "and remain fully available.";
        }
    }

    /**
     * Builds the prompt sent to ILMU from the locally calculated results.
     * No API key or personal file contents are included.
     */
    private String buildPrompt(AIRecommendation[] recommendations, String[] tips) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are a friendly money-saving advisor for a subscription "
                + "tracking app. The user's subscriptions were already analysed "
                + "locally. Here are the calculated results.\n\n");
        prompt.append("Recommendations:\n");
        if (recommendations.length == 0) {
            prompt.append("(none - no cheaper same-provider plans found)\n");
        } else {
            for (int i = 0; i < recommendations.length; i++) {
                AIRecommendation r = recommendations[i];
                prompt.append(i + 1).append(". ").append(r.getTitle())
                        .append(" - saves RM")
                        .append(String.format("%.2f", r.getEstimatedMonthlySavings()))
                        .append("/month\n");
            }
        }
        prompt.append("\nCalculated tips:\n");
        for (int i = 0; i < tips.length; i++) {
            prompt.append("- ").append(tips[i]).append('\n');
        }
        prompt.append("\nIn at most 120 words, write a short encouraging summary "
                + "of these findings and give one or two extra practical "
                + "money-saving suggestions. Use RM currency. Plain text only.");
        return prompt.toString();
    }
}
