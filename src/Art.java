import java.awt.*;
import java.awt.geom.*;

/** All the hand-drawn "pixel" art: tiles, stations, Cork himself, and the daydream bubble. */
final class Art {
    static final int T = 48;

    static final Color SKIN = new Color(0xF2C9A0);
    static final Color HAIR = new Color(0x9C6B3A);   // cork brown
    static final Color HAIR_D = new Color(0x6E4A26);
    static final Color COAT = new Color(0xF7F7F7);
    static final Color COAT_D = new Color(0x8A97A6);
    static final Color SCRUB = new Color(0x3E7CC0);
    static final Color PANTS = new Color(0x2E4A7D);
    static final Color SHOE = new Color(0x2A2A2A);
    static final Color OUTLINE = new Color(0x3A3A48);
    static final Color BADGE = new Color(0xFFFDE7);
    static final Color BADGE_RED = new Color(0xC62828);

    static final Font BADGE_FONT = new Font("SansSerif", Font.BOLD, 8);
    static final Font SIGN_FONT = new Font("SansSerif", Font.BOLD, 11);

    // ------------------------------------------------------------------ tiles
    static void floorLab(Graphics2D g, int x, int y, int c, int r) {
        g.setColor(((c + r) & 1) == 0 ? new Color(0xE9EEF2) : new Color(0xD7E0E8));
        g.fillRect(x, y, T, T);
        g.setColor(new Color(0xC9D3DC));
        g.drawLine(x, y, x + T - 1, y);
        g.drawLine(x, y, x, y + T - 1);
    }

    static void floorBreak(Graphics2D g, int x, int y, int c, int r) {
        g.setColor(new Color(0xC08F5E));
        g.fillRect(x, y, T, T);
        g.setColor(new Color(0xA8794C));
        for (int i = 0; i < 4; i++) g.drawLine(x, y + i * 12, x + T, y + i * 12);
        int off = ((r * 7 + c * 3) % 4) * 12;
        for (int i = 0; i < 4; i++) {
            int px = x + (off + i * 24) % T;
            g.drawLine(px, y + i * 12, px, y + i * 12 + 11);
        }
        g.setColor(new Color(0xCB9B6B));
        g.drawLine(x + 4, y + 5, x + 14, y + 5);
    }

