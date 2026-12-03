package fr.alexandreleborgne.fire.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.WindowConstants;

import fr.alexandreleborgne.fire.core.Configuration;
import fr.alexandreleborgne.fire.core.Simulator;

/** Main window: run / reset / speed controls on top, the forest grid, and a config editor on the side. */
public class SimulationWindow extends JFrame {
    private final Path configPath;
    private final ForestView view;
    private Simulator simulator;
    private boolean computed;

    private final JButton computeButton = new JButton("Compute steps");
    private final JButton resetButton = new JButton("Reset");
    private final SpinnerNumberModel stepModel = new SpinnerNumberModel(0, 0, 0, 1);
    private final JSpinner stepField = new JSpinner(stepModel);
    private final JButton replayButton = new JButton("Replay");
    private final JButton playButton = new JButton("Play");
    private final JButton pauseButton = new JButton("Pause");
    private final JButton previousButton = new JButton("Previous");
    private final JButton nextButton = new JButton("Next");
    private final JComponent[] stepNav = { replayButton, playButton, pauseButton, previousButton, nextButton, stepField };
    /** Replays one recorded step per tick, stops at the last one. */
    private final Timer timer = new Timer(100, e -> {
        if (!moveTo(stepModel.getNextValue())) {
            play(false);
        }
    });

