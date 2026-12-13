package xuro;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import java.util.function.Consumer;

/** Eigene Bedienelemente im blauen Neon-Look des XuroClient. */
public final class Widgets {
    private Widgets() {}

    // ------------------------------------------------------------ Farben
    public static final Color BG0 = new Color(0x0D0315), BG1 = new Color(0x1D0731), PANEL = new Color(16, 5, 30, 224);
    public static final Color EDGE = new Color(0x7A2FD0), EDGE2 = new Color(0x9A52F0), TXT = Color.WHITE, MUTED = new Color(0xC49FE8);
    public static final Color OK = new Color(0x2ee66b), BAD = new Color(0xff5a6a), GOLD = new Color(0xffc23d);

    // ------------------------------------------------------------ Effekte
    /** Globaler Schalter fuer Animationen (Einstellungen). */
    public static volatile boolean EFFECTS = true;
    private static final long T0 = System.nanoTime();
    /** Sekunden seit Programmstart - Takt fuer alle Animationen. */
    public static double now() { return (System.nanoTime() - T0) / 1e9; }

    /** Zur Weihnachtszeit (27.11. - 6.1.) faellt Schnee statt Glut zu steigen. */
    public static boolean xmas() {
        java.time.LocalDate d = java.time.LocalDate.now();
        int m = d.getMonthValue(), t = d.getDayOfMonth();
        return (m == 11 && t >= 27) || m == 12 || (m == 1 && t <= 6);
    }

