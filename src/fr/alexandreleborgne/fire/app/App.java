package fr.alexandreleborgne.fire.app;
import java.util.logging.Level;
import java.util.logging.Logger;

import fr.alexandreleborgne.fire.core.Configuration;
import fr.alexandreleborgne.fire.core.Simulator;

public class App {
    private static final Logger LOGGER = Logger.getLogger(App.class.getName());
    private static final int ERROR = 1;
    private static final int INCORRECT_COMMAND = 2;

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            LOGGER.severe("Usage: App <config file>");
            System.exit(INCORRECT_COMMAND);
        }
        String configPath = args[0];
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

        Simulator simulator = new Simulator(config);
        LOGGER.log(Level.INFO, "Initial state:\n{0}", simulator.getForest());
        simulator.simulate();
        LOGGER.log(Level.INFO, "Final state:\n{0}", simulator.getForest());
        LOGGER.log(Level.INFO, "Fire extinguished after {0,number,#} steps.", simulator.getCurrentStep());
    }
}