    static void wallTop(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x343947));
        g.fillRect(x, y, T, T);
        g.setColor(new Color(0x454B5C));
        g.fillRect(x, y, T, 4);
    }

    static void wallFace(Graphics2D g, int x, int y, boolean breakRoom) {
        g.setColor(breakRoom ? new Color(0xE2BC8E) : new Color(0xB3C8DA));
        g.fillRect(x, y, T, T);
        g.setColor(breakRoom ? new Color(0xD3AB7C) : new Color(0xA2B8CB));
        for (int i = 8; i < T - 8; i += 8) g.drawLine(x, y + i, x + T, y + i);
        g.setColor(breakRoom ? new Color(0x8B5E3C) : new Color(0x6F879C));
        g.fillRect(x, y + T - 7, T, 7);
        g.setColor(new Color(0, 0, 0, 40));
        g.fillRect(x, y, T, 3);
    }

    static void door(Graphics2D g, int x, int y, int c, int r) {
        floorBreak(g, x, y, c, r);
        g.setColor(new Color(0x5C3B22));
        g.fillRect(x, y, T, 5);
        g.fillRect(x, y + T - 5, T, 5);
        g.setColor(new Color(0x7A5030));
        g.fillRect(x + 2, y + 5, 3, T - 10);
    }

    // --------------------------------------------------------------- stations
    static void sign(Graphics2D g, int cx, int y, String text, Color bg) {
        g.setFont(SIGN_FONT);
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 12;
        int x = cx - w / 2;
        g.setColor(new Color(0, 0, 0, 90));
        g.fillRoundRect(x + 2, y + 2, w, 18, 6, 6);
        g.setColor(bg);
        g.fillRoundRect(x, y, w, 18, 6, 6);
        g.setColor(Color.WHITE);
        g.drawRoundRect(x, y, w, 18, 6, 6);
        g.drawString(text, x + 6, y + 13);
    }

    static void orderDesk(Graphics2D g, int x, int y, double t) {
        // counter
        g.setColor(new Color(0x8D9BA8));
        g.fillRect(x + 2, y + 26, T - 4, 20);
        g.setColor(new Color(0x6B7885));
        g.fillRect(x + 2, y + 42, T - 4, 4);
        // monitor
        g.setColor(OUTLINE);
        g.fillRect(x + 9, y + 4, 30, 22);
        g.setColor(new Color(0x0F3B2E));
        g.fillRect(x + 11, y + 6, 26, 16);
        g.setColor(new Color(0x5CFF9C));
        for (int i = 0; i < 4; i++) {
            int len = 6 + ((i * 7 + (int) (t * 2)) % 14);
            g.fillRect(x + 13, y + 8 + i * 4, len, 2);
        }
        g.setColor(OUTLINE);
        g.fillRect(x + 21, y + 26, 6, 3);
        // specimen tube rack
        g.setColor(new Color(0xE0E0E0));
        g.fillRect(x + 4, y + 30, 14, 6);
        Color[] caps = {new Color(0xD81B60), new Color(0xD81B60), new Color(0x8E24AA)};
        for (int i = 0; i < 3; i++) {
            g.setColor(caps[i]);
            g.fillRect(x + 5 + i * 4, y + 27, 3, 3);
        }
        // paper orders
        g.setColor(Color.WHITE);
        g.fillRect(x + 26, y + 30, 16, 11);
        g.setColor(new Color(0x9E9E9E));
        g.drawLine(x + 28, y + 33, x + 39, y + 33);
        g.drawLine(x + 28, y + 36, x + 36, y + 36);
    }

    static void analyzer(Graphics2D g, int x, int y, double t) {
        g.setColor(new Color(0x8D9BA8));
        g.fillRect(x + 1, y + 30, T - 2, 16);
        g.setColor(new Color(0xECEFF1));
        g.fillRoundRect(x + 4, y + 4, T - 8, 32, 6, 6);
        g.setColor(OUTLINE);
        g.drawRoundRect(x + 4, y + 4, T - 8, 32, 6, 6);
        g.setColor(new Color(0x263238));
        g.fillRect(x + 8, y + 8, 16, 10);
        boolean blink = ((int) (t * 3)) % 2 == 0;
        g.setColor(blink ? new Color(0x76FF03) : new Color(0x33691E));
        g.fillRect(x + 30, y + 9, 4, 4);
        g.setColor(new Color(0xFFC107));
        g.fillRect(x + 36, y + 9, 4, 4);
        g.setColor(new Color(0x4FC3F7));
        g.fillRect(x + 10, y + 10, 10, 2);
        g.fillRect(x + 10, y + 14, 6, 2);
        // gel card cassette with red/clear wells
        g.setColor(Color.WHITE);
        g.fillRect(x + 8, y + 22, 32, 10);
        for (int i = 0; i < 6; i++) {
            g.setColor(i % 2 == 0 ? new Color(0xC62828) : new Color(0xFFCDD2));
            g.fillRect(x + 10 + i * 5, y + 24, 3, 6);
        }
    }

    static void centrifuge(Graphics2D g, int x, int y, double t) {
        g.setColor(new Color(0x8D9BA8));
        g.fillRect(x + 1, y + 30, T - 2, 16);
        g.setColor(new Color(0xCFD8DC));
        g.fillRoundRect(x + 5, y + 8, T - 10, 32, 10, 10);
        g.setColor(OUTLINE);
        g.drawRoundRect(x + 5, y + 8, T - 10, 32, 10, 10);
        g.setColor(new Color(0x90A4AE));
        g.fillOval(x + 11, y + 11, 26, 20);
        g.setColor(new Color(0x37474F));
        g.drawOval(x + 11, y + 11, 26, 20);
        // spinning rotor
        double a = t * 9;
        int cx = x + 24, cy = y + 21;
        g.setColor(new Color(0xC62828));
        for (int i = 0; i < 3; i++) {
            double aa = a + i * Math.PI * 2 / 3;
            g.fillOval(cx + (int) (Math.cos(aa) * 8) - 2, cy + (int) (Math.sin(aa) * 6) - 2, 5, 5);
        }
        g.setColor(new Color(0x76FF03));
        g.fillRect(x + 9, y + 34, 4, 3);
    }

    static void fridge(Graphics2D g, int x, int y) {
        int w = T * 2;
        g.setColor(OUTLINE);
        g.fillRect(x + 2, y + 2, w - 4, T - 2);
        g.setColor(new Color(0xE3F2FD));
        g.fillRect(x + 6, y + 6, w - 12, T - 12);
        // shelves of blood bags
        for (int s = 0; s < 3; s++) {
            int sy = y + 8 + s * 12;
            g.setColor(new Color(0x90A4AE));
            g.fillRect(x + 6, sy + 9, w - 12, 2);
            for (int b = 0; b < 9; b++) {
                int bx = x + 10 + b * 9;
                g.setColor(new Color(0xB71C1C));
                g.fillRoundRect(bx, sy, 7, 9, 3, 3);
                g.setColor(new Color(0xFFFFFF));
                g.fillRect(bx + 2, sy + 3, 3, 2);
            }
        }
        g.setColor(new Color(255, 255, 255, 70));
        g.fillRect(x + 8, y + 6, 6, T - 12);
        g.setColor(new Color(0xB0BEC5));
        g.fillRect(x + T - 2, y + 6, 3, T - 12);
        g.setColor(new Color(0x00E676));
        g.fillRect(x + w - 14, y + 4, 6, 3);
    }

    static void releaseWindow(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x6D4C41));
        g.fillRect(x + 1, y + 14, T - 2, 32);
        g.setColor(new Color(0x8D6E63));
        g.fillRect(x + 1, y + 14, T - 2, 6);
        // pass-through window
        g.setColor(new Color(0x37474F));
        g.fillRect(x + 6, y + 24, T - 12, 18);
        g.setColor(new Color(0x81D4FA));
        g.fillRect(x + 8, y + 26, T - 16, 14);
        g.setColor(new Color(255, 255, 255, 120));
        g.drawLine(x + 10, y + 38, x + 18, y + 28);
        // service bell
        g.setColor(new Color(0xFBC02D));
        g.fillArc(x + 30, y + 6, 14, 14, 0, 180);
        g.setColor(new Color(0x795548));
        g.fillRect(x + 29, y + 12, 16, 3);
        // labels roll
        g.setColor(Color.WHITE);
        g.fillOval(x + 5, y + 5, 12, 12);
        g.setColor(new Color(0x9E9E9E));
        g.fillOval(x + 9, y + 9, 4, 4);
    }

    static void bench(Graphics2D g, int x, int y, int idx) {
        g.setColor(new Color(0x4E5B66));
        g.fillRect(x, y + 4, T, T - 4);
        g.setColor(new Color(0xF5F5F5));
        g.fillRect(x, y + 4, T, T - 14);
        g.setColor(new Color(0xCFD8DC));
        g.drawLine(x, y + T - 10, x + T, y + T - 10);
        if (idx == 0) { // microscope
            g.setColor(OUTLINE);
            g.fillRect(x + 18, y + 26, 14, 4);
            g.fillRect(x + 22, y + 10, 5, 17);
            g.fillRect(x + 20, y + 8, 9, 4);
        } else if (idx == 2) { // pipette & tubes
            g.setColor(new Color(0x1E88E5));
            g.fillRect(x + 10, y + 12, 4, 18);
            g.setColor(new Color(0xD81B60));
            for (int i = 0; i < 4; i++) g.fillRect(x + 22 + i * 5, y + 14, 3, 12);
        } else if (idx == 3) { // clipboard
            g.setColor(new Color(0x8D6E63));
            g.fillRect(x + 14, y + 10, 20, 24);
            g.setColor(Color.WHITE);
            g.fillRect(x + 16, y + 14, 16, 18);
            g.setColor(new Color(0x9E9E9E));
            for (int i = 0; i < 4; i++) g.drawLine(x + 18, y + 17 + i * 4, x + 29, y + 17 + i * 4);
        }
    }

    static void table(Graphics2D g, int x, int y) {
        g.setColor(new Color(0, 0, 0, 50));
        g.fillOval(x + 4, y + 30, 40, 14);
        g.setColor(new Color(0x5D4037));
        g.fillRect(x + 21, y + 22, 6, 18);
        g.setColor(new Color(0x8D6E63));
        g.fillOval(x + 3, y + 8, 42, 22);
        g.setColor(new Color(0xA1887F));
        g.fillOval(x + 6, y + 10, 36, 16);
        // coffee mug
        g.setColor(Color.WHITE);
        g.fillRect(x + 18, y + 11, 9, 9);
        g.drawOval(x + 25, y + 13, 5, 5);
        g.setColor(new Color(0x4E342E));
        g.fillRect(x + 19, y + 12, 7, 2);
    }

    static void chair(Graphics2D g, int x, int y) {
        g.setColor(new Color(0, 0, 0, 50));
        g.fillOval(x + 8, y + 36, 32, 9);
        g.setColor(new Color(0x00796B));
        g.fillRoundRect(x + 10, y + 4, 28, 20, 6, 6);   // back
        g.setColor(new Color(0x004D40));
        g.drawRoundRect(x + 10, y + 4, 28, 20, 6, 6);
        g.setColor(new Color(0x26A69A));
        g.fillRoundRect(x + 8, y + 20, 32, 14, 6, 6);   // seat
        g.setColor(new Color(0x004D40));
        g.drawRoundRect(x + 8, y + 20, 32, 14, 6, 6);
        g.setColor(new Color(0x424242));
        g.fillRect(x + 10, y + 34, 4, 9);
        g.fillRect(x + 34, y + 34, 4, 9);
    }

    static void couch(Graphics2D g, int x, int y, boolean left) {
        g.setColor(new Color(0x6A1B9A));
        g.fillRect(x, y + 6, T, 18);
        g.setColor(new Color(0x8E24AA));
        g.fillRect(x, y + 22, T, 18);
        g.setColor(new Color(0x4A148C));
        if (left) g.fillRoundRect(x, y + 8, 8, 34, 4, 4);
        else g.fillRoundRect(x + T - 8, y + 8, 8, 34, 4, 4);
        g.drawLine(left ? x + T - 1 : x, y + 22, left ? x + T - 1 : x, y + 40);
    }

    static void plant(Graphics2D g, int x, int y) {
        g.setColor(new Color(0xBF6E3A));
        g.fillRect(x + 15, y + 28, 18, 16);
        g.setColor(new Color(0x8D4E27));
        g.fillRect(x + 13, y + 26, 22, 5);
        g.setColor(new Color(0x2E7D32));
        g.fillOval(x + 10, y + 6, 14, 22);
        g.fillOval(x + 24, y + 6, 14, 22);
        g.setColor(new Color(0x43A047));
        g.fillOval(x + 17, y + 2, 14, 26);
    }

    static void vending(Graphics2D g, int x, int y, double t) {
        g.setColor(new Color(0xC62828));
        g.fillRect(x + 4, y + 2, T - 8, T - 4);
        g.setColor(new Color(0x263238));
        g.fillRect(x + 8, y + 6, 24, 34);
        Color[] cs = {new Color(0xFFEB3B), new Color(0x4FC3F7), new Color(0x81C784), new Color(0xFF8A65)};
        for (int r = 0; r < 4; r++) for (int c = 0; c < 3; c++) {
            g.setColor(cs[(r + c) % 4]);
            g.fillRect(x + 10 + c * 7, y + 8 + r * 8, 5, 6);
        }
        g.setColor(new Color(0xE0E0E0));
        g.fillRect(x + 34, y + 10, 6, 10);
    }

    static void wallClock(Graphics2D g, int x, int y, double minutes) {
        int cx = x + T / 2, cy = y + 20;
        g.setColor(OUTLINE);
        g.fillOval(cx - 14, cy - 14, 28, 28);
        g.setColor(Color.WHITE);
        g.fillOval(cx - 12, cy - 12, 24, 24);
        g.setColor(new Color(0x9E9E9E));
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            g.fillRect(cx + (int) (Math.sin(a) * 10), cy - (int) (Math.cos(a) * 10), 1, 1);
        }
        double h = (minutes / 60.0) % 12, m = minutes % 60;
        double ha = h / 12 * Math.PI * 2, ma = m / 60 * Math.PI * 2;
        g.setStroke(new BasicStroke(2));
        g.setColor(OUTLINE);
        g.drawLine(cx, cy, cx + (int) (Math.sin(ha) * 6), cy - (int) (Math.cos(ha) * 6));
        g.setColor(BADGE_RED);
        g.drawLine(cx, cy, cx + (int) (Math.sin(ma) * 9), cy - (int) (Math.cos(ma) * 9));
        g.setStroke(new BasicStroke(1));
    }

    static void poster(Graphics2D g, int x, int y, String kind) {
        g.setColor(Color.WHITE);
        g.fillRect(x + 9, y + 6, 30, 30);
        g.setColor(OUTLINE);
        g.drawRect(x + 9, y + 6, 30, 30);
        if (kind.equals("abo")) {
            g.setFont(new Font("SansSerif", Font.BOLD, 8));
            String[] tp = {"O", "A", "B", "AB"};
            Color[] c = {new Color(0xC62828), new Color(0x1565C0), new Color(0x2E7D32), new Color(0x6A1B9A)};
            for (int i = 0; i < 4; i++) {
                g.setColor(c[i]);
                g.drawString(tp[i], x + 12 + (i % 2) * 14, y + 18 + (i / 2) * 13);
            }
        } else if (kind.equals("drop")) {
            g.setColor(BADGE_RED);
            g.fillOval(x + 17, y + 16, 14, 14);
            int[] px = {x + 18, x + 24, x + 30};
            int[] py = {y + 20, y + 9, y + 20};
            g.fillPolygon(px, py, 3);
        } else { // beach poster in the break room
            g.setColor(new Color(0x81D4FA));
            g.fillRect(x + 10, y + 7, 29, 18);
            g.setColor(new Color(0xFFE082));
            g.fillRect(x + 10, y + 25, 29, 11);
            g.setColor(new Color(0xFFB300));
            g.fillOval(x + 30, y + 9, 6, 6);
            g.setColor(new Color(0x6D4C41));
            g.fillRect(x + 15, y + 15, 2, 15);
            g.setColor(new Color(0x2E7D32));
            g.fillOval(x + 11, y + 11, 10, 6);
        }
    }

    // ------------------------------------------------------------------ Cork
    /**
     * Draws Cork. (ox, oy) is the top-left of a 36x56 sprite box.
     * dir: 0 down, 1 up, 2 left, 3 right.  frame: 0 idle, 1/2 walk.
     */
    static void cork(Graphics2D g, int ox, int oy, int dir, int frame, boolean blink, boolean sitting) {
        Object aa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setColor(new Color(0, 0, 0, 55));
        g.fillOval(ox + 5, oy + 50, 26, 7);
        int legL = frame == 1 ? -2 : 0, legR = frame == 2 ? -2 : 0;
        int armL = frame == 1 ? 2 : frame == 2 ? -1 : 0, armR = frame == 2 ? 2 : frame == 1 ? -1 : 0;

        if (dir == 0) {
            // legs
            if (sitting) {
                g.setColor(PANTS);
                g.fillRect(ox + 10, oy + 42, 7, 5);
                g.fillRect(ox + 19, oy + 42, 7, 5);
                g.setColor(SHOE);
                g.fillRect(ox + 10, oy + 46, 7, 3);
                g.fillRect(ox + 19, oy + 46, 7, 3);
            } else {
                g.setColor(PANTS);
                g.fillRect(ox + 10, oy + 42, 7, 9 + legL);
                g.fillRect(ox + 19, oy + 42, 7, 9 + legR);
                g.setColor(SHOE);
                g.fillRect(ox + 9, oy + 50 + legL, 8, 4);
                g.fillRect(ox + 19, oy + 50 + legR, 8, 4);
            }
            // arms
            g.setColor(COAT);
            g.fillRect(ox + 2, oy + 24 + armL, 6, 15);
            g.fillRect(ox + 28, oy + 24 + armR, 6, 15);
            g.setColor(COAT_D);
            g.drawRect(ox + 2, oy + 24 + armL, 6, 15);
            g.drawRect(ox + 28, oy + 24 + armR, 6, 15);
            g.setColor(SKIN);
            g.fillRect(ox + 3, oy + 39 + armL, 5, 4);
            g.fillRect(ox + 29, oy + 39 + armR, 5, 4);
            // coat body
            g.setColor(COAT);
            g.fillRect(ox + 7, oy + 23, 22, 21);
            g.setColor(COAT_D);
            g.drawRect(ox + 7, oy + 23, 22, 21);
            g.drawLine(ox + 18, oy + 30, ox + 18, oy + 44);
            // scrubs V-neck
            g.setColor(SCRUB);
            g.fillPolygon(new int[]{ox + 12, ox + 24, ox + 18}, new int[]{oy + 23, oy + 23, oy + 31}, 3);
            g.setColor(SKIN);
            g.fillPolygon(new int[]{ox + 15, ox + 21, ox + 18}, new int[]{oy + 23, oy + 23, oy + 27}, 3);
            // lanyard + badge
            g.setColor(BADGE_RED);
            g.drawLine(ox + 13, oy + 24, ox + 15, oy + 31);
            g.drawLine(ox + 23, oy + 24, ox + 21, oy + 31);
            badge(g, ox + 7, oy + 31, 22, 10);
            // head
            head(g, ox, oy, 0, blink);
        } else if (dir == 1) {
            g.setColor(PANTS);
            g.fillRect(ox + 10, oy + 42, 7, 9 + legL);
            g.fillRect(ox + 19, oy + 42, 7, 9 + legR);
            g.setColor(SHOE);
            g.fillRect(ox + 9, oy + 50 + legL, 8, 4);
            g.fillRect(ox + 19, oy + 50 + legR, 8, 4);
            g.setColor(COAT);
            g.fillRect(ox + 2, oy + 24 + armR, 6, 15);
            g.fillRect(ox + 28, oy + 24 + armL, 6, 15);
            g.setColor(COAT_D);
            g.drawRect(ox + 2, oy + 24 + armR, 6, 15);
            g.drawRect(ox + 28, oy + 24 + armL, 6, 15);
            g.setColor(SKIN);
            g.fillRect(ox + 3, oy + 39 + armR, 5, 4);
            g.fillRect(ox + 29, oy + 39 + armL, 5, 4);
            g.setColor(COAT);
            g.fillRect(ox + 7, oy + 23, 22, 21);
            g.setColor(COAT_D);
            g.drawRect(ox + 7, oy + 23, 22, 21);
            g.drawLine(ox + 18, oy + 34, ox + 18, oy + 44);
            g.setColor(BADGE_RED);
            g.drawLine(ox + 12, oy + 23, ox + 24, oy + 23);
            head(g, ox, oy, 1, blink);
        } else {
            boolean flip = dir == 3;
            // back leg / arm first
            g.setColor(PANTS);
            g.fillRect(fx(ox, 14, 7, flip), oy + 42, 7, 9 + legR);
            g.setColor(SHOE);
            g.fillRect(fx(ox, 12, 9, flip), oy + 50 + legR, 9, 4);
            g.setColor(PANTS);
            g.fillRect(fx(ox, 16, 7, flip), oy + 42, 7, 9 + legL);
            g.setColor(SHOE);
            g.fillRect(fx(ox, 14, 9, flip), oy + 50 + legL, 9, 4);
            // body
            g.setColor(COAT);
            g.fillRect(fx(ox, 10, 17, flip), oy + 23, 17, 21);
            g.setColor(COAT_D);
            g.drawRect(fx(ox, 10, 17, flip), oy + 23, 17, 21);
            g.setColor(SCRUB);
            g.fillRect(fx(ox, 10, 4, flip), oy + 23, 4, 6);
            // badge on the chest (text never mirrored)
            g.setColor(BADGE_RED);
            g.drawLine(fx(ox, 13, 1, flip), oy + 24, fx(ox, 14, 1, flip), oy + 31);
            badge(g, fx(ox, 6, 18, flip), oy + 31, 18, 10);
            // front arm swinging
            int swing = frame == 1 ? 3 : frame == 2 ? -3 : 0;
            g.setColor(COAT);
            g.fillRect(fx(ox, 18 + swing, 6, flip), oy + 25, 6, 14);
            g.setColor(COAT_D);
            g.drawRect(fx(ox, 18 + swing, 6, flip), oy + 25, 6, 14);
            g.setColor(SKIN);
            g.fillRect(fx(ox, 19 + swing, 5, flip), oy + 39, 5, 4);
            head(g, ox, oy, dir, blink);
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa);
    }

    private static int fx(int ox, int x, int w, boolean flip) {
        return flip ? ox + (36 - x - w) : ox + x;
    }

    static void badge(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(BADGE);
        g.fillRect(x, y, w, h);
        g.setColor(BADGE_RED);
        g.drawRect(x, y, w, h);
        g.setColor(BADGE_RED);
        g.fillRect(x + 1, y + 1, w - 1, 2);
        Object old = g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        String s = "CORK";
        float size = 9f;
        g.setFont(BADGE_FONT.deriveFont(size));
        FontMetrics fm = g.getFontMetrics();
        while (fm.stringWidth(s) > w - 2 && size > 4f) {
            size -= 0.5f;
            g.setFont(BADGE_FONT.deriveFont(size));
            fm = g.getFontMetrics();
        }
        g.setColor(new Color(0x1A1A1A));
        g.drawString(s, x + (w - fm.stringWidth(s)) / 2f + 0.5f, y + h - 1.5f);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, old);
    }

    private static void head(Graphics2D g, int ox, int oy, int dir, boolean blink) {
        g.setColor(SKIN);
        g.fillRect(ox + 15, oy + 20, 6, 4); // neck
        if (dir == 0) {
            g.fillRoundRect(ox + 8, oy + 4, 20, 18, 8, 8);
            g.setColor(HAIR);
            g.fillRoundRect(ox + 7, oy + 1, 22, 9, 8, 8);
            g.fillRect(ox + 7, oy + 5, 3, 8);
            g.fillRect(ox + 26, oy + 5, 3, 8);
            g.setColor(HAIR_D);
            g.drawLine(ox + 12, oy + 4, ox + 15, oy + 8);
            g.drawLine(ox + 18, oy + 3, ox + 20, oy + 8);
            g.drawLine(ox + 23, oy + 4, ox + 24, oy + 7);
            g.setColor(new Color(0x222222));
            if (blink) {
                g.fillRect(ox + 12, oy + 14, 4, 1);
                g.fillRect(ox + 20, oy + 14, 4, 1);
            } else {
                g.fillRect(ox + 13, oy + 12, 3, 4);
                g.fillRect(ox + 20, oy + 12, 3, 4);
                g.setColor(Color.WHITE);
                g.fillRect(ox + 13, oy + 12, 1, 1);
                g.fillRect(ox + 20, oy + 12, 1, 1);
            }
            g.setColor(new Color(0xF4A6A6));
            g.fillRect(ox + 10, oy + 16, 3, 2);
            g.fillRect(ox + 23, oy + 16, 3, 2);
            g.setColor(new Color(0x8D4A3A));
            g.drawLine(ox + 16, oy + 18, ox + 20, oy + 18);
            g.drawLine(ox + 15, oy + 17, ox + 15, oy + 17);
            g.drawLine(ox + 21, oy + 17, ox + 21, oy + 17);
        } else if (dir == 1) {
            g.fillRoundRect(ox + 8, oy + 4, 20, 18, 8, 8);
            g.setColor(HAIR);
            g.fillRoundRect(ox + 7, oy + 1, 22, 19, 10, 10);
            g.setColor(HAIR_D);
            g.drawLine(ox + 12, oy + 6, ox + 14, oy + 14);
            g.drawLine(ox + 18, oy + 5, ox + 18, oy + 15);
            g.drawLine(ox + 24, oy + 6, ox + 22, oy + 14);
            g.setColor(SKIN);
            g.fillRect(ox + 6, oy + 11, 2, 4);
            g.fillRect(ox + 28, oy + 11, 2, 4);
        } else {
            boolean flip = dir == 3;
            g.fillRoundRect(fx(ox, 8, 19, flip), oy + 4, 19, 18, 8, 8);
            g.fillRect(fx(ox, 6, 3, flip), oy + 12, 3, 4); // nose
            g.setColor(HAIR);
            g.fillRoundRect(fx(ox, 8, 21, flip), oy + 1, 21, 9, 8, 8);
            g.fillRect(fx(ox, 18, 11, flip), oy + 4, 11, 13);
            g.setColor(HAIR_D);
            g.drawLine(fx(ox, 20, 1, flip), oy + 6, fx(ox, 24, 1, flip), oy + 12);
            g.setColor(SKIN);
            g.fillRect(fx(ox, 19, 4, flip), oy + 11, 4, 5); // ear
            g.setColor(new Color(0x222222));
            if (blink) g.fillRect(fx(ox, 10, 4, flip), oy + 14, 4, 1);
            else g.fillRect(fx(ox, 11, 3, flip), oy + 12, 3, 4);
            g.setColor(new Color(0x8D4A3A));
            g.drawLine(fx(ox, 10, 4, flip), oy + 18, fx(ox, 10, 4, flip) + 3, oy + 18);
        }
    }

    // ---------------------------------------------------- daydream bubble
    static void thoughtBubble(Graphics2D g, int headX, int headY, double t, int mapW) {
        Object aa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = 250, h = 165;
        int bx = Math.max(8, Math.min(mapW - w - 8, headX - w / 2 - 40));
        int by = Math.max(6, headY - h - 58);

        // little trailing bubbles (they pop in one after another)
        int[][] dots = {{headX + 4, headY - 6, 7}, {headX - 6, headY - 24, 11}, {headX - 20, headY - 46, 15}};
        for (int i = 0; i < dots.length; i++) {
            if (t < 0.25 * i) break;
            int r = dots[i][2];
            g.setColor(Color.WHITE);
            g.fillOval(dots[i][0] - r / 2, dots[i][1] - r / 2, r, r);
            g.setColor(OUTLINE);
            g.setStroke(new BasicStroke(2));
            g.drawOval(dots[i][0] - r / 2, dots[i][1] - r / 2, r, r);
        }
        if (t < 0.75) { g.setStroke(new BasicStroke(1)); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa); return; }

        Area cloud = new Area(new RoundRectangle2D.Double(bx + 10, by + 14, w - 20, h - 28, 70, 70));
        double[][] puffs = {{0.15, 0.05}, {0.38, 0.0}, {0.62, 0.02}, {0.85, 0.08}, {0.95, 0.4}, {0.88, 0.78},
                {0.62, 0.84}, {0.35, 0.82}, {0.1, 0.76}, {0.0, 0.4}};
        for (double[] p : puffs) {
            double pw = 62, ph = 48;
            cloud.add(new Area(new Ellipse2D.Double(bx + p[0] * (w - pw), by + p[1] * (h - ph) + 2, pw, ph)));
        }
        g.setColor(new Color(0, 0, 0, 50));
        g.translate(4, 4);
        g.fill(cloud);
        g.translate(-4, -4);
        g.setColor(Color.WHITE);
        g.fill(cloud);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(3));
        g.draw(cloud);
        g.setStroke(new BasicStroke(1));

        // the dream itself
        Shape oldClip = g.getClip();
        int sx = bx + 26, sy = by + 26, sw = w - 52, sh = h - 52;
        g.clip(new RoundRectangle2D.Double(sx, sy, sw, sh, 40, 40));
        g.setPaint(new GradientPaint(0, sy, new Color(0x4FC3F7), 0, sy + sh, new Color(0xFFF59D)));
        g.fillRect(sx, sy, sw, sh);
        g.setColor(new Color(0xFFCA28));
        g.fillOval(sx + sw - 40, sy + 6, 26, 26);
        g.setColor(new Color(0x0288D1));
        g.fillRect(sx, sy + sh - 30, sw, 14);
        g.setColor(new Color(0xFFE0B2));
        g.fillRect(sx, sy + sh - 16, sw, 16);
        // waves
        g.setColor(new Color(255, 255, 255, 160));
        for (int i = 0; i < 6; i++) {
            int wx = sx + (int) ((i * 40 + t * 18) % sw);
            g.drawArc(wx, sy + sh - 28, 10, 5, 0, 180);
        }
        // seagull
        int gx = sx + (int) ((t * 30) % (sw + 40)) - 20;
        g.setColor(new Color(0x37474F));
        g.drawArc(gx, sy + 14, 8, 6, 0, 180);
        g.drawArc(gx + 8, sy + 14, 8, 6, 0, 180);

        int t1x = sx + 30, t2x = sx + sw - 34, topY = sy + 34, baseY = sy + sh - 14;
        palm(g, t1x, baseY, topY, false);
        palm(g, t2x, baseY, topY, true);

        // the hammock swings
        double swing = Math.sin(t * 2.2) * 0.12;
        int ay = topY + 18;
        int mx = (t1x + t2x) / 2;
        AffineTransform at = g.getTransform();
        g.rotate(swing, mx, ay);
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        QuadCurve2D hammock = new QuadCurve2D.Double(t1x + 4, ay, mx, ay + 52, t2x - 4, ay);
        g.setColor(new Color(0xE53935));
        g.draw(hammock);
        g.setStroke(new BasicStroke(2));
        g.setColor(new Color(0xFFF176));
        g.draw(new QuadCurve2D.Double(t1x + 4, ay + 3, mx, ay + 54, t2x - 4, ay + 3));
        // Cork lounging in it
        int cy = ay + 18;
        g.setColor(COAT);
        g.fillOval(mx - 22, cy - 2, 40, 14);
        g.setColor(COAT_D);
        g.drawOval(mx - 22, cy - 2, 40, 14);
        g.setColor(PANTS);
        g.fillRect(mx + 14, cy - 1, 14, 7);
        g.setColor(SHOE);
        g.fillRect(mx + 26, cy - 3, 4, 8);
        g.setColor(BADGE);
        g.fillRect(mx - 6, cy, 12, 6);
        g.setColor(BADGE_RED);
        g.drawRect(mx - 6, cy, 12, 6);
        g.setColor(SKIN);
        g.fillOval(mx - 36, cy - 12, 16, 15);
        g.setColor(HAIR);
        g.fillArc(mx - 38, cy - 14, 18, 14, 60, 200);
        g.setColor(new Color(0x222222));
        g.drawLine(mx - 30, cy - 6, mx - 27, cy - 6);
        g.drawArc(mx - 31, cy - 4, 6, 4, 180, 180);
        g.setTransform(at);
        g.setStroke(new BasicStroke(1));

        // z z z
        g.setColor(new Color(0x1A237E));
        for (int i = 0; i < 3; i++) {
            double ph = (t * 0.8 + i * 0.33) % 1.0;
            g.setFont(new Font("SansSerif", Font.BOLD, 10 + i * 3));
            g.drawString("z", mx - 34 + (int) (ph * 14) + i * 8, cy - 16 - (int) (ph * 28));
        }
        g.setClip(oldClip);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa);
    }

    private static void palm(Graphics2D g, int x, int baseY, int topY, boolean right) {
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x795548));
        int lean = right ? 6 : -6;
        g.draw(new QuadCurve2D.Double(x, baseY, x + lean * 2, (baseY + topY) / 2.0, x + lean, topY));
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(0x2E7D32));
        int tx = x + lean;
        for (int i = 0; i < 5; i++) {
            double a = Math.PI + i * Math.PI / 4;
            int lx = tx + (int) (Math.cos(a) * 22), ly = topY + (int) (Math.sin(a) * 10) + 4;
            g.fillOval(Math.min(tx, lx) - 3, Math.min(topY, ly) - 3, Math.abs(lx - tx) + 8, Math.abs(ly - topY) + 8);
        }
        g.setColor(new Color(0x5D4037));
        g.fillOval(tx - 4, topY + 2, 6, 6);
        g.fillOval(tx + 1, topY + 3, 6, 6);
    }
}
