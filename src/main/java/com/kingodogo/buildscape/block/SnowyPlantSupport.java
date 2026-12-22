package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Soils the snowy plants accept; newer versions keep only dirt variants in the dirt tag. */
final class SnowyPlantSupport {

    private SnowyPlantSupport() {
    }

    static boolean test(BlockState state) {
        if (state.is(BlockTags.DIRT)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.FARMLAND)
                || state.is(Blocks.SNOW_BLOCK)) {
            return true;
        }
        if (Services.PLATFORM.isBlockInTag(state.getBlock(), CommonId.of("minecraft", "supports_vegetation"))
                || Services.PLATFORM.isBlockInTag(state.getBlock(), CommonId.of("minecraft", "substrate_overworld"))) {
            return true;
        }
        // Matched by id so retired blocks still count under their vanilla replacement name.
        CommonId id = Services.PLATFORM.getBlockId(state.getBlock());
        if (id == null || !("buildscape".equals(id.getNamespace()) || "minecraft".equals(id.getNamespace()))) {
            return false;
        }
        return "snow_bricks".equals(id.getPath()) || "snowy_grass_block".equals(id.getPath());
    }
}
