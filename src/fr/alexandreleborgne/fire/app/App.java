package fr.alexandreleborgne.fire.app;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.SwingUtilities;

import fr.alexandreleborgne.fire.core.Configuration;
import fr.alexandreleborgne.fire.core.Simulator;
import fr.alexandreleborgne.fire.gui.SimulationWindow;

public class App {
    private static final Logger LOGGER = Logger.getLogger(App.class.getName());
    private static final int ERROR = 1;
    private static final int INCORRECT_COMMAND = 2;

    public static void main(String[] args) throws Exception {
        boolean cli = args.length == 2 && args[0].equals("--cli");
        if ((!cli && args.length != 1) || args[args.length - 1].startsWith("--")) {
            LOGGER.severe("Usage: App [--cli] <config file>");
            System.exit(INCORRECT_COMMAND);
        }
        String configPath = args[args.length - 1];
        Configuration config = null;
        try {
            config = new Configuration(configPath);
            config.validate();
        } catch (java.io.IOException e) {
            LOGGER.log(Level.SEVERE, "Cannot read configuration: {0}", e.toString());
            System.exit(ERROR);
        } catch (IllegalArgumentException e) {
            LOGGER.log(Level.SEVERE, "Invalid configuration: {0}", e.getMessage());
            System.exit(ERROR);
        }

        if (!cli) {
            SwingUtilities.invokeLater(() -> {
                try {
                    new SimulationWindow(configPath).setVisible(true);
                } catch (Exception e) {
                    LOGGER.log(Level.SEVERE, "Cannot open the simulation window", e);
                    System.exit(ERROR);
                }
            });
            return;
        }

        Simulator simulator = new Simulator(config);
        LOGGER.log(Level.INFO, "Initial state:\n{0}", simulator.getForest());
        simulator.simulate();
        LOGGER.log(Level.INFO, "Final state:\n{0}", simulator.getForest());
        LOGGER.log(Level.INFO, "Fire extinguished after {0,number,#} steps.", simulator.getCurrentStep());
    }
}
