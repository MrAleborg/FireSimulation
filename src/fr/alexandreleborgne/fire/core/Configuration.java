package fr.alexandreleborgne.fire.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import fr.alexandreleborgne.fire.core.model.Point;

/**
 * 
 * Configuration for fire simulation.
 * 
 * Provides height, width of the forest, fire locations at step 0 and probability for propagation.
 */
public class Configuration {

    private static final String POINT_REGEX = "\\s*\\(\\s*(\\d+)\\s*,\\s*(\\d+)\\s*\\)\\s*";
    private static final String POINT_LIST_REGEX = "%s(?:,%s)*,?".formatted(POINT_REGEX, POINT_REGEX);
    private static final Pattern HEIGHT_PATTERN = Pattern.compile("^\\s*height\\s*:\\s*(\\d+)\\s*$");
    private static final Pattern WIDTH_PATTERN = Pattern.compile("^\\s*width\\s*:\\s*(\\d+)\\s*$");
    private static final Pattern FIRES_PATTERN = Pattern.compile("^\\s*fires\\s*:(%s)\\s*$".formatted(POINT_LIST_REGEX));
    private static final Pattern POINT_PATTERN = Pattern.compile(POINT_REGEX);
    private static final Pattern PROPAGATION_PATTERN = Pattern.compile("^\\s*propagation\\s*:\\s*(\\d(\\.\\d+)?)\\s*$");

    /** About 340 MB of heap at ~8.5 bytes per cell, far below the int overflow of y * width + x. */
    public static final long MAX_CELLS = 40_000_000L;

    private int height = -1;
    private int width = -1;
    private List<Point> fires = Collections.emptyList();
    private double propagation = 0.d;

    /**
     * Reads config file to build the Configuration.
     * 
     * @param path: config file path
     * @throws IOException
     */
    public Configuration(String path) throws IOException {
        this(Files.readAllLines(Paths.get(path)));
    }

    /** 
     * Parses config lines. 
     * Unrecognized lines are ignored. 
     * 
     * @param lines: lines of configuration to parse
     * */
    public Configuration(List<String> lines) {
        lines.forEach(line -> {
            Matcher matcher = HEIGHT_PATTERN.matcher(line);
            if(matcher.find()) {
                this.height = Integer.parseInt(matcher.group(1));
                return;
            }
            matcher = WIDTH_PATTERN.matcher(line);
            if(matcher.find()) {
                this.width = Integer.parseInt(matcher.group(1));
                return;
            }
            matcher = FIRES_PATTERN.matcher(line);
            if(matcher.find()) {
                this.fires = new ArrayList<>();
                POINT_PATTERN.matcher(matcher.group(1)).results().forEach(pt ->
                    this.fires.add(new Point(Integer.parseInt(pt.group(1)), Integer.parseInt(pt.group(2)))));
                return;
            }
            matcher = PROPAGATION_PATTERN.matcher(line);
            if(matcher.find()) {
                double proba = Double.parseDouble(matcher.group(1));
                this.propagation = proba >= 1 ? 1 : proba;
            }
        });   
    }

    /**
     * 
     * @return height
     */
    public int getHeight() {
        return height;
    }

    /**
     * 
     * @return width
     */
    public int getWidth() {
        return width;
    }

    /**
     * 
     * @return fires at step 0
     */
    public List<Point> getFires() {
        return fires;
    }

    /**
     * 
     * @return propagation: the probability to progagate fire to neighbors
     */
    public double getPropagation() {
        return propagation;
    }

    /** 
     * Validates that the config is valid to build the forest 
     * 
     * @throws IllegalArgumentException if the forest cannot be built from this configuration 
     * */
    public void validate() throws IllegalArgumentException {
        if (this.height <= 0 || this.width <= 0) {
            throw new IllegalArgumentException("Height and width must be greater than 0");
        }
        if ((long) this.height * this.width > MAX_CELLS) {
            throw new IllegalArgumentException("Height x width must not exceed %d cells.".formatted(MAX_CELLS));
        }
        if(this.fires.stream().anyMatch(point -> 
            point.getX() < 0 || point.getX() >= this.width || point.getY() < 0 || point.getY() >= height)) {
            throw new IllegalArgumentException("All fires must be on the map.");
        }
    }
}
