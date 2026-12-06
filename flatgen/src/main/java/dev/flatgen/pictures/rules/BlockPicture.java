package dev.flatgen.pictures.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.DoubleStream;

/**
 * How a block's model faces lie in a picture of it (F34): from the side, as the editor's column shows a block, or at an
 * angle, as the inventory shows one, its top, its east face on the left and its north face on the right. Each face
 * shows the part of its sprite its model gives it, drawn through a transform that takes the sprite's pixels to where
 * the face lies, so a block shows in its state with its own textures; water, where it holds some, lies behind the
 * block.
 */
public final class BlockPicture {
    /** The pixels across a sprite, as a model's texture coordinates count them. */
    public static final int SPRITE_PIXELS = 16;
    /** Half the width of a block at an angle, as a share of the picture. */
    private static final float ACROSS = 0.43F;
    /** How far a block's top falls toward the back at an angle, as a share of the picture. */
    private static final float BACK = 0.25F;
    /** How tall a block's side stands at an angle, as a share of the picture. */
    private static final float UP = 0.5F;
    /** Where the viewer of a block at an angle looks from: above, to the north-east. */
    private static final float[] VIEWER = {1, 1, -1};
    private static final float SHADE_SIDE = 0.6F;
    private static final float SHADE_TOP = 0.4F;
    private static final float SHADE_EAST = 0.2F;
    private static final int CORNERS = 4;
    /** How high the water a block holds stands in it, in blocks. */
    static final float WATER_LEVEL = 14F / SPRITE_PIXELS;

    private BlockPicture() {
    }

    /**
     * A corner of a face.
     *
     * @param x where it lies across the block, west to east, 0 to 1
     * @param y how high, 0 to 1
     * @param z where it lies north to south, 0 to 1
     * @param u where it lies across the face's sprite, in its pixels
     * @param v where it lies down the face's sprite, in its pixels
     */
    public record Corner(float x, float y, float z, float u, float v) {
    }

    /**
     * A face of a block's model.
     *
     * @param corners its four corners, in the model's order
     * @param facing  the way the model says it faces, a step along an axis, which settles which side is its front
     * @param sprite  which sprite it shows, as the caller counts them
     * @param tint    its tint, as the caller gives it
     */
    public record Face(List<Corner> corners, Step facing, int sprite, int tint) {
        public Face {
            corners = List.copyOf(corners);
        }
    }

    /**
     * A step along an axis: one of a block's six sides.
     *
     * @param x west to east
     * @param y down to up
     * @param z north to south
     */
    public record Step(int x, int y, int z) {
        public static final Step UP = new Step(0, 1, 0);
        public static final Step NORTH = new Step(0, 0, -1);
        public static final Step EAST = new Step(1, 0, 0);
    }

    /**
     * Where a sprite's pixels go: a pixel at {@code (u, v)} goes to {@code (a·u + c·v + e, b·u + d·v + f)}, the picture
     * spanning 0 to 1 across and down.
     */
    public record Transform(float a, float b, float c, float d, float e, float f) {
        /** Where a sprite's pixel goes across the picture. */
        public float x(float u, float v) {
            return a * u + c * v + e;
        }

        /** Where a sprite's pixel goes down the picture. */
        public float y(float u, float v) {
            return b * u + d * v + f;
        }
    }

    /**
     * A face as the picture draws it, in drawing order.
     *
     * @param face      the face's place among those given, {@link #WATER} for the water behind the block, or
     *                  {@link #WATER_OVER} for the water over it
     * @param transform where its sprite's pixels go
     * @param u0        the first pixel across the sprite it shows
     * @param v0        the first pixel down
     * @param u1        the pixel across after the last
     * @param v1        the pixel down after the last
     * @param shade     how bright it is, 1 for a face in full light
     * @param mirrored  whether its sprite is drawn back to front across, its transform turned round to match, as a
     *                  transform that mirrors would turn the face's back toward the viewer, which drawing leaves out
     */
    public record Placed(int face, Transform transform, int u0, int v0, int u1, int v1, float shade,
            boolean mirrored) {
        /** The face that stands for the water a block holds, behind it. */
        public static final int WATER = -1;
        /** The face that stands for the same water over the block, which the block would otherwise hide. */
        public static final int WATER_OVER = -2;
    }

