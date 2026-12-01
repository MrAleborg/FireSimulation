package fr.alexandreleborgne.fire.app;
import java.util.logging.Level;
import java.util.logging.Logger;

import fr.alexandreleborgne.fire.core.Configuration;
import fr.alexandreleborgne.fire.core.Simulator;

public class App {
    private static final Logger LOGGER = Logger.getLogger(App.class.getName());

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            LOGGER.severe("Usage: App <config file>");
            System.exit(2);
        }
        String configPath = args[0];
        Configuration config = null;
        try {
            config = new Configuration(configPath);
            config.validate();
        } catch (java.io.IOException e) {
            LOGGER.log(Level.SEVERE, "Cannot read configuration: {0}", e.toString());
            System.exit(1);
        } catch (IllegalArgumentException e) {
            LOGGER.log(Level.SEVERE, "Invalid configuration: {0}", e.getMessage());
            System.exit(1);
        }

        Simulator simulator = new Simulator(config);
        LOGGER.log(Level.INFO, "Initial state:\n{0}", simulator.getForest());
        simulator.simulate();
        LOGGER.log(Level.INFO, "Final state:\n{0}", simulator.getForest());
        LOGGER.log(Level.INFO, "Fire extinguished after {0,number,#} steps.", simulator.getCurrentStep());
    }
}
