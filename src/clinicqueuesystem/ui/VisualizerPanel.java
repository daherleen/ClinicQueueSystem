package clinicqueuesystem.ui;

import clinicqueuesystem.ds.HeapOperation;
import clinicqueuesystem.ds.PatientPriorityQueue;
import clinicqueuesystem.ds.QueueEntry;
import clinicqueuesystem.service.ClinicSystem;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;

/** Developer view of the real priority queue: heap tree, HashMap index, internal array and recorded operations. */
class VisualizerPanel extends JPanel implements ClinicApp.Screen {

    private static final Color CHANGED = new Color(0xD97706);

    private final ClinicSystem system;
    private final JLabel sizeChip = UiKit.chip(UiKit.TEXT, Color.WHITE, UiKit.BORDER);
    private final JLabel capChip = UiKit.chip(UiKit.TEXT, Color.WHITE, UiKit.BORDER);
    private final JLabel validChip = UiKit.chip(UiKit.SUCCESS, UiKit.SUCCESS_BG, null);
    private final JLabel zoomLabel = UiKit.text("Fit", UiKit.SMALL, UiKit.TEXT2);
    private final Tree tree = new Tree();
    private final Cells cells = new Cells();
    private final DefaultTableModel indexModel = UiKit.model("Key (Patient ID)", "Value (heap index)");
    private final UiKit.StyledTable indexTable = new UiKit.StyledTable(indexModel);
    private final JPanel indexEmpty = UiKit.emptyState(Icons.Name.LIST_PLUS, "Index is empty", "Each queued patient gets an entry.");
    private final JPanel ops = new JPanel();
    private final JLabel previewTitle = UiKit.text(" ", UiKit.semibold(14), UiKit.TEXT);
    private final JLabel previewSteps = UiKit.text(" ", UiKit.MONO, UiKit.TEXT2);
    private final UiKit.Card previewCard;
    private UiKit.Card indexCard;
    private Set<Integer> changed = Set.of();
    private Integer current;

