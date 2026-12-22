package com.kingodogo.buildscape.dispenser;

import com.kingodogo.buildscape.particle.ModParticles;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

public final class DispenserEffects {
    private DispenserEffects() {}

    public static ItemStack mist(ServerLevel level, BlockPos pos, Direction facing, ItemStack stack) {
        double cx = pos.getX() + .5 + facing.getStepX() * .5;
        double cy = pos.getY() + .5 + facing.getStepY() * .5;
        double cz = pos.getZ() + .5 + facing.getStepZ() * .5;
        for (int i = 0; i < 40; i++) {
            level.sendParticles(ModParticles.CASCADE.get(), cx + (level.getRandom().nextDouble() - .5) * 2,
                    cy + level.getRandom().nextDouble() - .5, cz + (level.getRandom().nextDouble() - .5) * 2,
                    1, (level.getRandom().nextDouble() - .5) * .2, level.getRandom().nextDouble() * .05,
                    (level.getRandom().nextDouble() - .5) * .2, 0);
        }
        // A dispensed mist only sprays; it changes nothing, so the bottle is kept.
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .1F, .1F);
        return stack;
    }

    public static ItemStack confetti(ServerLevel level, BlockPos pos, Direction facing, ItemStack stack, int slot) {
        double offset = (slot - 4) * .15;
        Direction right = facing.getAxis().isHorizontal() ? facing.getClockWise() : Direction.EAST;
        double dx = facing.getStepX() + right.getStepX() * offset;
        double dy = facing.getStepY();
        double dz = facing.getStepZ() + right.getStepZ() * offset;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= length;
        dy /= length;
        dz /= length;
        var data = Services.PLATFORM.getCustomData(stack, false);
        int burst = data == null ? 1 : Math.max(1, Math.min(5, Services.PLATFORM.getTagInt(data, "BurstLevel", 1)));
        boolean customizable = stack.getItem() instanceof com.kingodogo.buildscape.item.CustomizableConfettiItem;
        int[] colors = customizable ? com.kingodogo.buildscape.item.CustomizableConfettiItem.getColors(stack) : new int[0];
        com.kingodogo.buildscape.network.PacketFactory.sendToTracking(level, pos,
                new com.kingodogo.buildscape.network.ConfettiBurstPacket(
                        pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5,
                        (float) dx, (float) dy, (float) dz,
                        burst, level.getRandom().nextLong(), customizable, colors));
        level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS, .8F, 1.4F);
        level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.BLOCKS, .6F, 1.6F);
        stack.shrink(1);
        return stack;
    }
}
