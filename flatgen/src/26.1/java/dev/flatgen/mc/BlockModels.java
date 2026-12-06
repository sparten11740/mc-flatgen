package dev.flatgen.mc;

import dev.flatgen.pictures.rules.BlockPicture;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3fc;

/**
 * A block's model as this version bakes it, for {@link BlockSides}: the faces of its parts, each corner where it lies
 * in the block and on its sprite, tinted by the block's tint sources, and its particle.
 */
final class BlockModels {
    /** What a tint source answers for a block with no colour of its own, without a world to ask. */
    private static final int NO_COLOR = -1;
    /** The seed the parts are picked with, so a block with random variants always looks the same. */
    private static final long SEED = 42L;
    /** The sides a model files its faces under: none, for those inside the block, then each of the six. */
    private static final List<Direction> SIDES = Arrays.asList(null, Direction.DOWN, Direction.UP, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST);
    private static final int CORNERS = 4;

    private BlockModels() {
    }

    /** Every face of the block's model. */
    static List<BlockSides.ModelFace> faces(BlockState state) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        model(state).collectParts(RandomSource.create(SEED), parts);
        List<BlockSides.ModelFace> faces = new ArrayList<>();
        for (BlockStateModelPart part : parts) {
            for (Direction side : SIDES) {
                part.getQuads(side).forEach(quad -> faces.add(face(state, quad)));
            }
        }
        return faces;
    }

    /** The sprite a block's particles show, which stands for a block without faces of its own. */
    static TextureAtlasSprite particle(BlockState state) {
        return model(state).particleMaterial().sprite();
    }

    private static BlockStateModel model(BlockState state) {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
    }

    private static BlockSides.ModelFace face(BlockState state, BakedQuad quad) {
        List<BlockPicture.Corner> corners = new ArrayList<>();
        for (int corner = 0; corner < CORNERS; corner++) {
            Vector3fc position = quad.position(corner);
            corners.add(BlockSides.corner(quad.materialInfo().sprite(), position.x(), position.y(), position.z(),
                    UVPair.unpackU(quad.packedUV(corner)), UVPair.unpackV(quad.packedUV(corner))));
        }
        BakedQuad.MaterialInfo material = quad.materialInfo();
        BlockTintSource source = material.isTinted()
                ? Minecraft.getInstance().getBlockColors().getTintSource(state, material.tintIndex()) : null;
        int tint = source == null ? BlockSides.UNTINTED : source.color(state);
        return new BlockSides.ModelFace(material.sprite(), tint == NO_COLOR ? BlockSides.UNTINTED
                : tint & BlockSides.UNTINTED, BlockSides.step(quad.direction()), corners);
    }
}
