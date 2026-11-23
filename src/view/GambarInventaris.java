package view;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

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
}