    /**
     * The block from the side, as the column shows it: its faces toward the north, the farthest first, the block's east
     * on the picture's left, as from the north; water first where the block holds some.
     */
    public static List<Placed> side(List<Face> faces, boolean water) {
        List<Placed> placed = new ArrayList<>();
        if (water) {
            placed.add(place(Placed.WATER, waterFace(Step.NORTH), BlockPicture::fromNorth, 1F).orElseThrow());
        }
        order(faces, face -> -middle(face).z(), BlockPicture::facesNorth).forEach(index ->
                place(index, faces.get(index), BlockPicture::fromNorth, 1F).ifPresent(placed::add));
        return placed;
    }

    /**
     * The block at an angle, as the inventory shows it: the faces the viewer sees, the farthest first, each lit as the
     * inventory lights it, the top brightest, then the east face on the left; where the block holds water, the water's
     * two sides behind the block, and its surface over the parts lower than it, among the block's faces by depth.
     */
    public static List<Placed> angled(List<Face> faces, boolean water) {
        List<Placed> placed = new ArrayList<>();
        List<Face> all = new ArrayList<>(faces);
        if (water) {
            List.of(Step.NORTH, Step.EAST).forEach(side -> place(Placed.WATER, waterFace(side), BlockPicture::atAnAngle,
                    shade(normal(waterFace(side)))).ifPresent(placed::add));
            all.addAll(waterTops(faces));
        }
        order(all, face -> depth(middle(face)), face -> dot(normal(face), VIEWER) > 0).forEach(index ->
                place(index < faces.size() ? index : Placed.WATER_OVER, all.get(index), BlockPicture::atAnAngle,
                        index < faces.size() ? shade(normal(all.get(index))) : 1F).ifPresent(placed::add));
        return placed;
    }

    /**
     * The water's surface over the parts of the block lower than it: over each of the block's pixel columns whose top,
     * as its upward faces give it, stands below the water, in rectangles of the same runs across.
     */
    static List<Face> waterTops(List<Face> faces) {
        float[][] tops = new float[SPRITE_PIXELS][SPRITE_PIXELS];
        for (float[] row : tops) {
            Arrays.fill(row, -1);
        }
        faces.stream().filter(face -> face.facing().equals(Step.UP)).forEach(face -> raise(tops, face));
        List<Face> water = new ArrayList<>();
        List<int[]> open = new ArrayList<>();
        for (int z = 0; z <= SPRITE_PIXELS; z++) {
            open = nextRow(open, z < SPRITE_PIXELS ? wetRuns(tops, z) : List.of(), z, water);
        }
        return water;
    }

    /** Raises the columns an upward face covers to its height. */
    private static void raise(float[][] tops, Face face) {
        int x0 = pixel(face, Corner::x, true);
        int x1 = pixel(face, Corner::x, false);
        int z0 = pixel(face, Corner::z, true);
        int z1 = pixel(face, Corner::z, false);
        float y = (float) face.corners().stream().mapToDouble(Corner::y).max().orElse(0);
        for (int x = Math.max(0, x0); x < Math.min(SPRITE_PIXELS, x1); x++) {
            for (int z = Math.max(0, z0); z < Math.min(SPRITE_PIXELS, z1); z++) {
                tops[x][z] = Math.max(tops[x][z], y);
            }
        }
    }

    /** Where a face starts or ends along an axis, in the block's pixels. */
    private static int pixel(Face face, ToDoubleFunction<Corner> axis, boolean first) {
        DoubleStream along = face.corners().stream().mapToDouble(axis);
        return (int) Math.round((first ? along.min() : along.max()).orElse(0) * SPRITE_PIXELS);
    }

