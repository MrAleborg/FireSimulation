package fr.alexandreleborgne.fire.core.model;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Forest {
    private final int width;
    private final int height;
    private final Deque<Point> fires;
    private final State[][] map;

    public Forest(int height, int width, List<Point> burningPoints) {
        this.height = height;
        this.width = width;
        this.map = new State[this.height][this.width];
        this.fires = new ArrayDeque<>();
        reset(burningPoints);
    }

    private void reset(List<Point> burningPoints) {
        for(State[] line : map) {
            Arrays.fill(line, State.TREE);
        }
        this.fires.clear();
        burningPoints.forEach(p -> setCell(p.getX(), p.getY(), State.FIRE));
    }

    public boolean isBurning() {
        return !this.fires.isEmpty();
    }

    public Deque<Point> getFires() {
        return fires;
    }

    public State getCellState(int x, int y) {
        return map[y][x];
    }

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
                    case ASH:
                        return "_";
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
