package clinicqueuesystem.ui;

import clinicqueuesystem.service.ClinicSystem;
import clinicqueuesystem.testing.TestClock;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/**
 * Evidence capture for Activity 3 (testing tool only; never used when the program is run normally).
 * Runs the real GUI on a fixed TestClock,
 * walks through the six-patient scenario, and saves each screen as a PNG.
 */
public class EvidenceShots {

    static ClinicApp app;
    static ClinicSystem s;
    static TestClock clock;
    static File dir;

    static final LocalDate SAT = LocalDate.of(2027, 1, 2), SUN = SAT.plusDays(1), MON = SUN.plusDays(1);

    public static void main(String[] args) throws Exception {
        dir = new File(args[0]);
        dir.mkdirs();
        clock = new TestClock(SAT.atTime(10, 0));
        s = new ClinicSystem(clock);
        SwingUtilities.invokeAndWait(() -> {
            app = new ClinicApp(s);
            app.setSize(1440, 900);
            app.addNotify();
            app.validate();
        });

        // Saturday: registration and bookings
        run(() -> {
            String[] n = {"Ahmad Khalil", "Sara Haddad", "Omar Nasser", "Lina Saleh", "Yousef Odeh", "Rania Fares"};
            for (int i = 0; i < 6; i++) s.registerPatient(101 + i, n[i]);
            s.bookAppointment(102, SUN, LocalTime.of(9, 0));     // A01
            s.bookAppointment(104, SUN, LocalTime.of(9, 15));    // A02
            s.bookAppointment(106, SUN, LocalTime.of(10, 0));    // A03
            s.bookAppointment(101, MON, LocalTime.of(8, 30));    // A04
            s.rescheduleAppointment(3, SUN, LocalTime.of(8, 45)); // A03 moves earlier
            s.bookAppointment(103, MON, LocalTime.of(9, 0));     // A05
            s.cancelAppointment(5);
        });
        shot(ClinicApp.APPOINTMENTS, "E01_Appointments_DailyNumbers");

        // Sunday: arrivals
        at(SUN, 8, 5);  run(() -> s.addToQueue(101, 2));
        at(SUN, 8, 10); run(() -> s.addToQueue(102, 2));
        at(SUN, 8, 15); run(() -> s.addToQueue(103, 1));
        at(SUN, 8, 16); click(ConsultationPanel.class, "call");         // P103 to the doctor
        at(SUN, 8, 20); run(() -> s.addToQueue(104, 2));
        at(SUN, 8, 25); run(() -> s.addToQueue(105, 1));
        at(SUN, 8, 30); run(() -> s.addToQueue(106, 1));
        at(SUN, 8, 31);
        shot(ClinicApp.QUEUE, "E02_Queue_UrgentFirst_PatientInRoom");
        shot(ClinicApp.VISUALIZER, "E03_Visualizer_SiftUp_P106");
        shot(ClinicApp.DASHBOARD, "E04_Dashboard");
        run(() -> { app.show(ClinicApp.QUEUE); clearToasts(); QueuePanel q = find(QueuePanel.class); set(q, "findBox", "104"); call(q, "find"); });
        save("E05_Queue_Search_P104");

        at(SUN, 8, 35); click(ConsultationPanel.class, "complete");     // remove P103 by ID
        shot(ClinicApp.VISUALIZER, "E06_Visualizer_Remove_P103_SiftDown");
        at(SUN, 8, 36); click(ConsultationPanel.class, "call");         // P105
        at(SUN, 8, 40);
        shot(ClinicApp.CONSULTATION, "E07_Consultation_Current_Next");
        run(() -> s.leaveQueue(104));                                   // leaves from the middle of the heap
        shot(ClinicApp.VISUALIZER, "E08_Visualizer_Remove_P104_Leave");

        at(SUN, 8, 50); click(ConsultationPanel.class, "complete");     // P105
        at(SUN, 8, 51); click(ConsultationPanel.class, "call");         // P106
        at(SUN, 9, 5);  click(ConsultationPanel.class, "complete");
        at(SUN, 9, 6);  click(ConsultationPanel.class, "call");         // P101
        at(SUN, 9, 20); click(ConsultationPanel.class, "complete");
        at(SUN, 9, 21); click(ConsultationPanel.class, "call");         // P102 (linked to A01)
        at(SUN, 9, 30);
        run(() -> { app.show(ClinicApp.QUEUE); clearToasts(); segmented(QueuePanel.class).select(1); });
        save("E09_Queue_TodaysVisits");
        run(() -> segmented(QueuePanel.class).select(0));
        shot(ClinicApp.CONSULTATION, "E10_Consultation_CompletedToday");
        shot(ClinicApp.HISTORY, "E11_History_Undo");
        shot(ClinicApp.PATIENTS, "E12_Patients_VisitCount");

        // ---------------- error handling evidence
        run(() -> { app.show(ClinicApp.QUEUE); clearToasts(); QueuePanel q = find(QueuePanel.class); set(q, "idBox", "999"); call(q, "addToQueue"); });
        save("ER01_Queue_PatientNotRegistered");
        at(SUN, 9, 31); run(() -> s.addToQueue(104, 2));               // 104 is back in the queue
        run(() -> { QueuePanel q = find(QueuePanel.class); set(q, "idBox", "104"); call(q, "addToQueue"); });
        save("ER02_Queue_DuplicateEntry");
        run(() -> { QueuePanel q = find(QueuePanel.class); set(q, "idBox", "abc"); call(q, "addToQueue"); });
        save("ER03_Queue_InvalidInput");
        run(() -> { app.show(ClinicApp.PATIENTS); clearToasts(); PatientPanel p = find(PatientPanel.class); set(p, "idBox", "101"); set(p, "nameBox", "Ahmad Khalil"); call(p, "register"); });
        save("ER04_Patients_DuplicateID");
        run(() -> { PatientPanel p = find(PatientPanel.class); set(p, "idBox", "107"); set(p, "nameBox", "   "); call(p, "register"); });
        save("ER05_Patients_EmptyName");
        run(() -> { QueuePanel q = find(QueuePanel.class); set(q, "findBox", "106"); app.show(ClinicApp.QUEUE); call(q, "find"); });
        save("ER06_Queue_SearchMissing");
        run(() -> { app.show(ClinicApp.APPOINTMENTS); clearToasts(); AppointmentPanel a = find(AppointmentPanel.class);
            set(a, "patientBox", "105"); set(a, "dateBox", MON.toString()); set(a, "timeBox", "14:45"); call(a, "book"); });
        save("ER07_Booking_OutsideHours");
        run(() -> { AppointmentPanel a = find(AppointmentPanel.class);
            set(a, "dateBox", LocalDate.of(2027, 1, 8).toString()); set(a, "timeBox", "10:00"); call(a, "book"); });
        save("ER08_Booking_Friday");
        run(() -> { AppointmentPanel a = find(AppointmentPanel.class);
            set(a, "dateBox", SUN.toString()); set(a, "timeBox", "09:00"); call(a, "book"); });
        save("ER09_Booking_PastTime");

        // finish the day: empty queue, then the rules at 15:00
        at(SUN, 9, 40); click(ConsultationPanel.class, "complete");     // P102
        at(SUN, 9, 41); click(ConsultationPanel.class, "call");         // P104
        at(SUN, 9, 55); click(ConsultationPanel.class, "complete");
        at(SUN, 10, 0);
        run(() -> { try { s.callNextPatient(); } catch (RuntimeException ex) { app.toast(ex.getMessage(), false); } app.refreshScreens(); });
        shotWithToast(ClinicApp.CONSULTATION, "ER10_Consultation_EmptyQueue");
        shot(ClinicApp.QUEUE, "ER11_EndWorkDay_Before1500");
        at(SUN, 15, 0);
        run(() -> { app.show(ClinicApp.QUEUE); clearToasts(); QueuePanel q = find(QueuePanel.class); set(q, "idBox", "105"); call(q, "addToQueue"); });
        save("ER12_Queue_ReceptionClosed_1500");
        at(SUN, 15, 5);
        run(() -> { QueuePanel q = find(QueuePanel.class); set(q, "idBox", ""); set(q, "findBox", "");
            for (String m : new String[]{"idMsg", "findMsg"}) { try { java.lang.reflect.Field f = QueuePanel.class.getDeclaredField(m);
                f.setAccessible(true); UiKit.hint((javax.swing.JLabel) f.get(q), null, true); } catch (Exception e) { throw new RuntimeException(e); } }
            try { java.lang.reflect.Field f = QueuePanel.class.getDeclaredField("idBox"); f.setAccessible(true); ((UiKit.InputBox) f.get(q)).setError(false);
                  f = QueuePanel.class.getDeclaredField("findBox"); f.setAccessible(true); ((UiKit.InputBox) f.get(q)).setError(false); } catch (Exception e) { throw new RuntimeException(e); } });
        shot(ClinicApp.QUEUE, "E13_EndWorkDay_Enabled");
        run(() -> app.toast(s.endWorkDay(), true));
        shotWithToast(ClinicApp.QUEUE, "E14_EndWorkDay_Summary");

        // next working day: a new work day starts and arrival order restarts from 1
        at(MON, 8, 5);  run(() -> s.addToQueue(103, 2));
        at(MON, 8, 9);  run(() -> s.addToQueue(101, 2));               // A04 at 08:30 is linked
        at(MON, 8, 10);
        shot(ClinicApp.QUEUE, "E15_NextDay_ArrivalOrderRestarts");
        System.out.println("saved to " + dir);
        System.exit(0);
    }

