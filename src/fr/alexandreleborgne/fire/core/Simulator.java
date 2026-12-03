package fr.alexandreleborgne.fire.core;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import fr.alexandreleborgne.fire.core.model.Forest;
import fr.alexandreleborgne.fire.core.model.Point;
import fr.alexandreleborgne.fire.core.model.State;

/**
 * 
 * Simulator
 * 
 * Simulates the fire propagation.
 * Stores the history of steps to replay the simulation.
 */
public class Simulator {
    private final Forest forest;
    private final Configuration config;
    private final Random random;
    private int currentStep = 0;
    /**
     * Represents the history of changes. 
     * If a cell is in the history at a given step, it means it was on fire at this step.
     * Cells coordinates are flatten:
     * <br>
     * - encode coordinates (x, y) -> y * width + x <br>
     * - decode coordinates i -> (i % width, i / width)
     */
    private List<int[]> steps;
    private final int width;
    private final int height;

    /**
     * Constructor
     * 
     * @param filePath: config file
     * @throws IOException
     */
    public Simulator(String filePath) throws IOException {
        this(new Configuration(filePath));
    }

    /**
     * Constructor that takes the already built Configuration.
     * 
     * @param config
     */
    public Simulator(Configuration config) {
        this.random = new Random();
        this.config = config;
        this.width = this.config.getWidth();
        this.height = this.config.getHeight();
        this.forest = new Forest(this.height, this.width, this.config.getFires());
    }

    /**
     * 
     * @return the forest grid
     */
    public Forest getForest() {
        return forest;
    }

    /**
     * 
     * @return the Configuration.
     */
    public Configuration getConfig() {
        return config;
    }

    /**
     * 
     * @return the current step of the simulation
     */
    public int getCurrentStep() {
        return currentStep;
    }

    /**
     * Weither the fire should propagate according to propagation probability from the configuration.
     * 
     * @return true or false
     */
    private boolean propagates() {
        return this.random.nextDouble() < this.config.getPropagation();
    }

    /**
     * Compute one step of fire propagation
     * 
     * @return
     */
    public int[] propagateFire() {
        List<Point> newFires = new ArrayList<>();
        while (this.forest.isBurning()) {
            Point fire = this.forest.getFires().poll();
            this.forest.setCell(fire.getX(), fire.getY(), State.ASH);
            int[][] neighbours = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };
            for (int[] neighbour : neighbours) {
                int xNeighbour = fire.getX() + neighbour[0];
                int yNeighbour = fire.getY() + neighbour[1];
                if (xNeighbour >= 0 && xNeighbour < this.width && yNeighbour >= 0 && yNeighbour < height
                    && this.forest.getCellState(xNeighbour, yNeighbour) == State.TREE
                    && this.propagates()) {
                    // Following line prevents one cell to be added multiple times in the list of fires. 
                    // It prevents trying propagation multiple times from the same cell on next step.
                    this.forest.setCell(xNeighbour, yNeighbour, State.CATCHING_FIRE);
                    newFires.add(new Point(xNeighbour, yNeighbour));
                }
            }
        }
        newFires.forEach(fire -> forest.setCell(fire.getX(), fire.getY(), State.FIRE));
        return newFires.stream().mapToInt(this::flattenPoint).toArray();
    }

    /**
     * Runs the whole simulation from initial to final step.
     */
    public void simulate() {
        this.steps = new ArrayList<>();
        int[] firesArr = config.getFires().stream().mapToInt(this::flattenPoint).toArray();
        this.steps.add(firesArr);
        this.currentStep = 0;
        while (this.forest.isBurning()) {
            this.steps.add(this.propagateFire());
            this.currentStep++;
        }
    }

    /**
     * Retrieves the forest state at a given state.
     * 
     * @param step
     * @return the forest state at provided step.
     */
    public Forest getStep(int step) {
        if(step < 0 || step >= this.steps.size()) {
            return this.forest;
        }
        while (step != this.currentStep) {
            if(step > this.currentStep) {
                this.nextStep();
            }
            if(step < this.currentStep) {
                this.previousStep();
            }
        }
        return this.forest;
    }

    /**
     * Go to next step
     * 
     * @return the state of the forest at next step.
     */
    public Forest nextStep() {
        if(currentStep >= this.steps.size()-1) {
            return this.forest;
        }
        // All current fires extinguish and leave ashes
        this.setAll(this.steps.get(this.currentStep), State.ASH);
        this.currentStep++;
        // setCell(FIRE) enqueues: without this the queue grows by a whole step on every move
        this.forest.getFires().clear();
        // Cells of next step shall be set to Fire
        this.setAll(this.steps.get(this.currentStep), State.FIRE);
        this.setNextFires(State.CATCHING_FIRE);
        return this.forest;
    }

    /**
     * Go to previous step
     * 
     * @return the state of the forest at previous step.
     */
    public Forest previousStep() {
        if(currentStep <= 0) {
            return this.forest;
        }
        // Before being on fire, cells were TREE; the current fires become the next fires again
        this.setNextFires(State.TREE);
        this.setAll(this.steps.get(this.currentStep), State.CATCHING_FIRE);
        this.currentStep--;
        // setCell(FIRE) enqueues: without this the queue grows by a whole step on every move
        this.forest.getFires().clear();
        // Set cells on FIRE for previous step
        this.setAll(this.steps.get(this.currentStep), State.FIRE);
        return this.forest;
    }

    /**
     * Every cell that changes when moving between two steps (either order).
     * 
     * @return The fires of each step from one to the other, plus the next fires of the later one.
     */
    public List<int[]> getChanges(int from, int to) {
        return this.steps.subList(Math.min(from, to), Math.min(Math.max(from, to) + 2, this.steps.size()));
    }

    /** Marks the fires of the step after the current one, if any: CATCHING_FIRE shows them, TREE hides them. */
    private void setNextFires(State state) {
        if (this.currentStep + 1 < this.steps.size()) {
            this.setAll(this.steps.get(this.currentStep + 1), state);
        }
    }

    private int flattenPoint(Point point) {
        // the history is represented by an array of integers instead of points to improve memory footprint.
        return point.getY() * width + point.getX();
    }

    private void setAll(int[] places, State state) {
        for(int place: places) {
            this.forest.setCell(place % this.width, place / this.width, state);
        }
    }
}
