package com.kingodogo.buildscape.dispenser;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;

/** BuildScape dispenser behaviors adapted to the 26.4 DispenseBehavior interface. */
public final class BuildscapeDispenseBehaviors {
    private BuildscapeDispenseBehaviors() {}

    public static final DispenseBehavior MIST = new MistBehavior();
    public static final MapCodec<DispenseBehavior> MIST_CODEC = MapCodec.unit(MIST);

    public static final DispenseBehavior CONFETTI = new ConfettiBehavior();
    public static final MapCodec<DispenseBehavior> CONFETTI_CODEC = MapCodec.unit(CONFETTI);

    private static final class MistBehavior implements DispenseBehavior {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            return DispenseResult.success(DispenserEffects.mist(source.level(), source.pos().relative(facing), facing, stack));
        }

        @Override
        public MapCodec<? extends DispenseBehavior> codec() {
            return MIST_CODEC;
        }
    }

    private static final class ConfettiBehavior implements DispenseBehavior {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            var dispenser = source.blockEntity();
            int slot = 4;
            for (int i = 0; i < dispenser.getContainerSize(); i++) {
                if (dispenser.getItem(i) == stack) {
                    slot = i;
                    break;
                }
            }
            return DispenseResult.success(DispenserEffects.confetti(source.level(), source.pos().relative(facing), facing, stack, slot));
        }

        @Override
        public MapCodec<? extends DispenseBehavior> codec() {
            return CONFETTI_CODEC;
        }
    }
}
