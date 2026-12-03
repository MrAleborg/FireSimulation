package fr.alexandreleborgne.fire.gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import javax.swing.JPanel;

import fr.alexandreleborgne.fire.core.Configuration;
import fr.alexandreleborgne.fire.core.Simulator;
import fr.alexandreleborgne.fire.core.model.Forest;

/** 
 * Forest grid drawn by levels:<br>
 *  
 *  - when cells get smaller than MIN_CELL_PIXELS, blocks of 2^level x 2^level cells are drawn as one, in the color of their gravest cell. <br>
 *  - Mouse wheel zooms on the cursor, drag pans, double-click fits the whole grid again. */
public class ForestView extends JPanel {
    private Simulator simulator;
    /** 1 = whole grid fits the panel. */
    private double zoom = 1;
    /** Pixel shift of the grid from its centered position. */
    private double panX;
    private double panY;

    /** Smallest on-screen size of a level cell, so a lone fire stays visible zoomed out. */
    private static final int MIN_CELL_PIXELS = 4;
    private static final int BACKGROUND = 0x202020;
    /** Indexed by State.getValue(); 2 is unused (magenta, so a bug shows up). */
    private static final int[] PALETTE = { 0x2E7D32, 0x757575, 0xFF00FF, 0xFF6D00 };

    /** levels.get(i) = level i+1: each cell is the OR (= gravest, since TREE=0, ASH=1, FIRE=3) of 2x2 cells below. */
    private final List<byte[]> levels = new ArrayList<>();
    /** Forest the levels were built from: rebuilt when the simulator or its step changes. */
    private Simulator builtFor;
    private int builtStep = -1;
    private BufferedImage frame;

    public ForestView(Simulator simulator) {
        this.simulator = simulator;
        setBackground(new Color(0x202020));
        MouseAdapter mouse = new MouseAdapter() {
            private Point last;

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                zoomAt(e.getX(), e.getY(), Math.pow(1.15, -e.getPreciseWheelRotation()));
            }

            @Override
            public void mousePressed(MouseEvent e) {
                last = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                panX += e.getX() - last.x;
                panY += e.getY() - last.y;
                last = e.getPoint();
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    resetView();
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    /** Shows another simulation, e.g. after the configuration changed. Keeps the zoom if the grid size is the same. */
    public void setSimulator(Simulator simulator) {
        Configuration old = this.simulator.getConfig();
        Configuration now = simulator.getConfig();
        this.simulator = simulator;
        if (old.getWidth() != now.getWidth() || old.getHeight() != now.getHeight()) {
            resetView();
        }
        repaint();
    }

    private void resetView() {
        zoom = 1;
        panX = 0;
        panY = 0;
        repaint();
    }

    /** Zooms by {@code factor} keeping the point under (mx, my) still. */
    private void zoomAt(int mx, int my, double factor) {
        int cols = simulator.getConfig().getWidth();
        int rows = simulator.getConfig().getHeight();
        // Max zoom: one cell about as big as the panel
        double newZoom = Math.max(1, Math.min(zoom * factor, Math.max(cols, rows)));
        double ratio = newZoom / zoom;
        // Grid point under the cursor, relative to the panel center, scales with the zoom
        double cx = getWidth() / 2.0 + panX;
        double cy = getHeight() / 2.0 + panY;
        panX += (cx - mx) * (ratio - 1);
        panY += (cy - my) * (ratio - 1);
        zoom = newZoom;
        repaint();
    }

    /** Keeps the grid covering the panel when it is bigger, centered when it is smaller. */
    private static double clampPan(double pan, double gridSize, double panelSize) {
        double limit = Math.max(0, (gridSize - panelSize) / 2);
        return Math.max(-limit, Math.min(pan, limit));
    }

    /** Cells per row (or column) at level L, for n cells at level 0. */
    private static int sizeAt(int n, int level) {
        return (int) ((n + (1L << level) - 1) >> level);
    }

    /** Level L (>= 1) of the pyramid, built lazily from the current step. */
    private byte[] level(int level) {
        if (builtFor != simulator || builtStep != simulator.getCurrentStep()) {
            levels.clear();
            builtFor = simulator;
            builtStep = simulator.getCurrentStep();
        }
        while (levels.size() < level) {
            levels.add(downsample(levels.size() + 1));
        }
        return levels.get(level - 1);
    }

    /** Builds level L from level L-1 (the forest itself for L = 1), rows in parallel. */
    private byte[] downsample(int level) {
        Forest forest = simulator.getForest();
        int cols = simulator.getConfig().getWidth();
        int rows = simulator.getConfig().getHeight();
        int srcW = sizeAt(cols, level - 1), srcH = sizeAt(rows, level - 1);
        int w = sizeAt(cols, level), h = sizeAt(rows, level);
        byte[] src = level == 1 ? null : levels.get(level - 2);
        byte[] dst = new byte[w * h];
        IntStream.range(0, h).parallel().forEach(y -> {
            for (int x = 0; x < w; x++) {
                int merged = 0;
                for (int sy = 2 * y; sy < Math.min(srcH, 2 * y + 2); sy++) {
                    for (int sx = 2 * x; sx < Math.min(srcW, 2 * x + 2); sx++) {
                        merged |= src == null ? forest.getCellState(sx, sy).getValue() : src[sy * srcW + sx];
                    }
                }
                dst[y * w + x] = (byte) merged;
            }
        });
        return dst;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Forest forest = this.simulator.getForest();
        int rows = this.simulator.getConfig().getHeight();
        int cols = this.simulator.getConfig().getWidth();
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }
        double cellSize = zoom * Math.min((double) w / cols, (double) h / rows);
        // Clamped here too because resizing the window changes the limits
        panX = clampPan(panX, cols * cellSize, w);
        panY = clampPan(panY, rows * cellSize, h);
        double left = (w - cols * cellSize) / 2 + panX;
        double top = (h - rows * cellSize) / 2 + panY;

        // Finest level where one level cell covers at least MIN_CELL_PIXELS pixels
        int lvl = 0;
        while (cellSize * (1L << lvl) < MIN_CELL_PIXELS) {
            lvl++;
        }
        double size = cellSize * (1L << lvl);
        int lw = sizeAt(cols, lvl), lh = sizeAt(rows, lvl);
        byte[] cells = lvl == 0 ? null : level(lvl);

        if (frame == null || frame.getWidth() != w || frame.getHeight() != h) {
            frame = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        }
        int[] pixels = ((DataBufferInt) frame.getRaster().getDataBuffer()).getData();
        // Column -> cell x once per frame instead of once per pixel (-1 = outside the grid)
        int[] cellX = new int[w];
        for (int x = 0; x < w; x++) {
            int cx = (int) Math.floor((x - left) / size);
            cellX[x] = cx >= 0 && cx < lw ? cx : -1;
        }
        for (int y = 0; y < h; y++) {
            int cy = (int) Math.floor((y - top) / size);
            int out = y * w;
            for (int x = 0; x < w; x++) {
                int cx = cellX[x];
                if (cy < 0 || cy >= lh || cx < 0) {
                    pixels[out + x] = BACKGROUND;
                } else {
                    pixels[out + x] = PALETTE[cells == null ? forest.getCellState(cx, cy).getValue() : cells[cy * lw + cx]];
                }
            }
        }
        g.drawImage(frame, 0, 0, null);
    }
    
}
