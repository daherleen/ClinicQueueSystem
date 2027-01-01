package clinicqueuesystem.ui;

import clinicqueuesystem.errors.ClinicException;
import clinicqueuesystem.service.ClinicSystem;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Main window: grouped navigation on the left and one screen at a time on the right. */
public class ClinicApp extends JFrame {

    /** A screen that redraws itself from the current data. */
    interface Screen {
        void refresh();
        default void focusFirst() { }
    }

    /** An action triggered by a button; it may throw a ClinicException. Returns the success message. */
    interface UiAction { String run(); }

    /** Lets a screen show an error next to a field instead of a toast; returns true if it handled it. */
    interface ErrorHandler { boolean handle(ClinicException e); }

    static final String DASHBOARD = "Dashboard", PATIENTS = "Patient Management", APPOINTMENTS = "Appointments",
            QUEUE = "Patient Queue", CONSULTATION = "Consultation", HISTORY = "Action History & Undo",
            VISUALIZER = "Algorithm Visualizer";

    private final ClinicSystem system;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, Screen> screens = new LinkedHashMap<>();
    private final Map<String, NavItem> nav = new LinkedHashMap<>();
    private String currentScreen = DASHBOARD;
    private final JLabel dataStatus = UiKit.text("In memory \u00b7 cleared on exit", UiKit.SMALL, UiKit.SIDEBAR_MUTED);

    public ClinicApp() { this(new ClinicSystem()); }

