package xuro;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/** "Sakura Samurai"-Design: Nachthimmel, Mond, Pagoden, Torii, Kirschblüten + passende Bedienelemente. */
public final class Sakura {
    private Sakura() {}

    public static final Color PINK = new Color(0xFF4FA3), PINK2 = new Color(0xD63A9B), PINK3 = new Color(0xFF9AD0);
    public static final Color VIOLET = new Color(0x9B3DFF), DEEP = new Color(0x1A0626), LINE = new Color(0x5A2A8A);

    static void hq(Graphics2D g) { Widgets.hq(g); }

    // ------------------------------------------------------------ Kunst-Bausteine
    public static void blossom(Graphics2D g, float x, float y, float r, float rot, Color base) {
        g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 20));
        g.fill(new Ellipse2D.Float(x - r * 1.3f, y - r * 1.3f, r * 2.6f, r * 2.6f));
        AffineTransform old = g.getTransform();
        g.translate(x, y); g.rotate(rot);
        for (int i = 0; i < 5; i++) {
            g.rotate(Math.PI * 2 / 5);
            Ellipse2D.Float p = new Ellipse2D.Float(-r * .42f, -r * 1.02f, r * .84f, r * 1.05f);
            g.setPaint(new GradientPaint(0, -r, PINK3, 0, 0, base)); g.fill(p);
            g.setColor(new Color(110, 10, 70, 70)); g.setStroke(new BasicStroke(Math.max(.6f, r / 14f))); g.draw(p);
        }
        g.setColor(new Color(255, 214, 120)); g.fill(new Ellipse2D.Float(-r * .2f, -r * .2f, r * .4f, r * .4f));
        g.setTransform(old);
    }

    static void branch(Graphics2D g, Random r, float x, float y, float ang, float len, float wd, int depth, Color wood, float bl) {
        if (depth <= 0 || len < 8) {
            if (r.nextFloat() < .7f) blossom(g, x + r.nextFloat() * 12 - 6, y + r.nextFloat() * 12 - 6, bl * (.55f + r.nextFloat() * .45f), r.nextFloat() * 6, r.nextBoolean() ? PINK : PINK2);
            return;
        }
        float bend = (r.nextFloat() - .5f) * .9f;
        float x2 = x + (float) Math.cos(ang) * len, y2 = y + (float) Math.sin(ang) * len;
        float cx = x + (float) Math.cos(ang + bend) * len * .55f, cy = y + (float) Math.sin(ang + bend) * len * .55f;
        g.setColor(wood); g.setStroke(new BasicStroke(wd, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Float(x, y, cx, cy, x2, y2));
        if (depth <= 2 && r.nextFloat() < .3f) blossom(g, x2 + r.nextFloat() * 16 - 8, y2 + r.nextFloat() * 16 - 8, bl * (.5f + r.nextFloat() * .4f), r.nextFloat() * 6, r.nextBoolean() ? PINK : PINK2);
        int kids = depth > 3 ? 2 : 3;
        for (int k = 0; k < kids; k++) branch(g, r, x2, y2, ang + (k - (kids - 1) / 2f) * 1.0f + (r.nextFloat() - .5f) * .4f, len * (.68f + r.nextFloat() * .12f), Math.max(1.2f, wd * .66f), depth - 1, wood, bl);
    }

    static void ridge(Graphics2D g, int w, int h, float baseY, float amp, Color c, long seed) {
        Random r = new Random(seed); Path2D p = new Path2D.Float(); p.moveTo(0, h);
        float y = baseY; for (int x = 0; x <= w + 40; x += 40) { y += (r.nextFloat() - .5f) * amp; y = Math.max(baseY - amp * 2, Math.min(baseY + amp * 2, y)); p.lineTo(x, y); }
        p.lineTo(w, h); p.closePath(); g.setColor(c); g.fill(p);
    }

    public static void pagoda(Graphics2D g, float cx, float by, float s, int tiers, Color col, boolean lit) {
        float y = by, bw = s * .5f;
        for (int t = 0; t < tiers; t++) {
            float k = 1f - t * .15f, rw = s * .62f * k, bh = s * .18f * k, rh = s * .13f * k;
            g.setColor(col); g.fill(new Rectangle2D.Float(cx - bw * k, y - bh, bw * 2 * k, bh));
            if (lit) { g.setColor(new Color(255, 196, 120, 190)); for (int i = -1; i <= 1; i++) g.fill(new Rectangle2D.Float(cx + i * bw * .55f * k - 2, y - bh * .72f, 4, bh * .4f)); }
            y -= bh;
            Path2D roof = new Path2D.Float();
            roof.moveTo(cx - rw - s * .06f, y - rh * .5f);
            roof.quadTo(cx - rw * .55f, y + rh * .18f, cx, y - rh);
            roof.quadTo(cx + rw * .55f, y + rh * .18f, cx + rw + s * .06f, y - rh * .5f);
            roof.quadTo(cx + rw * .6f, y + rh * .5f, cx + rw * .4f, y + rh * .1f);
            roof.lineTo(cx - rw * .4f, y + rh * .1f); roof.quadTo(cx - rw * .6f, y + rh * .5f, cx - rw - s * .06f, y - rh * .5f);
            g.setColor(col); g.fill(roof);
            y -= rh * .9f;
        }
        g.setColor(col); g.setStroke(new BasicStroke(Math.max(1.5f, s * .02f))); g.draw(new Line2D.Float(cx, y, cx, y - s * .22f));
        g.fill(new Ellipse2D.Float(cx - s * .02f, y - s * .26f, s * .04f, s * .04f));
    }

    public static void torii(Graphics2D g, float cx, float by, float s, Color col) {
        float pw = s * .07f, span = s * .62f;
        g.setColor(col);
        g.fill(new Rectangle2D.Float(cx - span / 2, by - s, pw, s)); g.fill(new Rectangle2D.Float(cx + span / 2 - pw, by - s, pw, s));
        g.fill(new Rectangle2D.Float(cx - span / 2 - pw, by - s * .72f, span + pw * 2, s * .07f));
        Path2D k = new Path2D.Float(); k.moveTo(cx - span / 2 - s * .2f, by - s * .98f); k.quadTo(cx, by - s * .88f, cx + span / 2 + s * .2f, by - s * .98f);
        k.lineTo(cx + span / 2 + s * .14f, by - s * 1.06f); k.quadTo(cx, by - s * .96f, cx - span / 2 - s * .14f, by - s * 1.06f); k.closePath(); g.fill(k);
    }

    public static void moon(Graphics2D g, float cx, float cy, float r, long seed) {
        g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), r * 2.6f, new float[]{0f, 1f}, new Color[]{new Color(190, 120, 255, 110), new Color(190, 120, 255, 0)}));
        g.fill(new Ellipse2D.Float(cx - r * 2.6f, cy - r * 2.6f, r * 5.2f, r * 5.2f));
        g.setPaint(new GradientPaint(cx - r, cy - r, new Color(0xE9D0FF), cx + r, cy + r, new Color(0x9468CC)));
        Ellipse2D disc = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2); g.fill(disc);
        Shape old = g.getClip(); g.clip(disc);
        Random rn = new Random(seed);
        for (int i = 0; i < 16; i++) { float rr = r * (.08f + rn.nextFloat() * .2f); float x = cx + (rn.nextFloat() * 2 - 1) * r * .8f, y = cy + (rn.nextFloat() * 2 - 1) * r * .8f;
            g.setColor(new Color(90, 50, 140, 50 + rn.nextInt(40))); g.fill(new Ellipse2D.Float(x - rr, y - rr, rr * 2, rr * 2)); }
        g.setClip(old);
    }


    /** Samurai mit Strohhut, wehendem Umhang und Katana (Fusspunkt = 0,0; Hoehe ca. 150). */
    static void samurai(Graphics2D g, double t) {
        float wv = (float) Math.sin(t * 2.2), wv2 = (float) Math.sin(t * 2.2 + 1.3);
        Color dark = new Color(16, 5, 30), mid = new Color(34, 12, 62), rim = new Color(190, 120, 255);
        // Bodenschatten
        g.setPaint(new RadialGradientPaint(new Point2D.Float(0, 2), 60, new float[]{0f, 1f}, new Color[]{new Color(0, 0, 0, 150), new Color(0, 0, 0, 0)}, MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.fill(new Ellipse2D.Float(-60, -8, 120, 20));
        // Umhang (animiert)
        Path2D cape = new Path2D.Float(); cape.moveTo(-6, -112);
        cape.curveTo(-34 - 4 * wv, -104, -70 - 10 * wv, -70, -104 - 12 * wv2, -22 + 4 * wv);
        cape.lineTo(-92 - 10 * wv2, -4); cape.lineTo(-74 - 8 * wv, -16 + 3 * wv2); cape.lineTo(-58 - 6 * wv2, 0); cape.lineTo(-40, -14 + 2 * wv); cape.lineTo(-24, -2);
        cape.lineTo(-2, -22); cape.closePath();
        g.setPaint(new GradientPaint(0, -112, new Color(54, 18, 98), -90, 0, new Color(18, 5, 34))); g.fill(cape);
        g.setColor(new Color(rim.getRed(), rim.getGreen(), rim.getBlue(), 120)); g.setStroke(new BasicStroke(1.3f)); g.draw(cape);
        g.setColor(new Color(150, 80, 240, 90)); g.setStroke(new BasicStroke(1f));
        for (int i = 0; i < 4; i++) g.draw(new QuadCurve2D.Float(-10 - i * 4, -100 + i * 6, -50 - i * 10 - 6 * wv, -60 + i * 8, -90 - i * 5 - 8 * wv2, -20 + i * 4));
        // Beine / Hakama
        Path2D leg = new Path2D.Float(); leg.moveTo(-22, -66); leg.lineTo(24, -66); leg.lineTo(34, -6); leg.lineTo(8, -6); leg.lineTo(2, -52); leg.lineTo(-4, -6); leg.lineTo(-30, -6); leg.closePath();
        g.setPaint(new GradientPaint(-30, -66, mid, 34, -6, dark)); g.fill(leg);
        g.setColor(new Color(8, 2, 16)); g.fill(new RoundRectangle2D.Float(-32, -9, 28, 9, 5, 5)); g.fill(new RoundRectangle2D.Float(6, -9, 30, 9, 5, 5));
        g.setColor(new Color(120, 60, 200, 110)); g.setStroke(new BasicStroke(1f)); g.draw(new Line2D.Float(2, -52, 8, -10)); g.draw(new Line2D.Float(-4, -56, -16, -12));
        // Oberkoerper
        Path2D body = new Path2D.Float(); body.moveTo(-20, -112); body.lineTo(22, -112); body.lineTo(27, -62); body.lineTo(-24, -62); body.closePath();
        g.setPaint(new GradientPaint(-24, -112, new Color(44, 15, 80), 27, -62, dark)); g.fill(body);
        g.setColor(new Color(150, 60, 255)); g.fill(new Rectangle2D.Float(-25, -68, 53, 7));                                   // Obi
        g.setColor(new Color(220, 170, 255, 200)); g.fill(new Rectangle2D.Float(-25, -68, 53, 1.5f));
        g.setColor(new Color(170, 90, 255, 200)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(-8, -100, 10, -80)); g.draw(new Line2D.Float(10, -100, -8, -80));                             // X-Wappen
        // Schulterplatten
        for (int i = 0; i < 3; i++) { g.setColor(i == 0 ? new Color(60, 22, 108) : new Color(36, 12, 68)); g.fill(new RoundRectangle2D.Float(-30 + i * 1.5f, -114 + i * 6, 16, 8, 4, 4)); g.fill(new RoundRectangle2D.Float(16 - i * 1.5f, -114 + i * 6, 16, 8, 4, 4)); }
        g.setColor(rim); g.fill(new Rectangle2D.Float(31, -112, 1.6f, 6));
        // Schal (animiert)
        Path2D sc = new Path2D.Float(); sc.moveTo(-14, -118); sc.curveTo(-34, -124 - 3 * wv, -56, -112 + 6 * wv, -84 - 6 * wv2, -122 + 4 * wv); sc.lineTo(-80 - 6 * wv2, -108 + 3 * wv);
        sc.curveTo(-56, -100 - 4 * wv, -34, -108, -12, -108); sc.closePath();
        g.setPaint(new GradientPaint(-14, -118, new Color(190, 90, 255), -84, -112, new Color(110, 30, 210))); g.fill(sc);
        // Kopf + Strohhut
        g.setColor(new Color(26, 9, 46)); g.fill(new RoundRectangle2D.Float(-10, -132, 26, 24, 12, 12));
        g.setColor(new Color(8, 2, 14)); g.fill(new Rectangle2D.Float(-9, -124, 24, 5));                                       // Schatten im Gesicht
        g.setColor(new Color(255, 120, 200)); g.fill(new Rectangle2D.Float(2, -123, 4, 2)); g.fill(new Rectangle2D.Float(9, -123, 4, 2)); // glimmende Augen
        Path2D hat = new Path2D.Float(); hat.moveTo(-46, -128); hat.quadTo(2, -140, 52, -128); hat.quadTo(24, -168, 3, -178); hat.quadTo(-22, -166, -46, -128); hat.closePath();
        g.setPaint(new GradientPaint(0, -178, new Color(70, 26, 120), 0, -128, new Color(18, 6, 34))); g.fill(hat);
        g.setColor(new Color(rim.getRed(), rim.getGreen(), rim.getBlue(), 170)); g.setStroke(new BasicStroke(1.2f)); g.draw(hat);
        g.setColor(new Color(120, 60, 190, 90)); for (int i = -3; i <= 3; i++) g.draw(new Line2D.Float(3, -176, 3 + i * 13, -130));
        // Katana
        g.setColor(new Color(10, 3, 18)); g.setStroke(new BasicStroke(6.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Float(8, -66, 58, -16));
        g.setColor(new Color(210, 170, 255, 210)); g.setStroke(new BasicStroke(1.4f)); g.draw(new Line2D.Float(9, -68, 59, -18));
        g.setColor(Widgets.GOLD); g.fill(new Ellipse2D.Float(2, -72, 9, 9));
        // Rimlight rechts
        g.setPaint(new GradientPaint(0, -170, new Color(210, 150, 255, 220), 0, -6, new Color(150, 60, 255, 30))); g.fill(new Rectangle2D.Float(26, -112, 2f, 50)); g.fill(new Rectangle2D.Float(33, -66, 2f, 58));
    }

    static void mist(Graphics2D g, int w, float y, float hh, int a) {
        g.setPaint(new LinearGradientPaint(0, y - hh, 0, y + hh, new float[]{0f, .5f, 1f}, new Color[]{new Color(170, 110, 255, 0), new Color(170, 110, 255, a), new Color(170, 110, 255, 0)}));
        g.fill(new Rectangle2D.Float(0, y - hh, w, hh * 2));
    }

    static void lanterns(Graphics2D g, int w, int h, float m) {
        float[] xs = {.275f, .315f, .352f}; float[] ys = {.05f, .09f, .045f};
        g.setColor(new Color(60, 20, 90, 200)); g.setStroke(new BasicStroke(1.4f));
        g.draw(new QuadCurve2D.Float(w * .25f, 0, w * .31f, h * .06f, w * .37f, 0));
        for (int i = 0; i < xs.length; i++) {
            float x = w * xs[i], y = h * ys[i] + 14, r = m * .014f;
            g.setPaint(new RadialGradientPaint(new Point2D.Float(x, y), r * 4, new float[]{0f, 1f}, new Color[]{new Color(255, 150, 90, 120), new Color(255, 150, 90, 0)}));
            g.fill(new Ellipse2D.Float(x - r * 4, y - r * 4, r * 8, r * 8));
            g.setPaint(new GradientPaint(x, y - r, new Color(255, 190, 110), x, y + r, new Color(230, 70, 70)));
            g.fill(new RoundRectangle2D.Float(x - r * .8f, y - r * 1.1f, r * 1.6f, r * 2.2f, r, r));
            g.setColor(new Color(40, 10, 40)); g.fill(new Rectangle2D.Float(x - r * .5f, y - r * 1.3f, r, 3)); g.fill(new Rectangle2D.Float(x - r * .5f, y + r * 1.05f, r, 3));
        }
    }

    /** Gesamter Fensterhintergrund. */
    public static BufferedImage scene(int w, int h) {
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics(); hq(g);
        g.setPaint(new LinearGradientPaint(0, 0, 0, h, new float[]{0f, .5f, 1f}, new Color[]{new Color(0x0F0319), new Color(0x2A0B47), new Color(0x0B0214)}));
        g.fillRect(0, 0, w, h);
        Random r = new Random(7);
        for (int i = 0; i < 90; i++) { g.setColor(new Color(255, 230, 255, 40 + r.nextInt(120))); float s = .6f + r.nextFloat() * 1.4f; g.fill(new Ellipse2D.Float(r.nextFloat() * w, r.nextFloat() * h * .5f, s, s)); }
        float m = Math.min(w, h * 1.4f);
        moon(g, w * .60f, h * .22f, m * .10f, 3);
        { float mx = w * .60f, my = h * .22f; Random rr = new Random(11);
          for (int i = 0; i < 9; i++) { double a = Math.toRadians(95 + i * 11 + rr.nextInt(6)); float len = h * 1.1f, sp = (float) Math.toRadians(2.5 + rr.nextInt(3));
            Path2D ray = new Path2D.Float(); ray.moveTo(mx, my); ray.lineTo(mx + Math.cos(a - sp) * len, my + Math.sin(a - sp) * len); ray.lineTo(mx + Math.cos(a + sp) * len, my + Math.sin(a + sp) * len); ray.closePath();
            g.setPaint(new GradientPaint(mx, my, new Color(200, 150, 255, 34), mx, my + len * .9f, new Color(200, 150, 255, 0))); g.fill(ray); } }
        for (int i = 0; i < 6; i++) { g.setColor(new Color(40, 10, 70, 70)); g.fill(new Ellipse2D.Float(r.nextFloat() * w - 120, h * (.1f + r.nextFloat() * .3f), 300 + r.nextFloat() * 300, 14 + r.nextFloat() * 20)); }
        ridge(g, w, h, h * .56f, 40, new Color(48, 16, 82, 190), 1);
        pagoda(g, w * .74f, h * .66f, m * .22f, 4, new Color(30, 8, 52), true);
        pagoda(g, w * .86f, h * .70f, m * .15f, 3, new Color(36, 10, 60), true);
        im = blur(im, 3); g.dispose(); g = im.createGraphics(); hq(g);
        mist(g, w, h * .60f, h * .16f, 46);
        ridge(g, w, h, h * .68f, 34, new Color(28, 8, 50, 225), 2);
        pagoda(g, w * .57f, h * .74f, m * .12f, 3, new Color(22, 6, 40), true);
        torii(g, w * .66f, h * .83f, m * .17f, new Color(120, 20, 70));
        mist(g, w, h * .74f, h * .14f, 60);
        ridge(g, w, h, h * .8f, 26, new Color(18, 5, 32), 3);
        pagoda(g, w * .12f, h * .93f, m * .20f, 4, new Color(14, 4, 26), true);
        lanterns(g, w, h, m);
        Random br = new Random(21);
        Color wood = new Color(20, 5, 30);
        branch(g, br, w + 10, h * .01f, (float) Math.toRadians(168), m * .105f, 10, 5, wood, m * .012f);
        branch(g, br, w + 10, h * .97f, (float) Math.toRadians(205), m * .085f, 9, 5, wood, m * .012f);
        branch(g, br, -10, h * .98f, (float) Math.toRadians(-20), m * .085f, 9, 5, wood, m * .012f);
        branch(g, br, -10, h * .10f, (float) Math.toRadians(18), m * .06f, 7, 4, wood, m * .011f);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h / 2f), Math.max(w, h) * .75f, new float[]{.45f, 1f}, new Color[]{new Color(5, 0, 12, 0), new Color(5, 0, 12, 190)}));
        g.fillRect(0, 0, w, h);
        Random gr = new Random(5); for (int i = 0; i < w * h / 30; i++) { int a = gr.nextInt(24); g.setColor(gr.nextBoolean() ? new Color(255, 255, 255, a) : new Color(0, 0, 0, a * 2)); g.fillRect(gr.nextInt(w), gr.nextInt(h), 1, 1); }
        g.dispose(); return im;
    }

    static BufferedImage blur(BufferedImage src, int n) {
        float[] k = new float[n * n]; java.util.Arrays.fill(k, 1f / (n * n));
        java.awt.image.BufferedImage ex = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D eg = ex.createGraphics(); eg.drawImage(new java.awt.image.ConvolveOp(new java.awt.image.Kernel(n, n, k), java.awt.image.ConvolveOp.EDGE_NO_OP, null).filter(src, null), 0, 0, null); eg.dispose(); return ex;
    }

    /** Vorschaubild fuer News-Karten. */
    public static BufferedImage thumb(int w, int h, int seed) {
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics(); hq(g);
        Random r = new Random(seed * 31L + 5);
        g.setPaint(new GradientPaint(0, 0, new Color(0x1A0630), 0, h, new Color(0x3C1266))); g.fillRect(0, 0, w, h);
        for (int i = 0; i < 40; i++) { g.setColor(new Color(255, 230, 255, 60 + r.nextInt(120))); g.fill(new Ellipse2D.Float(r.nextFloat() * w, r.nextFloat() * h * .6f, 1.5f, 1.5f)); }
        moon(g, w * (.25f + .5f * ((seed % 3) / 2f)), h * .30f, h * .17f, seed);
        ridge(g, w, h, h * .66f, 14, new Color(40, 12, 66, 220), seed);
        if (seed % 3 == 0) { pagoda(g, w * .55f, h * .86f, h * .75f, 4, new Color(20, 6, 36), true); pagoda(g, w * .8f, h * .92f, h * .5f, 3, new Color(26, 8, 44), true); }
        else if (seed % 3 == 1) {
            for (int i = 0; i < 5; i++) { float x = w * (.12f + i * .19f), y = h * (.58f + r.nextFloat() * .12f), s = h * (.22f + r.nextFloat() * .14f);
                g.setPaint(new GradientPaint(x, y, new Color(0x7B3FE0), x + s, y + s, new Color(0x2A0A55))); g.fill(new Rectangle2D.Float(x, y, s, s * 1.1f)); g.setColor(new Color(220, 190, 255, 110)); g.fill(new Rectangle2D.Float(x + s * .2f, y + s * .25f, s * .16f, s * .12f)); g.fill(new Rectangle2D.Float(x + s * .62f, y + s * .25f, s * .16f, s * .12f)); }
        } else { torii(g, w * .62f, h * 1.0f, h * .9f, new Color(150, 24, 60)); g.setColor(new Color(255, 160, 60, 220)); g.fill(new Ellipse2D.Float(w * .22f, h * .45f, 12, 18)); }
        branch(g, r, w + 10, h * .02f, (float) Math.toRadians(175), h * .6f, 5, 5, new Color(20, 5, 30), h * .05f);
        g.dispose(); return im;
    }

    public static void drawX(Graphics2D g, float x, float y, float s) {
        Path2D a = new Path2D.Float(); a.moveTo(x, y); a.lineTo(x + s * .34f, y); a.lineTo(x + s * .62f, y + s * .42f); a.lineTo(x + s * .98f, y); a.lineTo(x + s * .58f, y + s * .52f);
        a.lineTo(x + s * .98f, y + s * 1f); a.lineTo(x + s * .66f, y + s * 1f); a.lineTo(x + s * .42f, y + s * .62f); a.lineTo(x + s * .02f, y + s * 1f); a.lineTo(x + s * .36f, y + s * .5f); a.closePath();
        g.setPaint(new GradientPaint(x, y, new Color(0xE6C8FF), x + s, y + s, new Color(0x8A2BFF))); g.fill(a);
        Widgets.glow(g, a, new Color(0x9B4DFF), 1.2f, 3);
    }

    // ------------------------------------------------------------ Pinsel-Schrift
    /** Kursive Schrift mit Pinsel-Anmutung: Schatten-Glow + leicht geneigt. */
    public static void brushText(Graphics2D g, String s, float x, float y, float size, Color top, Color bottom, boolean glow) {
        Font f = Widgets.f(size, true).deriveFont(Font.BOLD | Font.ITALIC);
        g.setFont(f);
        if (glow) { for (int i = 3; i >= 1; i--) { g.setColor(new Color(150, 60, 255, 22)); g.drawString(s, x - i, y); g.drawString(s, x + i, y); g.drawString(s, x, y - i); g.drawString(s, x, y + i); } }
        g.setColor(new Color(30, 0, 60, 160)); g.drawString(s, x + 2, y + 3);
        g.setPaint(new GradientPaint(0, y - size * .7f, top, 0, y, bottom)); g.drawString(s, x, y);
    }

    // ------------------------------------------------------------ Bedienelemente
    /** Navigationspunkt mit Pinselstrich-Hervorhebung. */
    public static class Nav extends JComponent {
        private final String text, ico; private boolean sel, hover; private final Runnable action;
        public Nav(String text, String ico, Runnable action) {
            this.text = text; this.ico = ico; this.action = action;
            setPreferredSize(new Dimension(230, 64)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 64)); setFocusable(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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
            if (sel || hover) {
                Path2D p = new Path2D.Float(); p.moveTo(0, 6); p.lineTo(w - 26, 4); p.lineTo(w - 18, 14); p.lineTo(w - 30, 22); p.lineTo(w - 12, 34); p.lineTo(w - 24, 46); p.lineTo(w - 6, h - 8); p.lineTo(0, h - 5); p.closePath();
                g.setPaint(new GradientPaint(0, 0, sel ? new Color(0x9A2FE8) : new Color(0x6A1FB0, true), w, 0, sel ? new Color(0x4C1090) : new Color(0x2A0A50, true)));
                g.setComposite(AlphaComposite.SrcOver.derive(sel ? 1f : .5f)); g.fill(p); g.setComposite(AlphaComposite.SrcOver);
                if (sel) { g.setColor(new Color(255, 255, 255, 38)); for (int i = 0; i < 4; i++) g.draw(new Line2D.Float(w * .35f + i * 22, 8 + i, w * .35f + i * 22 + 40, h - 10 - i)); Widgets.glow(g, p, new Color(0xB36BFF), 1.2f, 2); }
            }
            Widgets.icon(g, ico, 26, (h - 30) / 2f, 30, sel ? Color.WHITE : new Color(0xC9B0E6));
            g.setFont(Widgets.f(20, true).deriveFont(Font.BOLD | Font.ITALIC)); g.setColor(sel ? Color.WHITE : new Color(0xD8C4F0));
            FontMetrics fm = g.getFontMetrics(); g.drawString(text, 74, (h - fm.getHeight()) / 2 + fm.getAscent());
            if (isFocusOwner() && !sel) { g.setColor(new Color(255, 255, 255, 80)); g.draw(new RoundRectangle2D.Float(4, 5, w - 40, h - 10, 12, 12)); }
            g.dispose();
        }
    }

    /** Quadratischer Icon-Knopf (Glocke, Freunde, Werkzeug) und Fenstersteuerung. */
    public static class IconBtn extends JComponent {
        private final String kind; private boolean hover; private final Runnable action; private final boolean box;
        public IconBtn(String kind, boolean box, Runnable action) {
            this.kind = kind; this.box = box; this.action = action;
            setPreferredSize(new Dimension(box ? 56 : 40, box ? 56 : 40)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                public void mouseClicked(MouseEvent e) { IconBtn.this.action.run(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight();
            if (box) { RoundRectangle2D b = new RoundRectangle2D.Float(2, 2, w - 5, h - 5, 14, 14); g.setColor(hover ? new Color(60, 20, 100, 200) : new Color(18, 6, 32, 190)); g.fill(b); g.setColor(hover ? new Color(0xB07CFF) : LINE); g.setStroke(new BasicStroke(1.4f)); g.draw(b); }
            else if (hover) { g.setColor(kind.equals("close") ? new Color(220, 50, 90, 200) : new Color(255, 255, 255, 40)); g.fill(new RoundRectangle2D.Float(2, 6, w - 4, h - 12, 8, 8)); }
            Color c = hover || !box ? Color.WHITE : new Color(0xE2D2F6);
            float cx = w / 2f, cy = h / 2f;
            g.setColor(c); g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (kind) {
                case "bell": { Path2D p = new Path2D.Float(); p.moveTo(cx - 10, cy + 7); p.curveTo(cx - 10, cy + 2, cx - 8, cy - 2, cx - 8, cy - 5); p.curveTo(cx - 8, cy - 11, cx + 8, cy - 11, cx + 8, cy - 5); p.curveTo(cx + 8, cy - 2, cx + 10, cy + 2, cx + 10, cy + 7); p.closePath(); g.fill(p); g.fill(new Ellipse2D.Float(cx - 3.5f, cy + 8, 7, 5)); g.fill(new Ellipse2D.Float(cx - 2.5f, cy - 14, 5, 4)); break; }
                case "people": { g.fill(new Ellipse2D.Float(cx - 14, cy - 11, 12, 12)); g.fill(new Ellipse2D.Float(cx + 2, cy - 11, 12, 12)); g.fill(new RoundRectangle2D.Float(cx - 18, cy + 4, 18, 10, 8, 8)); g.fill(new RoundRectangle2D.Float(cx, cy + 4, 18, 10, 8, 8)); break; }
                case "tools": { g.draw(new Line2D.Float(cx - 11, cy + 11, cx + 6, cy - 6)); g.draw(new Line2D.Float(cx + 11, cy + 11, cx - 6, cy - 6)); g.fill(new Ellipse2D.Float(cx - 14, cy - 14, 11, 11)); g.fill(new Ellipse2D.Float(cx + 3, cy - 14, 11, 11)); break; }
                case "min": g.draw(new Line2D.Float(cx - 8, cy + 2, cx + 8, cy + 2)); break;
                case "max": g.draw(new Rectangle2D.Float(cx - 8, cy - 8, 16, 14)); break;
                case "close": g.draw(new Line2D.Float(cx - 8, cy - 8, cx + 8, cy + 8)); g.draw(new Line2D.Float(cx + 8, cy - 8, cx - 8, cy + 8)); break;
                default: break;
            }
            g.dispose();
        }
    }

    /** Dunkles Auswahlfeld (Konto / Server / Version). */
    public static class Chip extends JComponent {
        public interface Paint { void draw(Graphics2D g, int w, int h); }
        private boolean hover; private final Paint painter;
        public Chip(int w, int h, Paint painter, Runnable action) {
            this.painter = painter; setPreferredSize(new Dimension(w, h)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                public void mouseClicked(MouseEvent e) { action.run(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            RoundRectangle2D b = new RoundRectangle2D.Float(2, 2, getWidth() - 5, getHeight() - 5, 14, 14);
            g.setColor(hover ? new Color(52, 18, 88, 215) : new Color(16, 5, 30, 205)); g.fill(b);
            g.setColor(hover ? new Color(0xB07CFF) : LINE); g.setStroke(new BasicStroke(1.4f)); g.draw(b);
            painter.draw(g, getWidth(), getHeight()); g.dispose();
        }
    }

    /** Mitte der Startseite: Kunst, Logo, Charakter und der LAUNCH-Knopf. */
    public static class HomeHero extends JPanel {
        final JComponent play; final JComponent hint;
        public HomeHero(JComponent play, JComponent hint) {
            super(null); setOpaque(false); this.play = play; this.hint = hint; add(play); add(hint);
        }
        @Override public void doLayout() {
            int w = getWidth(), h = getHeight(), bw = Math.min(600, w - 60);
            play.setBounds((w - bw) / 2, h - 128, bw, 96); hint.setBounds(20, h - 30, w - 40, 22);
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D box = new RoundRectangle2D.Float(2, 2, w - 5, h - 5, 26, 26);
            g.setPaint(new GradientPaint(0, 0, new Color(8, 2, 16, 70), 0, h, new Color(8, 2, 16, 150))); g.fill(box);
            Shape oc = g.getClip(); g.clip(box);
            // Klippe + Charakter
            float s = Math.min(w / 760f, h / 560f);
            g.translate(0, 0);
            Path2D cliff = new Path2D.Float(); cliff.moveTo(0, h * .62f); cliff.lineTo(w * .10f, h * .60f); cliff.lineTo(w * .20f, h * .66f); cliff.lineTo(w * .24f, h * .86f); cliff.lineTo(w * .30f, h); cliff.lineTo(0, h); cliff.closePath();
            g.setColor(new Color(10, 3, 18, 235)); g.fill(cliff);
            Widgets.glow(g, new Line2D.Float(0, h * .62f, w * .10f, h * .60f), new Color(150, 70, 255, 110), 1.2f, 2);
            { Random cr = new Random(4); g.setColor(new Color(40, 14, 70, 120)); for (int i = 0; i < 26; i++) { float rx = cr.nextFloat() * w * .26f, ry = h * (.62f + cr.nextFloat() * .36f); g.fill(new Ellipse2D.Float(rx, ry, 6 + cr.nextFloat() * 22, 3 + cr.nextFloat() * 8)); }
              g.setColor(new Color(60, 24, 100, 160)); for (int i = 0; i < 30; i++) { float gx = cr.nextFloat() * w * .11f; g.draw(new Line2D.Float(gx, h * .61f, gx + cr.nextFloat() * 6 - 3, h * .61f - 6 - cr.nextFloat() * 10)); } }
            g.setPaint(new RadialGradientPaint(new Point2D.Float(w * .78f, h * .1f), h * .9f, new float[]{0f, 1f}, new Color[]{new Color(190, 130, 255, 46), new Color(190, 130, 255, 0)})); g.fillRect(0, 0, w, h);
            float cx = w * .12f, cy = h * .595f; // Fusspunkt
            AffineTransform old = g.getTransform(); g.translate(cx, cy); g.scale(s * 1.95f, s * 1.95f);
            samurai(g, Widgets.now());
            g.setTransform(old);
            // Logo
            float lx = w * .55f, ly = h * .24f, sc = Math.min(w / 700f, h / 540f);
            g.translate(lx, ly); g.scale(sc, sc);
            Font f = Widgets.f(92, true).deriveFont(Font.BOLD | Font.ITALIC); g.setFont(f);
            int xw = g.getFontMetrics().stringWidth("Xuro"), cw = g.getFontMetrics().stringWidth("Client"), tot = xw + cw;
            brushText(g, "Xuro", -tot / 2f, 0, 92, new Color(0xFFFFFF), new Color(0xD9B8FF), true);
            brushText(g, "Client", -tot / 2f + xw, 0, 92, new Color(0xB45CFF), new Color(0x7A1FE0), true);
            g.setFont(Widgets.f(54, true)); g.setColor(new Color(0xE6D2FF)); g.drawString("×", -16, 70);
            Font f2 = Widgets.f(92, true).deriveFont(Font.BOLD | Font.ITALIC); g.setFont(f2);
            int x2 = g.getFontMetrics().stringWidth("Xuro"), c2 = g.getFontMetrics().stringWidth("SMP"), t2 = x2 + c2;
            brushText(g, "Xuro", -t2 / 2f, 142, 92, new Color(0xFFFFFF), new Color(0xD9B8FF), true);
            brushText(g, "SMP", -t2 / 2f + x2, 142, 92, new Color(0xB45CFF), new Color(0x7A1FE0), true);
            Path2D crown = new Path2D.Float(); float kx = t2 / 2f - 56, ky = 56; crown.moveTo(kx, ky + 26); crown.lineTo(kx + 6, ky); crown.lineTo(kx + 20, ky + 14); crown.lineTo(kx + 34, ky - 8); crown.lineTo(kx + 48, ky + 14); crown.lineTo(kx + 62, ky); crown.lineTo(kx + 68, ky + 26); crown.closePath();
            g.setColor(Widgets.GOLD); g.fill(crown);
            g.setTransform(old); g.setClip(oc);
            // Rahmen
            g.setColor(new Color(0x3A1860)); g.setStroke(new BasicStroke(3f)); g.draw(box);
            g.setColor(new Color(0x7A3AC0)); g.setStroke(new BasicStroke(1.2f)); g.draw(new RoundRectangle2D.Float(5, 5, w - 11, h - 11, 22, 22));
            g.dispose();
        }
    }

    /** LAUNCH-Knopf: Pinselstrich-Look mit Auswahlpfeil rechts. */
    public static class Launch extends JComponent {
        private String title = "Spielen", sub = ""; private boolean hover, down, arrowHover; private final Runnable action, menu;
        public Launch(Runnable action, Runnable menu) {
            this.action = action; this.menu = menu; setPreferredSize(new Dimension(600, 96)); setFocusable(true); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; down = false; arrowHover = false; repaint(); }
                public void mousePressed(MouseEvent e) { if (isEnabled()) { down = true; requestFocusInWindow(); repaint(); } }
                public void mouseReleased(MouseEvent e) {
                    boolean fire = down && hover && isEnabled(); down = false; repaint();
                    if (fire) { if (e.getX() > getWidth() - 86) Launch.this.menu.run(); else Launch.this.action.run(); }
                }
            });
            addMouseMotionListener(new MouseMotionAdapter() { public void mouseMoved(MouseEvent e) { boolean a = e.getX() > getWidth() - 86; if (a != arrowHover) { arrowHover = a; repaint(); } } });
            addKeyListener(new KeyAdapter() { public void keyPressed(KeyEvent e) { if ((e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) && isEnabled()) Launch.this.action.run(); } });
        }
        public void set(String title, String sub) { this.title = title; this.sub = sub; repaint(); }
        public Dimension getMaximumSize() { return new Dimension(640, 96); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight(); boolean on = isEnabled();
            // Pinselstrich-Koerper
            Path2D p = new Path2D.Float(); p.moveTo(6, 22); p.lineTo(w * .55f, 10); p.lineTo(w - 10, 14); p.lineTo(w - 3, 30); p.lineTo(w - 12, 50); p.lineTo(w - 4, 74); p.lineTo(w - 14, h - 12); p.lineTo(w * .5f, h - 8); p.lineTo(8, h - 14); p.lineTo(2, 60); p.lineTo(10, 40); p.closePath();
            Color a = on ? (hover ? new Color(0x9330E8) : new Color(0x7822C8)) : new Color(0x3A2850), b = on ? new Color(0x35086A) : new Color(0x24163A);
            if (down && on) { Color t = a; a = b; b = t; }
            if (on && Widgets.EFFECTS) { double pu = .5 + .5 * Math.sin(Widgets.now() * 2.0); for (int i = 1; i <= 4; i++) { g.setColor(new Color(170, 70, 255, (int) ((8 + 22 * pu) / i))); g.setStroke(new BasicStroke(2f + i * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(p); } }
            g.setPaint(new GradientPaint(0, 0, a, w, 0, b)); g.fill(p);
            Shape oc = g.getClip(); g.clip(p);
            g.setColor(new Color(255, 255, 255, 26)); g.setStroke(new BasicStroke(2.2f)); for (int i = 0; i < 12; i++) g.draw(new Line2D.Float(i * w / 10f - 30, h, i * w / 10f + 40, 0));
            g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 70), 0, h / 2f, new Color(255, 255, 255, 0))); g.fillRect(0, 0, w, h / 2);
            if (on && Widgets.EFFECTS) { double ph = (Widgets.now() % 4.5) / 4.5; if (ph < .4 || hover) { double q = hover ? (Widgets.now() % 1.1) / 1.1 : ph / .4; float sx = (float) (-w * .1 + q * w * 1.2);
                g.setPaint(new LinearGradientPaint(sx - 80, 0, sx + 80, 0, new float[]{0f, .5f, 1f}, new Color[]{new Color(255, 255, 255, 0), new Color(255, 255, 255, 80), new Color(255, 255, 255, 0)})); g.fillRect(0, 0, w, h); } }
            g.setClip(oc);
            Widgets.glow(g, p, on ? new Color(0xC08CFF) : new Color(0x6A4C86), 1.8f, on ? 3 : 0);
            // Trennlinie + Pfeil
            g.setColor(new Color(255, 255, 255, arrowHover ? 140 : 70)); g.setStroke(new BasicStroke(1.6f)); g.draw(new Line2D.Float(w - 86, 24, w - 86, h - 24));
            Path2D tri = new Path2D.Float(); float tx = w - 46, ty = h / 2f; tri.moveTo(tx - 10, ty - 5); tri.lineTo(tx + 10, ty - 5); tri.lineTo(tx, ty + 7); tri.closePath(); g.setColor(Color.WHITE); g.fill(tri);
            // Bluetenzier
            blossom(g, 54, 26, 13, .4f, PINK); blossom(g, 36, h - 28, 11, 1.2f, new Color(0xB04CFF));
            // Text
            boolean play = title.equals("Spielen");
            String t = play ? "LAUNCH" : title.toUpperCase(java.util.Locale.ROOT), s = play ? "PLAY XUROSMP" : sub.toUpperCase(java.util.Locale.ROOT);
            int cw = w - 86;
            g.setFont(Widgets.f(46, true).deriveFont(Font.BOLD | Font.ITALIC)); FontMetrics fm = g.getFontMetrics();
            g.setColor(new Color(20, 0, 40, 150)); g.drawString(t, (cw - fm.stringWidth(t)) / 2f + 3, h / 2f + 8);
            g.setColor(on ? Color.WHITE : new Color(0xA88EC0)); g.drawString(t, (cw - fm.stringWidth(t)) / 2f, h / 2f + 5);
            g.setFont(Widgets.f(13, true)); fm = g.getFontMetrics(); StringBuilder sp = new StringBuilder(); for (char c : s.toCharArray()) sp.append(c).append(' ');
            String ss = sp.toString().trim(); g.setColor(on ? new Color(0xE8D8FF) : new Color(0x8F74A8)); g.drawString(ss, (cw - fm.stringWidth(ss)) / 2f, h / 2f + 30);
            if (isFocusOwner()) { g.setColor(new Color(255, 255, 255, 120)); g.setStroke(new BasicStroke(1f)); g.draw(p); }
            g.dispose();
        }
    }

    /** News-Karte mit Bild, Text, Datum und Pfeil. */
    public static class NewsCard extends JComponent {
        private final String title, text, date; private final BufferedImage img; private boolean hover; private final Runnable open;
        public NewsCard(String title, String text, String date, int seed, Runnable open) {
            this.title = title; this.text = text; this.date = date; this.open = open; img = thumb(420, 150, seed);
            setPreferredSize(new Dimension(320, 250)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 250)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                public void mouseClicked(MouseEvent e) { NewsCard.this.open.run(); }
            });
        }
        static java.util.List<String> wrap(FontMetrics fm, String s, int max, int lines) {
            java.util.List<String> out = new java.util.ArrayList<>(); StringBuilder cur = new StringBuilder();
            for (String w : s.split(" ")) { if (fm.stringWidth(cur + w) > max && cur.length() > 0) { out.add(cur.toString().trim()); cur = new StringBuilder(); if (out.size() == lines) break; } cur.append(w).append(' '); }
            if (out.size() < lines && cur.length() > 0) out.add(cur.toString().trim());
            if (out.size() == lines && !s.endsWith(out.get(lines - 1))) out.set(lines - 1, Widgets.clip(fm, out.get(lines - 1) + "…", max));
            return out;
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); hq(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D box = new RoundRectangle2D.Float(2, 2, w - 5, h - 5, 18, 18);
            g.setColor(new Color(14, 4, 26, 225)); g.fill(box);
            Shape oc = g.getClip(); g.clip(box);
            g.drawImage(img, 2, 2, w - 4, (int) ((w - 4) * 150f / 420f), null);
            int ih = (int) ((w - 4) * 150f / 420f);
            g.setPaint(new GradientPaint(0, ih - 50, new Color(14, 4, 26, 0), 0, ih, new Color(14, 4, 26, 235))); g.fillRect(2, ih - 50, w - 4, 52);
            g.setClip(oc);
            g.setColor(hover ? new Color(0xB07CFF) : LINE); g.setStroke(new BasicStroke(hover ? 1.8f : 1.3f)); g.draw(box);
            int y = ih + 22;
            g.setFont(Widgets.f(17, true)); g.setColor(Color.WHITE); g.drawString(Widgets.clip(g.getFontMetrics(), title, w - 70), 16, y);
            g.setFont(Widgets.f(13.5f, false)); g.setColor(new Color(0xCDB8E6)); FontMetrics fm = g.getFontMetrics();
            for (String l : wrap(fm, text, w - 80, 2)) { y += 20; g.drawString(l, 16, y); }
            if (!date.isEmpty()) { g.setFont(Widgets.f(12.5f, false)); g.setColor(new Color(0xB99BD8)); g.drawString(date, 38, h - 18);
                g.setColor(new Color(0xB99BD8)); g.setStroke(new BasicStroke(1.4f)); g.draw(new RoundRectangle2D.Float(16, h - 31, 14, 13, 3, 3)); g.draw(new Line2D.Float(16, h - 26, 30, h - 26)); }
            RoundRectangle2D ab = new RoundRectangle2D.Float(w - 48, h - 46, 32, 32, 8, 8);
            g.setColor(hover ? new Color(0x8D2FE0) : new Color(40, 14, 70, 220)); g.fill(ab); g.setColor(LINE); g.draw(ab);
            g.setColor(Color.WHITE); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Float(w - 38, h - 38, w - 30, h - 30)); g.draw(new Line2D.Float(w - 30, h - 30, w - 38, h - 22));
            g.dispose();
        }
    }
}
