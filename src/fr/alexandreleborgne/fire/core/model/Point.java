package fr.alexandreleborgne.fire.core.model;

public class Point {
    private final int x;
    private final int y;

    public Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof Point point
            && point.getX() == this.getX() 
            && point.getY() == this.getY());
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }
}
