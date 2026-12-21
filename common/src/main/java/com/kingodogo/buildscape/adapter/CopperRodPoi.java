package com.kingodogo.buildscape.adapter;

import com.google.common.collect.ImmutableSet;
import com.kingodogo.buildscape.mixin.PoiTypeAccessor;
import com.kingodogo.buildscape.mixin.PoiTypesAccessor;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Registers the retained copper rod block states with the vanilla lightning rod point of interest. */
public final class CopperRodPoi {
    private static final String[] ROD_IDS = {
            "waxed_copper_rod", "exposed_copper_rod", "waxed_exposed_copper_rod", "weathered_copper_rod",
            "waxed_weathered_copper_rod", "oxidized_copper_rod", "waxed_oxidized_copper_rod"
    };
    private static boolean registered;

    private CopperRodPoi() {}

    public static synchronized void ensureRegistered() {
        if (registered) return;
        for (String id : ROD_IDS) {
            // Before the mod blocks exist (registry bootstrap) nothing can be registered yet; try again on a later lookup.
            if (BuiltInRegistries.BLOCK.get(new ResourceLocation("buildscape", id)) == Blocks.AIR) return;
        }
        registered = true;
        Holder<PoiType> holder = BuiltInRegistries.POINT_OF_INTEREST_TYPE.getHolderOrThrow(PoiTypes.LIGHTNING_ROD);
        PoiTypeAccessor accessor = (PoiTypeAccessor) (Object) holder.value();
        Set<BlockState> states = new HashSet<>(accessor.getMatchingStates());
        String platform = Services.PLATFORM.getPlatformName();
        @SuppressWarnings({"unchecked", "rawtypes"})
        Map byState = PoiTypesAccessor.getTypeByState();
        Object existing = byState.get(Blocks.LIGHTNING_ROD.defaultBlockState());
        // Forge 1.20.1/1.20.4 patch PoiTypes.TYPE_BY_STATE to store raw PoiType values instead of Holder<PoiType>.
        boolean storesRawPoi = existing instanceof PoiType
                || (existing == null && (platform.startsWith("Forge") || platform.startsWith("NeoForge")));
        Object poiValue = storesRawPoi ? holder.value() : holder;
        for (String id : ROD_IDS) {
            Block rod = BuiltInRegistries.BLOCK.get(new ResourceLocation("buildscape", id));
            for (BlockState state : rod.getStateDefinition().getPossibleStates()) {
                byState.put(state, poiValue);
                states.add(state);
            }
        }
        // PoiType is a record: changing matchingStates changes its hash code. Forge
        // uses the registered value as an ownership-map key, so mutation loses the
        // owner during save snapshots. The state lookup alone supplies rod POIs.
        if (!platform.startsWith("Forge") && !platform.startsWith("NeoForge")) {
            accessor.setMatchingStates(ImmutableSet.copyOf(states));
        }
    }
}
