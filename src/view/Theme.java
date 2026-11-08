package view;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.util.Arrays;

public final class Theme {

    public static final Color OLIVE       = new Color(0x56, 0x63, 0x25);
    public static final Color TITLE_GREEN = new Color(0x3A, 0x4A, 0x10);
    public static final Color CREAM       = new Color(0xF8, 0xFF, 0xE5);
    public static final Color SAGE        = new Color(0xDB, 0xE0, 0xC2);

    private static final boolean JOSEFIN_INSTALLED = Arrays.asList(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()
    ).contains("Josefin Sans");
    private static final Font FONT_REGULAR = loadFont("/fonts/JosefinSans-Regular.ttf");
    private static final Font FONT_BOLD = loadFont("/fonts/JosefinSans-Bold.ttf");

    private Theme() {
    }

    /** style: Font.PLAIN atau Font.BOLD. */
    public static Font font(int style, int size) {
        Font base = (style == Font.BOLD) ? FONT_BOLD : FONT_REGULAR;
        if (base != null) return base.deriveFont((float) size);
        String family = JOSEFIN_INSTALLED ? "Josefin Sans" : Font.SANS_SERIF;
        return new Font(family, style, size);
    }

    private static Font loadFont(String path) {
        try (InputStream in = Theme.class.getResourceAsStream(path)) {
            if (in == null) return null;
            Font f = Font.createFont(Font.TRUETYPE_FONT, in);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            return f;
        } catch (Exception e) {
            return null;
        }
    }
}