import javax.swing.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.event.*;

/**
 * TransformVisualizer.java
 * Single-file demo untuk Transformasi Linear: Translasi, Rotasi, Scaling
 * Jalankan di NetBeans / javac lalu java.
 */
public class TransformVisualizer {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new TransformFrame().setVisible(true);
        });
    }
}

class TransformFrame extends JFrame {
    TransformPanel canvas;
    // Controls
    JSlider dxSlider, dySlider, rotateSlider, sxSlider, sySlider;
    JTextField dxField, dyField, rotateField, sxField, syField;
    JButton applyBtn, resetBtn, animateBtn;

    public TransformFrame() {
        setTitle("Transformasi Linear - Visualizer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);

        canvas = new TransformPanel();
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(canvas, BorderLayout.CENTER);
        getContentPane().add(buildControlPanel(), BorderLayout.EAST);
    }

    private JPanel buildControlPanel() {
        JPanel p = new JPanel();
        p.setPreferredSize(new Dimension(300, 0));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        p.add(new JLabel("Translasi (dx, dy)"));
        dxSlider = new JSlider(-300, 300, 0);
        dySlider = new JSlider(-300, 300, 0);
        dxField = new JTextField("0", 6);
        dyField = new JTextField("0", 6);
        syncSliderField(dxSlider, dxField);
        syncSliderField(dySlider, dyField);
        p.add(makeLabeledRow("dx:", dxSlider, dxField));
        p.add(makeLabeledRow("dy:", dySlider, dyField));

        p.add(Box.createVerticalStrut(8));
        p.add(new JLabel("Rotasi (derajat)"));
        rotateSlider = new JSlider(-360, 360, 0);
        rotateField = new JTextField("0", 6);
        syncSliderField(rotateSlider, rotateField);
        p.add(makeLabeledRow("θ:", rotateSlider, rotateField));

        p.add(Box.createVerticalStrut(8));
        p.add(new JLabel("Scaling (sx, sy)"));
        sxSlider = new JSlider(1, 400, 100);
        sySlider = new JSlider(1, 400, 100);
        sxField = new JTextField("1.0", 6);
        syField = new JTextField("1.0", 6);
        syncScaleSliderField(sxSlider, sxField);
        syncScaleSliderField(sySlider, syField);
        p.add(makeLabeledRow("sx:", sxSlider, sxField));
        p.add(makeLabeledRow("sy:", sySlider, syField));

        p.add(Box.createVerticalStrut(12));
        applyBtn = new JButton("Terapkan Sekali");
        resetBtn = new JButton("Reset");
        animateBtn = new JButton("Animasi Transformasi");
        applyBtn.addActionListener(e -> applyTransform());
        resetBtn.addActionListener(e -> {
            resetControls();
            canvas.resetTransform();
        });
        animateBtn.addActionListener(e -> {
            double dx = parseDouble(dxField.getText(), 0);
            double dy = parseDouble(dyField.getText(), 0);
            double thetaDeg = parseDouble(rotateField.getText(), 0);
            double sx = parseDouble(sxField.getText(), 1);
            double sy = parseDouble(syField.getText(), 1);
            canvas.animateTo(dx, dy, Math.toRadians(thetaDeg), sx, sy);
        });

        JPanel btnRow = new JPanel(new GridLayout(3,1,5,5));
        btnRow.add(applyBtn);
        btnRow.add(animateBtn);
        btnRow.add(resetBtn);
        p.add(btnRow);

        p.add(Box.createVerticalGlue());
        p.add(new JLabel("Petunjuk: ubah nilai, lalu klik Terapkan"));
        return p;
    }

    private void applyTransform() {
        double dx = parseDouble(dxField.getText(), 0);
        double dy = parseDouble(dyField.getText(), 0);
        double thetaDeg = parseDouble(rotateField.getText(), 0);
        double sx = parseDouble(sxField.getText(), 1);
        double sy = parseDouble(syField.getText(), 1);

        canvas.doTransform(dx, dy, Math.toRadians(thetaDeg), sx, sy);
    }

    private void resetControls() {
        dxSlider.setValue(0);
        dySlider.setValue(0);
        rotateSlider.setValue(0);
        sxSlider.setValue(100);
        sySlider.setValue(100);

        dxField.setText("0");
        dyField.setText("0");
        rotateField.setText("0");
        sxField.setText("1.0");
        syField.setText("1.0");
    }

    private JPanel makeLabeledRow(String label, JComponent slider, JTextField field) {
        JPanel row = new JPanel();
        row.setLayout(new BorderLayout(5,5));
        row.add(new JLabel(label), BorderLayout.WEST);
        row.add(slider, BorderLayout.CENTER);
        row.add(field, BorderLayout.EAST);
        return row;
    }

    private void syncSliderField(JSlider slider, JTextField field) {
        slider.addChangeListener(e -> field.setText(String.valueOf(slider.getValue())));
        field.addActionListener(e -> {
            try {
                int v = Integer.parseInt(field.getText().trim());
                slider.setValue(v);
            } catch (NumberFormatException ex) { /* ignore */ }
        });
    }

    private void syncScaleSliderField(JSlider slider, JTextField field) {
        slider.addChangeListener(e -> {
            double v = slider.getValue() / 100.0;
            field.setText(String.format("%.2f", v));
        });
        field.addActionListener(e -> {
            try {
                double d = Double.parseDouble(field.getText().trim());
                slider.setValue((int)Math.round(d * 100));
            } catch (NumberFormatException ex) { /* ignore */ }
        });
    }

    private double parseDouble(String s, double def) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return def; }
    }
}

