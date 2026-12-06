package dev.flatgen.pictures.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** A block's model faces as the column and the angled picture lay them out. */
class BlockPictureTest {
    private static final float NEAR = 1e-4F;
    private static final BlockPicture.Step SOUTH = new BlockPicture.Step(0, 0, 1);
    private static final BlockPicture.Step WEST = new BlockPicture.Step(-1, 0, 0);
    private static final BlockPicture.Step DOWN = new BlockPicture.Step(0, -1, 0);

    @Test
    void drawsAWholeBlocksNorthFaceOverTheWholeSidePicture() {
        List<BlockPicture.Placed> placed = BlockPicture.side(box(0, 0, 0, 1, 1, 1), false);
        assertEquals(1, placed.size());
        BlockPicture.Placed face = placed.get(0);
        assertCorner(face, 0, 0, 0, 0);
        assertCorner(face, 16, 16, 1, 1);
        assertEquals(List.of(0, 0, 16, 16), List.of(face.u0(), face.v0(), face.u1(), face.v1()));
    }

    @Test
    void drawsABottomSlabsNorthFaceOverTheLowerHalfFromItsSpritesLowerHalf() {
        BlockPicture.Placed face = BlockPicture.side(box(0, 0, 0, 1, 0.5F, 1), false).get(0);
        assertEquals(List.of(0, 8, 16, 16), List.of(face.u0(), face.v0(), face.u1(), face.v1()));
        assertCorner(face, 0, 8, 0, 0.5F);
        assertCorner(face, 16, 16, 1, 1);
    }

    @Test
    void showsStairsFacingEastWithTheirStepOnTheLeftAsFromTheNorth() {
        List<BlockPicture.Face> stairs = new ArrayList<>(box(0, 0, 0, 1, 0.5F, 1));
        stairs.addAll(box(0.5F, 0.5F, 0, 1, 1, 1));
        List<BlockPicture.Placed> placed = BlockPicture.side(stairs, false);
        assertEquals(2, placed.size());
        BlockPicture.Placed step = placed.stream().filter(face -> face.face() >= 6).findFirst().orElseThrow();
        assertEquals(0, step.transform().x(step.u0(), step.v0()), NEAR);
        assertEquals(0.5F, step.transform().x(step.u1(), step.v0()), NEAR);
    }

    @Test
    void drawsAMirroredFaceWithItsSpriteBackToFrontRatherThanTurnedAway() {
        BlockPicture.Face mirrored = face(BlockPicture.Step.NORTH, corner(1, 1, 0, 16, 0), corner(1, 0, 0, 16, 16),
                corner(0, 0, 0, 0, 16), corner(0, 1, 0, 0, 0));
        BlockPicture.Placed placed = BlockPicture.side(List.of(mirrored), false).get(0);
        assertTrue(placed.mirrored());
        BlockPicture.Transform transform = placed.transform();
        assertTrue(transform.a() * transform.d() - transform.b() * transform.c() > 0);
        assertCorner(placed, 0, 0, 0, 0);
        assertCorner(placed, 16, 16, 1, 1);
        assertTrue(!BlockPicture.side(box(0, 0, 0, 1, 1, 1), false).get(0).mirrored());
    }

    @Test
    void putsTheWaterABlockHoldsBehindIt() {
        List<BlockPicture.Placed> side = BlockPicture.side(box(0, 0, 0, 1, 0.5F, 1), true);
        assertEquals(BlockPicture.Placed.WATER, side.get(0).face());
        assertCorner(side.get(0), 0, 0, 0, 0);
        assertCorner(side.get(0), 16, 16, 1, 1);
        List<BlockPicture.Placed> angled = BlockPicture.angled(box(0, 0, 0, 1, 0.5F, 1), true);
        assertEquals(List.of(BlockPicture.Placed.WATER, BlockPicture.Placed.WATER),
                angled.subList(0, 2).stream().map(BlockPicture.Placed::face).toList());
    }

