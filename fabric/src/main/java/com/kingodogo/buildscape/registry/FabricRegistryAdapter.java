package com.kingodogo.buildscape.registry;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.item.ModCreativeTabs;
import net.minecraft.core.registries.BuiltInRegistries;

public class FabricRegistryAdapter extends BaseRegistryAdapter {
    public FabricRegistryAdapter() {
        super(BuildscapeCommon.MOD_ID);
    }

    @Override
    public synchronized void init() {
        if (isInitialized()) return;
        com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.register();
        registerFabricOnlyEntries();
        super.init();
        registerTo(BuiltInRegistries.BLOCK, modBlocks);
        registerTo(BuiltInRegistries.ITEM, modItems);
        com.kingodogo.buildscape.adapter.RemovedIdAliases.register(BuiltInRegistries.BLOCK,
                ((net.fabricmc.fabric.api.event.registry.FabricRegistry) BuiltInRegistries.BLOCK)::addAlias);
        com.kingodogo.buildscape.adapter.RemovedIdAliases.register(BuiltInRegistries.ITEM,
                ((net.fabricmc.fabric.api.event.registry.FabricRegistry) BuiltInRegistries.ITEM)::addAlias);
        registerTo(BuiltInRegistries.BLOCK_ENTITY_TYPE, modBlockEntities);
        registerTo(BuiltInRegistries.ENTITY_TYPE, modEntities);
        com.kingodogo.buildscape.adapter.RemovedIdAliases.register(BuiltInRegistries.ENTITY_TYPE,
                ((net.fabricmc.fabric.api.event.registry.FabricRegistry) BuiltInRegistries.ENTITY_TYPE)::addAlias);
        registerTo(BuiltInRegistries.SOUND_EVENT, modSounds);
        registerTo(BuiltInRegistries.RECIPE_SERIALIZER, (java.util.Map) modRecipeSerializers);
        registerTo(BuiltInRegistries.MENU, modMenus);
        if (creativeTab != null) {
            com.kingodogo.buildscape.platform.Services.PLATFORM.register(BuiltInRegistries.CREATIVE_MODE_TAB, ModCreativeTabs.TAB_ID, creativeTab);
        }
        // Fabric registers custom stats during onInitialize, while the registries are writable.
        com.kingodogo.buildscape.stat.ModStats.registerStats();
        System.out.println("[Buildscape Fabric 26.3] Successfully registered " + modBlocks.size() + " blocks, " + modItems.size() + " items, " + modBlockEntities.size() + " block entities, " + modEntities.size() + " entities, " + modSounds.size() + " sounds, and " + modMenus.size() + " menus.");
    }

    private void registerFabricOnlyEntries() {
        registerBlock("classic_creeper_jar", () -> com.kingodogo.buildscape.block.ClassicCreeperJarBlock.create("classic_creeper_jar"));
        registerItem("classic_creeper_jar", () -> {
            net.minecraft.world.level.block.Block block = modBlocks.get("classic_creeper_jar");
            if (block == null) {
                throw new IllegalStateException("classic_creeper_jar block not initialized");
            }
            net.minecraft.world.item.Item.Properties props = com.kingodogo.buildscape.platform.Services.PLATFORM.prepareBlockItemProperties(
                    com.kingodogo.buildscape.util.CommonId.of(BuildscapeCommon.MOD_ID, "classic_creeper_jar"),
                    new net.minecraft.world.item.Item.Properties());
            return com.kingodogo.buildscape.platform.Services.PLATFORM.createGlassJarItem(block, props);
        });
    }
}
