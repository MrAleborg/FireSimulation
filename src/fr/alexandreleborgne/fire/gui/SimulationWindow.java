package fr.alexandreleborgne.fire.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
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
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.WindowConstants;

import fr.alexandreleborgne.fire.core.Configuration;
import fr.alexandreleborgne.fire.core.Simulator;

/** Main window: run / reset / speed controls on top, the forest grid, and a config editor on the side. */
public class SimulationWindow extends JFrame {
    private final Path configPath;
    private final ForestView view;
    private final Timer timer;
    private Simulator simulator;
    private final SpinnerNumberModel stepModel = new SpinnerNumberModel(0, 0, 0, 1);
    private final JSpinner stepField = new JSpinner(stepModel);
    private final JComponent[] stepNav;
    private final JButton playButton = new JButton("Play");
    private final JButton pauseButton = new JButton("Pause");
    private final JButton replayButton = new JButton("Replay");
    private boolean computed;

    private final JSpinner heightField = new JSpinner(new SpinnerNumberModel(1, 1, 10_000, 1));
    private final JSpinner widthField = new JSpinner(new SpinnerNumberModel(1, 1, 10_000, 1));
    private final JTextArea firesField = new JTextArea(4, 0);
    private final JSpinner propagationField = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 1.0, 0.01));

    public SimulationWindow(String configPath) throws IOException {
        super("Forest");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        this.configPath = Path.of(configPath);
        this.simulator = new Simulator(configPath);
        this.view = new ForestView(simulator);

        JButton run = new JButton("Compute steps");
        JButton previous = new JButton("Previous");
        JButton next = new JButton("Next");
        // Every way of moving (timer, buttons, typing a step) goes through this spinner
        stepField.addChangeListener(e -> {
            simulator.getStep((Integer) stepField.getValue());
            view.repaint();
            updatePlayButtons();
        });
        // Replays one recorded step per tick
        timer = new Timer(100, e -> {
            if (stepModel.getNextValue() == null) {
                play(false);
            } else {
                stepField.setValue(stepModel.getNextValue());
            }
        });
        playButton.addActionListener(e -> {
            // At the end, Play starts over like Replay
            if (stepModel.getNextValue() == null) {
                stepField.setValue(0);
            }
            play(true);
        });
        pauseButton.addActionListener(e -> play(false));
        stepNav = new JComponent[] { replayButton, playButton, pauseButton, previous, next, stepField };
        run.addActionListener(e -> {
            run.setEnabled(false);
            simulator.simulate();
            // simulate() leaves the simulator on its last step
            stepModel.setMaximum(simulator.getCurrentStep());
            stepModel.setValue(simulator.getCurrentStep());
            stepField.setValue(0);
            setStepNavEnabled(true);
            // Wait on step 0 for the user to press Play
        });
        replayButton.addActionListener(e -> {
            stepField.setValue(0);
            play(true);
        });
        previous.addActionListener(e -> {
            play(false);
            if (stepModel.getPreviousValue() != null) {
                stepField.setValue(stepModel.getPreviousValue());
            }
        });
        next.addActionListener(e -> {
            play(false);
            if (stepModel.getNextValue() != null) {
                stepField.setValue(stepModel.getNextValue());
            }
        });
        JButton reset = new JButton("Reset");
        reset.addActionListener(e -> {
            if (applyConfig()) {
                run.setEnabled(true);
            }
        });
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
        Font big = run.getFont().deriveFont(28f);
        run.setMargin(new Insets(12, 28, 12, 28));
        run.setFont(big);
        reset.setMargin(run.getMargin());
        reset.setFont(big);
        speedLabel.setFont(big);
        speed.setPreferredSize(new Dimension(380, 60));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 48, 12));
        controls.add(run);
        controls.add(reset);
        controls.add(speedLabel);
        controls.add(speed);
        JPanel steps = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 12));
        JLabel stepLabel = new JLabel("Step");
        stepLabel.setLabelFor(stepField);
        stepLabel.setFont(big);
        steps.add(stepLabel);
        for (JComponent c : stepNav) {
            c.setFont(big);
            steps.add(c);
        }
        // "/ total" after the step field; the model also fires when Compute or Reset changes its maximum
        JLabel totalLabel = new JLabel("/ 0");
        totalLabel.setFont(big);
        stepModel.addChangeListener(e -> totalLabel.setText("/ " + stepModel.getMaximum()));
        steps.add(totalLabel);
        stepField.setPreferredSize(new Dimension(140, run.getPreferredSize().height));
        setStepNavEnabled(false);

        add(view, BorderLayout.CENTER);
        add(controls, BorderLayout.NORTH);
        add(steps, BorderLayout.SOUTH);
        add(configPanel(run.getFont().deriveFont(24f)), BorderLayout.EAST);
        // Wide enough to keep all controls on one row (FlowLayout would wrap and clip them)
        setSize(Math.max(1024, controls.getPreferredSize().width), 768);
        setLocationRelativeTo(null);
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

    private JPanel configPanel(Font font) {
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

        // Keep fields at their natural height instead of stretching down the whole side
        JPanel side = new JPanel(new BorderLayout());
        side.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        side.add(fields, BorderLayout.NORTH);
        side.setPreferredSize(new Dimension(320, 0));
        return side;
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
        // Rewind on the old simulator first: the listener would call getStep on the new, unsimulated one
        stepField.setValue(0);
        stepModel.setMaximum(0);
        setStepNavEnabled(false);
        simulator = new Simulator(config);
        view.setSimulator(simulator);
        return true;
    }
}
