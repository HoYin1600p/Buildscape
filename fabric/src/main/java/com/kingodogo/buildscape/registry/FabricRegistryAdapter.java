package com.kingodogo.buildscape.registry;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.adapter.RegistrationOrder;
import com.kingodogo.buildscape.item.ModCreativeTabs;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

public final class FabricRegistryAdapter extends BaseRegistryAdapter {
    public FabricRegistryAdapter() { super(BuildscapeCommon.MOD_ID); }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public synchronized void init() {
        if (initialized) return;
        Services.PLATFORM.wrapRegistryAction(() -> {
            initBlocks();
            registerTo(Registry.BLOCK, modBlocks);
            initItems();
            registerTo(Registry.ITEM, RegistrationOrder.orderedItems(modItems));
            initBlockEntities();
            registerTo(Registry.BLOCK_ENTITY_TYPE, modBlockEntities);
            initEntities();
            registerTo(Registry.ENTITY_TYPE, modEntities);
            installRemovedIdAliases();
            initSounds();
            registerTo(Registry.SOUND_EVENT, modSounds);
            initParticles();
            registerTo(Registry.PARTICLE_TYPE, modParticles);
            initRecipeSerializers();
            registerTo(Registry.RECIPE_SERIALIZER, (java.util.Map) modRecipeSerializers);
            initMenus();
            registerTo(Registry.MENU, modMenus);
            creativeTab = ModCreativeTabs.createTab(modItems);
            initialized = true;
        });
        BuildscapeCommon.LOGGER.info("Registered {} blocks and {} items through Fabric", modBlocks.size(), modItems.size());
    }

    /** Saved ids of retired buildscape blocks and items resolve to their vanilla replacements. */
    private static void installRemovedIdAliases() {
        try {
            for (var alias : VanillaReplacementAliases.forCluster("minecraft1192")) {
                if (alias.block()) installAlias(Registry.BLOCK, alias);
                if (alias.item()) installAlias(Registry.ITEM, alias);
                if (alias.entity()) installAlias(Registry.ENTITY_TYPE, alias);
            }
        } catch (RuntimeException | LinkageError exception) {
            BuildscapeCommon.LOGGER.error("Could not install saved-id aliases for retired Buildscape ids", exception);
        }
    }

    private static void installAlias(Registry<?> registry, VanillaReplacementAliases.Alias alias) {
        ResourceLocation source = new ResourceLocation(alias.source());
        // A still-registered ID keeps its meaning.
        if (registry.containsKey(source)) return;
        ResourceLocation target = new ResourceLocation(alias.target());
        if (!registry.containsKey(target)) {
            // Skip only this alias so the rest still install.
            BuildscapeCommon.LOGGER.warn("Skipping saved-id alias {}: vanilla replacement {} is not registered", source, target);
            return;
        }
        ((RegistryAliasAccess) registry).buildscape$addAlias(source, target);
    }
}
