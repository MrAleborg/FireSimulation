package fr.alexandreleborgne.fire.core;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import fr.alexandreleborgne.fire.core.model.Forest;
import fr.alexandreleborgne.fire.core.model.Point;
import fr.alexandreleborgne.fire.core.model.State;

public class Simulator {
    private final Forest forest;
    private final Configuration config;
    private final Random random;
    private int currentStep = 0;
    private List<List<Point>> steps;

    public Simulator(String filePath) throws IOException {
        this(new Configuration(filePath));
    }

    public Simulator(Configuration config) {
        this.random = new Random();
        this.config = config;
        this.forest = new Forest(this.config.getHeight(), this.config.getWidth(), this.config.getFires());
    }

    public Forest getForest() {
        return forest;
    }

    public Configuration getConfig() {
        return config;
    }

    public int getCurrentStep() {
        return currentStep;
    }

    private boolean propagates() {
        return this.random.nextDouble() < this.config.getPropagation();
    }

    public List<Point> propagateFire() {
        Forest forest = getForest();
        int width = getConfig().getWidth();
        int height = getConfig().getHeight();
        List<Point> newFires = new ArrayList<>();
        while (forest.isBurning()) {
            Point fire = forest.getFires().poll();
            forest.setCell(fire.getX(), fire.getY(), State.ASH);
            int[][] neighbours = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };
            for (int[] d : neighbours) {
                int x = fire.getX() + d[0];
                int y = fire.getY() + d[1];
                if (x >= 0 && x < width && y >= 0 && y < height
                    && forest.getCellState(x, y) == State.TREE
                    && this.propagates()) {
                    forest.setCell(x, y, State.CATCHING_FIRE);
                    newFires.add(new Point(x, y));
                }
            }
        }
        newFires.forEach(fire -> forest.setCell(fire.getX(), fire.getY(), State.FIRE));
        return newFires;
    }

    public void simulate() {
        this.steps = new ArrayList<>();
        this.steps.add(this.config.getFires());
        this.currentStep = 0;
        while (this.forest.isBurning()) {
            this.steps.add(this.propagateFire());
            this.currentStep++;         
        }
    }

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

    public Forest nextStep() {
        if(currentStep >= this.steps.size()-1) {
            return this.forest;
        }
        this.steps.get(this.currentStep).forEach(point -> {
            this.forest.setCell(point.getX(), point.getY(), State.ASH);
        });
        this.currentStep++;
        // setCell(FIRE) enqueues: without this the queue grows by a whole step on every move
        this.forest.getFires().clear();
        this.steps.get(this.currentStep).forEach(point -> {
            this.forest.setCell(point.getX(), point.getY(), State.FIRE);
        });
        return this.forest;
    }

    public Forest previousStep() {
        if(currentStep <= 0) {
            return this.forest;
        }
        this.steps.get(this.currentStep).forEach(point -> {
            this.forest.setCell(point.getX(), point.getY(), State.TREE);
        });
        this.currentStep--;
        // setCell(FIRE) enqueues: without this the queue grows by a whole step on every move
        this.forest.getFires().clear();
        this.steps.get(this.currentStep).forEach(point -> {
            this.forest.setCell(point.getX(), point.getY(), State.FIRE);
        });
        return this.forest;
    }
}
