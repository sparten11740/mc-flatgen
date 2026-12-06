package dev.flatgen.mc;

import dev.flatgen.pictures.rules.BlockPicture;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block's model as this version bakes it, for {@link BlockSides}: its faces, each corner where it lies in the block
 * and on its sprite, tinted as the game's block colours tint them without a world to ask, and its particle sprite.
 */
final class BlockModels {
    /** What the game's block colours answer for a block with no colour of its own, without a world to ask. */
    private static final int NO_COLOR = -1;
    /** The seed the faces are picked with, so a block with random variants always looks the same. */
    private static final long SEED = 42L;
    /** The sides a model files its faces under: none, for those inside the block, then each of the six. */
    private static final List<Direction> SIDES = Arrays.asList(null, Direction.DOWN, Direction.UP, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST);
    private static final int CORNERS = 4;
    /** Where a corner's texture coordinates lie among its numbers. */
    private static final int UV = 4;

    private BlockModels() {
    }

    /** Every face of the block's model. */
    static List<BlockSides.ModelFace> faces(BlockState state) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        List<BlockSides.ModelFace> faces = new ArrayList<>();
        for (Direction side : SIDES) {
            model.getQuads(state, side, RandomSource.create(SEED)).forEach(quad -> faces.add(face(state, quad)));
        }
        return faces;
    }

    /** The sprite a block's particles show, which stands for a block without faces of its own. */
    static TextureAtlasSprite particle(BlockState state) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(state).getParticleIcon();
    }

    private static BlockSides.ModelFace face(BlockState state, BakedQuad quad) {
        int[] vertices = quad.getVertices();
        int stride = vertices.length / CORNERS;
        List<BlockPicture.Corner> corners = new ArrayList<>();
        for (int corner = 0; corner < CORNERS; corner++) {
            int at = corner * stride;
            corners.add(BlockSides.corner(quad.getSprite(), Float.intBitsToFloat(vertices[at]),
                    Float.intBitsToFloat(vertices[at + 1]), Float.intBitsToFloat(vertices[at + 2]),
                    Float.intBitsToFloat(vertices[at + UV]), Float.intBitsToFloat(vertices[at + UV + 1])));
        }
        int tint = quad.isTinted()
                ? Minecraft.getInstance().getBlockColors().getColor(state, null, null, quad.getTintIndex())
                : BlockSides.UNTINTED;
        return new BlockSides.ModelFace(quad.getSprite(), tint == NO_COLOR ? BlockSides.UNTINTED : tint,
                BlockSides.step(quad.getDirection()), corners);
    }
}
