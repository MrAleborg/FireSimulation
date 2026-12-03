package fr.alexandreleborgne.fire.core.model;

/**
 * 
 * Point
 * 
 * Simple representation of a point with coordinates x and y.
 */
public class Point {
    private final int x;
    private final int y;

    /**
     * Constructor
     * 
     * @param x
     * @param y
     */
    public Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * 
     * @return x
     */
    public int getX() {
        return x;
    }

    /**
     * 
     * @return y
     */
    public int getY() {
        return y;
    }
}
