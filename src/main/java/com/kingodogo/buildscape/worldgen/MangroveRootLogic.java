package com.kingodogo.buildscape.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class MangroveRootLogic {
    private MangroveRootLogic() {}

    private static final int DEFAULT_MIN_BUILD_HEIGHT = -64;

    public static void place(List<BlockPos> logs, float randomSkewChance,
                             Predicate<BlockPos> isTerrain, Predicate<BlockPos> canPlace,
                             BiConsumer<BlockPos, BlockState> setter, Supplier<BlockState> rootState,
                             IntUnaryOperator nextInt, java.util.function.DoubleSupplier nextFloat) {
        place(logs, randomSkewChance, 0, 0, isTerrain, canPlace, setter, rootState, nextInt, nextFloat);
    }

    public static void place(List<BlockPos> logs, float randomSkewChance, int maxWidth, int maxLength,
                             Predicate<BlockPos> isTerrain, Predicate<BlockPos> canPlace,
                             BiConsumer<BlockPos, BlockState> setter, Supplier<BlockState> rootState,
                             IntUnaryOperator nextInt, java.util.function.DoubleSupplier nextFloat) {
        place(logs, randomSkewChance, maxWidth, maxLength, DEFAULT_MIN_BUILD_HEIGHT, isTerrain, canPlace, setter,
                pos -> rootState.get(), nextInt, nextFloat);
    }

    /** {@code rootStateAtPos} may vary by position, for example to waterlog roots placed in water. */
    public static void place(List<BlockPos> logs, float randomSkewChance, int maxWidth, int maxLength,
                             int minBuildHeight, Predicate<BlockPos> isTerrain, Predicate<BlockPos> canPlace,
                             BiConsumer<BlockPos, BlockState> setter, Function<BlockPos, BlockState> rootStateAtPos,
                             IntUnaryOperator nextInt, java.util.function.DoubleSupplier nextFloat) {
        if (logs.isEmpty()) return;
        BlockPos base = logs.stream().min(Comparator.comparingInt(BlockPos::getY)).orElse(logs.get(0));
        int ground = findGroundLevel(base, isTerrain, minBuildHeight);
        for (Direction direction : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            boolean bounded = maxWidth > 0 && maxLength > 0;
            int horizontalDistance = bounded ? 1 + nextInt.applyAsInt(Math.min(maxWidth, maxLength))
                    : 2 + nextInt.applyAsInt(4);
            List<BlockPos> horizontal = new ArrayList<>(horizontalDistance);
            for (int i = 1; i <= horizontalDistance; i++) {
                BlockPos root = new BlockPos(base.getX() + direction.getStepX() * i, base.getY(),
                        base.getZ() + direction.getStepZ() * i);
                horizontal.add(root);
                placeRoot(root, canPlace, setter, rootStateAtPos);
            }
            BlockPos last = horizontal.get(horizontal.size() - 1);
            int depth = last.getY() - ground;
            if (bounded) depth = Math.min(depth, maxLength - horizontalDistance);
            for (int y = 1; y <= depth; y++) placeRoot(last.below(y), canPlace, setter, rootStateAtPos);
            if (horizontal.size() >= 2 && nextFloat.getAsDouble() < randomSkewChance) {
                BlockPos secondLast = horizontal.get(horizontal.size() - 2);
                int secondDepth = Math.min(2 + nextInt.applyAsInt(2), secondLast.getY() - ground);
                if (bounded) secondDepth = Math.min(secondDepth, maxLength - (horizontalDistance - 1));
                for (int y = 1; y <= secondDepth; y++) placeRoot(secondLast.below(y), canPlace, setter, rootStateAtPos);
            }
        }
    }

    private static int findGroundLevel(BlockPos start, Predicate<BlockPos> isTerrain, int minBuildHeight) {
        BlockPos.MutableBlockPos cursor = start.mutable();
        while (cursor.getY() >= minBuildHeight) {
            if (isTerrain.test(cursor)) return cursor.getY();
            cursor.move(Direction.DOWN);
        }
        return Math.max(start.getY() - 3, minBuildHeight);
    }

    private static void placeRoot(BlockPos pos, Predicate<BlockPos> canPlace,
                                  BiConsumer<BlockPos, BlockState> setter, Function<BlockPos, BlockState> state) {
        if (canPlace.test(pos)) setter.accept(pos, state.apply(pos));
    }
}
