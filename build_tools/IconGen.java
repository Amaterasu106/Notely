import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Generates a crisp 512x512 PNG icon matching Notely's adaptive launcher icon.
 */
public class IconGen {
    public static void main(String[] args) throws Exception {
        int sz = 512;
        BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // Background: rounded electric-lime notepad
        g.setColor(new Color(0xD8, 0xFA, 0x4E));
        g.fillRoundRect(0, 0, sz, sz, 112, 112);

        // Subtle notepad lines
        g.setColor(new Color(0x14, 0x1A, 0x09, 0x22));
        g.setStroke(new BasicStroke(6f));
        for (int y = 96; y < sz; y += 72) {
            g.drawLine(0, y, sz, y);
        }

        float s = sz / 108f;
        // Shadow sticky note
        Path2D shadow = noteShape(31 * s, 31 * s, 48 * s, 56 * s, 6 * s, 12 * s);
        g.setColor(new Color(0x14, 0x1A, 0x09));
        g.fill(shadow);

        // Cream sticky sheet
        Path2D sheet = noteShape(28 * s, 26 * s, 48 * s, 56 * s, 6 * s, 12 * s);
        g.setColor(new Color(0xFF, 0xFD, 0xF5));
        g.fill(sheet);
        g.setColor(new Color(0x14, 0x1A, 0x09));
        g.setStroke(new BasicStroke(3.2f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(sheet);

        // Folded yellow corner
        Path2D fold = new Path2D.Float();
        fold.moveTo(64 * s, 82 * s);
        fold.lineTo(64 * s, 70 * s);
        fold.lineTo(76 * s, 70 * s);
        fold.closePath();
        g.setColor(new Color(0xFF, 0xF6, 0x85));
        g.fill(fold);
        g.setColor(new Color(0x14, 0x1A, 0x09));
        g.setStroke(new BasicStroke(2.6f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(fold);

        // Washi tape strip
        RoundRectangle2D tape = new RoundRectangle2D.Float(41 * s, 20 * s, 22 * s, 9.5f * s, 4 * s, 4 * s);
        g.setColor(new Color(0xFF, 0x9F, 0x8E));
        g.fill(tape);
        g.setColor(new Color(0x14, 0x1A, 0x09));
        g.setStroke(new BasicStroke(1.8f * s));
        g.draw(tape);

        // Bold N monogram
        g.setColor(new Color(0x14, 0x1A, 0x09));
        Path2D n = new Path2D.Float();
        n.moveTo(39 * s, 65 * s);
        n.lineTo(39 * s, 39 * s);
        n.lineTo(45.5f * s, 39 * s);
        n.lineTo(56.5f * s, 54.5f * s);
        n.lineTo(56.5f * s, 39 * s);
        n.lineTo(63 * s, 39 * s);
        n.lineTo(63 * s, 65 * s);
        n.lineTo(56.5f * s, 65 * s);
        n.lineTo(45.5f * s, 49.5f * s);
        n.lineTo(45.5f * s, 65 * s);
        n.closePath();
        g.fill(n);

        g.dispose();
        File out = new File(args[0]);
        out.getParentFile().mkdirs();
        ImageIO.write(img, "png", out);
        System.out.println("Generated icon: " + out.getAbsolutePath() + " (" + out.length() + " bytes)");
    }

    private static Path2D noteShape(float x, float y, float w, float h, float r, float cut) {
        Path2D p = new Path2D.Float();
        p.moveTo(x + r, y);
        p.lineTo(x + w - r, y);
        p.quadTo(x + w, y, x + w, y + r);
        p.lineTo(x + w, y + h - cut);
        p.lineTo(x + w - cut, y + h);
        p.lineTo(x + r, y + h);
        p.quadTo(x, y + h, x, y + h - r);
        p.lineTo(x, y + r);
        p.quadTo(x, y, x + r, y);
        p.closePath();
        return p;
    }
}
