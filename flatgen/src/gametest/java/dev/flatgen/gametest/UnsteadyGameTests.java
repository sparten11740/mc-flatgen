package dev.flatgen.gametest;

import static dev.flatgen.gametest.FlatgenTests.check;

import dev.flatgen.mc.BlockUpdates;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.states.rules.Unsteady;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;

/** Layers the game undoes (F37), as the game's own blocks answer, without a world: what breaks, what changes. */
final class UnsteadyGameTests {
    private static final Layer STONE = new Layer("minecraft:stone", 1);
    private static final Layer STAIRS = new Layer("minecraft:oak_stairs", 1);

    private UnsteadyGameTests() {
    }

    static Map<String, Consumer<GameTestHelper>> tests() {
        Map<String, Consumer<GameTestHelper>> tests = new LinkedHashMap<>();
        tests.put("snow breaks on stairs, and holds on stone", UnsteadyGameTests::snow);
        tests.put("snow two blocks deep breaks on itself, unless eight layers deep", UnsteadyGameTests::deepSnow);
        tests.put("corner stairs in a layer of their own become straight, straight ones hold",
                UnsteadyGameTests::cornerStairs);
        tests.put("a flower breaks on stone, and holds on grass", UnsteadyGameTests::flower);
        tests.put("tall grass breaks without its upper half above", UnsteadyGameTests::tallGrass);
        tests.put("fences hold, though they join up", UnsteadyGameTests::fences);
        tests.put("kelp two blocks deep holds, though the game turns the lower into its stem", UnsteadyGameTests::kelp);
        tests.put("wheat breaks on grass, as it needs farmland", UnsteadyGameTests::wheat);
        tests.put("snow at the bottom breaks with no layer to name below it", UnsteadyGameTests::bottom);
        tests.put("water and air hold", UnsteadyGameTests::waterAndAir);
        return tests;
    }

    private static void snow(GameTestHelper helper) {
        Layer snow = new Layer("minecraft:snow", 1);
        breaksOn(List.of(STAIRS, snow), "minecraft:oak_stairs");
        holds(List.of(STONE, snow));
    }

    private static void deepSnow(GameTestHelper helper) {
        breaksOn(List.of(STONE, new Layer("minecraft:snow", 2)), "minecraft:snow");
        holds(List.of(STONE, new Layer("minecraft:snow", 2, Map.of("layers", "8"))));
    }

    private static void cornerStairs(GameTestHelper helper) {
        List<Layer> corner = List.of(STONE, new Layer("minecraft:oak_stairs", 1, Map.of("shape", "inner_left")));
        Optional<Unsteady.Reason> reason = reason(corner);
        check(reason.flatMap(Unsteady.Reason::becomes).map(becomes -> becomes.row().name() + "=" + becomes.value())
                .equals(Optional.of("shape=straight")), "corner stairs hold as " + reason);
        holds(List.of(STONE, STAIRS));
    }

    private static void flower(GameTestHelper helper) {
        Layer dandelion = new Layer("minecraft:dandelion", 1);
        breaksOn(List.of(STONE, dandelion), "minecraft:stone");
        holds(List.of(new Layer("minecraft:grass_block", 1), dandelion));
    }

    private static void tallGrass(GameTestHelper helper) {
        Layer grass = new Layer("minecraft:grass_block", 1);
        Layer lower = new Layer("minecraft:tall_grass", 1);
        Optional<Unsteady.Reason> alone = reason(List.of(grass, lower, STONE), 1);
        check(alone.map(Unsteady.Reason::kind).equals(Optional.of(Unsteady.Kind.BREAKS)),
                "tall grass under stone is " + alone);
        holds(List.of(grass, lower, new Layer("minecraft:tall_grass", 1, Map.of("half", "upper"))), 1);
    }

    private static void fences(GameTestHelper helper) {
        holds(List.of(STONE, new Layer("minecraft:oak_fence", 1)));
    }

    private static void kelp(GameTestHelper helper) {
        holds(List.of(STONE, new Layer("minecraft:kelp", 2), new Layer("minecraft:water", 2)), 1);
    }

    private static void wheat(GameTestHelper helper) {
        breaksOn(List.of(new Layer("minecraft:grass_block", 1), new Layer("minecraft:wheat", 1)),
                "minecraft:grass_block");
        holds(List.of(new Layer("minecraft:farmland", 1), new Layer("minecraft:wheat", 1)));
    }

    private static void bottom(GameTestHelper helper) {
        Optional<Unsteady.Reason> reason = reason(List.of(new Layer("minecraft:snow", 1)));
        check(reason.map(Unsteady.Reason::kind).equals(Optional.of(Unsteady.Kind.BREAKS))
                && reason.get().on().isEmpty(), "snow at the bottom is " + reason);
    }

    private static void waterAndAir(GameTestHelper helper) {
        holds(List.of(STONE, new Layer("minecraft:water", 3)));
        holds(List.of(STONE, new Layer("minecraft:air", 2), STONE), 1);
    }

    private static void breaksOn(List<Layer> layers, String on) {
        Optional<Unsteady.Reason> reason = reason(layers);
        check(reason.map(Unsteady.Reason::kind).equals(Optional.of(Unsteady.Kind.BREAKS))
                && reason.get().on().equals(Optional.of(on)), layers + " breaks not on " + on + ": " + reason);
    }

    private static void holds(List<Layer> layers) {
        holds(layers, layers.size() - 1);
    }

    private static void holds(List<Layer> layers, int index) {
        Optional<Unsteady.Reason> reason = reason(layers, index);
        check(reason.isEmpty(), layers + " won't hold: " + reason);
    }

    private static Optional<Unsteady.Reason> reason(List<Layer> layers) {
        return reason(layers, layers.size() - 1);
    }

    private static Optional<Unsteady.Reason> reason(List<Layer> layers, int index) {
        return BlockUpdates.reason(layers, index);
    }
}
