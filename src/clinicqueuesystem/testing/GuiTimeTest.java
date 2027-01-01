package clinicqueuesystem.testing;

import clinicqueuesystem.service.ClinicSystem;
import clinicqueuesystem.ui.ClinicApp;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Testing tool (not part of the clinic program): opens the normal GUI on a simulated clock, with a small window to
 * move the time, so screenshots can show 07:59, 15:00, a Friday or the next day without changing the laptop clock.
 * Run File on this class. Optional argument: start time as yyyy-MM-ddTHH:mm (default: now).
 */
public class GuiTimeTest {

    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("EEEE d MMM yyyy  HH:mm:ss", Locale.ENGLISH);
    private static final DateTimeFormatter FIELD = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static void main(String[] args) {
        LocalDateTime start = args.length > 0 ? LocalDateTime.parse(args[0]) : LocalDateTime.now();
        SimulatedClock clock = new SimulatedClock(start);
        ClinicSystem clinic = new ClinicSystem(clock);
        ClinicApp.launch(clinic);
        SwingUtilities.invokeLater(() -> controls(clock));
    }

    private static ClinicApp app() {
        for (Window w : Window.getWindows()) if (w instanceof ClinicApp) return (ClinicApp) w;
        return null;
    }

    private static void controls(SimulatedClock clock) {
        JFrame f = new JFrame("Simulated time (testing only)");
        f.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        JLabel now = new JLabel();
        now.setFont(now.getFont().deriveFont(Font.BOLD, 15f));
        JTextField field = new JTextField(14);
        Runnable refresh = () -> {
            now.setText("Clinic time: " + clock.current().format(SHOW));
            ClinicApp a = app();
            if (a != null) a.refreshScreens();
        };

        JPanel today = new JPanel(new GridLayout(1, 0, 6, 0));
        for (String t : new String[]{"07:59", "08:00", "14:30", "14:59", "15:00", "15:20"}) {
            JButton b = new JButton(t);
            b.addActionListener(e -> { clock.set(clock.current().toLocalDate().atTime(LocalTime.parse(t))); refresh.run(); });
            today.add(b);
        }
        JPanel moves = new JPanel(new GridLayout(1, 0, 6, 0));
        JButton plus15 = new JButton("+15 min");
        plus15.addActionListener(e -> { clock.plusMinutes(15); refresh.run(); });
        JButton nextDay = new JButton("Next day 08:00");
        nextDay.addActionListener(e -> { clock.set(clock.current().toLocalDate().plusDays(1).atTime(8, 0)); refresh.run(); });
        JButton friday = new JButton("Next Friday 10:00");
        friday.addActionListener(e -> {
            LocalDate d = clock.current().toLocalDate().with(TemporalAdjusters.next(DayOfWeek.FRIDAY));
            clock.set(d.atTime(10, 0));
            refresh.run();
        });
        moves.add(plus15); moves.add(nextDay); moves.add(friday);

        JPanel set = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton go = new JButton("Set");
        JLabel err = new JLabel(" ");
        go.addActionListener(e -> {
            try { clock.set(LocalDateTime.parse(field.getText().trim(), FIELD)); err.setText(" "); refresh.run(); }
            catch (RuntimeException ex) { err.setText("Use yyyy-MM-dd HH:mm"); }
        });
        field.setText(clock.current().format(FIELD));
        set.add(new JLabel("Go to:")); set.add(field); set.add(go); set.add(err);

        JPanel rows = new JPanel(new GridLayout(0, 1, 0, 8));
        rows.add(now);
        rows.add(today);
        rows.add(moves);
        rows.add(set);
        rows.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        f.add(rows, BorderLayout.CENTER);
        f.pack();
        java.awt.Rectangle screen = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        f.setLocation(screen.x + screen.width - f.getWidth() - 16, screen.y + screen.height - f.getHeight() - 16);   // bottom right
        f.setAlwaysOnTop(true);
        f.setVisible(true);
        new Timer(1000, e -> now.setText("Clinic time: " + clock.current().format(SHOW))).start();
        refresh.run();
    }
}
