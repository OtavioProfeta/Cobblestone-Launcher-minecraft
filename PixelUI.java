import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Textured pixel-art widgets, drawn from resource/texturas.
 *
 * Every measure is expressed in "units": 1 unit = 1 texture pixel = {@link #scale}
 * screen pixels. The scale is always an integer, so textures and fonts stay sharp.
 */
final class PixelUI {

    private PixelUI() {}

    private static final String TEXTURE_DIR   = "resource/texturas/";
    private static final int    PANEL_CORNER  = 7;
    private static final int    WIDGET_CORNER = 4;

    private static final Color TEXT_LIGHT    = Color.WHITE;
    private static final Color TEXT_DARK     = new Color(63, 63, 63);
    private static final Color TEXT_DISABLED = new Color(122, 122, 122);
    private static final Color TEXT_SHADOW   = new Color(0, 0, 0, 128);
    private static final Color SELECTION     = new Color(58, 127, 40);
    private static final Color LIST_BG       = new Color(10, 10, 10);
    private static final Color LIST_BORDER   = new Color(160, 160, 160);
    private static final Color SCROLL_THUMB  = new Color(107, 107, 107);
    private static final Color SUN_COLOR     = new Color(255, 224, 102);
    private static final Color MOON_COLOR    = new Color(232, 236, 255);

    private static final String[] SUN = {
            ".....#.....",
            ".#...#...#.",
            "..#.....#..",
            "....###....",
            "...#####...",
            "##.#####.##",
            "...#####...",
            "....###....",
            "..#.....#..",
            ".#...#...#.",
            ".....#....."
    };
    private static final String[] MOON = {
            "...........",
            "....###....",
            "..####.....",
            "..###......",
            ".####......",
            ".####......",
            ".#####...#.",
            "..########.",
            "..#######..",
            "....####...",
            "..........."
    };
    private static final String[] ARROW = {
            "#######",
            ".#####.",
            "..###..",
            "...#..."
    };

    // ==========================================
    // SHARED STATE
    // ==========================================
    private static int     scale = 1;
    private static boolean dark  = true;

    static void setScale(int value)    { scale = value; }
    static void setDark(boolean value) { dark = value; }
    static boolean isDark()            { return dark; }

    private static int u(int units) { return units * scale; }

    // ==========================================
    // TEXTURES
    // ==========================================
    private static final Map<String, BufferedImage> TEXTURES = new HashMap<>();
    private static final Map<String, BufferedImage> COMPOSED = new HashMap<>();

    private static BufferedImage texture(String name) {
        return TEXTURES.computeIfAbsent(name, n -> {
            URL url = PixelUI.class.getResource(TEXTURE_DIR + n + ".png");
            if (url == null) throw new IllegalStateException("Textura não encontrada: " + n);
            try (InputStream in = url.openStream()) {
                return ImageIO.read(in);
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Falha ao ler a textura: " + n, e);
            }
        });
    }

    /** Fills the component with a texture: fixed corners, stretched edges and middle. */
    private static void paintTexture(Graphics g, JComponent c, String name, int corner, boolean grain) {
        int w = c.getWidth() / scale, h = c.getHeight() / scale;
        if (w < 2 * corner || h < 2 * corner) return;

        // Composed at 1x and enlarged in one go, so no seams appear between the slices
        BufferedImage img = COMPOSED.computeIfAbsent(name + ':' + w + 'x' + h,
                k -> compose(texture(name), corner, w, h, grain));
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(img, 0, 0, u(w), u(h), null);
        g2.dispose();
    }

    private static BufferedImage compose(BufferedImage tex, int corner, int w, int h, boolean grain) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int tw = tex.getWidth(), th = tex.getHeight();
        int[] sx = {0, corner, tw - corner, tw}, dx = {0, corner, w - corner, w};
        int[] sy = {0, corner, th - corner, th}, dy = {0, corner, h - corner, h};

        Graphics2D g = out.createGraphics();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                g.drawImage(tex, dx[col], dy[row], dx[col + 1], dy[row + 1],
                                 sx[col], sy[row], sx[col + 1], sy[row + 1], null);
            }
        }
        if (grain) {
            BufferedImage noise = texture("granulado");
            g.clipRect(2, 2, w - 4, h - 5); // face only: keep outline and bevel clean
            for (int y = 0; y < h; y += noise.getHeight()) {
                for (int x = 0; x < w; x += noise.getWidth()) g.drawImage(noise, x, y, null);
            }
        }
        g.dispose();
        return out;
    }

    // ==========================================
    // DRAWING HELPERS
    // ==========================================
    private static void drawText(Graphics g, String text, int x, int baseline, Color color, int shadow) {
        ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        // Letters advance by half units; at 1x rounding each one up would overflow the labels
        ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, scale == 1
                ? RenderingHints.VALUE_FRACTIONALMETRICS_ON : RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
        if (shadow > 0) {
            g.setColor(TEXT_SHADOW);
            g.drawString(text, x + shadow, baseline + shadow);
        }
        g.setColor(color);
        g.drawString(text, x, baseline);
    }

    /** Baseline that centers capital letters (7/9 of the font size) in the given height. */
    private static int centeredBaseline(Font font, int height) {
        return (height + font.getSize() * 7 / 9) / 2;
    }

    private static void drawMask(Graphics g, String[] mask, int x, int y, Color color) {
        drawMaskLayer(g, mask, x + scale, y + scale, TEXT_SHADOW);
        drawMaskLayer(g, mask, x, y, color);
    }

    private static void drawMaskLayer(Graphics g, String[] mask, int x, int y, Color color) {
        g.setColor(color);
        for (int row = 0; row < mask.length; row++) {
            for (int col = 0; col < mask[row].length(); col++) {
                if (mask[row].charAt(col) == '#') g.fillRect(x + u(col), y + u(row), scale, scale);
            }
        }
    }

    // ==========================================
    // LAYOUT
    // ==========================================
    /** Places each child at a fixed rectangle, given in units. */
    static class UnitLayout implements LayoutManager2 {
        private final Map<Component, Rectangle> cells = new LinkedHashMap<>();

        @Override public void addLayoutComponent(Component c, Object cell) { cells.put(c, (Rectangle) cell); }
        @Override public void addLayoutComponent(String name, Component c) {}
        @Override public void removeLayoutComponent(Component c)           { cells.remove(c); }
        @Override public void layoutContainer(Container parent) {
            cells.forEach((c, r) -> c.setBounds(u(r.x), u(r.y), u(r.width), u(r.height)));
        }
        @Override public Dimension preferredLayoutSize(Container parent) {
            Rectangle all = new Rectangle();
            for (Rectangle r : cells.values()) all.add(r);
            return new Dimension(u(all.width), u(all.height));
        }
        @Override public Dimension minimumLayoutSize(Container p) { return preferredLayoutSize(p); }
        @Override public Dimension maximumLayoutSize(Container p) { return preferredLayoutSize(p); }
        @Override public float getLayoutAlignmentX(Container p)   { return 0.5f; }
        @Override public float getLayoutAlignmentY(Container p)   { return 0.5f; }
        @Override public void invalidateLayout(Container p)       {}
    }

    // ==========================================
    // PANEL / LABEL / LOGO
    // ==========================================
    static class Panel extends JPanel {
        Panel() { super(new UnitLayout()); setOpaque(false); }

        @Override protected void paintComponent(Graphics g) {
            paintTexture(g, this, dark ? "painel_escuro" : "painel_claro", PANEL_CORNER, false);
        }
    }

    static class Label extends JLabel {
        Label(String text) { super(text); }

        @Override protected void paintComponent(Graphics g) {
            drawText(g, getText(), 0, centeredBaseline(getFont(), getHeight()),
                    dark ? TEXT_LIGHT : TEXT_DARK, dark ? scale : 0);
        }
    }

    /** Draws an image as large as fits, centered, keeping its proportions. */
    static class Logo extends JComponent {
        private final Image source;
        private Image scaled;
        private int   scaledWidth;

        Logo(URL url) { source = new ImageIcon(url).getImage(); }

        @Override protected void paintComponent(Graphics g) {
            double ratio = Math.min((double) getWidth()  / source.getWidth(null),
                                    (double) getHeight() / source.getHeight(null));
            int w = (int) Math.round(source.getWidth(null)  * ratio);
            int h = (int) Math.round(source.getHeight(null) * ratio);
            if (w <= 0 || h <= 0) return;

            // Resample at the monitor's real resolution (Windows display scaling)
            double dpi = ((Graphics2D) g).getTransform().getScaleX();
            int deviceWidth = (int) Math.round(w * dpi);
            if (scaled == null || scaledWidth != deviceWidth) {
                scaledWidth = deviceWidth;
                scaled = new ImageIcon(source.getScaledInstance(
                        deviceWidth, (int) Math.round(h * dpi), Image.SCALE_SMOOTH)).getImage();
            }
            g.drawImage(scaled, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
        }
    }

    // ==========================================
    // BUTTONS
    // ==========================================
    static class Button extends JButton {
        private final String texturePrefix;
        private boolean keyboardFocus;

        /** @param texturePrefix "botao" (gray) or "jogar" (green) */
        Button(String text, String texturePrefix) {
            super(text);
            this.texturePrefix = texturePrefix;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorder(null);
            // The outline marks focus only when reached by keyboard, not after a click
            addFocusListener(new FocusListener() {
                @Override public void focusGained(FocusEvent e) {
                    keyboardFocus = e.getCause() == FocusEvent.Cause.TRAVERSAL_FORWARD
                                 || e.getCause() == FocusEvent.Cause.TRAVERSAL_BACKWARD;
                    repaint();
                }
                @Override public void focusLost(FocusEvent e) { keyboardFocus = false; repaint(); }
            });
        }

        private String state() {
            ButtonModel m = getModel();
            if (!m.isEnabled())                    return "desativado";
            if (m.isPressed() && m.isArmed())      return "pressionado";
            if (m.isRollover() || keyboardFocus)   return "hover";
            return "normal";
        }

        @Override protected void paintComponent(Graphics g) {
            // The green set has no disabled texture; the gray one is used instead
            String prefix = isEnabled() ? texturePrefix : "botao";
            paintTexture(g, this, prefix + "_" + state(), WIDGET_CORNER, true);
            paintContent(g);
        }

        protected void paintContent(Graphics g) {
            Font font = getFont();
            int x = (getWidth() - g.getFontMetrics(font).stringWidth(getText())) / 2;
            drawText(g, getText(), x, centeredBaseline(font, getHeight()),
                    isEnabled() ? TEXT_LIGHT : TEXT_DISABLED, isEnabled() ? font.getSize() / 9 : 0);
        }
    }

    /** Shows the theme it switches to: sun while dark, moon while light. */
    static class ThemeButton extends Button {
        ThemeButton() { super("", "botao"); updateTheme(); }

        void updateTheme() {
            String tip = dark ? "Mudar para o tema claro" : "Mudar para o tema escuro";
            setToolTipText(tip);
            getAccessibleContext().setAccessibleName(tip);
        }

        @Override protected void paintContent(Graphics g) {
            drawMask(g, dark ? SUN : MOON, (getWidth() - u(11)) / 2, (getHeight() - u(11)) / 2,
                    dark ? SUN_COLOR : MOON_COLOR);
        }
    }

    // ==========================================
    // TEXT FIELDS
    // ==========================================
    private static void styleTextField(JTextField field, int rightInset) {
        field.setOpaque(false);
        field.setForeground(TEXT_LIGHT);
        field.setCaretColor(TEXT_LIGHT);
        field.setSelectionColor(SELECTION);
        field.setSelectedTextColor(TEXT_LIGHT);
        field.putClientProperty(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        field.setBorder(new AbstractBorder() {
            @Override public Insets getBorderInsets(Component c, Insets i) {
                i.set(u(1), u(4), 0, u(rightInset));
                return i;
            }
        });
    }

    static class Field extends JTextField {
        Field() {
            styleTextField(this, 4);
            addFocusListener(new FocusListener() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e)   { repaint(); }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            String name = isFocusOwner() ? "campo_foco" : dark ? "campo_normal" : "campo_normal_claro";
            paintTexture(g, this, name, WIDGET_CORNER, false);
            super.paintComponent(g);
        }
    }

    // ==========================================
    // COMBO BOX
    // ==========================================
    static class Combo extends JComboBox<String> {
        private boolean hover;

        Combo() {
            setUI(new ComboUI());
            setEditor(new ComboEditor());
            setEditable(true);
            setOpaque(false);
            setBorder(null);
            setRenderer(new ComboRow());

            MouseAdapter hoverTracker = new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true;  repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            };
            addMouseListener(hoverTracker);
            for (Component child : getComponents()) child.addMouseListener(hoverTracker);
            editorField().addFocusListener(new FocusListener() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e)   { repaint(); }
            });
        }

        JTextField editorField() { return (JTextField) getEditor().getEditorComponent(); }

        @Override protected void paintComponent(Graphics g) {
            String state = isPopupVisible() ? "pressionado"
                         : hover || editorField().isFocusOwner() ? "hover" : "normal";
            paintTexture(g, this, "botao_" + state, WIDGET_CORNER, true);
        }
    }

    private static class ComboEditor extends BasicComboBoxEditor {
        @Override protected JTextField createEditorComponent() {
            JTextField field = new JTextField() {
                @Override protected void paintComponent(Graphics g) {
                    paintShadow(g.create(), this);
                    super.paintComponent(g);
                }
            };
            styleTextField(field, 0); // the arrow already leaves room on the right
            return field;
        }

        private static void paintShadow(Graphics g, JTextField field) {
            try {
                Rectangle2D start = field.modelToView2D(0);
                if (start == null) return;
                Insets in = field.getInsets();
                g.clipRect(in.left, 0, field.getWidth() - in.left - in.right, field.getHeight());
                g.setFont(field.getFont());
                int baseline = (int) start.getY() + g.getFontMetrics().getAscent();
                ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
                g.setColor(TEXT_SHADOW);
                g.drawString(field.getText(), (int) start.getX() + scale, baseline + scale);
            } catch (javax.swing.text.BadLocationException ignored) {
                // position 0 always exists
            } finally {
                g.dispose();
            }
        }

        @Override public void setItem(Object item) {
            String before = editor.getText();
            super.setItem(item);
            // Long names: show the version number, not the tail
            if (!before.equals(editor.getText())) editor.setCaretPosition(0);
        }
    }

    private static class ComboRow extends JLabel implements ListCellRenderer<String> {
        private boolean selected;

        @Override public Component getListCellRendererComponent(
                JList<? extends String> list, String value, int index, boolean isSelected, boolean focus) {
            setText(value == null ? "" : value);
            setFont(list.getFont());
            selected = isSelected;
            return this;
        }

        @Override public Dimension getPreferredSize() {
            return new Dimension(getFontMetrics(getFont()).stringWidth(getText()) + u(8), u(13));
        }

        @Override protected void paintComponent(Graphics g) {
            g.setColor(selected ? SELECTION : LIST_BG);
            g.fillRect(0, 0, getWidth(), getHeight());
            drawText(g, getText(), u(3), centeredBaseline(getFont(), getHeight()), TEXT_LIGHT, scale);
        }
    }

    private static class ComboUI extends BasicComboBoxUI {
        @Override protected JButton createArrowButton() {
            JButton arrow = new JButton() {
                @Override protected void paintComponent(Graphics g) {
                    drawMask(g, ARROW, (getWidth() - u(7)) / 2, u(6), TEXT_LIGHT);
                }
            };
            arrow.setOpaque(false);
            arrow.setContentAreaFilled(false);
            arrow.setBorder(null);
            return arrow;
        }

        @Override protected ComboPopup createPopup() {
            BasicComboPopup popup = new BasicComboPopup(comboBox) {
                @Override protected JScrollPane createScroller() {
                    JScrollPane pane = super.createScroller();
                    pane.getVerticalScrollBar().setUI(new ListScrollBarUI());
                    return pane;
                }
            };
            popup.getList().setBackground(LIST_BG);
            popup.setBackground(LIST_BG);
            popup.setBorder(new AbstractBorder() {
                @Override public Insets getBorderInsets(Component c, Insets i) {
                    i.set(scale, scale, scale, scale);
                    return i;
                }
                @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                    g.setColor(LIST_BORDER);
                    g.fillRect(x, y, w, scale);
                    g.fillRect(x, y + h - scale, w, scale);
                    g.fillRect(x, y, scale, h);
                    g.fillRect(x + w - scale, y, scale, h);
                }
            });
            return popup;
        }
    }

    private static class ListScrollBarUI extends BasicScrollBarUI {
        @Override public Dimension getPreferredSize(JComponent c) { return new Dimension(u(6), u(6)); }

        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(Color.BLACK);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            g.setColor(SCROLL_THUMB);
            g.fillRect(r.x, r.y, r.width, r.height);
            g.setColor(LIST_BORDER);
            g.fillRect(r.x, r.y, r.width - scale, r.height - scale);
        }
        @Override protected JButton createDecreaseButton(int orientation) { return hiddenButton(); }
        @Override protected JButton createIncreaseButton(int orientation) { return hiddenButton(); }

        private static JButton hiddenButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }
    }
}