    VisualizerPanel(ClinicApp app, ClinicSystem system) {
        this.system = system;
        setLayout(new BorderLayout());

        UiKit.Card treeCard = new UiKit.Card(new BorderLayout(0, 10));
        treeCard.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        JPanel treeHead = new JPanel(new BorderLayout());
        treeHead.setOpaque(false);
        treeHead.add(UiKit.cardTitle("Binary min-heap", null), BorderLayout.WEST);

        UiKit.Btn out = new UiKit.Btn("", Icons.Name.ZOOM_OUT, UiKit.Style.SECONDARY, true);
        UiKit.Btn in = new UiKit.Btn("", Icons.Name.ZOOM_IN, UiKit.Style.SECONDARY, true);
        UiKit.Btn fitBtn = new UiKit.Btn("Fit", null, UiKit.Style.SECONDARY, true);
        out.setToolTipText("Zoom out"); in.setToolTipText("Zoom in"); fitBtn.setToolTipText("Fit the whole heap in the card");
        out.getAccessibleContext().setAccessibleName("Zoom out");
        in.getAccessibleContext().setAccessibleName("Zoom in");
        out.addActionListener(e -> tree.setZoom(tree.scale() / 1.25));
        in.addActionListener(e -> tree.setZoom(tree.scale() * 1.25));
        fitBtn.addActionListener(e -> tree.fitToView());
        zoomLabel.setPreferredSize(new Dimension(86, 20));
        zoomLabel.setHorizontalAlignment(JLabel.CENTER);
        treeHead.add(UiKit.flow(6, out, zoomLabel, in, fitBtn), BorderLayout.EAST);
        treeCard.add(treeHead, BorderLayout.NORTH);
        JScrollPane ts = new JScrollPane(tree);
        ts.setBorder(BorderFactory.createEmptyBorder());
        ts.setOpaque(false);
        ts.getViewport().setOpaque(false);
        ts.getViewport().addChangeListener(e -> { if (tree.fit) tree.revalidate(); });
        UiKit.styleScroll(ts);
        JPanel treeBody = new JPanel(new BorderLayout(0, 6));
        treeBody.setOpaque(false);
        treeBody.add(legend(), BorderLayout.NORTH);
        treeBody.add(ts, BorderLayout.CENTER);
        treeCard.add(treeBody, BorderLayout.CENTER);

        UiKit.Card arrayCard = new UiKit.Card(new BorderLayout(0, 10));
        arrayCard.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        arrayCard.add(UiKit.cardTitle("Internal array", "heap[ ]"), BorderLayout.NORTH);
        JScrollPane cs = new JScrollPane(cells, JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        cs.setBorder(BorderFactory.createEmptyBorder());
        cs.setOpaque(false);
        cs.getViewport().setOpaque(false);
        UiKit.styleScroll(cs);
        arrayCard.add(cs, BorderLayout.CENTER);
        arrayCard.setMinimumSize(new Dimension(0, 150));
        arrayCard.setPreferredSize(new Dimension(0, 150));

        indexCard = UiKit.tableCard(UiKit.cardTitle("HashMap index", null), null, indexTable, indexEmpty);
        indexTable.setRowHeight(36);

        UiKit.Card opsCard = new UiKit.Card(new BorderLayout(0, 8));
        opsCard.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        opsCard.add(UiKit.cardTitle("Executed operations", "newest first"), BorderLayout.NORTH);
        ops.setOpaque(false);
        ops.setLayout(new BoxLayout(ops, BoxLayout.Y_AXIS));
        JScrollPane os = new JScrollPane(ops);
        os.setBorder(BorderFactory.createEmptyBorder());
        os.setOpaque(false);
        os.getViewport().setOpaque(false);
        os.getVerticalScrollBar().setUnitIncrement(16);
        os.setPreferredSize(new Dimension(0, 120));
        os.setMinimumSize(new Dimension(0, 100));
        UiKit.styleScroll(os);
        opsCard.setMinimumSize(new Dimension(0, 160));
        opsCard.add(os, BorderLayout.CENTER);

        previewCard = new UiKit.Card(null, new Color(0xFFFBEB), new Color(0xFCD34D), null, 12);
        previewCard.setLayout(new BoxLayout(previewCard, BoxLayout.Y_AXIS));
        previewCard.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel cap = UiKit.text("PREVIEW \u00b7 NOT EXECUTED", UiKit.CAPTION, UiKit.WARNING);
        for (JComponent c : new JComponent[]{cap, previewTitle, previewSteps}) c.setAlignmentX(0);
        previewCard.add(cap);
        previewCard.add(Box.createVerticalStrut(4));
        previewCard.add(previewTitle);
        previewCard.add(Box.createVerticalStrut(4));
        previewCard.add(previewSteps);

        JPanel left = new JPanel(new GridBagLayout());   // the tree takes the spare height
        left.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.BOTH; g.weightx = 1;
        g.gridy = 0; g.weighty = 1; left.add(treeCard, g);
        g.gridy = 1; g.weighty = 0; g.insets = new Insets(16, 0, 0, 0); left.add(arrayCard, g);

        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        GridBagConstraints r = new GridBagConstraints();
        r.gridx = 0; r.fill = GridBagConstraints.BOTH; r.weightx = 1;
        r.gridy = 0; r.weighty = 0; right.add(indexCard, r);
        r.gridy = 1; r.weighty = 1; r.insets = new Insets(16, 0, 0, 0); right.add(opsCard, r);
        r.gridy = 2; r.weighty = 0; right.add(previewCard, r);

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints b = new GridBagConstraints();
        b.fill = GridBagConstraints.BOTH; b.weighty = 1;
        b.weightx = 0.64; body.add(left, b);
        b.weightx = 0.36; b.insets = new Insets(0, 16, 0, 0); body.add(right, b);
        right.setPreferredSize(new Dimension(360, 0));
        left.setPreferredSize(new Dimension(600, 0));

        add(UiKit.page(ClinicApp.VISUALIZER, UiKit.flow(8, sizeChip, capChip, validChip), body));
    }

    private static JComponent legend() {
        JPanel p = UiKit.leftFlow(12,
                dot(UiKit.URGENT, "Urgent"), dot(UiKit.REGULAR, "Regular"), dot(UiKit.CONSULT, "In consultation"), dot(CHANGED, "Changed by last operation"));
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        return p;
    }

    private static JLabel dot(Color c, String text) {
        JLabel l = UiKit.text(text, UiKit.SMALL, UiKit.TEXT2);
        l.setIcon(new javax.swing.Icon() {
            @Override public void paintIcon(java.awt.Component comp, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                UiKit.smooth(g);
                g.setColor(c);
                g.fillOval(x, y + 1, 9, 9);
                g.dispose();
            }
            @Override public int getIconWidth() { return 10; }
            @Override public int getIconHeight() { return 11; }
        });
        l.setIconTextGap(6);
        return l;
    }

    // ------------------------------------------------------------------ heap tree
    /** Heap drawn level by level. Fit mode scales it to the card; zoom and drag-to-pan help with large heaps. */
    private class Tree extends JComponent implements javax.swing.Scrollable {
        static final int NODE_W = 116, NODE_H = 50, GAP_X = 18, GAP_Y = 72, PAD = 14;
        List<QueueEntry> heap = new ArrayList<>();
        double zoom = 1;
        boolean fit = true;
        private java.awt.Point dragFrom;

        Tree() {
            java.awt.event.MouseAdapter pan = new java.awt.event.MouseAdapter() {
                @Override public void mousePressed(java.awt.event.MouseEvent e) { dragFrom = e.getLocationOnScreen(); }
                @Override public void mouseDragged(java.awt.event.MouseEvent e) {
                    if (dragFrom == null || !(getParent() instanceof javax.swing.JViewport)) return;
                    javax.swing.JViewport vp = (javax.swing.JViewport) getParent();
                    java.awt.Point now = e.getLocationOnScreen();
                    java.awt.Rectangle r = vp.getViewRect();
                    r.translate(dragFrom.x - now.x, dragFrom.y - now.y);
                    scrollRectToVisible(r);
                    dragFrom = now;
                }
                @Override public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
                    if (e.isControlDown()) setZoom(zoom * (e.getWheelRotation() < 0 ? 1.15 : 1 / 1.15));
                    else getParent().dispatchEvent(javax.swing.SwingUtilities.convertMouseEvent(Tree.this, e, getParent()));
                }
            };
            addMouseListener(pan);
            addMouseMotionListener(pan);
            addMouseWheelListener(pan);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.MOVE_CURSOR));
            setToolTipText("Drag to move \u00b7 Ctrl + mouse wheel to zoom");
        }

        int levels()   { return heap.isEmpty() ? 0 : 32 - Integer.numberOfLeadingZeros(heap.size()); }
        int logicalW() { int slots = levels() == 0 ? 1 : 1 << (levels() - 1); return Math.max(560, slots * (NODE_W + GAP_X) + PAD * 2); }
        int logicalH() { return Math.max(200, levels() * (NODE_H + GAP_Y) - GAP_Y + PAD * 2); }

        void setZoom(double z) {
            fit = false;
            zoom = Math.max(0.3, Math.min(2.0, z));
            zoomLabel.setText(Math.round(zoom * 100) + "%");
            revalidate(); repaint();
        }

        void fitToView() { fit = true; revalidate(); repaint(); }

        double scale() {
            if (!fit) return zoom;
            java.awt.Container p = getParent();
            int vw = p == null ? 600 : p.getWidth(), vh = p == null ? 300 : p.getHeight();
            if (vw <= 0 || vh <= 0) return 1;
            double z = Math.min(1.0, Math.min(vw / (double) logicalW(), vh / (double) logicalH()));
            return Math.max(0.3, z);
        }

        @Override public Dimension getPreferredSize() {
            double z = scale();
            return new Dimension((int) (logicalW() * z), (int) (logicalH() * z));
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(560, 240); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 24; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return 120; }
        @Override public boolean getScrollableTracksViewportWidth()  { return fit || getParent().getWidth() > getPreferredSize().width; }
        @Override public boolean getScrollableTracksViewportHeight() { return fit || getParent().getHeight() > getPreferredSize().height; }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            UiKit.smooth(g);
            int n = heap.size();
            if (n == 0) {
                g.setColor(UiKit.TEXT2);
                g.setFont(UiKit.BASE);
                String s = "The heap is empty. Add patients to the queue to see the tree.";
                FontMetrics fm = g.getFontMetrics();
                g.drawString(s, (getWidth() - fm.stringWidth(s)) / 2, getHeight() / 2);
                g.dispose();
                return;
            }
            double z = scale();
            if (fit) zoomLabel.setText("Fit \u00b7 " + Math.round(z * 100) + "%");
            int lw = logicalW();
            double offsetX = Math.max(0, (getWidth() - lw * z) / 2);     // centre when smaller than the view
            g.translate(offsetX, 0);
            g.scale(z, z);
            int[] x = new int[n], y = new int[n];
            for (int i = 0; i < n; i++) {
                int level = 31 - Integer.numberOfLeadingZeros(i + 1);
                int first = (1 << level) - 1, slots = 1 << level;
                double slotW = (lw - PAD * 2) / (double) slots;
                x[i] = (int) (PAD + slotW * (i - first) + slotW / 2);
                y[i] = PAD + level * (NODE_H + GAP_Y);
            }
            g.setStroke(new BasicStroke(1.6f));
            g.setColor(new Color(0xC5D3CC));
            for (int i = 1; i < n; i++) {
                int p = (i - 1) / 2;
                g.drawLine(x[p], y[p] + NODE_H, x[i], y[i]);
            }
            for (int i = 0; i < n; i++) {
                QueueEntry e = heap.get(i);
                boolean room = current != null && current == e.getPatientId();
                Color fg = room ? UiKit.CONSULT : e.isUrgent() ? UiKit.URGENT : UiKit.REGULAR;
                Color bg = room ? UiKit.CONSULT_BG : e.isUrgent() ? UiKit.URGENT_BG : UiKit.REGULAR_BG;
                int bx = x[i] - NODE_W / 2, by = y[i];
                g.setColor(Color.WHITE);
                g.fillRoundRect(bx, by, NODE_W, NODE_H, 14, 14);
                g.setColor(bg);
                g.fillRoundRect(bx, by, 6, NODE_H, 6, 6);
                g.fillRect(bx + 3, by, 3, NODE_H);
                if (changed.contains(i)) {
                    g.setColor(CHANGED);
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{5f, 4f}, 0f));
                    g.drawRoundRect(bx - 3, by - 3, NODE_W + 6, NODE_H + 6, 18, 18);
                }
                g.setStroke(new BasicStroke(1.4f));
                g.setColor(fg);
                g.drawRoundRect(bx, by, NODE_W, NODE_H, 14, 14);
                g.setFont(UiKit.semibold(14));
                g.setColor(UiKit.TEXT);
                g.drawString("P" + e.getPatientId(), bx + 14, by + 21);
                g.setFont(UiKit.SMALL);
                g.setColor(fg);
                g.drawString((e.isUrgent() ? "Urgent" : "Regular") + " \u00b7 #" + e.getArrivalOrder(), bx + 14, by + 38);
                g.setFont(UiKit.MONO.deriveFont(12f));
                g.setColor(UiKit.TEXT2);
                String idx = "[" + i + "]";
                g.drawString(idx, bx + NODE_W - 10 - g.getFontMetrics().stringWidth(idx), by + 21);
            }
            g.dispose();
        }
    }

    // ------------------------------------------------------------------ array cells
    private class Cells extends JComponent {
        List<QueueEntry> heap = new ArrayList<>();
        int capacity = 8;
        static final int W = 72, H = 56;
        Cells() { setPreferredSize(new Dimension(capacity * (W + 6), H + 20)); }
        void set(List<QueueEntry> h, int cap) {
            heap = h; capacity = cap;
            setPreferredSize(new Dimension(cap * (W + 6), H + 20));
            revalidate(); repaint();
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            UiKit.smooth(g);
            for (int i = 0; i < capacity; i++) {
                int x = i * (W + 6);
                boolean used = i < heap.size();
                QueueEntry e = used ? heap.get(i) : null;
                g.setColor(used ? Color.WHITE : UiKit.SUBTLE);
                g.fillRoundRect(x, 0, W, H, 10, 10);
                if (used && changed.contains(i)) {
                    g.setColor(CHANGED);
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{5f, 4f}, 0f));
                } else {
                    g.setColor(UiKit.BORDER);
                    g.setStroke(new BasicStroke(1f));
                }
                g.drawRoundRect(x, 0, W, H, 10, 10);
                if (used) {
                    boolean room = current != null && current == e.getPatientId();
                    g.setFont(UiKit.semibold(14));
                    g.setColor(UiKit.TEXT);
                    centre(g, "P" + e.getPatientId(), x, 24);
                    g.setFont(UiKit.SMALL);
                    g.setColor(room ? UiKit.CONSULT : e.isUrgent() ? UiKit.URGENT : UiKit.REGULAR);
                    centre(g, room ? "In room" : e.isUrgent() ? "Urgent" : "Regular", x, 42);
                } else {
                    g.setFont(UiKit.SMALL);
                    g.setColor(UiKit.TEXT2);
                    centre(g, "empty", x, 33);
                }
                g.setFont(UiKit.MONO.deriveFont(11f));
                g.setColor(UiKit.TEXT2);
                centre(g, String.valueOf(i), x, H + 15);
            }
            g.dispose();
        }
        private void centre(Graphics2D g, String s, int x, int y) {
            g.drawString(s, x + (W - g.getFontMetrics().stringWidth(s)) / 2, y);
        }
    }

    // ------------------------------------------------------------------ operation rows
    private static JComponent opRow(HeapOperation op, boolean latest) {
        JPanel row = new JPanel(new BorderLayout(10, 2));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.BORDER),
                BorderFactory.createEmptyBorder(8, 0, 8, 0)));
        Color c = op.getKind() == HeapOperation.Kind.ENQUEUE_URGENT ? UiKit.URGENT
                : op.getKind() == HeapOperation.Kind.ENQUEUE_REGULAR ? UiKit.REGULAR : UiKit.TEXT2;
        JLabel call = UiKit.text(op.getCall(), UiKit.MONO.deriveFont(java.awt.Font.BOLD, 13f), c);
        JLabel time = UiKit.text(op.getTime().toString() + (latest ? "  \u00b7 latest" : ""), UiKit.SMALL, latest ? CHANGED : UiKit.TEXT2);
        JLabel steps = UiKit.text("<html><div style='width:280px'>" + op.getSteps() + "</div></html>", UiKit.SMALL, UiKit.TEXT2);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(call, BorderLayout.WEST);
        head.add(time, BorderLayout.EAST);
        row.add(head, BorderLayout.NORTH);
        row.add(steps, BorderLayout.CENTER);
        row.setAlignmentX(0);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    @Override
    public void refresh() {
        PatientPriorityQueue q = system.queueAdt();
        List<QueueEntry> heap = system.heapArray();
        QueueEntry cur = system.currentPatient();
        current = cur == null ? null : cur.getPatientId();
        changed = q.lastChanged();

        sizeChip.setText("<html>size <b>" + q.size() + "</b></html>");
        capChip.setText("<html>capacity <b>" + q.capacity() + "</b></html>");
        boolean ok = q.isConsistent();
        validChip.setText(ok ? "isConsistent() \u00b7 true" : "isConsistent() \u00b7 false");
        validChip.setForeground(ok ? UiKit.SUCCESS : UiKit.URGENT);
        validChip.setIcon(Icons.of(ok ? Icons.Name.CHECK : Icons.Name.ALERT_CIRCLE, 14, ok ? UiKit.SUCCESS : UiKit.URGENT, 2.4f));

        tree.heap = heap;
        tree.repaint();
        cells.set(heap, q.capacity());

        indexModel.setRowCount(0);
        List<QueueEntry> byId = new ArrayList<>(heap);
        byId.sort((a, b) -> Integer.compare(a.getPatientId(), b.getPatientId()));
        for (QueueEntry e : byId)
            indexModel.addRow(new Object[]{new UiKit.Strong(String.valueOf(e.getPatientId())), "[" + system.heapPosition(e.getPatientId()) + "]"});

        int rows = heap.isEmpty() ? 4 : Math.max(2, Math.min(5, heap.size()));
        Dimension idx = new Dimension(0, 64 + 40 + rows * 36 + 2);
        indexCard.setPreferredSize(idx);
        indexCard.setMinimumSize(idx);
        indexCard.revalidate();

        UiKit.showEmpty(indexEmpty, heap.isEmpty());

        ops.removeAll();
        List<HeapOperation> trace = q.trace();
        if (trace.isEmpty()) ops.add(UiKit.text("No operations yet.", UiKit.BASE, UiKit.TEXT2));
        for (int i = 0; i < trace.size(); i++) ops.add(opRow(trace.get(i), i == 0));
        ops.revalidate();
        ops.repaint();

        String preview = system.previewCompleteConsultation();
        previewCard.setVisible(preview != null);
        if (preview != null) {
            previewTitle.setText("Complete consultation \u2192 remove(P" + current + ")");
            previewSteps.setText("<html><div style='width:300px'>" + preview + "</div></html>");
        }
    }
}
