package subwise;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import subwise.ui.MainFrame;

/**
 * SubWise - application entry point.
 * Loads saved subscriptions, then shows the main window.
 */
public class Main {

    public static void main(String[] args) {
        // Use a cleaner look and feel where available
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Fall back to the default Java look and feel
        }

        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                MainFrame frame = new MainFrame();
                frame.setVisible(true);
            }
        });
    }
}