    /** The runs of one row of columns that stand below the water, as their first column and the one after the last. */
    private static List<int[]> wetRuns(float[][] tops, int z) {
        List<int[]> runs = new ArrayList<>();
        for (int x = 0; x < SPRITE_PIXELS; x++) {
            boolean wet = tops[x][z] < WATER_LEVEL;
            if (wet && (runs.isEmpty() || runs.get(runs.size() - 1)[1] != x)) {
                runs.add(new int[] {x, x + 1});
            } else if (wet) {
                runs.get(runs.size() - 1)[1] = x + 1;
            }
        }
        return runs;
    }

    /**
     * Carries on each open rectangle a row runs the same as, closing the others into water at this row, and opens the
     * row's other runs; the rectangles open after this row.
     */
    private static List<int[]> nextRow(List<int[]> open, List<int[]> runs, int z, List<Face> water) {
        List<int[]> left = new ArrayList<>(runs);
        List<int[]> next = new ArrayList<>();
        for (int[] rectangle : open) {
            Optional<int[]> same = left.stream().filter(run -> run[0] == rectangle[0] && run[1] == rectangle[1])
                    .findFirst();
            same.ifPresentOrElse(run -> next.add(rectangle), () -> water.add(waterTop(rectangle, z)));
            same.ifPresent(left::remove);
        }
        left.forEach(run -> next.add(new int[] {run[0], run[1], z}));
        return next;
    }

    /** The water's surface over the columns from a rectangle's first to this row. */
    private static Face waterTop(int[] rectangle, int z) {
        float pixels = SPRITE_PIXELS;
        int x0 = rectangle[0];
        int x1 = rectangle[1];
        int z0 = rectangle[2];
        return new Face(List.of(new Corner(x0 / pixels, WATER_LEVEL, z0 / pixels, x0, z0),
                new Corner(x0 / pixels, WATER_LEVEL, z / pixels, x0, z),
                new Corner(x1 / pixels, WATER_LEVEL, z / pixels, x1, z),
                new Corner(x1 / pixels, WATER_LEVEL, z0 / pixels, x1, z0)), Step.UP, Placed.WATER_OVER, 0);
    }

    /** A side of the whole block as water fills it, its sprite shown whole. */
    static Face waterFace(Step side) {
        float[][] square = {{0, 0}, {0, SPRITE_PIXELS}, {SPRITE_PIXELS, SPRITE_PIXELS}, {SPRITE_PIXELS, 0}};
        List<Corner> corners = new ArrayList<>();
        for (int index = 0; index < CORNERS; index++) {
            float along = square[index][0] / SPRITE_PIXELS;
            float down = square[index][1] / SPRITE_PIXELS;
            corners.add(cubeCorner(side, along, down, square[index][0], square[index][1]));
        }
        return new Face(corners, side, Placed.WATER, 0);
    }

    private static Corner cubeCorner(Step side, float along, float down, float u, float v) {
        if (side.equals(Step.UP)) {
            return new Corner(along, 1, down, u, v);
        }
        if (side.equals(Step.EAST)) {
            return new Corner(1, 1 - down, 1 - along, u, v);
        }
        return new Corner(1 - along, 1 - down, 0, u, v);
    }

    /** The places of the faces kept, sorted by the key, smallest first. */
    private static List<Integer> order(List<Face> faces, ToDoubleFunction<Face> key, Predicate<Face> kept) {
        List<Integer> indices = new ArrayList<>();
        for (int index = 0; index < faces.size(); index++) {
            if (kept.test(faces.get(index))) {
                indices.add(index);
            }
        }
        indices.sort(Comparator.comparingDouble(index -> key.applyAsDouble(faces.get(index))));
        return indices;
    }