    private final JSpinner heightField = new JSpinner(new SpinnerNumberModel(1, 1, 10_000, 1));
    private final JSpinner widthField = new JSpinner(new SpinnerNumberModel(1, 1, 10_000, 1));
    private final JTextArea firesField = new JTextArea(4, 0);
    private final JSpinner propagationField = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 1.0, 0.01));

    public SimulationWindow(String configPath) throws IOException {
        super("Forest");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        this.configPath = Path.of(configPath);
        this.simulator = new Simulator(configPath);
        this.view = new ForestView(simulator.getForest());
        wireListeners();

        Font big = computeButton.getFont().deriveFont(28f);
        // Controls first: the steps panel sizes the step field on the styled Compute button
        JPanel controls = controlsPanel(big);
        add(view, BorderLayout.CENTER);
        add(controls, BorderLayout.NORTH);
        add(stepsPanel(big), BorderLayout.SOUTH);
        add(configPanel(big.deriveFont(24f)), BorderLayout.EAST);
        setStepNavEnabled(false);
        // Wide enough to keep all controls on one row (FlowLayout would wrap and clip them)
        setSize(Math.max(1024, controls.getPreferredSize().width), 768);
        setLocationRelativeTo(null);
    }

    private void wireListeners() {
        // Every way of moving (timer, buttons, typing a step) goes through this spinner
        stepField.addChangeListener(e -> {
            // Nothing recorded to move through (before Compute, or while Reset swaps the simulator)
            if (!computed) {
                return;
            }
            int from = simulator.getCurrentStep();
            int to = (Integer) stepField.getValue();
            simulator.getStep(to);
            view.cellsChanged(simulator.getChanges(from, to));
            updatePlayButtons();
        });
        computeButton.addActionListener(e -> compute());
        resetButton.addActionListener(e -> {
            if (applyConfig()) {
                computeButton.setEnabled(true);
            }
        });
        replayButton.addActionListener(e -> {
            stepField.setValue(0);
            play(true);
        });
        playButton.addActionListener(e -> {
            // At the end, Play starts over like Replay
            if (stepModel.getNextValue() == null) {
                stepField.setValue(0);
            }
            play(true);
        });
        pauseButton.addActionListener(e -> play(false));
        previousButton.addActionListener(e -> {
            play(false);
            moveTo(stepModel.getPreviousValue());
        });
        nextButton.addActionListener(e -> {
            play(false);
            moveTo(stepModel.getNextValue());
        });
    }

    /** Moves to {@code step}, a value of stepModel (null past either end: does nothing). @return whether it moved */
    private boolean moveTo(Object step) {
        if (step == null) {
            return false;
        }
        stepField.setValue(step);
        return true;
    }

    /** Runs the whole simulation off the event thread (a big grid takes seconds), then waits on step 0. */
    private void compute() {
        computeButton.setEnabled(false);
        // Reset would swap the simulator under the running worker
        resetButton.setEnabled(false);
        // Repaints meanwhile may show a half-computed forest
        new SwingWorker<Integer, Void>() {
            /** Returns the last step; leaves the simulator rewound on step 0, off the event thread too. */
            @Override
            protected Integer doInBackground() {
                simulator.simulate();
                int last = simulator.getCurrentStep();
                simulator.getStep(0);
                return last;
            }

            @Override
            protected void done() {
                resetButton.setEnabled(true);
                int last;
                try {
                    last = get();
                } catch (InterruptedException | ExecutionException ex) {
                    // The simulator is left half-run: only Reset can recover
                    JOptionPane.showMessageDialog(SimulationWindow.this, String.valueOf(ex.getCause()),
                        "Simulation failed", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                // simulate() changed the whole forest
                view.setForest(simulator.getForest());
                stepModel.setMaximum(last);
                setStepNavEnabled(true);
            }
        }.execute();
    }

    /** Compute, Reset and the speed slider. */
    private JPanel controlsPanel(Font font) {
        // Slider value = steps per second
        JSlider speed = new JSlider(1, 40, 20);
        JLabel speedLabel = new JLabel();
        Runnable applySpeed = () -> {
            timer.setDelay(1000 / speed.getValue());
            speedLabel.setText("Speed: " + speed.getValue() + " steps/s");
        };
        applySpeed.run();
        speed.addChangeListener(e -> applySpeed.run());
        speedLabel.setLabelFor(speed);
        speed.setPreferredSize(new Dimension(380, 60));
        computeButton.setMargin(new Insets(12, 28, 12, 28));
        resetButton.setMargin(computeButton.getMargin());
        applyFont(font, computeButton, resetButton, speedLabel);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 48, 12));
        controls.add(computeButton);
        controls.add(resetButton);
        controls.add(speedLabel);
        controls.add(speed);
        return controls;
    }

    /** "Step", the step navigation, then "/ total". */
    private JPanel stepsPanel(Font font) {
        JLabel stepLabel = new JLabel("Step");
        stepLabel.setLabelFor(stepField);
        JLabel totalLabel = new JLabel("/ 0");
        // The model also fires when Compute or Reset changes its maximum
        stepModel.addChangeListener(e -> totalLabel.setText("/ " + stepModel.getMaximum()));
        applyFont(font, stepLabel, totalLabel);
        applyFont(font, stepNav);
        stepField.setPreferredSize(new Dimension(140, computeButton.getPreferredSize().height));

        JPanel steps = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 12));
        steps.add(stepLabel);
        for (JComponent c : stepNav) {
            steps.add(c);
        }
        steps.add(totalLabel);
        return steps;
    }

    private static void applyFont(Font font, JComponent... components) {
        for (JComponent c : components) {
            c.setFont(font);
        }
    }

    private void play(boolean playing) {
        if (playing) {
            timer.start();
        } else {
            timer.stop();
        }
        updatePlayButtons();
    }

    private void setStepNavEnabled(boolean enabled) {
        for (JComponent c : stepNav) {
            c.setEnabled(enabled);
        }
        computed = enabled;
        updatePlayButtons();
    }

    private void updatePlayButtons() {
        playButton.setEnabled(computed && !timer.isRunning());
        pauseButton.setEnabled(computed && timer.isRunning());
        replayButton.setEnabled(computed && (Integer) stepField.getValue() != 0);
    }

    private JComponent configPanel(Font font) {
        Configuration config = simulator.getConfig();
        heightField.setValue(config.getHeight());
        widthField.setValue(config.getWidth());
        firesField.setText(config.getFires().stream()
            .map(p -> "(%d,%d)".formatted(p.getX(), p.getY()))
            .collect(Collectors.joining(", ")));
        firesField.setToolTipText("Format: (x,y), (x,y), ...");
        firesField.setLineWrap(true);
        firesField.setWrapStyleWord(true);
        firesField.setFont(font);
        propagationField.setValue(config.getPropagation());

        // BoxLayout, not GridLayout: rows keep their own height so the fires area can be taller
        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        addField(fields, "Height", heightField, font);
        addField(fields, "Width", widthField, font);
        addField(fields, "Fires (x,y)", new JScrollPane(firesField), font);
        addField(fields, "Propagation", propagationField, font);
        JLabel hint = new JLabel("Applied on Reset");
        hint.setFont(font.deriveFont(Font.ITALIC, 18f));
        hint.setAlignmentX(LEFT_ALIGNMENT);
        fields.add(hint);

        fields.add(Box.createVerticalStrut(16));
        JPanel legend = legendPanel(font.deriveFont(18f));
        legend.setAlignmentX(LEFT_ALIGNMENT);
        fields.add(legend);

        // Keep fields at their natural height instead of stretching down the whole side
        JPanel side = new JPanel(new BorderLayout());
        side.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        side.add(fields, BorderLayout.NORTH);
        // Scrolls when the window is too short to show the fields and the legend
        JScrollPane scroll = new JScrollPane(side, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        // Room for the scroll bar, so the content keeps its 320 px when it shows
        scroll.setPreferredSize(new Dimension(320 + scroll.getVerticalScrollBar().getPreferredSize().width, 0));
        return scroll;
    }

    /** One colored swatch per cell state, in ForestView's colors. */
    private static JPanel legendPanel(Font font) {
        // Indexed by State.getValue(), like ForestView.PALETTE
        String[] names = { "Tree", "Ash", "Catching fire (next step)", "Fire" };
        JPanel legend = new JPanel(new GridLayout(0, 1, 0, 6));
        legend.setBorder(BorderFactory.createTitledBorder(null, "Legend", 0, 0, font));
        for (int i = 0; i < names.length; i++) {
            JLabel label = new JLabel(names[i]);
            label.setFont(font);
            // Swatch drawn as a thick left border, then a gap before the text
            label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 24, 0, 0, new Color(ForestView.PALETTE[i])),
                BorderFactory.createEmptyBorder(0, 10, 0, 0)));
            legend.add(label);
        }
        return legend;
    }

    private static void addField(JPanel panel, String text, JComponent field, Font font) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setLabelFor(field);
        field.setFont(font);
        label.setAlignmentX(LEFT_ALIGNMENT);
        field.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(label);
        panel.add(field);
        panel.add(Box.createVerticalStrut(8));
    }

    /**
     * Validates the side panel, saves it to the config file and restarts the simulation from it.
     * On invalid input nothing changes and the error is shown.
     */
    private boolean applyConfig() {
        // One line: newlines would split the "fires:" line of the config file
        String fires = firesField.getText().replaceAll("\\s+", " ").trim();
        String text = "height: %s%nwidth: %s%nfires: %s%npropagation: %s%n".formatted(
            heightField.getValue(), widthField.getValue(), fires,
            String.format(Locale.ROOT, "%.2f", (Double) propagationField.getValue()));
        // Parse with the same parser as the file, so what is saved is exactly what is simulated
        Configuration config = new Configuration(text.lines().toList());
        try {
            if (!fires.isEmpty() && config.getFires().isEmpty()) {
                throw new IllegalArgumentException("Fires must look like: (0,1), (3,3)");
            }
            config.validate();
            Files.writeString(configPath, text);
        } catch (IllegalArgumentException | IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid configuration", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        play(false);
        // First: the listener then skips the useless rewind of the old simulator
        setStepNavEnabled(false);
        stepField.setValue(0);
        stepModel.setMaximum(0);
        simulator = new Simulator(config);
        view.setForest(simulator.getForest());
        return true;
    }
}