    public static void hq(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    public static Font f(float size, boolean bold) { return Mc.sans(size, bold); }

    /** Leuchtende Kontur: mehrere breite, schwach deckende Linien unter einer scharfen. */
    public static void glow(Graphics2D g, Shape s, Color c, float width, int layers) {
        for (int i = layers; i >= 1; i--) {
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.min(255, 26 / i + 6)));
            g.setStroke(new BasicStroke(width + i * 3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(s);
        }
        g.setColor(c); g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(s);
    }

    public static void text(Graphics2D g, String s, float x, float y, Font font, Color c) {
        g.setFont(font); g.setColor(c); g.drawString(s, x, y);
    }

    public static String clip(FontMetrics fm, String s, int max) {
        if (fm.stringWidth(s) <= max) return s;
        while (s.length() > 3 && fm.stringWidth(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    // ------------------------------------------------------------ Hintergrund
    /** Dunkelblauer Hintergrund mit Lichtstrahl und Block-Silhouette. */
    public static class Backdrop extends JPanel {
        private BufferedImage cache;
        private final float[][] ps = new float[90][6];   // x, y, vy, size, phase, alpha
        private final boolean snow = xmas();
        private javax.swing.Timer timer; private long last = System.nanoTime();
        public Backdrop(LayoutManager lm) {
            super(lm); setOpaque(true);
            Random r = new Random(5);
            for (float[] p : ps) respawn(p, r, true);
        }

        private void respawn(float[] p, Random r, boolean anywhere) {
            p[0] = r.nextFloat();
            p[1] = anywhere ? r.nextFloat() : (snow ? -0.03f : 1.03f);
            float sz = 0.4f + r.nextFloat();
            p[3] = snow ? 1.4f + sz * 2.6f : 1.2f + sz * 2.2f;
            p[2] = (snow ? 0.018f + sz * 0.03f : 0.02f + sz * 0.03f);   // Anteil der Hoehe pro Sekunde (faellt)
            p[4] = r.nextFloat() * 6.28f; p[5] = 0.25f + r.nextFloat() * 0.6f;
        }

        @Override public void addNotify() {
            super.addNotify();
            timer = new javax.swing.Timer(40, e -> {
                if (!EFFECTS || !isShowing()) return;
                long n = System.nanoTime(); float dt = Math.min(0.2f, (n - last) / 1e9f); last = n;
                Random r = new Random();
                for (float[] p : ps) {
                    p[1] += p[2] * dt; p[0] += (float) Math.sin(now() * 0.7 + p[4]) * 0.004f * dt * 6;
                    if (p[1] < -0.05f || p[1] > 1.05f) respawn(p, r, false);
                }
                repaint();
            });
            last = System.nanoTime(); timer.start();
        }
        @Override public void removeNotify() { if (timer != null) timer.stop(); super.removeNotify(); }

        private void paintParticles(Graphics2D g, int w, int h) {
            double t = now();
            // pulsierender Lichtstrahl
            int a = (int) (26 + 22 * Math.sin(t * 1.3));
            g.setPaint(new GradientPaint(w / 2f, 0, new Color(190, 140, 255, Math.max(0, a)), w / 2f, h * 0.6f, new Color(190, 140, 255, 0)));
            g.fillRect(w / 2 - 26, 0, 52, (int) (h * 0.6));
            for (float[] p : ps) {
                float x = p[0] * w, y = p[1] * h, s = p[3];
                float tw = (float) (0.6 + 0.4 * Math.sin(t * 2 + p[4]));
                int al = (int) (255 * p[5] * tw);
                if (snow) {
                    g.setColor(new Color(255, 255, 255, Math.min(255, al / 4))); g.fill(new Ellipse2D.Float(x - s * 1.8f, y - s * 1.8f, s * 3.6f, s * 3.6f));
                    g.setColor(new Color(255, 255, 255, Math.min(255, (int) (al * 1.25)))); g.fill(new Ellipse2D.Float(x - s / 2, y - s / 2, s, s));
                } else {   // Kirschbluetenblatt: dreht sich beim Fallen
                    AffineTransform ot = g.getTransform(); g.translate(x, y); g.rotate(p[4] + t * (0.5 + p[5]));
                    float pw = s * 1.5f, ph = s * (0.7f + 0.5f * (float) Math.abs(Math.sin(t * 1.3 + p[4])));
                    g.setColor(new Color(255, 120, 190, Math.min(255, al / 4))); g.fill(new Ellipse2D.Float(-pw * 1.6f, -ph * 1.6f, pw * 3.2f, ph * 3.2f));
                    g.setColor(new Color(255, 150, 205, Math.min(255, (int) (al * 1.1)))); g.fill(new Ellipse2D.Float(-pw / 2, -ph / 2, pw, ph));
                    g.setTransform(ot);
                }
            }
        }

        static BufferedImage render(int w, int h) { if (w > 0) return Sakura.scene(w, h);
            return render0(w, h); }
        static BufferedImage render0(int w, int h) {
            BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = im.createGraphics(); hq(g);
            g.setPaint(new GradientPaint(0, 0, BG0, 0, h, BG1)); g.fillRect(0, 0, w, h);
            g.setPaint(new RadialGradientPaint(new Point2D.Float(w * 0.5f, h * 0.30f), Math.max(w, h) * 0.55f,
                    new float[]{0f, 1f}, new Color[]{new Color(108, 20, 190, 120), new Color(108, 20, 190, 0)}));
            g.fillRect(0, 0, w, h);
            Random r = new Random(11);
            int cell = Math.max(14, w / 70);
            int cols = w / cell + 1;
            for (int layer = 0; layer < 3; layer++) {
                int base = (int) (h * (0.52 + layer * 0.12));
                for (int cx = 0; cx < cols; cx++) {
                    double mid = 1 - Math.abs(cx - cols / 2.0) / (cols / 2.0);
                    int hgt = (int) ((r.nextInt(5) + 2 + mid * (6 - layer * 2)) * cell);
                    int a = 70 + layer * 30;
                    for (int y = base - hgt; y < h; y += cell) {
                        int sh = r.nextInt(30);
                        g.setColor(new Color(10 + sh / 3, 28 + sh, 80 + sh * 2, a));
                        g.fillRect(cx * cell, y, cell - 1, cell - 1);
                        if (layer == 0 && r.nextInt(40) == 0) { g.setColor(new Color(136, 60, 255, 150)); g.fillRect(cx * cell + 2, y + 2, cell - 5, cell - 5); }
                    }
                }
            }
            g.setPaint(new GradientPaint(w / 2f, 0, new Color(177, 120, 255, 140), w / 2f, h * 0.45f, new Color(177, 120, 255, 0)));
            g.fillRect(w / 2 - 2, 0, 4, (int) (h * 0.45));
            g.setPaint(new GradientPaint(0, 0, new Color(13, 3, 21, 120), 0, h, new Color(13, 3, 21, 40)));
            g.fillRect(0, 0, w, h);
            g.dispose();
            return im;
        }

        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            if (cache == null || cache.getWidth() != w || cache.getHeight() != h) cache = render(w, h);
            g.drawImage(cache, 0, 0, null);
            if (EFFECTS) { Graphics2D g2 = (Graphics2D) g.create(); hq(g2); paintParticles(g2, w, h); g2.dispose(); }
        }
    }

    /** Dunkles Glas-Panel mit leuchtender Kontur. */
    public static class Glass extends JPanel {
        private final int arc; private final Color edge; protected boolean hl;
        public Glass(LayoutManager lm) { this(lm, 22, EDGE); }
        public Glass(LayoutManager lm, int arc, Color edge) { super(lm); this.arc = arc; this.edge = edge; setOpaque(false); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            RoundRectangle2D s = new RoundRectangle2D.Float(2, 2, getWidth() - 5, getHeight() - 5, arc, arc);
            g.setColor(PANEL); g.fill(s);
            if (hl) { g.setColor(new Color(160, 80, 255, 38)); g.fill(s); }
            glow(g, s, hl ? new Color(0xB07CFF) : edge, hl ? 2f : 1.5f, hl ? 3 : 2);
            g.dispose();
        }
    }

    // ------------------------------------------------------------ Icons
    public static void icon(Graphics2D g, String k, float x, float y, float s, Color c) {
        g.setColor(c); g.setStroke(new BasicStroke(s / 12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D p = new Path2D.Float();
        switch (k) {
            case "home":
                p.moveTo(x + s * .5, y + s * .08); p.lineTo(x + s * .95, y + s * .5); p.lineTo(x + s * .82, y + s * .5); p.lineTo(x + s * .82, y + s * .92);
                p.lineTo(x + s * .6, y + s * .92); p.lineTo(x + s * .6, y + s * .62); p.lineTo(x + s * .4, y + s * .62); p.lineTo(x + s * .4, y + s * .92);
                p.lineTo(x + s * .18, y + s * .92); p.lineTo(x + s * .18, y + s * .5); p.lineTo(x + s * .05, y + s * .5); p.closePath();
                g.fill(p); break;
            case "cube": case "pack":
                p.moveTo(x + s * .5, y + s * .06); p.lineTo(x + s * .92, y + s * .28); p.lineTo(x + s * .92, y + s * .72); p.lineTo(x + s * .5, y + s * .94);
                p.lineTo(x + s * .08, y + s * .72); p.lineTo(x + s * .08, y + s * .28); p.closePath();
                g.fill(p); g.setColor(new Color(31, 8, 50)); g.draw(new Line2D.Double(x + s * .5, y + s * .48, x + s * .5, y + s * .94));
                g.draw(new Line2D.Double(x + s * .5, y + s * .48, x + s * .08, y + s * .28)); g.draw(new Line2D.Double(x + s * .5, y + s * .48, x + s * .92, y + s * .28)); break;
            case "play": { Path2D t = new Path2D.Float(); t.moveTo(x + s * .18, y + s * .08); t.lineTo(x + s * .9, y + s * .5); t.lineTo(x + s * .18, y + s * .92); t.closePath(); g.fill(t); break; }
            case "user": { g.fill(new Ellipse2D.Float(x + s * .3f, y + s * .06f, s * .4f, s * .4f)); g.fill(new Ellipse2D.Float(x + s * .12f, y + s * .52f, s * .76f, s * .7f)); break; }
            case "info": { g.fill(new Ellipse2D.Float(x + s * .06f, y + s * .06f, s * .88f, s * .88f)); g.setColor(new Color(24, 6, 44)); g.fill(new Ellipse2D.Float(x + s * .43f, y + s * .2f, s * .14f, s * .14f)); g.fill(new RoundRectangle2D.Float(x + s * .43f, y + s * .42f, s * .14f, s * .34f, 3, 3)); break; }
            case "gear": {
                Area a = new Area(new Ellipse2D.Float(x + s * .2f, y + s * .2f, s * .6f, s * .6f));
                for (int i = 0; i < 8; i++) {
                    AffineTransform t = AffineTransform.getRotateInstance(i * Math.PI / 4, x + s / 2, y + s / 2);
                    a.add(new Area(t.createTransformedShape(new Rectangle2D.Float(x + s * .41f, y + s * .02f, s * .18f, s * .22f))));
                }
                a.subtract(new Area(new Ellipse2D.Float(x + s * .36f, y + s * .36f, s * .28f, s * .28f)));
                g.fill(a); break;
            }
            case "shirt":
                p.moveTo(x + s * .3, y + s * .08); p.lineTo(x + s * .42, y + s * .08); p.quadTo(x + s * .5, y + s * .22, x + s * .58, y + s * .08); p.lineTo(x + s * .7, y + s * .08);
                p.lineTo(x + s * .97, y + s * .28); p.lineTo(x + s * .84, y + s * .48); p.lineTo(x + s * .76, y + s * .42); p.lineTo(x + s * .76, y + s * .92);
                p.lineTo(x + s * .24, y + s * .92); p.lineTo(x + s * .24, y + s * .42); p.lineTo(x + s * .16, y + s * .48); p.lineTo(x + s * .03, y + s * .28); p.closePath();
                g.fill(p); break;
            case "puzzle": {
                Area a = new Area(new Rectangle2D.Float(x + s * .12f, y + s * .22f, s * .76f, s * .7f));
                a.add(new Area(new Ellipse2D.Float(x + s * .36f, y + s * .04f, s * .28f, s * .28f)));
                a.add(new Area(new Ellipse2D.Float(x + s * .78f, y + s * .46f, s * .2f, s * .26f)));
                a.subtract(new Area(new Ellipse2D.Float(x + s * .02f, y + s * .46f, s * .2f, s * .26f)));
                g.fill(a); break;
            }
            case "star":
                for (int i = 0; i < 10; i++) {
                    double ang = -Math.PI / 2 + i * Math.PI / 5, r = (i % 2 == 0) ? s * .46 : s * .2;
                    double px = x + s / 2 + Math.cos(ang) * r, py = y + s / 2 + Math.sin(ang) * r;
                    if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
                }
                p.closePath(); g.fill(p); break;
            case "folder":
                g.fill(new RoundRectangle2D.Float(x + s * .05f, y + s * .25f, s * .9f, s * .65f, s * .12f, s * .12f));
                g.fill(new RoundRectangle2D.Float(x + s * .05f, y + s * .12f, s * .4f, s * .22f, s * .08f, s * .08f)); break;
            case "term":
                g.draw(new RoundRectangle2D.Float(x + s * .06f, y + s * .14f, s * .88f, s * .72f, s * .12f, s * .12f));
                g.draw(new Line2D.Float(x + s * .22f, y + s * .36f, x + s * .4f, y + s * .5f)); g.draw(new Line2D.Float(x + s * .4f, y + s * .5f, x + s * .22f, y + s * .64f));
                g.draw(new Line2D.Float(x + s * .5f, y + s * .66f, x + s * .74f, y + s * .66f)); break;
            case "bars":
                for (int i = 0; i < 4; i++) g.fill(new Rectangle2D.Float(x + s * (.1f + i * .22f), y + s * (.8f - i * .22f), s * .14f, s * (.12f + i * .22f)));
                break;
            default:
                g.fill(new Ellipse2D.Float(x + s * .2f, y + s * .2f, s * .6f, s * .6f));
        }
    }

    // ------------------------------------------------------------ Buttons
    public enum Kind { PRIMARY, GHOST, DANGER }

    public static class Btn extends JComponent {
        private String text; public Kind kind; private boolean hover, down, selected;
        private final Runnable action; private float fs = 14; private String ico;

        public Btn(String text, Kind kind, Runnable action) {
            this.text = text; this.kind = kind; this.action = action;
            setFocusable(true); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; down = false; repaint(); }
                public void mousePressed(MouseEvent e) { if (isEnabled()) { down = true; requestFocusInWindow(); repaint(); } }
                public void mouseReleased(MouseEvent e) {
                    boolean fire = down && hover && isEnabled(); down = false; repaint();
                    if (fire && Btn.this.action != null) Btn.this.action.run();
                }
            });
            addKeyListener(new KeyAdapter() { public void keyPressed(KeyEvent e) {
                if ((e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) && isEnabled() && Btn.this.action != null) Btn.this.action.run(); } });
            addFocusListener(new FocusAdapter() { public void focusGained(FocusEvent e) { repaint(); } public void focusLost(FocusEvent e) { repaint(); } });
        }
        public Btn size(float fs) { this.fs = fs; revalidate(); return this; }
        public Btn icon(String i) { ico = i; revalidate(); return this; }
        public void setText(String t) { text = t; revalidate(); repaint(); }
        public String getText() { return text; }
        public void setSelected(boolean s) { selected = s; repaint(); }

        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(f(fs, true));
            return new Dimension(fm.stringWidth(text) + 36 + (ico != null ? (int) (fs * 1.5) : 0), Math.round(fs * 2.5f));
        }
        @Override public Dimension getMaximumSize() { return getPreferredSize(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D s = new RoundRectangle2D.Float(1.5f, 1.5f, w - 4, h - 4, h * .5f, h * .5f);
            Color edge, c1, c2, fg = TXT;
            switch (kind) {
                case PRIMARY: edge = EDGE2; c1 = hover ? new Color(0x8E2FFF) : new Color(0x821CF0); c2 = hover ? new Color(0x761AD0) : new Color(0x6511B8); break;
                case DANGER: edge = BAD; c1 = hover ? new Color(0x5a1522) : new Color(0x3a0f1a); c2 = new Color(0x2a0a12); break;
                default: edge = hover ? EDGE2 : EDGE; c1 = hover ? new Color(0x3A125E) : new Color(0x270A40); c2 = new Color(0x1D0830);
            }
            if (!isEnabled()) { edge = new Color(0x513A66); c1 = new Color(0x241433); c2 = c1; fg = new Color(0x8F74A8); }
            if (down && isEnabled()) { Color t = c1; c1 = c2; c2 = t; }
            g.setPaint(new GradientPaint(0, 0, c1, 0, h, c2)); g.fill(s);
            glow(g, s, edge, 1.3f, isEnabled() && (hover || kind == Kind.PRIMARY) ? 2 : 0);
            g.setFont(f(fs, true)); FontMetrics fm = g.getFontMetrics();
            int iw = ico != null ? (int) (fs * 1.5) : 0, tw = fm.stringWidth(text);
            int tx = (w - tw - iw) / 2 + iw, ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            if (ico != null) Widgets.icon(g, ico, tx - iw, (h - fs * 1.1f) / 2, fs * 1.1f, fg);
            g.setColor(fg); g.drawString(text, tx, ty);
            if (isFocusOwner()) { g.setColor(new Color(255, 255, 255, 120)); g.setStroke(new BasicStroke(1f)); g.draw(new RoundRectangle2D.Float(4, 4, w - 9, h - 9, h * .4f, h * .4f)); }
            g.dispose();
        }
    }

    /** Eintrag der Seitenleiste. */
    public static class Nav extends JComponent {
        private final String text, ico, badge; private boolean sel, hover; private final Runnable action;
        public Nav(String text, String ico, String badge, Runnable action) {
            this.text = text; this.ico = ico; this.badge = badge; this.action = action;
            setPreferredSize(new Dimension(240, 54)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
            setFocusable(true); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                public void mouseClicked(MouseEvent e) { requestFocusInWindow(); Nav.this.action.run(); }
            });
            addKeyListener(new KeyAdapter() { public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) Nav.this.action.run(); } });
            addFocusListener(new FocusAdapter() { public void focusGained(FocusEvent e) { repaint(); } public void focusLost(FocusEvent e) { repaint(); } });
        }
        public void setSelected(boolean s) { sel = s; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D s = new RoundRectangle2D.Float(3, 4, w - 7, h - 8, 18, 18);
            if (sel) {
                g.setPaint(new GradientPaint(0, 0, new Color(0x8D1DFF), w, 0, new Color(0x6E12C4))); g.fill(s);
                glow(g, s, EDGE2, 1.6f, 3);
            } else if (hover) { g.setColor(new Color(152, 40, 255, 40)); g.fill(s); }
            icon(g, ico, 20, (h - 26) / 2f, 26, sel ? Color.WHITE : new Color(0xEDDBFF));
            g.setFont(f(17, sel)); g.setColor(Color.WHITE); FontMetrics fm = g.getFontMetrics();
            g.drawString(text, 62, (h - fm.getHeight()) / 2 + fm.getAscent());
            if (badge != null) {
                g.setFont(f(12, true)); fm = g.getFontMetrics(); int bw = fm.stringWidth(badge) + 20, bx = 62 + getFontMetrics(f(17, sel)).stringWidth(text) + 12;
                RoundRectangle2D b = new RoundRectangle2D.Float(bx, h / 2f - 11, bw, 22, 22, 22);
                g.setColor(new Color(0x8C1AFF)); g.fill(b); g.setColor(Color.WHITE); g.drawString(badge, bx + 10, h / 2f + 4.5f);
            }
            if (isFocusOwner() && !sel) { g.setColor(new Color(255, 255, 255, 90)); g.setStroke(new BasicStroke(1f)); g.draw(s); }
            g.dispose();
        }
    }

    /** Großer Spielen-Button in Sechseck-Form. */
    public static class PlayBtn extends JComponent {
        private String title = "Spielen", sub = "Auf SquizyySMP verbinden!"; private boolean hover, down; private final Runnable action;
        public PlayBtn(Runnable action) {
            this.action = action; setPreferredSize(new Dimension(520, 96)); setFocusable(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; down = false; repaint(); }
                public void mousePressed(MouseEvent e) { if (isEnabled()) { down = true; requestFocusInWindow(); repaint(); } }
                public void mouseReleased(MouseEvent e) { boolean fire = down && hover && isEnabled(); down = false; repaint(); if (fire) PlayBtn.this.action.run(); }
            });
            addKeyListener(new KeyAdapter() { public void keyPressed(KeyEvent e) { if ((e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) && isEnabled()) PlayBtn.this.action.run(); } });
            addFocusListener(new FocusAdapter() { public void focusGained(FocusEvent e) { repaint(); } public void focusLost(FocusEvent e) { repaint(); } });
        }
        public void set(String title, String sub) { this.title = title; this.sub = sub; repaint(); }

        static Path2D hex(float x, float y, float w, float h, float cut) {
            Path2D p = new Path2D.Float();
            p.moveTo(x + cut, y); p.lineTo(x + w - cut, y); p.lineTo(x + w, y + h / 2); p.lineTo(x + w - cut, y + h);
            p.lineTo(x + cut, y + h); p.lineTo(x, y + h / 2); p.closePath(); return p;
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight();
            float cut = h * .42f;
            // Seitliche Zierlinien
            Path2D outer = hex(2, 4, w - 5, h - 8, cut + 2);
            g.setColor(new Color(140, 30, 255, 60));
            for (int i = 0; i < 3; i++) { g.setStroke(new BasicStroke(3f)); g.draw(new Line2D.Float(w * .02f + i * 10, h * .12f, w * .02f + i * 10 + cut * .5f, h * .5f)); }
            Path2D in = hex(14, 10, w - 29, h - 20, cut);
            boolean on = isEnabled();
            Color a = on ? (hover ? new Color(0x9A4AFF) : new Color(0x8E2AFF)) : new Color(0x432A58), b = on ? new Color(0x650CB8) : new Color(0x2E1840);
            if (down && on) { Color t = a; a = b; b = t; }
            g.setPaint(new GradientPaint(0, 10, a, 0, h - 10, b)); g.fill(in);
            g.setPaint(new GradientPaint(0, 10, new Color(255, 255, 255, 70), 0, h / 2f, new Color(255, 255, 255, 0)));
            g.fill(hex(18, 12, w - 37, h / 2f - 12, cut * .9f));
            if (on && EFFECTS) {
                double pu = 0.5 + 0.5 * Math.sin(now() * 2.2);
                for (int i = 1; i <= 4; i++) { g.setColor(new Color(150, 60, 255, (int) ((10 + 26 * pu) / i))); g.setStroke(new BasicStroke(2f + i * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(in); }
                double ph = (now() % 4.0) / 4.0;   // Glanz laeuft alle 4 s einmal ueber den Button
                if (ph < 0.45 || hover) {
                    double q = hover ? (now() % 1.1) / 1.1 : ph / 0.45;
                    float sx = (float) (-w * 0.15 + q * w * 1.3);
                    Shape old = g.getClip(); g.clip(in);
                    g.setPaint(new LinearGradientPaint(sx - 70, 0, sx + 70, 0, new float[]{0f, .5f, 1f}, new Color[]{new Color(255, 255, 255, 0), new Color(255, 255, 255, hover ? 85 : 60), new Color(255, 255, 255, 0)}));
                    g.fill(new Rectangle2D.Float(0, 0, w, h)); g.setClip(old);
                }
            }
            glow(g, in, on ? new Color(0xA36FFF) : new Color(0x674A80), 2.2f, on ? 4 : 0);
            glow(g, hex(8, 6, w - 17, h - 12, cut + 6), new Color(140, 30, 255, 150), 1.2f, on ? 2 : 0);
            // Play-Dreieck + Text
            g.setFont(f(38, true)); FontMetrics fm = g.getFontMetrics(); int tw = fm.stringWidth(title);
            g.setFont(f(15, false)); int sw = g.getFontMetrics().stringWidth(sub);
            int block = Math.max(tw, sw), x0 = (w - block - 64) / 2 + 64;
            Path2D tri = new Path2D.Float(); float tx = x0 - 70, ty = h / 2f;
            tri.moveTo(tx, ty - 24); tri.lineTo(tx + 40, ty); tri.lineTo(tx, ty + 24); tri.closePath();
            g.setColor(on ? Color.WHITE : new Color(0xA88EC0)); g.fill(tri);
            g.setFont(f(38, true)); g.setColor(on ? Color.WHITE : new Color(0xA88EC0)); g.drawString(title, x0 - 14 + (block - tw) / 2f, h / 2f + 2);
            g.setFont(f(15, false)); g.setColor(on ? new Color(0xECDCFF) : new Color(0x8F74A8)); g.drawString(sub, x0 - 14 + (block - sw) / 2f, h / 2f + 28);
            if (isFocusOwner()) { g.setColor(new Color(255, 255, 255, 140)); g.setStroke(new BasicStroke(1f)); g.draw(hex(20, 16, w - 41, h - 32, cut * .9f)); }
            g.dispose();
        }
    }

    /** Fortschrittsbalken mit Text. */
    public static class Bar extends JComponent {
        private double v; private String text = "";
        public Bar() { setPreferredSize(new Dimension(100, 26)); }
        public void set(double v, String text) { this.v = Math.max(0, Math.min(1, v)); this.text = text; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D s = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, h, h);
            g.setColor(new Color(24, 6, 40, 230)); g.fill(s);
            Shape old = g.getClip(); g.setClip(s);
            int fw = (int) ((w - 2) * v);
            if (fw > 0) { g.setPaint(new GradientPaint(0, 0, new Color(0x8E2FFF), fw, 0, new Color(0x7C3BFF))); g.fillRect(1, 1, fw, h - 2); }
            g.setClip(old);
            glow(g, s, EDGE, 1.2f, 0);
            g.setFont(f(12.5f, true)); FontMetrics fm = g.getFontMetrics();
            g.setColor(Color.WHITE); g.drawString(text, (w - fm.stringWidth(text)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    /** Schalter mit Titel und Beschreibung. */
    public static class Chk extends JComponent {
        private boolean on; private final String title, desc; private final Consumer<Boolean> cb; private final boolean locked; private boolean hover;
        public Chk(String title, String desc, boolean on, boolean locked, Consumer<Boolean> cb) {
            this.title = title; this.desc = desc; this.on = on; this.locked = locked; this.cb = cb;
            setFocusable(true);
            if (!locked) setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) { toggle(); requestFocusInWindow(); }
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
            addKeyListener(new KeyAdapter() { public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_SPACE || e.getKeyCode() == KeyEvent.VK_ENTER) toggle(); } });
            addFocusListener(new FocusAdapter() { public void focusGained(FocusEvent e) { repaint(); } public void focusLost(FocusEvent e) { repaint(); } });
        }
        private void toggle() { if (locked) return; on = !on; repaint(); if (cb != null) cb.accept(on); }
        public boolean isOn() { return on; }
        @Override public Dimension getPreferredSize() { return new Dimension(400, desc == null || desc.isEmpty() ? 44 : 58); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight();
            if (hover && !locked) { g.setColor(new Color(152, 40, 255, 28)); g.fillRoundRect(0, 2, w, h - 4, 14, 14); }
            int sx = w - 62, sy = h / 2 - 12;
            RoundRectangle2D t = new RoundRectangle2D.Float(sx, sy, 46, 24, 24, 24);
            g.setColor(on ? (locked ? new Color(0x6C2AB0) : new Color(0x821CF0)) : new Color(0x331A47)); g.fill(t);
            glow(g, t, on ? EDGE2 : new Color(0x603A80), 1.2f, on && !locked ? 2 : 0);
            g.setColor(Color.WHITE); g.fill(new Ellipse2D.Float(on ? sx + 25 : sx + 3, sy + 3, 18, 18));
            g.setFont(f(15.5f, true)); FontMetrics fm = g.getFontMetrics();
            boolean d = desc != null && !desc.isEmpty();
            int ty = d ? 24 : (h - fm.getHeight()) / 2 + fm.getAscent();
            g.setColor(Color.WHITE); g.drawString(clip(fm, title + (locked ? "  (immer an)" : ""), w - 90), 12, ty);
            if (d) { g.setFont(f(12.5f, false)); g.setColor(MUTED); g.drawString(clip(g.getFontMetrics(), desc, w - 90), 12, ty + 20); }
            if (isFocusOwner()) { g.setColor(new Color(255, 255, 255, 90)); g.setStroke(new BasicStroke(1f)); g.drawRoundRect(1, 2, w - 3, h - 5, 14, 14); }
            g.dispose();
        }
    }

    /** Regler mit Stufen. */
    public static class Slide extends JComponent {
        private final int min, max, step; private int val; private final Consumer<Integer> cb; private final java.util.function.IntFunction<String> fmt;
        public Slide(int min, int max, int step, int val, java.util.function.IntFunction<String> fmt, Consumer<Integer> cb) {
            this.min = min; this.max = max; this.step = step; this.val = Math.max(min, Math.min(max, val)); this.cb = cb; this.fmt = fmt;
            setFocusable(true); setPreferredSize(new Dimension(420, 38));
            MouseAdapter m = new MouseAdapter() {
                public void mousePressed(MouseEvent e) { requestFocusInWindow(); set(e.getX()); }
                public void mouseDragged(MouseEvent e) { set(e.getX()); }
            };
            addMouseListener(m); addMouseMotionListener(m);
            addKeyListener(new KeyAdapter() { public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_LEFT) setVal(Slide.this.val - Slide.this.step); else if (e.getKeyCode() == KeyEvent.VK_RIGHT) setVal(Slide.this.val + Slide.this.step); } });
            addFocusListener(new FocusAdapter() { public void focusGained(FocusEvent e) { repaint(); } public void focusLost(FocusEvent e) { repaint(); } });
        }
        private void set(int x) { double fr = (x - 12.0) / Math.max(1, getWidth() - 24); setVal((int) Math.round((min + fr * (max - min)) / step) * step); }
        private void setVal(int v) { v = Math.max(min, Math.min(max, v)); if (v != val) { val = v; repaint(); if (cb != null) cb.accept(val); } }
        public int value() { return val; }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight(), cy = h / 2;
            g.setColor(new Color(0x32164A)); g.fillRoundRect(8, cy - 4, w - 16, 8, 8, 8);
            int kx = 12 + (int) ((w - 24) * (double) (val - min) / Math.max(1, max - min));
            g.setPaint(new GradientPaint(8, 0, new Color(0x8E2FFF), w, 0, new Color(0x7C3BFF))); g.fillRoundRect(8, cy - 4, kx - 8, 8, 8, 8);
            g.setColor(new Color(144, 40, 255, 70)); g.fillOval(kx - 13, cy - 13, 26, 26);
            g.setColor(Color.WHITE); g.fillOval(kx - 8, cy - 8, 16, 16);
            g.setFont(f(13, true)); String t = fmt.apply(val); FontMetrics fm = g.getFontMetrics();
            g.setColor(Color.WHITE); g.drawString(t, w - fm.stringWidth(t) - 2, cy - 12);
            if (isFocusOwner()) { g.setColor(new Color(255, 255, 255, 90)); g.setStroke(new BasicStroke(1f)); g.drawRoundRect(1, 1, w - 3, h - 3, 10, 10); }
            g.dispose();
        }
    }

    public static JTextField field(String text, int cols) {
        JTextField fld = new JTextField(text, cols) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create(); hq(g);
                int w = getWidth(), h = getHeight(); boolean fo = isFocusOwner();
                RoundRectangle2D r = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 14, 14);
                g.setPaint(new GradientPaint(0, 0, new Color(30, 9, 50, 235), 0, h, new Color(16, 4, 28, 240))); g.fill(r);
                if (fo) { glow(g, r, new Color(0xB36BFF), 1.4f, 3); } else { g.setColor(new Color(0x5C2A96)); g.setStroke(new BasicStroke(1.2f)); g.draw(r); }
                g.dispose(); super.paintComponent(g0);
            }
        };
        fld.setOpaque(false); fld.setForeground(Color.WHITE); fld.setCaretColor(Color.WHITE);
        fld.setFont(f(14, false)); fld.setSelectionColor(new Color(0x821CF0));
        fld.setBorder(new EmptyBorder(9, 13, 9, 13));
        fld.addFocusListener(new java.awt.event.FocusAdapter() { public void focusGained(java.awt.event.FocusEvent e) { fld.repaint(); } public void focusLost(java.awt.event.FocusEvent e) { fld.repaint(); } });
        fld.setMaximumSize(new Dimension(Integer.MAX_VALUE, fld.getPreferredSize().height));
        return fld;
    }

    public static JLabel lbl(String text, float size, boolean bold, Color c) {
        JLabel l = new JLabel(text); l.setFont(f(size, bold)); l.setForeground(c); return l;
    }

    public static JLabel sans(String text, float size, Color c) { return lbl(text, size, false, c); }

    /** Dunkles Scroll-Feld ohne Rand. */
    public static JScrollPane scroll(Component c) {
        JScrollPane sp = new JScrollPane(c); sp.setOpaque(false); sp.getViewport().setOpaque(false);
        sp.setBorder(BorderFactory.createEmptyBorder()); sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER); sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() { thumbColor = new Color(0x8A35E0); trackColor = new Color(0, 0, 0, 0); }
            @Override protected JButton createDecreaseButton(int o) { return zero(); }
            @Override protected JButton createIncreaseButton(int o) { return zero(); }
            JButton zero() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); return b; }
        });
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        return sp;
    }
}
