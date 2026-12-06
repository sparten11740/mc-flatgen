package dev.flatgen.mc;

//? if <1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem;
//?}
import dev.flatgen.pictures.rules.BlockPicture;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.client.gui.GuiGraphics;
//? if >=1.21.11 {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.11 {
/*import org.joml.Matrix3x2f;
*///?} else {
import org.joml.Matrix4f;
//?}

/**
 * Blocks as they look, for the editor: from the side, as the column draws a layer, a tile for each block, and at an
 * angle, as the inventory shows a block, for a layer with a state (F34). Each face shows the part of its sprite its
 * model gives it, tinted as the game tints it, with the water a block holds behind it in the biome's colour, so a block
 * shows in its state. A block without faces toward the viewer (water, lava, plants from the side) is drawn with its
 * particle sprite. Looked up once per block and state and kept, for one screen; textures change when resource packs
 * do, so each screen starts afresh.
 */
public final class BlockSides {
    /** The size a block is drawn at, in GUI pixels, as in the inventory. */
    public static final int TILE = 16;
    /** White, the tint of a face the game does not tint. */
    static final int UNTINTED = 0xFFFFFF;
    /** How opaque the water a block holds is drawn behind it. */
    private static final float WATER_ALPHA = 0.75F;
    /**
     * How many times its surface over the block's lower parts is drawn, the game's water sprite being itself partly
     * see-through: the wood below would otherwise turn it grey.
     */
    private static final int SURFACE_PASSES = 2;
    /** The fewest GUI pixels a block's tile is tall before the column's tiles stop following its blocks. */
    private static final int SMALLEST_BLOCK = 4;
    private static final int CHANNEL = 0xFF;
    /** The grid the atlas's texture coordinates are counted in when drawing part of a sprite (from 1.21.11). */
    private static final int GRID = 1 << 16;

    private final Map<String, Look> looks = new HashMap<>();
    private final Map<String, ItemStack> items = new HashMap<>();

    /**
     * A face of a block's model.
     *
     * @param sprite  the sprite it shows
     * @param tint    its tint, RGB
     * @param facing  the way the model says it faces
     * @param corners its corners, where they lie in the block and on the sprite
     */
    record ModelFace(TextureAtlasSprite sprite, int tint, BlockPicture.Step facing,
            List<BlockPicture.Corner> corners) {
        ModelFace {
            corners = List.copyOf(corners);
        }
    }

    /**
     * How a block in a state looks.
     *
     * @param faces    its model's faces
     * @param side     its faces from the side, as the column draws it
     * @param angled   its faces at an angle, as the inventory shows it
     * @param water    the sprite of the water it holds, if it holds some
     * @param particle what stands for a block without faces toward the viewer; none for air
     * @param fluid    whether the block is a fluid itself, its particle then drawn in the fluid's colour
     */
    private record Look(List<ModelFace> faces, List<BlockPicture.Placed> side, List<BlockPicture.Placed> angled,
            Optional<TextureAtlasSprite> water, Optional<TextureAtlasSprite> particle, boolean fluid) {
    }

    /**
     * Fills the rectangle with the block's side in this state, a tile for each of the blocks it stands for, or, where
     * those would be smaller than {@value #SMALLEST_BLOCK} pixels, as many tiles as fit nearest a block in the
     * inventory, each stretched a little so they fill it exactly.
     */
    public void draw(GuiGraphics graphics, String block, Map<String, String> state, int fluidColor, int blocks,
            int x, int y, int width, int height) {
        Look look = look(block, state);
        int rows = height / Math.max(1, blocks) >= SMALLEST_BLOCK ? Math.max(1, blocks)
                : Math.max(1, Math.round(height / (float) TILE));
        int columns = Math.max(1, Math.round(width / (height / (float) rows)));
        for (int row = 0; row < rows; row++) {
            int top = y + height * row / rows;
            int tileHeight = y + height * (row + 1) / rows - top;
            for (int column = 0; column < columns; column++) {
                int left = x + width * column / columns;
                drawSide(graphics, look, fluidColor, left, top, x + width * (column + 1) / columns - left, tileHeight);
            }
        }
    }

    /** Draws the block's item at this corner, or its side when it has no item, as water and fire do not. */
    public void drawIcon(GuiGraphics graphics, String block, int x, int y) {
        ItemStack item = items.computeIfAbsent(block, BlockSides::itemOf);
        if (item.isEmpty()) {
            draw(graphics, block, Map.of(), Biomes.DEFAULT_WATER, 1, x, y, TILE, TILE);
        } else {
            graphics.renderItem(item, x, y);
        }
    }

