package clinicqueuesystem.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.Timer;

/** Toast notifications and confirmation dialogs in the shared style. */
final class Feedback {

    private Feedback() { }

    /** Transparent corners where the system supports it, so the card's rounded edges show; otherwise a plain window. */
    private static void rounded(JDialog d) {
        java.awt.GraphicsDevice gd = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        if (gd.isWindowTranslucencySupported(java.awt.GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT))
            d.setBackground(new Color(0, 0, 0, 0));
    }

    private static JPanel current;
    private static Timer timer;

    /** Shows a short message in the bottom-right corner of the window for a few seconds. */
    static void toast(JRootPane root, String message, boolean ok) {
        JLayeredPane layers = root.getLayeredPane();
        if (current != null) { layers.remove(current); if (timer != null) timer.stop(); }
        Color fg = ok ? UiKit.SUCCESS : UiKit.URGENT, bg = ok ? UiKit.SUCCESS_BG : UiKit.URGENT_BG;

        UiKit.Card box = new UiKit.Card(new BorderLayout(10, 0), Color.WHITE, UiKit.BORDER, null, 12) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                UiKit.smooth(g);
                for (int i = 6; i > 0; i--) {                       // soft shadow
                    g.setColor(new Color(27, 48, 42, 4));
                    g.fillRoundRect(6 - i, 8 - i, getWidth() - 12 + 2 * i, getHeight() - 12 + 2 * i, 24, 24);
                }
                g.dispose();
                super.paintComponent(g0);
            }
        };
        box.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 8));
        JLabel icon = new JLabel(Icons.of(ok ? Icons.Name.CHECK : Icons.Name.ALERT_CIRCLE, 16, fg, 2.4f)) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                UiKit.smooth(g);
                g.setColor(bg);
                g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g.dispose();
                super.paintComponent(g0);
            }
        };
        icon.setPreferredSize(new Dimension(28, 28));
        icon.setHorizontalAlignment(JLabel.CENTER);
        JLabel text = UiKit.text(message, UiKit.BASE, UiKit.TEXT);
        int maxW = Math.max(280, Math.min(680, root.getWidth() - 160));   // long messages wrap instead of running off screen
        if (text.getPreferredSize().width > maxW) {
            text.setText("<html>" + UiKit.escape(message) + "</html>");
            Object view = text.getClientProperty(javax.swing.plaf.basic.BasicHTML.propertyKey);
            if (view instanceof javax.swing.text.View) {
                javax.swing.text.View v = (javax.swing.text.View) view;
                v.setSize(maxW, 0);
                text.setPreferredSize(new Dimension(maxW, (int) Math.ceil(v.getPreferredSpan(javax.swing.text.View.Y_AXIS)) + 6));
            }
        }
        UiKit.Btn close = new UiKit.Btn("", Icons.Name.X, UiKit.Style.SECONDARY, true) {
            @Override protected void paintComponent(Graphics g) { getIcon().paintIcon(this, g, 8, 8); }
        };
        close.setForeground(UiKit.TEXT2);
        close.setPreferredSize(new Dimension(32, 32));
        close.setToolTipText("Close notification");
        close.getAccessibleContext().setAccessibleName("Close notification");
        box.add(icon, BorderLayout.WEST);
        box.add(text, BorderLayout.CENTER);
        box.add(close, BorderLayout.EAST);

        layers.add(box, JLayeredPane.POPUP_LAYER);       // measure after it is on screen, so the text fits
        Dimension d = box.getPreferredSize();
        d.width += 8;
        box.setSize(d);
        box.setLocation(root.getWidth() - d.width - 28, root.getHeight() - d.height - 24);
        box.validate();
        current = box;
        Runnable hide = () -> { layers.remove(box); layers.repaint(); if (current == box) current = null; };
        close.addActionListener(e -> hide.run());
        timer = new Timer(ok ? 3500 : 5000, e -> hide.run());
        timer.setRepeats(false);
        timer.start();
        layers.revalidate();
        layers.repaint();
    }

    /** Modal confirmation in the shared style. Returns true if the person confirms. */
    static boolean confirm(JComponent owner, Icons.Name icon, String title, String body, String cancelText, String confirmText) {
        Window w = javax.swing.SwingUtilities.getWindowAncestor(owner);
        JDialog d = new JDialog(w, title, JDialog.ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);
        rounded(d);
        final boolean[] result = {false};

        UiKit.Card card = new UiKit.Card(null, Color.WHITE, UiKit.BORDER, null, 16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(24, 24, 22, 24));
        JLabel badge = new JLabel(Icons.of(icon, 22, UiKit.URGENT)) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                UiKit.smooth(g);
                g.setColor(UiKit.URGENT_BG);
                g.fillOval(0, 0, 43, 43);
                g.dispose();
                super.paintComponent(g0);
            }
        };
        badge.setHorizontalAlignment(JLabel.CENTER);
        Dimension bd = new Dimension(44, 44);
        badge.setPreferredSize(bd); badge.setMaximumSize(bd);
        JLabel t = UiKit.text(title, UiKit.semibold(18), UiKit.TEXT);
        JLabel b = UiKit.text("<html><div style='width:330px'>" + body + "</div></html>", UiKit.BASE, UiKit.TEXT2);
        UiKit.Btn cancel = UiKit.secondary(cancelText, null);
        UiKit.Btn ok = new UiKit.Btn(confirmText, null, UiKit.Style.DANGER_SOLID, false);
        cancel.addActionListener(e -> d.dispose());
        ok.addActionListener(e -> { result[0] = true; d.dispose(); });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(ok);
        for (JComponent c : new JComponent[]{badge, t, b, buttons}) c.setAlignmentX(0);
        card.add(badge); card.add(Box.createVerticalStrut(12)); card.add(t); card.add(Box.createVerticalStrut(8));
        card.add(b); card.add(Box.createVerticalStrut(18)); card.add(buttons);

        d.setContentPane(card);
        d.getRootPane().setDefaultButton(cancel);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), javax.swing.KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        d.setSize(Math.max(440, d.getWidth()), d.getHeight());
        d.setLocationRelativeTo(w);
        d.setVisible(true);
        return result[0];
    }
    /** Modal form in the shared style (edit name, reschedule). onOk returns an error message to keep it open, or null to close. */
    static void form(JComponent owner, String title, String subtitle, JComponent body, String okText, java.util.function.Supplier<String> onOk, JLabel errorLine) {
        Window w = javax.swing.SwingUtilities.getWindowAncestor(owner);
        JDialog d = new JDialog(w, title, JDialog.ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);
        rounded(d);
        UiKit.Card card = new UiKit.Card(null, Color.WHITE, UiKit.BORDER, null, 16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));
        JLabel t = UiKit.text(title, UiKit.semibold(18), UiKit.TEXT);
        JLabel s = UiKit.text(subtitle, UiKit.BASE, UiKit.TEXT2);
        UiKit.Btn cancel = UiKit.secondary("Cancel", null);
        UiKit.Btn ok = UiKit.primary(okText, Icons.Name.CHECK);
        cancel.addActionListener(e -> d.dispose());
        ok.addActionListener(e -> { if (onOk.get() == null) d.dispose(); });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(ok);
        for (JComponent c : new JComponent[]{t, s, body, buttons}) c.setAlignmentX(0);
        card.add(t); card.add(Box.createVerticalStrut(4)); card.add(s); card.add(Box.createVerticalStrut(16));
        card.add(body); card.add(Box.createVerticalStrut(14)); card.add(buttons);
        d.setContentPane(card);
        d.getRootPane().setDefaultButton(ok);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), javax.swing.KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        d.setSize(Math.max(460, d.getWidth()), d.getHeight());
        d.setLocationRelativeTo(w);
        d.setVisible(true);
    }
    /** Dialog with several choices (first = primary). Returns the chosen index, or -1 if closed. */
    static int options(java.awt.Component owner, Icons.Name icon, String title, String body, String... labels) {
        Window w = owner instanceof Window ? (Window) owner : javax.swing.SwingUtilities.getWindowAncestor(owner);
        JDialog d = new JDialog(w, title, JDialog.ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);
        rounded(d);
        final int[] result = {-1};
        UiKit.Card card = new UiKit.Card(null, Color.WHITE, UiKit.BORDER, null, 16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(24, 24, 22, 24));
        JLabel badge = new JLabel(Icons.of(icon, 22, UiKit.WARNING));
        JLabel t = UiKit.text(title, UiKit.semibold(18), UiKit.TEXT);
        JLabel b = UiKit.text("<html><div style='width:380px'>" + body + "</div></html>", UiKit.BASE, UiKit.TEXT2);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        for (int i = labels.length - 1; i >= 0; i--) {
            final int k = i;
            UiKit.Btn btn = i == 0 ? UiKit.primary(labels[i], null) : UiKit.secondary(labels[i], null);
            btn.addActionListener(e -> { result[0] = k; d.dispose(); });
            buttons.add(btn);
            if (i == 0) d.getRootPane().setDefaultButton(btn);
        }
        for (JComponent c : new JComponent[]{badge, t, b, buttons}) c.setAlignmentX(0);
        card.add(badge); card.add(Box.createVerticalStrut(10)); card.add(t); card.add(Box.createVerticalStrut(8));
        card.add(b); card.add(Box.createVerticalStrut(18)); card.add(buttons);
        d.setContentPane(card);
        d.pack();
        d.setSize(Math.max(500, d.getWidth()), d.getHeight());
        d.setLocationRelativeTo(w);
        d.setVisible(true);
        return result[0];
    }
}