    @Test
    void laysTheWatersSurfaceOverThePartsLowerThanItAtAnAngle() {
        List<BlockPicture.Placed> slab = BlockPicture.angled(box(0, 0, 0, 1, 0.5F, 1), true);
        assertEquals(1, slab.stream().filter(placed -> placed.face() == BlockPicture.Placed.WATER_OVER).count());
        assertTrue(BlockPicture.angled(box(0, 0, 0, 1, 0.5F, 1), false).stream()
                .noneMatch(placed -> placed.face() < 0));
    }

    @Test
    void findsTheWaterOnlyWhereTheBlockLeavesRoom() {
        List<BlockPicture.Face> stairs = new ArrayList<>(box(0, 0, 0, 1, 0.5F, 1));
        stairs.addAll(box(0.5F, 0.5F, 0, 1, 1, 1));
        List<BlockPicture.Face> water = BlockPicture.waterTops(stairs);
        assertEquals(1, water.size());
        List<BlockPicture.Corner> corners = water.get(0).corners();
        assertEquals(0, corners.stream().mapToDouble(BlockPicture.Corner::x).min().orElseThrow(), 0.001);
        assertEquals(0.5, corners.stream().mapToDouble(BlockPicture.Corner::x).max().orElseThrow(), 0.001);
        assertEquals(1, corners.stream().mapToDouble(BlockPicture.Corner::z).max().orElseThrow(), 0.001);
        assertEquals(BlockPicture.WATER_LEVEL, corners.get(0).y(), 0.001);
        assertEquals(List.of(), BlockPicture.waterTops(box(0, 0, 0, 1, 1, 1)));
    }

    @Test
    void showsTheTopAndTheNorthAndEastFacesAtAnAngleEachLitAsTheInventoryLightsIt() {
        List<BlockPicture.Face> cube = box(0, 0, 0, 1, 1, 1);
        List<BlockPicture.Placed> placed = BlockPicture.angled(cube, false);
        Set<BlockPicture.Step> shown = placed.stream().map(face -> cube.get(face.face()).facing())
                .collect(Collectors.toSet());
        assertEquals(Set.of(BlockPicture.Step.UP, BlockPicture.Step.NORTH, BlockPicture.Step.EAST), shown);
        assertEquals(1F, shade(placed, cube, BlockPicture.Step.UP), NEAR);
        assertEquals(0.6F, shade(placed, cube, BlockPicture.Step.NORTH), NEAR);
        assertEquals(0.8F, shade(placed, cube, BlockPicture.Step.EAST), NEAR);
    }

    @Test
    void putsTheEastFaceOnTheLeftAndTheNorthFaceOnTheRightTheirSpritesRunningLeftToRight() {
        List<BlockPicture.Face> cube = box(0, 0, 0, 1, 1, 1);
        for (BlockPicture.Placed face : BlockPicture.angled(cube, false)) {
            BlockPicture.Step facing = cube.get(face.face()).facing();
            float left = face.transform().x(0, 8);
            float right = face.transform().x(16, 8);
            if (facing.equals(BlockPicture.Step.NORTH)) {
                assertTrue(left >= 0.5F - NEAR && right > left, "north: " + left + " to " + right);
            }
            if (facing.equals(BlockPicture.Step.EAST)) {
                assertTrue(right <= 0.5F + NEAR && right > left, "east: " + left + " to " + right);
            }
        }
    }

    @Test
    void drawsAStepOverTheSlabItStandsOn() {
        List<BlockPicture.Face> stairs = new ArrayList<>(box(0, 0, 0, 1, 0.5F, 1));
        stairs.addAll(box(0.5F, 0.5F, 0, 1, 1, 1));
        List<Integer> order = BlockPicture.angled(stairs, false).stream().map(BlockPicture.Placed::face).toList();
        int slabTop = 0;
        assertTrue(order.indexOf(slabTop) < order.indexOf(6), "the slab's top before the step's: " + order);
    }