    // ---------------------------------------------------------------- helpers
    interface Step { void run() throws Exception; }

    static void run(Step r) throws Exception {
        SwingUtilities.invokeAndWait(() -> { try { r.run(); } catch (Exception e) { throw new RuntimeException(e); } app.refreshScreens(); });
    }

    static void at(LocalDate d, int h, int m) { clock.set(LocalDateTime.of(d, LocalTime.of(h, m))); }

    /** Shows a screen and saves it, with no notification covering it. */
    static void shot(String screen, String name) throws Exception {
        run(() -> { app.show(screen); clearToasts(); });
        save(name);
    }

    /** Same, keeping the latest notification (used where the notification is the evidence). */
    static void shotWithToast(String screen, String name) throws Exception {
        run(() -> app.show(screen));
        save(name);
    }

    static void clearToasts() {
        javax.swing.JLayeredPane l = app.getLayeredPane();
        for (Component c : l.getComponentsInLayer(javax.swing.JLayeredPane.POPUP_LAYER)) l.remove(c);
        l.repaint();
    }

    static void save(String name) throws Exception {
        Thread.sleep(300);
        SwingUtilities.invokeAndWait(() -> {
            app.getRootPane().validate();
            // paint at the screen's own scale (e.g. 125%), so text is measured and drawn exactly as on the display
            java.awt.geom.AffineTransform t = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice().getDefaultConfiguration().getDefaultTransform();
            double sx = t.getScaleX(), sy = t.getScaleY();
            int w = app.getRootPane().getWidth(), h = app.getRootPane().getHeight();
            BufferedImage img = new BufferedImage((int) Math.ceil(w * sx), (int) Math.ceil(h * sy), BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = img.createGraphics();
            Object hints = java.awt.Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
            if (hints instanceof java.util.Map) g.addRenderingHints((java.util.Map<?, ?>) hints);
            g.scale(sx, sy);
            app.getRootPane().paint(g);
            g.dispose();
            try { ImageIO.write(img, "png", new File(dir, name + ".png")); } catch (Exception e) { throw new RuntimeException(e); }
        });
        System.out.println("saved " + name);
    }

    static void click(Class<?> panel, String field) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                java.lang.reflect.Field f = panel.getDeclaredField(field);
                f.setAccessible(true);
                ((javax.swing.AbstractButton) f.get(find(panel))).doClick();
            } catch (Exception e) { throw new RuntimeException(e); }
        });
    }

    static UiKit.Segmented segmented(Class<?> panel) {
        return findIn((Container) find(panel), UiKit.Segmented.class);
    }

    static <T> T find(Class<T> t) { return findIn(app.getContentPane(), t); }

    static <T> T findIn(Container c, Class<T> t) {
        for (Component k : c.getComponents()) {
            if (t.isInstance(k)) return t.cast(k);
            if (k instanceof Container) { T r = findIn((Container) k, t); if (r != null) return r; }
        }
        return null;
    }

    static void set(Object o, String field, String v) {
        try { java.lang.reflect.Field f = o.getClass().getDeclaredField(field); f.setAccessible(true); ((UiKit.InputBox) f.get(o)).setValue(v); }
        catch (Exception e) { throw new RuntimeException(field, e); }
    }

    static void call(Object o, String m) {
        try { java.lang.reflect.Method x = o.getClass().getDeclaredMethod(m); x.setAccessible(true); x.invoke(o); }
        catch (Exception e) { throw new RuntimeException(m, e); }
    }
}