class TransformPanel extends JPanel {
    private Shape originalShape;
    private AffineTransform currentTransform = new AffineTransform();

    private Timer animTimer;
    private AffineTransform animStart = new AffineTransform();
    private AffineTransform animTarget = new AffineTransform();
    private int animSteps = 40;
    private int animCur = 0;

    public TransformPanel() {
        setBackground(Color.WHITE);
        Ellipse2D.Double circle = new Ellipse2D.Double(100-30, 0-30, 60, 60);
        originalShape = circle;

        animTimer = new Timer(12, e -> stepAnimation());
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        g2.translate(w/2, h/2);

        // draw axes
        g2.setColor(Color.LIGHT_GRAY);
        g2.drawLine(-w/2, 0, w/2, 0);
        g2.drawLine(0, -h/2, 0, h/2);

        // original shape
        g2.setColor(new Color(0, 120, 215, 120));
        g2.fill(originalShape);
        g2.setColor(new Color(0, 120, 215));
        g2.draw(originalShape);

        // origin marker
        g2.setColor(Color.BLACK);
        g2.fill(new Rectangle2D.Double(-2, -2, 4, 4));

        // transformed shape
        g2.setColor(new Color(200, 30, 30, 120));
        Shape transformed = currentTransform.createTransformedShape(originalShape);
        g2.fill(transformed);
        g2.setColor(new Color(200, 30, 30));
        g2.draw(transformed);

        g2.dispose();
    }

    public void doTransform(double dx, double dy, double thetaRad, double sx, double sy) {
        AffineTransform t = new AffineTransform();
        t.translate(dx, dy);
        t.rotate(thetaRad);
        t.scale(sx, sy);

        currentTransform = t;  // replace, bukan concatenate, agar hasil langsung sesuai input
        repaint();
    }

    public void resetTransform() {
        currentTransform = new AffineTransform();
        repaint();
    }

    public void animateTo(double dx, double dy, double thetaRad, double sx, double sy) {
        animStart = new AffineTransform(currentTransform);
        AffineTransform t = new AffineTransform();
        t.translate(dx, dy);
        t.rotate(thetaRad);
        t.scale(sx, sy);
        animTarget = t;
        animCur = 0;
        animSteps = 60;  // lebih halus
        animTimer.start();
    }

    private void stepAnimation() {
        animCur++;
        if (animCur > animSteps) {
            animTimer.stop();
            currentTransform = new AffineTransform(animTarget);
            repaint();
            return;
        }
        double t = animCur / (double) animSteps;
        // Linear interpolation of matrix entries (sederhana, cukup untuk demo)
        double[] start = new double[6];
        double[] end = new double[6];
        double[] now = new double[6];
        animStart.getMatrix(start);
        animTarget.getMatrix(end);
        for (int i = 0; i < 6; i++) {
            now[i] = start[i] + (end[i] - start[i]) * t;
        }
        currentTransform = new AffineTransform(now);
        repaint();
    }
}
