package subwise.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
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
    private subwise.manager.BudgetManager budgetManager;

    private DashboardPanel dashboardPanel;
    private SubscriptionPanel subscriptionPanel;
    private AIAdvisorPanel advisorPanel;
    private BudgetPanel budgetPanel;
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

        // JFrame.setIconImages() requires a List<Image> by API definition;
        // the icons themselves are stored in a plain array + counter above.
        java.util.List<Image> iconList = new java.util.ArrayList<Image>();
        Image[] iconArray = buildIconImages();
        for (int i = 0; i < iconArray.length; i++) {
            if (iconArray[i] != null) {
                iconList.add(iconArray[i]);
            }
        }
        setIconImages(iconList); // custom SubWise logo (see buildIconImages)

        manager = new SubscriptionManager();
        fileManager = new SubscriptionFileManager();
        budgetManager = new subwise.manager.BudgetManager();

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

        // Note: budgetManager has no hardcoded default; BudgetPanel handles
        // the "not set" state and the first-launch prompt.

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(960, 620);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);
        add(buildContentArea(), BorderLayout.CENTER);

        showDashboard(); // start on the dashboard

        // First launch only: offer to set a monthly budget (skippable).
        budgetPanel.promptForBudgetIfNeeded();
        showDashboard(); // redraw with the chosen (or skipped) budget
    }

    /**
     * Loads the SubWise logo from assets/subwise-icon.png at several sizes.
     * The resource is resolved from the classpath first (works no matter
     * which folder the app is started from, and inside a JAR), falling back
     * to the project-relative file path for direct compile runs.
     * Uses a plain fixed-size Image[] array with an integer counter
     * (no Java Collections), consistent with the project requirements.
     */
    private Image[] buildIconImages() {
        // Fixed-size array: one slot per icon size, counter tracks usage.
        Image[] icons = new Image[6];
        int count = 0;
        int[] sizes = {512, 256, 128, 64, 32, 16};
        java.net.URL url = MainFrame.class.getResource("/assets/subwise-icon.png");
        java.awt.image.BufferedImage source = null;
        if (url != null) {
            try {
                source = javax.imageio.ImageIO.read(url);
            } catch (java.io.IOException e) {
                System.out.println("Could not read icon resource: " + e.getMessage());
            }
        } else {
            // Fallback: project-relative file (e.g. running from the project root).
            java.io.File file = new java.io.File("assets" + java.io.File.separator
                    + "subwise-icon.png");
            if (file.exists()) {
                try {
                    source = javax.imageio.ImageIO.read(file);
                } catch (java.io.IOException e) {
                    System.out.println("Could not read icon file: " + e.getMessage());
                }
            }
        }
        if (source != null) {
            for (int i = 0; i < sizes.length; i++) {
                icons[count] = source.getScaledInstance(sizes[i], sizes[i],
                        java.awt.Image.SCALE_SMOOTH);
                count++;
            }
        } else {
            System.out.println("SubWise icon not found; using the default window icon.");
        }
        return icons;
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

        // The BoxLayout's X alignment (0.5f) centres the label but caps its
        // width at the sidebar's inner width; with 16px side borders and
        // 22px bold text, "SubWise" is a tight fit and got clipped to
        // "SubWi...". Maximum width = MAX_VALUE lets the label take its
        // full preferred width so the title is never truncated.
        JLabel title = new JLabel("SubWise");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(Color.WHITE);
        title.setHorizontalAlignment(JLabel.CENTER);
        title.setAlignmentX(0.5f);
        title.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                title.getPreferredSize().height));
        sidebar.add(title);

        // Two-line subtitle so the full sentence is visible without
        // widening the sidebar. HTML wrapping keeps it centred.
        JLabel subtitle = new JLabel("<html><div style='text-align: center;'>"
                + "Track your spending<br>smarter.</div></html>");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(SIDEBAR_FG);
        subtitle.setHorizontalAlignment(JLabel.CENTER);
        subtitle.setAlignmentX(0.5f);
        subtitle.setAlignmentY(0.5f);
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
        dashboardPanel = new DashboardPanel(manager, budgetManager);
        budgetPanel = dashboardPanel.getBudgetPanel();
        subscriptionPanel = new SubscriptionPanel(manager, fileManager, this);
        advisorPanel = new AIAdvisorPanel(manager);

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
        advisorPanel.refresh();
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
