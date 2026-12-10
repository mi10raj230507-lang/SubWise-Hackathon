package subwise;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * One-off generator for the SubWise logo PNG (teal rounded square with "S").
 * Run once: java -cp out subwise.GenerateIcon
 */
public class GenerateIcon {
    public static void main(String[] args) throws Exception {
        int size = 512;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Teal rounded-square background
        g.setColor(new Color(76, 175, 160));
        g.fillRoundRect(16, 16, size - 32, size - 32, 96, 96);

        // White "S" centred
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 340));
        FontMetrics fm = g.getFontMetrics();
        String text = "S";
        int x = (size - fm.stringWidth(text)) / 2;
        int y = (size - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, x, y);
        g.dispose();

        File dir = new File("assets");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        ImageIO.write(img, "png", new File("assets/subwise-icon.png"));
        System.out.println("Written assets/subwise-icon.png (" + size + "x" + size + ")");
    }
}
