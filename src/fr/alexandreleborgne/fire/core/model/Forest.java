package fr.alexandreleborgne.fire.core.model;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 
 * Forest
 * 
 * Simple representation of the forest as a grid of Height x Width
 */
public class Forest {
    private final int width;
    private final int height;
    private final Deque<Point> fires;
    private final State[][] map;

    /**
     * Constructor
     * 
     * @param height
     * @param width
     * @param fires
     */
    public Forest(int height, int width, List<Point> fires) {
        this.height = height;
        this.width = width;
        this.map = new State[this.height][this.width];
        this.fires = new ArrayDeque<>();
        reset(fires);
    }

    /**
     * Resets the Forest and sets fire places.  
     * @param fires
     */
    private void reset(List<Point> fires) {
        for(State[] line : map) {
            Arrays.fill(line, State.TREE);
        }
        this.fires.clear();
        fires.forEach(p -> setCell(p.getX(), p.getY(), State.FIRE));
    }

    /**
     * 
     * @return the forest width
     */
    public int getWidth() {
        return width;
    }

    /**
     * 
     * @return the forest height
     */
    public int getHeight() {
        return height;
    }

    /**
     *
     * @return true if at least one cell has state FIRE, false otherwise.
     */
    public boolean isBurning() {
        return !this.fires.isEmpty();
    }

    /**
     * Gets fires as a Queue
     * 
     * @return fires
     */
    public Deque<Point> getFires() {
        return fires;
    }

    /**
     * Gives the State of a given cell.
     *  
     * @param x
     * @param y
     * @return State for coordinates x, y
     */
    public State getCellState(int x, int y) {
        return map[y][x];
    }

    /**
     * Set State for cell at given coodinates.
     *  
     * @param x
     * @param y
     * @param state
     */
    public void setCell(int x, int y, State state) {
        this.map[y][x]=state;
        if(state == State.FIRE) {
            this.fires.offer(new Point(x, y));
        }
    }

    @Override
    public String toString() {
        StringBuilder str = new StringBuilder();
        for(int i = 0; i < this.height; i++) {
            String line = Stream.of(map[i]).map(state -> {
                switch (state) {
                    case TREE:
                        return "T";
                    case FIRE:
                        return "0";
                    default:
                        return "_";
                }
            }).collect(Collectors.joining("", "", "\n"));
            str.append(line);
        }
        return str.toString();
    }
}
