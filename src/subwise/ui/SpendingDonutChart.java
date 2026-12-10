package subwise.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Arrays;
import javax.swing.JPanel;

import subwise.manager.SubscriptionManager;
import subwise.model.Subscription;

/**
 * A simple donut (ring) chart drawn with Java2D showing monthly spending by
 * category. Values are calculated from the existing SubscriptionManager data,
 * with yearly subscriptions converted to monthly equivalents via
 * getMonthlyCost() (polymorphism). No external chart libraries.
 *
 * Plain arrays and integer counters only - no Java Collections.
 */
public class SpendingDonutChart extends JPanel {

    // Card background behind the donut (matches DashboardPanel's cards);
    // used to fill the donut hole so it blends with the card.
    private static final Color CARD_BG = Color.WHITE;

    // Fixed palette of chart slice colours (SubWise teal first, then helpers).
    private static final Color[] SLICE_COLORS = {
        new Color(76, 175, 160),   // teal
        new Color(45, 62, 96),     // dark navy
        new Color(255, 153, 0),    // orange
        new Color(229, 57, 53),    // red
        new Color(63, 81, 181),    // indigo
        new Color(121, 85, 72),    // brown
        new Color(0, 151, 167),    // cyan
        new Color(94, 53, 177)     // purple
    };

    private SubscriptionManager manager;

    // Snapshot of category data rebuilt on every refresh (plain arrays).
    private String[] categoryNames = new String[0];
    private double[] categoryTotals = new double[0];
    private double grandTotal = 0.0;

    public SpendingDonutChart(SubscriptionManager manager) {
        this.manager = manager;
        setOpaque(false);
        // No fixed preferred width: the chart fills whatever space the card
        // gives it and resizes with the window (the paintComponent maths
        // below centres the ring and the legend at any size).
    }

