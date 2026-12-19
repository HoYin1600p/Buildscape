package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.world.ModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LeavesBlock.class)
public abstract class LeavesBlockMixin extends Block {

    public LeavesBlockMixin(Properties properties) {
        super(properties);
    }

    @Dynamic
    @Inject(require = 0, method = "tick", at = @At("TAIL"))
    @SuppressWarnings("unchecked")
    private void buildscape$onTick(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            net.minecraft.util.RandomSource random,
            CallbackInfo ci
    ) {
        if (level.getGameRules().getBoolean((GameRules.Key<GameRules.BooleanValue>) ModGameRules.FAST_LEAF_DECAY)) {
            BlockState currentState = level.getBlockState(pos);
            if (currentState.getBlock() instanceof LeavesBlock) {
                BooleanProperty PERSISTENT = LeavesBlock.PERSISTENT;
                if (currentState.hasProperty(PERSISTENT) && !currentState.getValue(PERSISTENT)) {
                    LeavesBlock leavesBlock = (LeavesBlock) (Object) this;
                    leavesBlock.randomTick(currentState, level, pos, random);
                }
            }
        }
    }
}
