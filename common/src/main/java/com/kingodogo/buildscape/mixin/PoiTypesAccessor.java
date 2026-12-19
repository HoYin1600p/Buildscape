package com.kingodogo.buildscape.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import java.util.Set;

/** Since 1.19 the point-of-interest lookup tables live on PoiTypes, not on the PoiType record. */
@Mixin(PoiTypes.class)
public interface PoiTypesAccessor {
    @Accessor("TYPE_BY_STATE")
    static Map<BlockState, Holder<PoiType>> getTypeByState() {
        throw new AssertionError();
    }

    @Accessor("ALL_STATES")
    static Set<BlockState> getAllStates() {
        throw new AssertionError();
    }

    @Accessor("ALL_STATES")
    @Mutable
    static void setAllStates(Set<BlockState> allStates) {
        throw new AssertionError();
    }
}
