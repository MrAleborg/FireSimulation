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

public class Configuration {

    private static final String POINT_REGEX = "\\s*\\(\\s*(\\d+)\\s*,\\s*(\\d+)\\s*\\)\\s*";
    private static final String POINT_LIST_REGEX = "%s(?:,%s)*,?".formatted(POINT_REGEX, POINT_REGEX);
    private static final Pattern HEIGHT_PATTERN = Pattern.compile("^\\s*height\\s*:\\s*(\\d+)\\s*$");
    private static final Pattern WIDTH_PATTERN = Pattern.compile("^\\s*width\\s*:\\s*(\\d+)\\s*$");
    private static final Pattern FIRES_PATTERN = Pattern.compile("^\\s*fires\\s*:(%s)\\s*$".formatted(POINT_LIST_REGEX));
    private static final Pattern POINT_PATTERN = Pattern.compile(POINT_REGEX);
    private static final Pattern PROPAGATION_PATTERN = Pattern.compile("^\\s*propagation\\s*:\\s*(\\d(\\.\\d+)?)\\s*$");

    private int height = -1;
    private int width = -1;
    private List<Point> fires = Collections.emptyList();
    private double propagation = 0.d;

    public Configuration(String path) throws IOException {
        this(Files.readAllLines(Paths.get(path)));
    }

    /** Parses config lines; unrecognized lines are ignored. */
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

    public int getHeight() {
        return height;
    }

    public int getWidth() {
        return width;
    }

    public List<Point> getFires() {
        return fires;
    }

    public double getPropagation() {
        return propagation;
    }

    /** @throws IllegalArgumentException if the forest cannot be built from this configuration */
    public void validate() {
        if (height <= 0 || width <= 0) {
            throw new IllegalArgumentException("Height and width must be greater than 0");
        }
        for (Point fire : fires) {
            if (fire.getX() >= width || fire.getY() >= height) {
                throw new IllegalArgumentException("Fire (%d,%d) is outside the %dx%d forest"
                    .formatted(fire.getX(), fire.getY(), width, height));
            }
        }
    }
}
