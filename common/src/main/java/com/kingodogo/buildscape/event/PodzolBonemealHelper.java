package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nullable;

/** Bone meal on podzol grows a white haze bush; shared by the loader bone meal events. */
public final class PodzolBonemealHelper {
    private PodzolBonemealHelper() {}

    /** True if the bone meal use succeeds. Clients only predict it; the server must place the bush. */
    public static boolean growWhiteHaze(Level level, BlockPos pos, @Nullable Player player) {
        BlockPos above = pos.above();
        if (!level.isLoaded(pos) || !level.isLoaded(above) || !level.getBlockState(pos).is(Blocks.PODZOL)
                || !level.isInWorldBounds(above) || !level.isEmptyBlock(above)) {
            return false;
        }
        if (player != null && (!level.mayInteract(player, pos) || !level.mayInteract(player, above)
                || player instanceof ServerPlayer sp && !Services.PLATFORM.canRotateBlock(sp, above))) {
            return false;
        }
        return level.isClientSide() || level.setBlock(above,
                Services.PLATFORM.getBlock(new CommonId("buildscape", "white_haze_bush")).defaultBlockState(), 3);
    }

    /** For loader events that skip the vanilla consumption; dispensers pass no player. */
    public static void consumeBonemeal(Player player, ItemStack stack) {
        if (player == null || !player.getAbilities().instabuild) stack.shrink(1);
    }
}
