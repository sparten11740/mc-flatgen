package dev.flatgen.pictures.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The water a block holds: only where the block leaves room, its surface at the level and its north and east sides. */
class BlockWaterTest {
    private static final float NEAR = 0.001F;

    @Test
    void fillsAColumnFromTheTopOfItsSolidToTheLevel() {
        List<float[]> wet = BlockWater.wet(List.of(0F), List.of(0.5F));
        assertEquals(1, wet.size());
        assertEquals(0.5F, wet.get(0)[0], NEAR);
        assertEquals(BlockWater.LEVEL, wet.get(0)[1], NEAR);
    }

    @Test
    void fillsUnderAnOverhang() {
        List<float[]> wet = BlockWater.wet(List.of(0.5F), List.of(1F));
        assertEquals(1, wet.size());
        assertEquals(0F, wet.get(0)[0], NEAR);
        assertEquals(0.5F, wet.get(0)[1], NEAR);
    }

    @Test
    void leavesAFullColumnDry() {
        assertEquals(List.of(), BlockWater.wet(List.of(0F, 0.5F), List.of(0.5F, 1F)));
    }

    @Test
    void readsAPartWithoutTheFaceWhereItTouchesAnotherAsSolid() {
        assertEquals(List.of(), BlockWater.wet(List.of(0F), List.of(0.5F, 1F)));
        assertEquals(List.of(), BlockWater.wet(List.of(0F, 0.5F), List.of(1F)));
    }

    @Test
    void layStairsWaterInTheirOpenHalfWithItsNorthSideAndNoEastSide() {
        List<BlockPicture.Face> stairs = new ArrayList<>(BlockPictureTest.box(0, 0, 0, 1, 0.5F, 1));
        stairs.addAll(BlockPictureTest.box(0.5F, 0.5F, 0, 1, 1, 1));
        List<BlockPicture.Face> water = BlockWater.faces(stairs);
        List<BlockPicture.Face> tops = water.stream().filter(face -> face.facing().equals(BlockPicture.Step.UP))
                .toList();
        assertEquals(1, tops.size());
        assertEquals(0.5, tops.get(0).corners().stream().mapToDouble(BlockPicture.Corner::x).max().orElseThrow(), NEAR);
        assertTrue(water.stream().filter(face -> face.facing().equals(BlockPicture.Step.NORTH))
                .allMatch(face -> face.corners().stream().allMatch(corner -> corner.x() <= 0.5 + NEAR
                        && corner.y() >= 0.5 - NEAR)));
        assertTrue(water.stream().noneMatch(face -> face.facing().equals(BlockPicture.Step.EAST)));
    }

    @Test
    void showsTheWaterUnderAnUpsideDownSlabThroughItsSides() {
        List<BlockPicture.Face> water = BlockWater.faces(BlockPictureTest.box(0, 0.5F, 0, 1, 1, 1));
        assertTrue(water.stream().noneMatch(face -> face.facing().equals(BlockPicture.Step.UP)));
        assertTrue(water.stream().anyMatch(face -> face.facing().equals(BlockPicture.Step.EAST)));
        assertTrue(water.stream().anyMatch(face -> face.facing().equals(BlockPicture.Step.NORTH)));
    }

    @Test
    void holdsNoneInAFullBlock() {
        assertEquals(List.of(), BlockWater.faces(BlockPictureTest.box(0, 0, 0, 1, 1, 1)));
    }
}