    /** Draws the block in this state at an angle, as the inventory shows a block, filling the square. */
    public void drawAngled(GuiGraphics graphics, String block, Map<String, String> state, int fluidColor, int x,
            int y, int size) {
        Look look = look(block, state);
        if (look.angled().isEmpty()) {
            drawSide(graphics, look, fluidColor, x, y, size, size);
            return;
        }
        look.angled().forEach(placed -> drawPlaced(graphics, look, placed, fluidColor, new float[] {x, y, size, size}));
    }

    /**
     * Whether the block looks different with the property at each of these values, the rest of its state as it comes:
     * its model's faces differ, or whether it holds water.
     */
    public static boolean looksDiffer(String block, String property, List<String> values) {
        return values.stream().map(value -> BlockStates.state(block, Map.of(property, value)))
                .map(state -> new Appearance(BlockModels.faces(state), state.getFluidState().isEmpty()))
                .distinct().count() > 1;
    }

    /** What a block in a state looks like, for telling states apart: its model's faces and whether it is dry. */
    private record Appearance(List<ModelFace> faces, boolean dry) {
    }

    private static ItemStack itemOf(String block) {
        ResourceLocation location = ResourceLocation.tryParse(block);
        return location == null ? ItemStack.EMPTY
                : BuiltInRegistries.BLOCK.getOptional(location).map(found -> new ItemStack(found.asItem()))
                        .orElse(ItemStack.EMPTY);
    }

    private Look look(String block, Map<String, String> state) {
        return looks.computeIfAbsent(block + new TreeMap<>(state), key -> lookUp(block, state));
    }

    /** Draws the block's side over a tile, or its particle sprite when it has no faces toward the north. */
    private static void drawSide(GuiGraphics graphics, Look look, int fluidColor, int x, int y, int width,
            int height) {
        if (look.side().isEmpty()) {
            look.particle().ifPresent(sprite -> drawWhole(graphics, sprite, look.fluid() ? fluidColor : UNTINTED,
                    x, y, width, height));
            return;
        }
        look.side().forEach(placed -> drawPlaced(graphics, look, placed, fluidColor,
                new float[] {x, y, width, height}));
    }

    /** Draws a sprite whole over the rectangle. */
    private static void drawWhole(GuiGraphics graphics, TextureAtlasSprite sprite, int tint, int x, int y, int width,
            int height) {
        //? if >=1.21.11 {
        /*graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, opaque(tint, 1F));
        *///?} else {
        graphics.blit(x, y, 0, width, height, sprite, red(tint), green(tint), blue(tint), 1F);
        //?}
    }

    /** Draws a placed face into the area {x, y, width, height}, its sprite's pixels where its transform puts them. */
    private static void drawPlaced(GuiGraphics graphics, Look look, BlockPicture.Placed placed, int fluidColor,
            float[] area) {
        boolean water = placed.face() < 0;
        TextureAtlasSprite sprite = water ? look.water().orElseThrow() : look.faces().get(placed.face()).sprite();
        int tint = shaded(water ? fluidColor : look.faces().get(placed.face()).tint(), placed.shade());
        BlockPicture.Transform transform = placed.transform();
        //? if >=1.21.11 {
        /*graphics.pose().pushMatrix();
        graphics.pose().translate(area[0], area[1]);
        graphics.pose().scale(area[2], area[3]);
        graphics.pose().mul(new Matrix3x2f(transform.a(), transform.b(), transform.c(), transform.d(), transform.e(),
                transform.f()));
        *///?} else {
        graphics.pose().pushPose();
        graphics.pose().translate(area[0], area[1], 0);
        graphics.pose().scale(area[2], area[3], 1);
        graphics.pose().last().pose().mul(new Matrix4f(transform.a(), transform.b(), 0, 0, transform.c(),
                transform.d(), 0, 0, 0, 0, 1, 0, transform.e(), transform.f(), 0, 1));
        //?}
        int passes = placed.face() == BlockPicture.Placed.WATER_OVER ? SURFACE_PASSES : 1;
        for (int pass = 0; pass < passes; pass++) {
            blitPart(graphics, sprite, placed, tint, water ? WATER_ALPHA : 1F);
        }
        //? if >=1.21.11 {
        /*graphics.pose().popMatrix();
        *///?} else {
        graphics.pose().popPose();
        //?}
    }

