package fr.alexandreleborgne.fire.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import fr.alexandreleborgne.fire.core.model.Forest;

/**
 * Zoom-out pyramid of a forest: level L draws each block of 2^L x 2^L cells as one,
 * in the color of its gravest cell. Levels are built lazily and updated cell by cell on step moves.
 */
class ForestLevels {
    private Forest forest;
    /** levels.get(i) = level i+1: each cell is the OR (= gravest, since TREE=0, ASH=1, FIRE=3) of 2x2 cells below. */
    private final List<byte[]> levels = new ArrayList<>();

    ForestLevels(Forest forest) {
        this.forest = forest;
    }

    /** Call when the whole forest changed (new simulation): drops the cached levels. */
    void setForest(Forest forest) {
        this.forest = forest;
        levels.clear();
    }

    /** Level L (>= 1) of the pyramid, built lazily since the last setForest. */
    byte[] level(int level) {
        while (levels.size() < level) {
            levels.add(downsample(forest, levels.isEmpty() ? null : levels.get(levels.size() - 1), levels.size() + 1));
        }
        return levels.get(level - 1);
    }

    /**
     * Call when the forest changed only at these cells, given as y * width + x (e.g. a step move):
     * updates their blocks in the cached levels instead of rebuilding them.
     */
    void cellsChanged(List<int[]> changed) {
        int cols = forest.getWidth();
        for (int[] cells : changed) {
            for (int cell : cells) {
                for (int l = 1; l <= levels.size(); l++) {
                    // Block of level l holding the cell
                    int x = (cell % cols) >> l;
                    int y = (cell / cols) >> l;
                    byte[] dst = levels.get(l - 1);
                    int i = y * sizeAt(cols, l) + x;
                    byte merged = merge(forest, l == 1 ? null : levels.get(l - 2), l, x, y);
                    // Same block value: the levels above see no change from this cell
                    if (dst[i] == merged) {
                        break;
                    }
                    dst[i] = merged;
                }
            }
        }
    }

    /** Cells per row (or column) at level L, for n cells at level 0. */
    static int sizeAt(int n, int level) {
        return (int) ((n + (1L << level) - 1) >> level);
    }

    /** Builds level L from {@code src} = level L-1 (null for L = 1: read the forest itself), rows in parallel. */
    private static byte[] downsample(Forest forest, byte[] src, int level) {
        int w = sizeAt(forest.getWidth(), level), h = sizeAt(forest.getHeight(), level);
        byte[] dst = new byte[w * h];
        IntStream.range(0, h).parallel().forEach(y -> {
            for (int x = 0; x < w; x++) {
                dst[y * w + x] = merge(forest, src, level, x, y);
            }
        });
        return dst;
    }

    /** Cell (x, y) of level L: the OR of its up to 2x2 cells in {@code src} = level L-1 (null: the forest). */
    private static byte merge(Forest forest, byte[] src, int level, int x, int y) {
        int srcW = sizeAt(forest.getWidth(), level - 1), srcH = sizeAt(forest.getHeight(), level - 1);
        int merged = 0;
        for (int sy = 2 * y; sy < Math.min(srcH, 2 * y + 2); sy++) {
            for (int sx = 2 * x; sx < Math.min(srcW, 2 * x + 2); sx++) {
                merged |= src == null ? forest.getCellState(sx, sy).getValue() : src[sy * srcW + sx];
            }
        }
        return (byte) merged;
    }
}
