package subwise.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import subwise.exception.SubscriptionFileException;
import subwise.manager.SubscriptionFileManager;
import subwise.manager.SubscriptionManager;

/**
 * Main application window with a sidebar navigation and a card layout
 * that switches between Dashboard, My Subscriptions and AI Savings Advisor.
 */
public class MainFrame extends JFrame {

    private SubscriptionManager manager;
    private SubscriptionFileManager fileManager;

    private DashboardPanel dashboardPanel;
    private SubscriptionPanel subscriptionPanel;
    private JPanel contentCards;
    private CardLayout cardLayout;

    private JButton dashboardButton;
    private JButton subsButton;
    private JButton advisorButton;

    private static final Color SIDEBAR_BG = new Color(24, 33, 54);
    private static final Color SIDEBAR_FG = new Color(200, 208, 224);
    private static final Color SIDEBAR_ACTIVE = new Color(45, 62, 96);
    private static final Color ACCENT = new Color(76, 175, 160);

    public MainFrame() {
        super("SubWise - Subscription Manager");

        manager = new SubscriptionManager();
        fileManager = new SubscriptionFileManager();

        // Load saved subscriptions when the application starts
        try {
            int loaded = fileManager.loadSubscriptions(manager);
            if (loaded > 0) {
                System.out.println("Loaded " + loaded + " subscription(s) from file.");
            }
        } catch (SubscriptionFileException e) {
            JOptionPane.showMessageDialog(this,
                    "Could not load your saved subscriptions:\n" + e.getMessage()
                            + "\n\nStarting with an empty list instead.",
                    "File Loading Error", JOptionPane.ERROR_MESSAGE);
        }

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(960, 620);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);
        add(buildContentArea(), BorderLayout.CENTER);

        showDashboard(); // start on the dashboard
    }

    /**
     * Builds the left sidebar with the three navigation buttons.
     */
    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setLayout(new javax.swing.BoxLayout(sidebar, javax.swing.BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 16, 24, 16));

        JLabel title = new JLabel("SubWise");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(0.5f);
        sidebar.add(title);

        JLabel subtitle = new JLabel("Track your spending");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(SIDEBAR_FG);
        subtitle.setAlignmentX(0.5f);
        sidebar.add(subtitle);
        sidebar.add(javax.swing.Box.createVerticalStrut(28));

        dashboardButton = makeNavButton("Dashboard");
        subsButton = makeNavButton("My Subscriptions");
        advisorButton = makeNavButton("AI Savings Advisor");

        dashboardButton.addActionListener(e -> showDashboard());
        subsButton.addActionListener(e -> showSubscriptions());
        advisorButton.addActionListener(e -> showAdvisor());

        sidebar.add(dashboardButton);
        sidebar.add(javax.swing.Box.createVerticalStrut(6));
        sidebar.add(subsButton);
        sidebar.add(javax.swing.Box.createVerticalStrut(6));
        sidebar.add(advisorButton);

        return sidebar;
    }

    private JButton makeNavButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.PLAIN, 14));
        button.setForeground(SIDEBAR_FG);
        button.setBackground(SIDEBAR_BG);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setHorizontalAlignment(JLabel.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return button;
    }

    /**
     * Builds the card layout area holding the three panels.
     */
    private JPanel buildContentArea() {
        cardLayout = new CardLayout();
        contentCards = new JPanel(cardLayout);
        contentCards.setBackground(new Color(245, 247, 250));

        dashboardPanel = new DashboardPanel(manager);
        subscriptionPanel = new SubscriptionPanel(manager, fileManager, this);
        AIAdvisorPanel advisorPanel = new AIAdvisorPanel();

        contentCards.add(dashboardPanel, "dashboard");
        contentCards.add(subscriptionPanel, "subscriptions");
        contentCards.add(advisorPanel, "advisor");

        return contentCards;
    }

    // ---- Navigation ----------------------------------------------------

    public void showDashboard() {
        dashboardPanel.refresh();
        highlightNav(dashboardButton);
        cardLayout.show(contentCards, "dashboard");
    }

    public void showSubscriptions() {
        subscriptionPanel.refreshTable();
        highlightNav(subsButton);
        cardLayout.show(contentCards, "subscriptions");
    }

    public void showAdvisor() {
        highlightNav(advisorButton);
        cardLayout.show(contentCards, "advisor");
    }

    private void highlightNav(JButton active) {
        dashboardButton.setBackground(SIDEBAR_BG);
        subsButton.setBackground(SIDEBAR_BG);
        advisorButton.setBackground(SIDEBAR_BG);

        dashboardButton.setForeground(SIDEBAR_FG);
        subsButton.setForeground(SIDEBAR_FG);
        advisorButton.setForeground(SIDEBAR_FG);

        active.setBackground(SIDEBAR_ACTIVE);
        active.setForeground(ACCENT);
    }

    /**
     * Called by SubscriptionPanel after data changes so the dashboard
     * totals update immediately.
     */
    public void refreshDashboard() {
        dashboardPanel.refresh();
    }
}
