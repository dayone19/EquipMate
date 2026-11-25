package service;

import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Iterator;

// Memvalidasi dan menyesuaikan gambar inventaris tanpa bergantung pada komponen UI.
public final class PengolahGambarInventaris {
    private static final int BATAS_BYTE = 2 * 1024 * 1024;

    private PengolahGambarInventaris() { }

    public static byte[] normalisasi(byte[] mentah) {
        if (mentah == null || mentah.length == 0) return null;
        if (mentah.length > BATAS_BYTE) throw new IllegalArgumentException("Ukuran gambar maksimal 2 MB.");

        ImageReader reader = null;
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(mentah))) {
            if (in == null) throw new IOException();

            // Memastikan file memiliki format gambar yang didukung, yaitu JPEG atau PNG.
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IOException();

            reader = readers.next();
            String format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
            if (!format.equals("jpeg") && !format.equals("png")) throw new IOException();

            reader.setInput(in, true, true);
            int w = reader.getWidth(0), h = reader.getHeight(0);

            // Membatasi dimensi gambar untuk mencegah pemrosesan gambar yang terlalu besar.
            if (w <= 0 || h <= 0 || w > 8000 || h > 8000 || (long) w * h > 16_000_000L) throw new IOException();

            BufferedImage src = reader.read(0);
            if (src == null) throw new IOException();

            // Mengubah ukuran gambar agar sisi terpanjang maksimal 1024 piksel.
            double scale = Math.min(1d, 1024d / Math.max(w, h));
            int nw = Math.max(1, (int)Math.round(w * scale)), nh = Math.max(1, (int)Math.round(h * scale));

            BufferedImage dst = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = dst.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, nw, nh);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(src, 0, 0, nw, nh, null);
            g.dispose();
            src.flush();

            // Mengonversi gambar menjadi JPEG dengan kualitas kompresi 85%.
            Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
            if (!writers.hasNext()) throw new IOException();

            ImageWriter writer = writers.next();
            try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                 ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
                writer.setOutput(out);
                ImageWriteParam p = writer.getDefaultWriteParam();
                if (p.canWriteCompressed()) {
                    p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    p.setCompressionQuality(.85f);
                }
                writer.write(null, new IIOImage(dst, null, null), p);
                out.flush();
                return bytes.toByteArray();
            } finally {
                writer.dispose();
                dst.flush();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof IllegalArgumentException iae && iae.getMessage() != null && iae.getMessage().startsWith("Ukuran gambar")) throw iae;
            throw new IllegalArgumentException("File gambar tidak valid atau rusak.");
        } finally {
            if (reader != null) reader.dispose();
        }
    }
}