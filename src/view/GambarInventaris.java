package view;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;

// decode foto inventaris dari kolom LONGBLOB secara aman untuk renderer swing
final class GambarInventaris {
    private GambarInventaris() { }

    static BufferedImage decode(byte[] data) {
        if (data == null || data.length == 0) return null;
        try (ByteArrayInputStream input = new ByteArrayInputStream(data)) {
            return ImageIO.read(input); // null jika isi blob bukan format gambar yang didukung
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    static void gambar(Graphics2D g, BufferedImage image, int x, int y, int width, int height) {
        if (image == null || width <= 0 || height <= 0) return;
        double scale = Math.min((double) width / image.getWidth(), (double) height / image.getHeight());
        int w = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(image.getHeight() * scale));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(image, x + (width - w) / 2, y + (height - h) / 2, w, h, null);
    }
}