    /**
     * The face drawn through the transform from three of its corners, its sprite's pixels to where the projection puts
     * them; none for a face whose sprite pixels lie on a line.
     */
    private static Optional<Placed> place(int index, Face face, Projection projection, float shade) {
        List<Corner> corners = face.corners();
        Corner first = corners.get(0);
        Corner second = corners.get(1);
        Corner third = corners.get(2);
        float du1 = second.u() - first.u();
        float dv1 = second.v() - first.v();
        float du2 = third.u() - first.u();
        float dv2 = third.v() - first.v();
        float determinant = du1 * dv2 - du2 * dv1;
        if (Math.abs(determinant) < 1e-6F) {
            return Optional.empty();
        }
        float[] p0 = projection.at(first);
        float[] p1 = projection.at(second);
        float[] p2 = projection.at(third);
        float a = ((p1[0] - p0[0]) * dv2 - (p2[0] - p0[0]) * dv1) / determinant;
        float c = (du1 * (p2[0] - p0[0]) - du2 * (p1[0] - p0[0])) / determinant;
        float b = ((p1[1] - p0[1]) * dv2 - (p2[1] - p0[1]) * dv1) / determinant;
        float d = (du1 * (p2[1] - p0[1]) - du2 * (p1[1] - p0[1])) / determinant;
        float e = p0[0] - a * first.u() - c * first.v();
        float f = p0[1] - b * first.u() - d * first.v();
        int u0 = (int) Math.floor(corners.stream().mapToDouble(Corner::u).min().orElse(0));
        int u1 = (int) Math.ceil(corners.stream().mapToDouble(Corner::u).max().orElse(0));
        int v0 = (int) Math.floor(corners.stream().mapToDouble(Corner::v).min().orElse(0));
        int v1 = (int) Math.ceil(corners.stream().mapToDouble(Corner::v).max().orElse(0));
        if (a * d - b * c >= 0) {
            return Optional.of(new Placed(index, new Transform(a, b, c, d, e, f), u0, v0, u1, v1, shade, false));
        }
        Transform turned = new Transform(-a, -b, c, d, e + a * (u0 + u1), f + b * (u0 + u1));
        return Optional.of(new Placed(index, turned, u0, v0, u1, v1, shade, true));
    }

    /** Where a point of the block lies in a picture. */
    private interface Projection {
        float[] at(Corner corner);
    }

    private static float[] fromNorth(Corner corner) {
        return new float[] {1 - corner.x(), 1 - corner.y()};
    }

    private static float[] atAnAngle(Corner corner) {
        float across = 0.5F + ((1 - corner.x()) - corner.z()) * ACROSS;
        float down = 1 - ((1 - corner.x()) + corner.z()) * BACK - corner.y() * UP;
        return new float[] {across, down};
    }

    private static boolean facesNorth(Face face) {
        return normal(face)[2] < -0.5F;
    }

    /** How near the viewer of a block at an angle a point is, larger nearer. */
    private static double depth(Corner point) {
        return point.x() - point.z() + point.y();
    }

    private static float shade(float[] normal) {
        return SHADE_SIDE + SHADE_TOP * Math.max(0, normal[1]) + SHADE_EAST * Math.max(0, normal[0]);
    }

    private static Corner middle(Face face) {
        float x = 0;
        float y = 0;
        float z = 0;
        for (Corner corner : face.corners()) {
            x += corner.x() / CORNERS;
            y += corner.y() / CORNERS;
            z += corner.z() / CORNERS;
        }
        return new Corner(x, y, z, 0, 0);
    }

    /** The face's normal, of length 1, turned toward the way the model says it faces. */
    static float[] normal(Face face) {
        Corner first = face.corners().get(0);
        Corner second = face.corners().get(1);
        Corner third = face.corners().get(2);
        float[] one = {second.x() - first.x(), second.y() - first.y(), second.z() - first.z()};
        float[] two = {third.x() - first.x(), third.y() - first.y(), third.z() - first.z()};
        float[] cross = {one[1] * two[2] - one[2] * two[1], one[2] * two[0] - one[0] * two[2],
            one[0] * two[1] - one[1] * two[0]};
        float length = (float) Math.sqrt(dot(cross, cross));
        if (length < 1e-6F) {
            return new float[] {face.facing().x(), face.facing().y(), face.facing().z()};
        }
        float sign = dot(cross, new float[] {face.facing().x(), face.facing().y(), face.facing().z()}) < 0 ? -1 : 1;
        return new float[] {sign * cross[0] / length, sign * cross[1] / length, sign * cross[2] / length};
    }

    private static float dot(float[] one, float[] two) {
        return one[0] * two[0] + one[1] * two[1] + one[2] * two[2];
    }
}
