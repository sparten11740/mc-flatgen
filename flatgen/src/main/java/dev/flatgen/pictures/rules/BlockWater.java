package dev.flatgen.pictures.rules;

import dev.flatgen.pictures.rules.BlockPicture.Corner;
import dev.flatgen.pictures.rules.BlockPicture.Face;
import dev.flatgen.pictures.rules.BlockPicture.Step;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import java.util.stream.DoubleStream;

/**
 * The water a block holds, as faces a picture draws among the block's own: in each of the block's pixel columns, solid
 * where its downward and upward faces enclose it and wet below the water's level elsewhere, under an overhang too; the
 * water's surface over each column open to it, and its sides along the block's north and east edges, the sides a
 * viewer from the north-east sees.
 */
final class BlockWater {
    /** How high the water stands, in blocks. */
    static final float LEVEL = 14F / BlockPicture.SPRITE_PIXELS;
    private static final int PIXELS = BlockPicture.SPRITE_PIXELS;
    /** How close two heights are to count as one, in blocks. */
    private static final float NEAR = 1E-4F;

    private BlockWater() {
    }

    /** The water's faces for a block of these faces. */
    static List<Face> faces(List<Face> faces) {
        List<List<float[]>> wet = wetColumns(faces);
        List<Face> water = new ArrayList<>(surface(wet));
        for (int along = 0; along < PIXELS; along++) {
            for (float[] part : wet.get(column(PIXELS - 1, along))) {
                water.add(east(along, part));
            }
            for (float[] part : wet.get(column(along, 0))) {
                water.add(north(along, part));
            }
        }
        return water;
    }

    /** The parts of a column below the water's level that nothing solid fills, each a bottom and a top. */
    static List<float[]> wet(List<Float> bottoms, List<Float> tops) {
        List<float[]> wet = new ArrayList<>();
        float from = 0;
        for (float[] solid : solids(bottoms, tops)) {
            if (solid[0] > from + NEAR && from < LEVEL) {
                wet.add(new float[] {from, Math.min(solid[0], LEVEL)});
            }
            from = Math.max(from, solid[1]);
        }
        if (from < LEVEL - NEAR) {
            wet.add(new float[] {from, LEVEL});
        }
        return wet;
    }

    /**
     * A column's solid parts, walked from the ground up: a bottom face starts one, a top face ends it. The game's
     * models leave out the faces where two of their parts touch, so a bottom inside a part, or a top outside one,
     * carries the solid on from where it was.
     */
    private static List<float[]> solids(List<Float> bottoms, List<Float> tops) {
        List<float[]> edges = new ArrayList<>();
        bottoms.forEach(height -> edges.add(new float[] {height, 0}));
        tops.forEach(height -> edges.add(new float[] {height, 1}));
        edges.sort(Comparator.<float[]>comparingDouble(edge -> edge[0]).thenComparingDouble(edge -> -edge[1]));
        List<float[]> solids = new ArrayList<>();
        float start = 0;
        float lastTop = 0;
        boolean inside = false;
        for (float[] edge : edges) {
            if (edge[1] == 0 && !inside) {
                start = edge[0];
                inside = true;
            } else if (edge[1] == 1) {
                solids.add(new float[] {inside ? start : lastTop, edge[0]});
                lastTop = edge[0];
                inside = false;
            }
        }
        if (inside) {
            solids.add(new float[] {start, 1});
        }
        return solids;
    }

    /** Each column's wet parts, by {@link #column}. */
    private static List<List<float[]>> wetColumns(List<Face> faces) {
        List<List<Float>> bottoms = columns();
        List<List<Float>> tops = columns();
        faces.stream().filter(face -> face.facing().equals(Step.UP)).forEach(face -> mark(tops, face));
        faces.stream().filter(face -> face.facing().equals(Step.DOWN)).forEach(face -> mark(bottoms, face));
        List<List<float[]>> wet = new ArrayList<>();
        for (int index = 0; index < PIXELS * PIXELS; index++) {
            wet.add(wet(bottoms.get(index), tops.get(index)));
        }
        return wet;
    }

    private static List<List<Float>> columns() {
        List<List<Float>> columns = new ArrayList<>();
        for (int index = 0; index < PIXELS * PIXELS; index++) {
            columns.add(new ArrayList<>());
        }
        return columns;
    }

    /** Notes a level face's height in each column it covers. */
    private static void mark(List<List<Float>> columns, Face face) {
        float height = (float) face.corners().stream().mapToDouble(Corner::y).average().orElse(0);
        for (int x = Math.max(0, pixel(face, Corner::x, true)); x < Math.min(PIXELS, pixel(face, Corner::x, false));
                x++) {
            for (int z = Math.max(0, pixel(face, Corner::z, true)); z < Math.min(PIXELS,
                    pixel(face, Corner::z, false)); z++) {
                columns.get(column(x, z)).add(height);
            }
        }
    }