    /** Opens the GUI on a given clinic; testing can pass one that runs on a simulated clock. */
    public ClinicApp(ClinicSystem system) {
        super("Clinic Appointment and Patient Queue System \u2013 Al-Hussein Hospital");
        this.system = system;
        Widgets.now = system::now;
        setDefaultCloseOperation(EXIT_ON_CLOSE);     // data lives in memory only, as the assignment brief requires
        setMinimumSize(new Dimension(1180, 760));
        setPreferredSize(new Dimension(1440, 900));

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(UiKit.SIDEBAR);
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 12, 22, 12));
        sidebar.setPreferredSize(new Dimension(248, 0));
        sidebar.add(brand());
        sidebar.add(Box.createVerticalStrut(24));

        section(sidebar, "Overview");
        addScreen(sidebar, DASHBOARD, Icons.Name.DASH, new DashboardPanel(this, system));
        sidebar.add(Box.createVerticalStrut(18));
        section(sidebar, "Clinic management");
        addScreen(sidebar, PATIENTS, Icons.Name.USERS, new PatientPanel(this, system));
        addScreen(sidebar, APPOINTMENTS, Icons.Name.CALENDAR, new AppointmentPanel(this, system));
        addScreen(sidebar, QUEUE, Icons.Name.QUEUE, new QueuePanel(this, system));
        addScreen(sidebar, CONSULTATION, Icons.Name.STETH, new ConsultationPanel(this, system));
        addScreen(sidebar, HISTORY, Icons.Name.UNDO, new HistoryPanel(this, system));
        sidebar.add(Box.createVerticalStrut(18));
        section(sidebar, "Developer tools");
        addScreen(sidebar, VISUALIZER, Icons.Name.TREE, new VisualizerPanel(this, system));
        sidebar.add(Box.createVerticalGlue());
        dataStatus.setAlignmentX(0);
        dataStatus.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        dataStatus.setIconTextGap(8);
        dataStatus.setIcon(dot(new Color(0x4ADE80)));
        dataStatus.setToolTipText("All records are kept in memory while the program runs; closing it clears them");
        sidebar.add(dataStatus);

        getContentPane().add(sidebar, BorderLayout.WEST);
        getContentPane().add(content, BorderLayout.CENTER);
        show(DASHBOARD);
        pack();
        setLocationRelativeTo(null);
        new javax.swing.Timer(15_000, e -> refreshCurrent()).start();   // keeps waiting and consultation times current
    }

    private static javax.swing.Icon dot(Color c) {
        return new javax.swing.Icon() {
            @Override public void paintIcon(java.awt.Component comp, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                UiKit.smooth(g);
                g.setColor(c);
                g.fillOval(x, y + 1, 8, 8);
                g.dispose();
            }
            @Override public int getIconWidth() { return 8; }
            @Override public int getIconHeight() { return 10; }
        };
    }

    private JComponent brand() {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setAlignmentX(0);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JLabel logo = new JLabel(Icons.of(Icons.Name.PLUS, 20, Color.WHITE, 2.4f)) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                UiKit.smooth(g);
                g.setColor(UiKit.ACTIVE);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g.dispose();
                super.paintComponent(g0);
            }
        };
        logo.setHorizontalAlignment(JLabel.CENTER);
        logo.setPreferredSize(new Dimension(38, 38));
        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        names.add(UiKit.text("Internal Medicine", UiKit.semibold(14), Color.WHITE));
        names.add(UiKit.text("Al-Hussein Hospital \u00b7 KHMC", UiKit.SMALL, UiKit.SIDEBAR_MUTED));
        p.add(logo, BorderLayout.WEST);
        p.add(names, BorderLayout.CENTER);
        p.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        return p;
    }

    private void section(JPanel sidebar, String title) {
        JLabel l = UiKit.text(title.toUpperCase(), UiKit.CAPTION, UiKit.SIDEBAR_MUTED);
        l.setBorder(BorderFactory.createEmptyBorder(0, 12, 6, 0));
        l.setAlignmentX(0);
        sidebar.add(l);
    }

    private void addScreen(JPanel sidebar, String name, Icons.Name icon, JPanel screen) {
        content.add(screen, name);
        screens.put(name, (Screen) screen);
        NavItem item = new NavItem(name, icon);
        nav.put(name, item);
        sidebar.add(item);
        sidebar.add(Box.createVerticalStrut(2));
    }

    /** One navigation entry: icon and label, hover and active states. */
    private class NavItem extends JLabel {
        boolean active, hover;
        NavItem(String name, Icons.Name icon) {
            super(name, Icons.of(icon, 20), LEFT);
            setFont(UiKit.semibold(13.5f));
            setForeground(UiKit.SIDEBAR_TEXT);
            setIconTextGap(11);
            setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
            setAlignmentX(0);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(true);
            getAccessibleContext().setAccessibleName(name);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { ClinicApp.this.show(name); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
            addKeyListener(new java.awt.event.KeyAdapter() {
                @Override public void keyPressed(java.awt.event.KeyEvent e) {
                    if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER || e.getKeyCode() == java.awt.event.KeyEvent.VK_SPACE) ClinicApp.this.show(name);
                }
            });
        }
        void setActive(boolean a) { active = a; setForeground(a ? Color.WHITE : UiKit.SIDEBAR_TEXT); repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            if (active || hover) {
                Graphics2D g = (Graphics2D) g0.create();
                UiKit.smooth(g);
                g.setColor(active ? UiKit.ACTIVE : UiKit.SIDEBAR_HOVER);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g.dispose();
            }
            super.paintComponent(g0);
        }
    }

    void show(String name) {
        currentScreen = name;
        cards.show(content, name);
        for (Map.Entry<String, NavItem> e : nav.entrySet()) e.getValue().setActive(e.getKey().equals(name));
        refreshAll();
    }

    /** Opens a screen and puts the cursor in its first field (quick actions on the dashboard). */
    void open(String name) {
        show(name);
        SwingUtilities.invokeLater(() -> screens.get(name).focusFirst());
    }

    public ClinicSystem system() { return system; }

    /** Redraws every screen (used by the simulated-time tool when the time is moved). */
    public void refreshScreens() { refreshAll(); }

    void refreshAll() { for (Screen s : screens.values()) s.refresh(); }

    void refreshCurrent() { Screen s = screens.get(currentScreen); if (s != null) s.refresh(); }

    void toast(String message, boolean ok) { Feedback.toast(getRootPane(), message, ok); }

    void perform(UiAction action) { perform(action, null); }

    /**
     * Runs a button action. A rule error is shown next to the field or as a red toast and nothing changes;
     * otherwise every screen is redrawn and the result is shown as a toast.
     */
    void perform(UiAction action, ErrorHandler onError) {
        String message;
        try {
            message = action.run();
        } catch (ClinicException ex) {
            if (onError == null || !onError.handle(ex)) toast(ex.getMessage(), false);
            refreshAll();
            return;
        } catch (RuntimeException ex) {                         // unexpected problem: report it without closing the program
            toast("Unexpected error: " + ex.getMessage(), false);
            refreshAll();
            return;
        }
        refreshAll();
        showResult(message);
    }

    private void showResult(String message) {
        if (message == null) return;
        boolean ok = !message.startsWith("FAILURE");
        toast(message.replaceFirst("^(SUCCESS|FAILURE): ", ""), ok);
    }

    public static void launch() { launch(new ClinicSystem()); }

    /** Starts the GUI on the given clinic (the real clock in normal use). Returns nothing; the window opens on the EDT. */
    public static void launch(ClinicSystem clinic) {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) { }
        UIManager.put("ToolTip.background", UiKit.TEXT);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.font", UiKit.SMALL);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 9, 6, 9));
        UIManager.put("ComboBox.selectionBackground", UiKit.ICON_BG);
        UIManager.put("ComboBox.selectionForeground", UiKit.TEXT);
        UIManager.put("ScrollBar.width", 10);
        SwingUtilities.invokeLater(() -> {
            ClinicApp app = new ClinicApp(clinic);
            app.setVisible(true);
        });
    }

    public static void main(String[] args) { launch(); }
}