    @Test
    void keepsTheWholeBlockInsideTheAngledPicture() {
        for (BlockPicture.Placed face : BlockPicture.angled(box(0, 0, 0, 1, 1, 1), false)) {
            float[] corners = {face.transform().x(face.u0(), face.v0()), face.transform().x(face.u1(), face.v1()),
                face.transform().y(face.u0(), face.v0()), face.transform().y(face.u1(), face.v1())};
            for (float corner : corners) {
                assertTrue(corner >= -NEAR && corner <= 1 + NEAR, "outside the picture: " + corner);
            }
        }
    }

    private static float shade(List<BlockPicture.Placed> placed, List<BlockPicture.Face> faces,
            BlockPicture.Step facing) {
        return placed.stream().filter(face -> faces.get(face.face()).facing().equals(facing)).findFirst()
                .orElseThrow().shade();
    }

    private static void assertCorner(BlockPicture.Placed face, float u, float v, float x, float y) {
        assertEquals(x, face.transform().x(u, v), NEAR, "across at " + u + "," + v);
        assertEquals(y, face.transform().y(u, v), NEAR, "down at " + u + "," + v);
    }

    /** A box's six faces as the game's models give them: up, north, east, south, west, down, each with its own UVs. */
    private static List<BlockPicture.Face> box(float x0, float y0, float z0, float x1, float y1, float z1) {
        float p = BlockPicture.SPRITE_PIXELS;
        return List.of(
                face(BlockPicture.Step.UP, corner(x0, y1, z0, x0 * p, z0 * p), corner(x0, y1, z1, x0 * p, z1 * p),
                        corner(x1, y1, z1, x1 * p, z1 * p), corner(x1, y1, z0, x1 * p, z0 * p)),
                face(BlockPicture.Step.NORTH, corner(x1, y1, z0, (1 - x1) * p, (1 - y1) * p),
                        corner(x1, y0, z0, (1 - x1) * p, (1 - y0) * p), corner(x0, y0, z0, (1 - x0) * p, (1 - y0) * p),
                        corner(x0, y1, z0, (1 - x0) * p, (1 - y1) * p)),
                face(BlockPicture.Step.EAST, corner(x1, y1, z1, (1 - z1) * p, (1 - y1) * p),
                        corner(x1, y0, z1, (1 - z1) * p, (1 - y0) * p), corner(x1, y0, z0, (1 - z0) * p, (1 - y0) * p),
                        corner(x1, y1, z0, (1 - z0) * p, (1 - y1) * p)),
                face(SOUTH, corner(x0, y1, z1, x0 * p, (1 - y1) * p), corner(x0, y0, z1, x0 * p, (1 - y0) * p),
                        corner(x1, y0, z1, x1 * p, (1 - y0) * p), corner(x1, y1, z1, x1 * p, (1 - y1) * p)),
                face(WEST, corner(x0, y1, z0, z0 * p, (1 - y1) * p), corner(x0, y0, z0, z0 * p, (1 - y0) * p),
                        corner(x0, y0, z1, z1 * p, (1 - y0) * p), corner(x0, y1, z1, z1 * p, (1 - y1) * p)),
                face(DOWN, corner(x0, y0, z1, x0 * p, z1 * p), corner(x0, y0, z0, x0 * p, z0 * p),
                        corner(x1, y0, z0, x1 * p, z0 * p), corner(x1, y0, z1, x1 * p, z1 * p)));
    }

    private static BlockPicture.Face face(BlockPicture.Step facing, BlockPicture.Corner... corners) {
        return new BlockPicture.Face(List.of(corners), facing, 0, 0);
    }

    private static BlockPicture.Corner corner(float x, float y, float z, float u, float v) {
        return new BlockPicture.Corner(x, y, z, u, v);
    }
}
