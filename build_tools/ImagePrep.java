import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/**
 * Resizes creator_src.png to a compact, crisp JPEG preserving full aspect ratio
 * so the Creator Page loads instantaneously offline with zero bloat.
 */
public class ImagePrep {
    public static void main(String[] args) throws Exception {
        File src = new File(args[0]);
        File dst = new File(args[1]);
        int maxW = Integer.parseInt(args[2]);
        float quality = Float.parseFloat(args[3]);

        BufferedImage input = ImageIO.read(src);
        if (input == null) {
            throw new IllegalStateException("Cannot read image: " + src);
        }
        int w = input.getWidth();
        int h = input.getHeight();
        int outW = Math.min(w, maxW);
        int outH = Math.max(1, (int) Math.round((double) h * outW / w));

        BufferedImage rgb = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(new Color(0x14, 0x14, 0x14));
        g.fillRect(0, 0, outW, outH);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(input, 0, 0, outW, outH, null);
        g.dispose();

        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);

        dst.getParentFile().mkdirs();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(dst)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(rgb, null, null), param);
        } finally {
            writer.dispose();
        }
        System.out.println("Resized " + w + "x" + h + " -> " + outW + "x" + outH + " (" + dst.length() + " bytes)");
    }
}
