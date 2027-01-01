package clinicqueuesystem.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;

/**
 * Outline icons drawn with Java 2D on a 24 x 24 grid (Lucide style), so the program needs no image files.
 * The colour can be fixed or taken from the component's foreground.
 */
final class Icons implements Icon {

    enum Name { DASH, USERS, CALENDAR, QUEUE, STETH, UNDO, TREE, PLUS, CHECK, X, CLOCK, SEARCH, TRASH, ARROW,
                EDIT, USER_PLUS, CAL_PLUS, LIST_PLUS, ALERT, ALERT_CIRCLE, INBOX, LOCK, CAL_X, ZOOM_IN, ZOOM_OUT }

    private final Name name;
    private final int size;
    private final Color color;     // null = use the component's foreground
    private final float stroke;

    private Icons(Name name, int size, Color color, float stroke) {
        this.name = name; this.size = size; this.color = color; this.stroke = stroke;
    }

    static Icons of(Name n, int size)                 { return new Icons(n, size, null, 2f); }
    static Icons of(Name n, int size, Color c)        { return new Icons(n, size, c, 2f); }
    static Icons of(Name n, int size, Color c, float w) { return new Icons(n, size, c, w); }

    @Override public int getIconWidth()  { return size; }
    @Override public int getIconHeight() { return size; }