    /**
     * Recalculates category totals from the manager. Called by
     * DashboardPanel.refresh() whenever subscriptions change.
     */
    public void refreshData() {
        int count = manager.getCount();

        // Collect distinct categories with their monthly totals.
        String[] names = new String[count];
        double[] totals = new double[count];
        int distinct = 0;
        grandTotal = 0.0;

        for (int i = 0; i < count; i++) {
            Subscription s = manager.getSubscription(i);
            if (s == null) {
                continue;
            }
            double monthly = s.getMonthlyCost(); // yearly subs already divided by 12
            grandTotal += monthly;

            // Find whether this category was seen before.
            int found = -1;
            for (int j = 0; j < distinct; j++) {
                if (names[j].equalsIgnoreCase(s.getCategory())) {
                    found = j;
                    break;
                }
            }
            if (found >= 0) {
                totals[found] += monthly;
            } else {
                names[distinct] = s.getCategory();
                totals[distinct] = monthly;
                distinct++;
            }
        }

        // Copy the used slots into right-sized arrays.
        categoryNames = Arrays.copyOf(names, distinct);
        categoryTotals = Arrays.copyOf(totals, distinct);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();
        int legendSpace = categoryNames.length > 0 ? 110 : 0;
        // Ring area: the full card width minus a small margin, so the donut
        // is drawn centred horizontally inside the card at any window size.
        int ringAreaWidth = width - 20;
        int diameter = Math.min(ringAreaWidth, height - legendSpace) - 20;
        if (diameter < 60) {
            diameter = 60;
        }
        // Centre the ring horizontally in the panel.
        int x = (width - diameter) / 2;
        int y = 10;
        // Thicker ring that scales gently with the donut size.
        int ringThickness = Math.max(18, Math.min(30, diameter / 8));
        int ringInset = ringThickness / 2 + 2;
        int ringX = x + ringInset;
        int ringY = y + ringInset;
        int ringDiameter = diameter - ringThickness - 4;

        if (grandTotal <= 0 || categoryNames.length == 0) {
            // Empty state: plain ring with a hint.
            g2.setColor(new Color(225, 230, 238));
            g2.setStroke(new BasicStroke(ringThickness));
            g2.drawOval(ringX, ringY, ringDiameter, ringDiameter);
            g2.setColor(new Color(120, 130, 145));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g2.drawString("No data yet", x + diameter / 2 - 30, y + diameter / 2);
            g2.dispose();
            return;
        }

        // Draw ring sectors with Arc2D + Area so each slice uses its EXACT
        // fractional angle (no integer truncation - the old drawArc with
        // -(int) sweep lost fractions and left a large unpainted gap).
        // Slices are filled pie sectors; a transparent circle punched out of
        // the middle leaves the donut hole, so the ring is always complete.
        double startAngle = 90.0; // start at 12 o'clock, clockwise
        double separatorAngle = categoryNames.length > 1 ? 1.5 : 0.0;
        // Total degrees available for separators is taken off the full circle.
        double availableSweep = 360.0 - separatorAngle * categoryNames.length;

        java.awt.geom.Area ringArea = null;
        for (int i = 0; i < categoryNames.length; i++) {
            double fraction = categoryTotals[i] / grandTotal;
            double sweep = availableSweep * fraction;
            // Filled pie sector from the centre, exact fractional angles.
            java.awt.geom.Arc2D.Double sector = new java.awt.geom.Arc2D.Double(
                    ringX, ringY, ringDiameter, ringDiameter,
                    startAngle, -sweep, java.awt.geom.Arc2D.PIE);
            if (ringArea == null) {
                ringArea = new java.awt.geom.Area(sector);
            } else {
                ringArea.add(new java.awt.geom.Area(sector));
            }
            g2.setColor(SLICE_COLORS[i % SLICE_COLORS.length]);
            g2.fill(sector);
            startAngle -= sweep + separatorAngle; // clockwise progress
        }

        // Paint the hole with the card background so it visually "cuts"
        // through the ring (the panel is opaque=false, so filling with the
        // card colour reproduces a transparent-looking centre).
        int holeInset = ringThickness / 2 + 2;
        java.awt.geom.Ellipse2D.Double hole = new java.awt.geom.Ellipse2D.Double(
                ringX + holeInset, ringY + holeInset,
                ringDiameter - 2.0 * holeInset,
                ringDiameter - 2.0 * holeInset);
        g2.setColor(CARD_BG);
        g2.fill(hole);

        // Total in the exact centre of the hole, with a font size that
        // automatically shrinks for long amounts (e.g. RM1,250.80) so the
        // text never touches the ring.
        int holeDiameter = (int) (ringDiameter - 2.0 * holeInset);
        int cx = ringX + ringDiameter / 2;  // hole centre, not outer ring centre
        int cy = ringY + ringDiameter / 2;

        // CRITICAL: the hole was just filled with CARD_BG (white), so the
        // text colour must be reset to dark or it would be white-on-white.
        g2.setColor(new Color(40, 48, 60));

        String totalText = "RM" + String.format("%.2f", grandTotal);
        // Start from a readable base size and shrink only if the amount is
        // too wide for the hole (never below 12px so it stays readable).
        int fontSize = 16;
        g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
        FontMetrics fm = g2.getFontMetrics();
        int maxTextWidth = (int) (holeDiameter * 0.80);
        while (fm.stringWidth(totalText) > maxTextWidth && fontSize > 12) {
            fontSize--;
            g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
            fm = g2.getFontMetrics();
        }

        // Vertically centre the two lines as one block: amount + "/ month".
        String subText = "/ month";
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics subFm = g2.getFontMetrics();
        int blockHeight = fm.getAscent() + 4 + subFm.getHeight();

        int amountBaseline = cy - blockHeight / 2 + fm.getAscent();
        g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
        g2.setColor(new Color(40, 48, 60));
        g2.drawString(totalText, cx - fm.stringWidth(totalText) / 2, amountBaseline);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(new Color(120, 130, 145)); // muted grey for the unit line
        g2.drawString(subText, cx - subFm.stringWidth(subText) / 2,
                amountBaseline + 4 + subFm.getAscent());

        // Legend under the ring, starting at the ring's left edge, one row
        // per category with a bigger gap from the chart: colour square,
        // name, RM amount and percentage in aligned columns.
        int legendY = y + diameter + 26;
        int legendX = x;
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        for (int i = 0; i < categoryNames.length && legendY < height; i++) {
            double fraction = categoryTotals[i] / grandTotal;
            Color c = SLICE_COLORS[i % SLICE_COLORS.length];
            g2.setColor(c);
            g2.fillRect(legendX, legendY, 10, 10);
            g2.setColor(new Color(40, 48, 60));
            String name = categoryNames[i];
            String amount = "RM" + String.format("%.2f", categoryTotals[i]);
            String percent = String.format("%.0f%%", fraction * 100.0);
            g2.drawString(name, legendX + 16, legendY + 9);
            // RM amount and percentage aligned on fixed columns for neatness.
            g2.drawString(amount, legendX + 150, legendY + 9);
            g2.drawString(percent, legendX + 250, legendY + 9);
            legendY += 18;
        }
        g2.dispose();
    }
}
