package fr.alexandreleborgne.fire.gui;

import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.List;

import javax.swing.JPanel;

import fr.alexandreleborgne.fire.core.model.Forest;

/** 
 * Forest grid drawn by levels:<br>
 *  
 *  - when cells get smaller than MIN_CELL_PIXELS, blocks of 2^level x 2^level cells are drawn as one, in the color of their gravest cell. <br>
 *  - Mouse wheel zooms on the cursor, drag pans, double-click fits the whole grid again. */
public class ForestView extends JPanel {
    private Forest forest;
    /** 1 = whole grid fits the panel. */
    private double zoom = 1;
    /** Pixel shift of the grid from its centered position. */
    private double panX;
    private double panY;

    /** Smallest on-screen size of a level cell, so a lone fire stays visible zoomed out. */
    private static final int MIN_CELL_PIXELS = 4;
    private static final int BACKGROUND = 0x202020;
    /** Indexed by State.getValue(). CATCHING_FIRE (light orange): the fires of the next step. */
    static final int[] PALETTE = { 0x2E7D32, 0x757575, 0xFFB74D, 0xFF6D00 };

    private final ForestLevels levels;
    private BufferedImage frame;

    public ForestView(Forest forest) {
        this.forest = forest;
        this.levels = new ForestLevels(forest);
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

    /**
     * Call when the whole forest changed (new simulation): drops the cached levels.
     * Keeps the zoom if the grid size is the same.
     */
    public void setForest(Forest forest) {
        if (forest.getWidth() != this.forest.getWidth() || forest.getHeight() != this.forest.getHeight()) {
            resetView();
        }
        this.forest = forest;
        levels.setForest(forest);
        repaint();
    }

    /**
     * Call when the forest changed only at these cells, given as y * width + x (e.g. a step move):
     * updates their blocks in the cached levels instead of rebuilding them.
     */
    public void cellsChanged(List<int[]> changed) {
        levels.cellsChanged(changed);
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
        int cols = forest.getWidth();
        int rows = forest.getHeight();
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

    @Override
    protected void paintComponent(Graphics g) {
        // No super.paintComponent: the frame below covers every pixel
        int rows = forest.getHeight();
        int cols = forest.getWidth();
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

        if (frame == null || frame.getWidth() != w || frame.getHeight() != h) {
            frame = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        }
        drawCells(((DataBufferInt) frame.getRaster().getDataBuffer()).getData(), w, h, left, top, cellSize);
        g.drawImage(frame, 0, 0, null);
    }

    /** Fills the panel pixels with the grid placed at (left, top), at the finest level whose cells stay visible. */
    private void drawCells(int[] pixels, int w, int h, double left, double top, double cellSize) {
        // Finest level where one level cell covers at least MIN_CELL_PIXELS pixels
        int lvl = 0;
        while (cellSize * (1L << lvl) < MIN_CELL_PIXELS) {
            lvl++;
        }
        double size = cellSize * (1L << lvl);
        int lw = ForestLevels.sizeAt(forest.getWidth(), lvl);
        int lh = ForestLevels.sizeAt(forest.getHeight(), lvl);
        byte[] cells = lvl == 0 ? null : levels.level(lvl);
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
    }
}