    @Override
    public void paintIcon(Component c, Graphics g0, int x, int y) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        g.scale(size / 24.0, size / 24.0);
        Color col = color != null ? color : (c != null ? c.getForeground() : Color.DARK_GRAY);
        if (c != null && !c.isEnabled() && color == null) col = UiKit.TEXT2;
        g.setColor(col);
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        draw(g);
        g.dispose();
    }

    private static void line(Graphics2D g, double x1, double y1, double x2, double y2) { g.draw(new Line2D.Double(x1, y1, x2, y2)); }
    private static void rect(Graphics2D g, double x, double y, double w, double h, double r) { g.draw(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2)); }
    private static void circle(Graphics2D g, double cx, double cy, double r) { g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r)); }
    private static void arc(Graphics2D g, double cx, double cy, double r, double start, double extent) {
        g.draw(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, start, extent, Arc2D.OPEN));
    }
    private static void poly(Graphics2D g, double... p) {
        Path2D path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        g.draw(path);
    }
    private static void person(Graphics2D g) {          // head and shoulders, left part of the users icons
        circle(g, 9, 7, 4);
        Path2D p = new Path2D.Double();
        p.moveTo(2, 21); p.lineTo(2, 19); p.curveTo(2, 16.8, 3.8, 15, 6, 15); p.lineTo(12, 15);
        p.curveTo(14.2, 15, 16, 16.8, 16, 19); p.lineTo(16, 21);
        g.draw(p);
    }
    private static void calendar(Graphics2D g) {
        rect(g, 3, 4, 18, 18, 2); line(g, 16, 2, 16, 6); line(g, 8, 2, 8, 6); line(g, 3, 10, 21, 10);
    }

    private void draw(Graphics2D g) {
        switch (name) {
            case DASH:
                rect(g, 3, 3, 7, 9, 1); rect(g, 14, 3, 7, 5, 1); rect(g, 14, 12, 7, 9, 1); rect(g, 3, 16, 7, 5, 1); break;
            case USERS:
                person(g); arc(g, 16, 7.4, 3.9, -80, 160);
                Path2D u = new Path2D.Double(); u.moveTo(22, 21); u.lineTo(22, 19); u.curveTo(22, 17.2, 20.8, 15.6, 19, 15.1); g.draw(u); break;
            case CALENDAR: calendar(g); break;
            case QUEUE:
                line(g, 10, 6, 21, 6); line(g, 10, 12, 21, 12); line(g, 10, 18, 21, 18);
                poly(g, 4, 6, 5, 6, 5, 10); line(g, 4, 10, 6, 10);
                Path2D q = new Path2D.Double(); q.moveTo(4, 15); q.curveTo(5, 13.6, 6.5, 14.2, 6, 15.6); q.lineTo(4, 18); q.lineTo(6, 18); g.draw(q); break;
            case STETH:
                Path2D s = new Path2D.Double(); s.moveTo(6, 3); s.lineTo(6, 9); s.curveTo(6, 15.7, 16, 15.7, 16, 9); s.lineTo(16, 3); g.draw(s);
                Path2D s2 = new Path2D.Double(); s2.moveTo(11, 14); s2.lineTo(11, 16); s2.curveTo(11, 22.7, 21, 22.7, 21, 16); s2.lineTo(21, 13); g.draw(s2);
                circle(g, 21, 11, 2); break;
            case UNDO:
                poly(g, 3, 7, 3, 13, 9, 13);
                Path2D un = new Path2D.Double(); un.moveTo(21, 17); un.curveTo(19.5, 10, 11, 6.5, 6, 10.3); un.lineTo(3, 13); g.draw(un); break;
            case TREE:
                rect(g, 9, 2, 6, 5, 1); rect(g, 2, 17, 6, 5, 1); rect(g, 16, 17, 6, 5, 1);
                line(g, 12, 7, 12, 12); poly(g, 5, 17, 5, 12, 19, 12, 19, 17); break;
            case PLUS: line(g, 12, 5, 12, 19); line(g, 5, 12, 19, 12); break;
            case CHECK: poly(g, 20, 6, 9, 17, 4, 12); break;
            case X: line(g, 18, 6, 6, 18); line(g, 6, 6, 18, 18); break;
            case CLOCK: circle(g, 12, 12, 10); poly(g, 12, 6, 12, 12, 16, 14); break;
            case SEARCH: circle(g, 11, 11, 7); line(g, 21, 21, 16.7, 16.7); break;
            case ZOOM_IN:  circle(g, 11, 11, 7); line(g, 21, 21, 16.7, 16.7); line(g, 8, 11, 14, 11); line(g, 11, 8, 11, 14); break;
            case ZOOM_OUT: circle(g, 11, 11, 7); line(g, 21, 21, 16.7, 16.7); line(g, 8, 11, 14, 11); break;
            case TRASH:
                line(g, 3, 6, 21, 6); poly(g, 8, 6, 8, 4, 16, 4, 16, 6); poly(g, 19, 6, 18, 20, 6, 20, 5, 6); break;
            case ARROW: line(g, 5, 12, 19, 12); poly(g, 13, 6, 19, 12, 13, 18); break;
            case EDIT:
                line(g, 12, 20, 21, 20);
                Path2D e = new Path2D.Double(); e.moveTo(16.5, 3.5); e.curveTo(17.3, 2.7, 18.7, 2.7, 19.5, 3.5); e.curveTo(20.3, 4.3, 20.3, 5.7, 19.5, 6.5);
                e.lineTo(7, 19); e.lineTo(3, 20); e.lineTo(4, 16); e.closePath(); g.draw(e); break;
            case USER_PLUS: person(g); line(g, 19, 8, 19, 14); line(g, 16, 11, 22, 11); break;
            case CAL_PLUS: calendar(g); line(g, 12, 13.5, 12, 19); line(g, 9.3, 16.3, 14.7, 16.3); break;
            case CAL_X: calendar(g); line(g, 10, 14, 14, 18); line(g, 14, 14, 10, 18); break;
            case LIST_PLUS: line(g, 3, 6, 16, 6); line(g, 3, 12, 11, 12); line(g, 3, 18, 16, 18); line(g, 18, 9, 18, 15); line(g, 15, 12, 21, 12); break;
            case ALERT:
                Path2D a = new Path2D.Double(); a.moveTo(10.3, 3.9); a.lineTo(1.8, 18); a.curveTo(1.1, 19.4, 2, 21, 3.5, 21); a.lineTo(20.5, 21);
                a.curveTo(22, 21, 22.9, 19.4, 22.2, 18); a.lineTo(13.7, 3.9); a.curveTo(12.9, 2.6, 11.1, 2.6, 10.3, 3.9); g.draw(a);
                line(g, 12, 9, 12, 13); line(g, 12, 17, 12.01, 17); break;
            case ALERT_CIRCLE: circle(g, 12, 12, 10); line(g, 12, 8, 12, 12); line(g, 12, 16, 12.01, 16); break;
            case INBOX:
                poly(g, 22, 12, 16, 12, 14, 15, 10, 15, 8, 12, 2, 12);
                Path2D ib = new Path2D.Double(); ib.moveTo(5.5, 5); ib.lineTo(2, 12); ib.lineTo(2, 18); ib.curveTo(2, 19.1, 2.9, 20, 4, 20); ib.lineTo(20, 20);
                ib.curveTo(21.1, 20, 22, 19.1, 22, 18); ib.lineTo(22, 12); ib.lineTo(18.5, 5); ib.curveTo(18.1, 4.4, 17.5, 4, 16.8, 4); ib.lineTo(7.2, 4);
                ib.curveTo(6.5, 4, 5.9, 4.4, 5.5, 5); g.draw(ib); break;
            case LOCK:
                rect(g, 4, 11, 16, 10, 2);
                Path2D l = new Path2D.Double(); l.moveTo(8, 11); l.lineTo(8, 7); l.curveTo(8, 1.7, 16, 1.7, 16, 7); l.lineTo(16, 11); g.draw(l); break;
            default: break;
        }
    }
}