    /** Where a face starts or ends along an axis, in the block's pixels. */
    private static int pixel(Face face, ToDoubleFunction<Corner> axis, boolean first) {
        DoubleStream along = face.corners().stream().mapToDouble(axis);
        return (int) Math.round((first ? along.min() : along.max()).orElse(0) * PIXELS);
    }

    private static int column(int x, int z) {
        return x * PIXELS + z;
    }

    /** The surface over each column whose water reaches the level, in rectangles of the same runs across. */
    private static List<Face> surface(List<List<float[]>> wet) {
        List<Face> water = new ArrayList<>();
        List<int[]> open = new ArrayList<>();
        for (int z = 0; z <= PIXELS; z++) {
            open = nextRow(open, z < PIXELS ? surfaceRuns(wet, z) : List.of(), z, water);
        }
        return water;
    }

    /** The runs of a row of columns whose water reaches the level, as their first column and the one after the last. */
    private static List<int[]> surfaceRuns(List<List<float[]>> wet, int z) {
        List<int[]> runs = new ArrayList<>();
        for (int x = 0; x < PIXELS; x++) {
            List<float[]> parts = wet.get(column(x, z));
            boolean open = !parts.isEmpty() && parts.get(parts.size() - 1)[1] >= LEVEL - NEAR;
            if (open && (runs.isEmpty() || runs.get(runs.size() - 1)[1] != x)) {
                runs.add(new int[] {x, x + 1});
            } else if (open) {
                runs.get(runs.size() - 1)[1] = x + 1;
            }
        }
        return runs;
    }

    /**
     * Carries on each open rectangle a row runs the same as, closing the others into surfaces at this row, and opens
     * the row's other runs; the rectangles open after this row.
     */
    private static List<int[]> nextRow(List<int[]> open, List<int[]> runs, int z, List<Face> water) {
        List<int[]> left = new ArrayList<>(runs);
        List<int[]> next = new ArrayList<>();
        for (int[] rectangle : open) {
            Optional<int[]> same = left.stream().filter(run -> run[0] == rectangle[0] && run[1] == rectangle[1])
                    .findFirst();
            same.ifPresentOrElse(run -> next.add(rectangle), () -> water.add(top(rectangle, z)));
            same.ifPresent(left::remove);
        }
        left.forEach(run -> next.add(new int[] {run[0], run[1], z}));
        return next;
    }

    /** The surface over the columns from a rectangle's first row to this one. */
    private static Face top(int[] rectangle, int z) {
        float pixels = PIXELS;
        int x0 = rectangle[0];
        int x1 = rectangle[1];
        int z0 = rectangle[2];
        return new Face(List.of(new Corner(x0 / pixels, LEVEL, z0 / pixels, x0, z0),
                new Corner(x0 / pixels, LEVEL, z / pixels, x0, z), new Corner(x1 / pixels, LEVEL, z / pixels, x1, z),
                new Corner(x1 / pixels, LEVEL, z0 / pixels, x1, z0)), Step.UP, BlockPicture.Placed.WATER_OVER, 0);
    }

    /** The water's side on the block's east edge, over one column, from a wet part's bottom to its top. */
    private static Face east(int z, float[] part) {
        float pixels = PIXELS;
        float z0 = z / pixels;
        float z1 = (z + 1) / pixels;
        return new Face(List.of(new Corner(1, part[1], z1, (1 - z1) * pixels, (1 - part[1]) * pixels),
                new Corner(1, part[0], z1, (1 - z1) * pixels, (1 - part[0]) * pixels),
                new Corner(1, part[0], z0, (1 - z0) * pixels, (1 - part[0]) * pixels),
                new Corner(1, part[1], z0, (1 - z0) * pixels, (1 - part[1]) * pixels)), Step.EAST,
                BlockPicture.Placed.WATER_OVER, 0);
    }

    /** The water's side on the block's north edge, over one column, from a wet part's bottom to its top. */
    private static Face north(int x, float[] part) {
        float pixels = PIXELS;
        float x0 = x / pixels;
        float x1 = (x + 1) / pixels;
        return new Face(List.of(new Corner(x1, part[1], 0, (1 - x1) * pixels, (1 - part[1]) * pixels),
                new Corner(x1, part[0], 0, (1 - x1) * pixels, (1 - part[0]) * pixels),
                new Corner(x0, part[0], 0, (1 - x0) * pixels, (1 - part[0]) * pixels),
                new Corner(x0, part[1], 0, (1 - x0) * pixels, (1 - part[1]) * pixels)), Step.NORTH,
                BlockPicture.Placed.WATER_OVER, 0);
    }
}
