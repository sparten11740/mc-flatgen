package dev.flatgen.mc;

import dev.flatgen.preset.rules.Layer;
import dev.flatgen.states.rules.Unsteady;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//? if >=1.21.2 {
/*import net.minecraft.util.RandomSource;
*///?}
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * What the game makes of a layer's blocks once a block next to them changes (F37), asked of the blocks themselves
 * before the world exists: whether each can stay where it is, and how it changes as each of its neighbours changes, in
 * a column standing for the layers, its own block on every side.
 */
public final class BlockUpdates {
    /** The rows of a layer asked about: its lowest, one between, and its top, as the rows between stand alike. */
    private static final int MOST_ROWS = 3;
    /** The light a block asking for it is told: full daylight, as over a superflat world's surface. */
    private static final int LIGHT = 15;
    /** The blocks a block that can't stay is tried on, to tell it breaks for the block below: plants, crops, cacti. */
    private static final List<Block> GROUNDS = List.of(Blocks.GRASS_BLOCK, Blocks.FARMLAND, Blocks.SAND);
    /** The outcomes worked out, by the column asked about: a block's are the same for as long as the game runs. */
    private static final Map<Column, List<Unsteady.Outcome>> KNOWN = new HashMap<>();
    //? if >=1.21.2 {
    /*private static final RandomSource RANDOM = RandomSource.create(0);
    *///?}

    private BlockUpdates() {
    }

    /** Why the layer won't hold, if it won't ({@link Unsteady#of}). */
    public static Optional<Unsteady.Reason> reason(List<Layer> layers, int index) {
        Layer layer = layers.get(index);
        Optional<Layer> below = index > 0 ? Optional.of(layers.get(index - 1)) : Optional.empty();
        return Unsteady.of(outcomes(layers, index), layer, below, BlockStates.properties(layer.block()));
    }

    /** Forgets the outcomes worked out, as a world's data packs can change the block tags they depend on. */
    public static void forget() {
        KNOWN.clear();
    }

    /** What the game makes of each of the layer's rows asked about, its lowest first; none where it can't be asked. */
    static List<Unsteady.Outcome> outcomes(List<Layer> layers, int index) {
        Layer layer = layers.get(index);
        BlockState below = index > 0 ? state(layers.get(index - 1)) : Blocks.VOID_AIR.defaultBlockState();
        BlockState above = index + 1 < layers.size() ? state(layers.get(index + 1)) : Blocks.AIR.defaultBlockState();
        return KNOWN.computeIfAbsent(new Column(below, state(layer), Math.min(layer.height(), MOST_ROWS), above),
                BlockUpdates::ask);
    }

    private static List<Unsteady.Outcome> ask(Column column) {
        List<Unsteady.Outcome> outcomes = new ArrayList<>();
        try {
            for (int row = 1; row <= column.rows(); row++) {
                outcomes.add(outcome(column, new BlockPos(0, row, 0)));
            }
        } catch (RuntimeException | StackOverflowError | LinkageError unanswered) {
            return List.of();
        }
        return List.copyOf(outcomes);
    }

    /**
     * What the game makes of the block at this height: whether it stays, then each neighbour changing in turn. Turned
     * into another block, as kelp under kelp into its stem, it stays; it breaks where only air or a fluid is left.
     */
    private static Unsteady.Outcome outcome(Column column, BlockPos pos) {
        BlockState state = column.block();
        LevelAccessor level = level(column::at);
        if (!state.canSurvive(level, pos)) {
            return Unsteady.Outcome.breaks(staysOnGround(column, pos));
        }
        for (Direction direction : Direction.values()) {
            BlockState updated = updated(state, direction, column.at(pos.relative(direction).getY()), level, pos);
            if (!updated.is(state.getBlock())) {
                return updated.getFluidState().createLegacyBlock() == updated ? Unsteady.Outcome.breaks(false)
                        : Unsteady.Outcome.stays(BlockStates.values(state));
            }
            state = updated;
        }
        return Unsteady.Outcome.stays(BlockStates.values(state));
    }

    /** Whether the layer's block would stay at this height on one of the {@link #GROUNDS} below it. */
    private static boolean staysOnGround(Column column, BlockPos pos) {
        return GROUNDS.stream().anyMatch(ground -> column.block().canSurvive(
                level(y -> y == pos.getY() - 1 ? ground.defaultBlockState() : column.at(y)), pos));
    }

    /** The block as the game updates it when its neighbour on one side changes to this. */
    private static BlockState updated(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
            BlockPos pos) {
        //? if >=1.21.2 {
        /*return state.updateShape(level, level, pos, direction, pos.relative(direction), neighbour, RANDOM);
        *///?} else {
        return state.updateShape(direction, neighbour, level, pos, pos.relative(direction));
        //?}
    }

    /**
     * A level holding nothing but the column: each height's block and fluid, in full daylight. Ticks are dropped;
     * anything else answers zero or null, and a block that needs more throws and counts as holding.
     */
    private static LevelAccessor level(IntFunction<BlockState> column) {
        InvocationHandler answers = (level, method, arguments) -> answer(level, method, arguments, column);
        return (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(),
                new Class<?>[] {LevelAccessor.class}, answers);
    }

    /**
     * The level's answer: the block or fluid at a position, or the light there, known by what is asked and given
     * rather than by name, as the game's names differ between loaders; what the level's own defaults make of those;
     * nothing for the rest.
     */
    private static Object answer(Object level, Method method, Object[] arguments, IntFunction<BlockState> column)
            throws Throwable {
        Class<?> type = method.getReturnType();
        if (arguments != null && arguments.length == 1 && arguments[0] instanceof BlockPos pos
                && (type == BlockState.class || type == FluidState.class)) {
            BlockState state = column.apply(pos.getY());
            return type == BlockState.class ? state : state.getFluidState();
        }
        if (arguments != null && arguments.length == 2 && arguments[0] instanceof BlockPos
                && arguments[1] instanceof Integer && type == int.class) {
            return LIGHT;
        }
        if (method.getDeclaringClass() == Object.class) {
            return asObject(level, method, arguments);
        }
        if (method.isDefault() && type != void.class) {
            return InvocationHandler.invokeDefault(level, method, arguments);
        }
        return type.isPrimitive() && type != void.class ? Array.get(Array.newInstance(type, 1), 0) : null;
    }

    /** The level as an object: only ever equal to itself. */
    private static Object asObject(Object level, Method method, Object[] arguments) {
        return switch (method.getName()) {
            case "equals" -> level == arguments[0];
            case "hashCode" -> System.identityHashCode(level);
            default -> "a column of layers";
        };
    }

    private static BlockState state(Layer layer) {
        return BlockStates.state(layer.block(), layer.state());
    }

    /**
     * A layer's rows standing between what is below and above it, by height: the block below at 0, the layer's block
     * from 1 to its rows, the block above over them, and air beyond.
     */
    private record Column(BlockState below, BlockState block, int rows, BlockState above) {
        BlockState at(int y) {
            if (y == 0) {
                return below;
            }
            if (y >= 1 && y <= rows) {
                return block;
            }
            return y == rows + 1 ? above : Blocks.AIR.defaultBlockState();
        }
    }
}
