package subwise.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Creates small circular service icons with branded initials and colours.
 * The company is recognised automatically through the offline
 * BrandCatalogue (requirement: automatic company recognition). Unknown
 * services get a clean neutral grey fallback icon with their own initial.
 *
 * No external images or internet access are needed. Used by the dashboard
 * overview and the subscription table so icons stay consistent.
 */
public class ServiceIcon {

    private static final int ICON_SIZE = 32;

    // Generic fallback colours for unrecognised services (clean, neutral).
    private static final Color FALLBACK_COLOR = new Color(96, 110, 128);
    private static final Color SUBWISE_TEAL = new Color(76, 175, 160);

    /**
     * Returns the brand colour for a subscription name. Uses the automatic
     * catalogue recognition; unknown names get the neutral fallback colour.
     */
    public static Color colorFor(String serviceName) {
        BrandCatalogue.Recognition rec = BrandCatalogue.recognise(serviceName);
        if (rec != null) {
            BrandCatalogue.Brand b = rec.brand;
            return new Color(b.red, b.green, b.blue);
        }
        return FALLBACK_COLOR;
    }

    /**
     * Returns the initials shown inside the circle: the recognised brand's
     * official initials, or the subscription's own first letter as a clean
     * generic fallback.
     */
    public static String initialsFor(String serviceName) {
        BrandCatalogue.Recognition rec = BrandCatalogue.recognise(serviceName);
        if (rec != null) {
            return rec.brand.initials;
        }
        if (serviceName == null || serviceName.trim().length() == 0) {
            return "?";
        }
        return serviceName.trim().substring(0, 1).toUpperCase();
    }

    /**
     * Builds a circular icon: brand-coloured filled circle with the service
     * initials drawn in white in the centre.
     */
    public static Icon createIcon(String serviceName) {
        int size = ICON_SIZE;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Filled circle in the recognised brand colour (or neutral fallback).
        g.setColor(colorFor(serviceName));
        g.fillOval(0, 0, size - 1, size - 1);

        // White initials, centred.
        g.setColor(Color.WHITE);
        String initials = initialsFor(serviceName);
        int fontSize = initials.length() > 1 ? 13 : 16;
        g.setFont(new Font("SansSerif", Font.BOLD, fontSize));
        java.awt.FontMetrics fm = g.getFontMetrics();
        int x = (size - fm.stringWidth(initials)) / 2;
        int y = (size - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(initials, x, y);
        g.dispose();
        return new ImageIcon(image);
    }

    /**
     * Table cell renderer that shows the service icon next to the
     * subscription name in the first column.
     */
    public static class ServiceIconRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table,
                Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table,
                    value, isSelected, hasFocus, row, column);
            String name = value == null ? "" : value.toString();
            label.setIcon(createIcon(name));
            // Space between icon and text.
            label.setHorizontalTextPosition(JLabel.TRAILING);
            label.setIconTextGap(8);
            return label;
        }
    }
}