    /**
     * Draws the part of the sprite a face shows, in the sprite's own pixels, where the pose takes them, back to front
     * across for a face drawn mirrored.
     */
    private static void blitPart(GuiGraphics graphics, TextureAtlasSprite sprite, BlockPicture.Placed placed, int tint,
            float alpha) {
        float pixels = BlockPicture.SPRITE_PIXELS;
        int width = placed.u1() - placed.u0();
        int height = placed.v1() - placed.v0();
        int first = placed.mirrored() ? placed.u1() : placed.u0();
        int last = placed.mirrored() ? placed.u0() : placed.u1();
        //? if >=1.21.11 {
        /*float from = sprite.getU(first / pixels);
        float to = sprite.getU(last / pixels);
        float top = sprite.getV(placed.v0() / pixels);
        float bottom = sprite.getV(placed.v1() / pixels);
        graphics.blit(RenderPipelines.GUI_TEXTURED, sprite.atlasLocation(), placed.u0(), placed.v0(), from * GRID,
                top * GRID, width, height, Math.round((to - from) * GRID), Math.round((bottom - top) * GRID), GRID,
                GRID, opaque(tint, alpha));
        *///?} else {
        float uScale = sprite.contents().width() / pixels;
        float vScale = sprite.contents().height() / pixels;
        int atlasWidth = Math.round(sprite.contents().width() / (sprite.getU1() - sprite.getU0()));
        int atlasHeight = Math.round(sprite.contents().height() / (sprite.getV1() - sprite.getV0()));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(red(tint), green(tint), blue(tint), alpha);
        graphics.blit(sprite.atlasLocation(), placed.u0(), placed.v0(), width, height, sprite.getX() + first * uScale,
                sprite.getY() + placed.v0() * vScale, Math.round((last - first) * uScale), Math.round(height * vScale),
                atlasWidth, atlasHeight);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
        //?}
    }

    /**
     * How the block looks in this state; nothing for air, as a layer of nothing (the game's void preset) is empty, and
     * the game's missing texture for a block it lacks.
     */
    private static Look lookUp(String block, Map<String, String> properties) {
        ResourceLocation location = ResourceLocation.tryParse(block);
        Optional<Block> found = location == null ? Optional.empty() : BuiltInRegistries.BLOCK.getOptional(location);
        BlockState state = BlockStates.state(block, properties);
        if (found.filter(known -> known.defaultBlockState().isAir()).isPresent()) {
            return new Look(List.of(), List.of(), List.of(), Optional.empty(), Optional.empty(), false);
        }
        List<ModelFace> faces = BlockModels.faces(state);
        List<BlockPicture.Face> picture = new ArrayList<>();
        for (int index = 0; index < faces.size(); index++) {
            picture.add(new BlockPicture.Face(faces.get(index).corners(), faces.get(index).facing(), index,
                    faces.get(index).tint()));
        }
        boolean holdsWater = !state.getFluidState().isEmpty() && !faces.isEmpty();
        Optional<TextureAtlasSprite> water = holdsWater
                ? Optional.of(BlockModels.particle(state.getFluidState().createLegacyBlock())) : Optional.empty();
        return new Look(faces, BlockPicture.side(picture, holdsWater), BlockPicture.angled(picture, holdsWater), water,
                Optional.of(BlockModels.particle(state)), !state.getFluidState().isEmpty() && faces.isEmpty());
    }

    /** A corner of a model's face, its texture coordinates turned from the atlas's into the sprite's pixels. */
    static BlockPicture.Corner corner(TextureAtlasSprite sprite, float x, float y, float z, float u, float v) {
        float pixels = BlockPicture.SPRITE_PIXELS;
        return new BlockPicture.Corner(x, y, z, (u - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * pixels,
                (v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * pixels);
    }

    /** The step a side of the block faces. */
    static BlockPicture.Step step(Direction direction) {
        return new BlockPicture.Step(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }

    private static int shaded(int tint, float shade) {
        int red = Math.round((tint >> 16 & CHANNEL) * shade);
        int green = Math.round((tint >> 8 & CHANNEL) * shade);
        int blue = Math.round((tint & CHANNEL) * shade);
        return red << 16 | green << 8 | blue;
    }

    private static int opaque(int tint, float alpha) {
        return Math.round(alpha * CHANNEL) << 24 | tint & UNTINTED;
    }

    private static float red(int tint) {
        return (tint >> 16 & CHANNEL) / (float) CHANNEL;
    }

    private static float green(int tint) {
        return (tint >> 8 & CHANNEL) / (float) CHANNEL;
    }

    private static float blue(int tint) {
        return (tint & CHANNEL) / (float) CHANNEL;
    }
}
