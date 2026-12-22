package com.kingodogo.buildscape.platform;

import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
public interface IPlatformAdapter {
    <T extends net.minecraft.world.inventory.AbstractContainerMenu> net.minecraft.world.inventory.MenuType<T>
    createMenuType(com.kingodogo.buildscape.menu.MenuTypeBridge.MenuFactory<T> factory);

    /** Cluster content supplements the shared registrations; most clusters need none. */
    default java.util.Map<String, net.minecraft.world.level.block.entity.BlockEntityType<?>>
    createClusterBlockEntityTypes(java.util.Map<String, Block> blocks) {
        return java.util.Map.of();
    }

    default java.util.Map<String, net.minecraft.world.entity.EntityType<?>> createClusterEntityTypes() {
        return java.util.Map.of();
    }

    default <T extends net.minecraft.world.level.block.entity.BlockEntity>
    net.minecraft.world.level.block.entity.BlockEntityType<T> createBlockEntityTypeForBlocks(
            BlockEntityFactory<T> factory, Block... blocks) {
        java.util.Set<Block> valid = java.util.Set.of(blocks);
        return createBlockEntityType(factory, state -> valid.contains(state.getBlock()));
    }

    /** Item for the snowy tall grass and large fern; other clusters place them with the plain block item. */
    default net.minecraft.world.item.BlockItem createDoublePlantBlockItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties) {
        return new net.minecraft.world.item.BlockItem(block, properties);
    }

    default Item createRegisteredItem(com.kingodogo.buildscape.item.ItemDefinition definition, Block block) {
        return block != null
                ? com.kingodogo.buildscape.item.ItemFactory.createBlockItem(definition.getId(), block, definition.getProperties())
                : com.kingodogo.buildscape.item.ItemFactory.createItem(definition);
    }

    /** Copper waxing, scraping and bottle-of-mist interaction; clusters with restored copper content override it. */
    default net.minecraft.world.InteractionResult handleCopperRightClick(Level level, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.item.ItemStack held,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        return com.kingodogo.buildscape.block.CopperOxidationHandler.handleRightClick(level, pos, state, held, player, hand);
    }

    enum BoatPlacementOutcome { PASS, FAIL, SUCCESS }

    default BoatPlacementOutcome placePoplarBoat(net.minecraft.world.item.Item boatItem, Level level,
                                                  net.minecraft.world.entity.player.Player player,
                                                  net.minecraft.world.InteractionHand hand) {
        net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);
        net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
        net.minecraft.world.phys.Vec3 view = player.getViewVector(1.0F);
        net.minecraft.world.phys.HitResult hit = level.clip(new net.minecraft.world.level.ClipContext(
                eye, eye.add(view.scale(5.0D)), net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.ANY, player));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return BoatPlacementOutcome.PASS;

        java.util.List<Entity> entities = level.getEntities(player,
                player.getBoundingBox().expandTowards(view.scale(5.0D)).inflate(1.0D),
                net.minecraft.world.entity.EntitySelector.NO_SPECTATORS.and(Entity::isPickable));
        for (Entity entity : entities) {
            if (entity.getBoundingBox().inflate(entity.getPickRadius()).contains(eye)) return BoatPlacementOutcome.PASS;
        }
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return BoatPlacementOutcome.PASS;

        Entity boat = createBoatEntity(level, hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
        if (boat == null) return BoatPlacementOutcome.PASS;
        boat.setYRot(player.getYRot());
        if (!level.noCollision(boat, boat.getBoundingBox())) return BoatPlacementOutcome.FAIL;
        if (!level.isClientSide()) {
            level.addFreshEntity(boat);
            net.minecraft.world.phys.Vec3 location = hit.getLocation();
            level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.ENTITY_PLACE,
                    new net.minecraft.core.BlockPos((int)Math.floor(location.x), (int)Math.floor(location.y), (int)Math.floor(location.z)));
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(boatItem));
        return BoatPlacementOutcome.SUCCESS;
    }
    /** Loader config directory; defaults to the game-relative "config" folder. */
    default java.nio.file.Path getConfigDir() { return java.nio.file.Path.of("config"); }
    /** Game directory supplied by the loader, independent of the process working directory. */
    java.nio.file.Path getGameDir();
    String getPlatformName();
    String getModVersion();
    boolean isModLoaded(String modId);
    boolean isClient();
    boolean hasCurrentUser();
    String getCurrentUserUuid();
    default String getCurrentUserName() {
        return com.kingodogo.buildscape.rewards.ClientSessionBridge.getCurrentUserName();
    }
    default boolean joinSessionServer(String serverId) {
        return com.kingodogo.buildscape.rewards.ClientSessionBridge.joinSessionServer(serverId);
    }
    /**
     * Client MinecraftSessionService, resolved in compiled code so remapped (intermediary/SRG) runtimes work.
     * Null means "not provided": the bridge then falls back to name-based reflection (Mojang-named runtimes).
     */
    default Object getMinecraftSessionService() {
        return null;
    }
    /**
     * Item stack for a {@code /give} argument, built in compiled code so remapped runtimes work.
     * Null means "not provided": the guard then falls back to name-based reflection.
     */
    default net.minecraft.world.item.ItemStack createGivePreviewStack(net.minecraft.commands.arguments.item.ItemInput input) {
        return null;
    }
    /**
     * Forces the creative tabs to rebuild the next time they are requested. Client thread only.
     * Returns false when the adapter has no compiled implementation (caller falls back to reflection).
     */
    default boolean invalidateCreativeTabsCache() {
        return false;
    }
    default String getPlayerProfileName(net.minecraft.world.entity.player.Player player) {
        return com.kingodogo.buildscape.rewards.ClientSessionBridge.getPlayerProfileName(player);
    }
    int getClientParticleSetting();
    boolean hasShiftDown();
    boolean hasControlDown();
    String getClipboardText();
    boolean widgetMouseClicked(net.minecraft.client.gui.components.AbstractWidget widget, double mouseX, double mouseY, int button);
    boolean widgetKeyPressed(net.minecraft.client.gui.components.AbstractWidget widget, int keyCode, int scanCode, int modifiers);
    boolean widgetCharTyped(net.minecraft.client.gui.components.AbstractWidget widget, char codePoint, int modifiers);
    void setEditBoxFilter(net.minecraft.client.gui.components.EditBox editBox, java.util.function.Predicate<String> filter);
    void enableScissor(Object graphics, int x, int y, int width, int height);
    void disableScissor(Object graphics);
    CommonId registerDynamicTexture(String name, com.kingodogo.buildscape.adapter.client.DynamicTextureCompat texture);
    default CommonId registerExternalTexture(String name, java.io.InputStream stream) { return null; }
    com.kingodogo.buildscape.adapter.client.DynamicTextureCompat createDynamicTexture(String name, int width, int height, boolean clear);
    boolean getGameRuleBoolean(net.minecraft.world.level.Level level, Object ruleKey, boolean fallback);
    Iterable<net.minecraft.world.item.ItemStack> getInventoryItems(net.minecraft.world.entity.player.Inventory inventory);
    boolean hasPlayerPermissions(net.minecraft.world.entity.player.Player player, int level);
    void openScreen(net.minecraft.client.gui.screens.Screen screen);
    void renderScreen(net.minecraft.client.gui.screens.Screen screen, Object graphics, int mouseX, int mouseY, float partialTick);
    void openUri(java.net.URI uri);
    void setNativeImagePixel(com.mojang.blaze3d.platform.NativeImage image, int x, int y, int abgr);
    void beginGuiOverlayRender();
    void endGuiOverlayRender();
    void resetShaderColor();
    void renderPillarMarkers(com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.Camera camera);
    float getWalkDistance(net.minecraft.world.entity.player.Player player);
    boolean isWalkAnimationMoving(net.minecraft.world.entity.player.Player player);
    net.minecraft.network.chat.Component parseComponentJson(String json);
    net.minecraft.client.KeyMapping createKeyMapping(String translationKey, int keyCode, String categoryTranslationKey);
    net.minecraft.world.level.block.RenderShape getEntityBlockRenderShape();
    net.minecraft.world.entity.player.Player getClientPlayer();

    Block getBlock(CommonId id);
    CommonId getBlockId(Block block);

    Item getItem(CommonId id);
    CommonId getItemId(Item item);
    default Item.Properties prepareItemProperties(CommonId id, Item.Properties properties) {
        return properties;
    }
    /** Same as {@link #prepareItemProperties} for items that place a block: they use the block.* description key, as vanilla block items do. */
    default Item.Properties prepareBlockItemProperties(CommonId id, Item.Properties properties) { return prepareItemProperties(id, properties); }
    int getItemRawId(Item item);
    Item getItemByRawId(int rawId);

    Fluid getFluid(CommonId id);
    CommonId getFluidId(Fluid fluid);
    Fluid getBucketFluid(Item item);
    /** The plant a filled vanilla flower pot holds (FlowerPotBlock.getContent / getPotted by version). */
    Block getFlowerPotPlant(net.minecraft.world.level.block.FlowerPotBlock pot);

    Entity createSeatEntity(Level level, double x, double y, double z);
    default Entity createCushionEntity(Level level, net.minecraft.core.BlockPos supportPos, double localX, double localZ, double supportHeight, net.minecraft.world.item.DyeColor color) {
        return null;
    }
    Entity createFallingIcicleEntity(Level level, double x, double y, double z, net.minecraft.world.level.block.state.BlockState state);
    Entity createWanderingHomemakerEntity(Level level, boolean festive);
    Entity createBoatEntity(Level level, double x, double y, double z);
    Entity createColoredItemFrameEntity(Level level, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction direction, String color);

    Entity createFestiveStockingEntity(Level level, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction direction, String color);

    default Entity createArmorStandEntity(Level level, double x, double y, double z) {
        return null;
    }


    net.minecraft.world.entity.EntityType<?> getFallingIcicleEntityType();

    net.minecraft.world.entity.EntityType<?> getFestiveStockingEntityType();
    net.minecraft.world.entity.EntityType<?> getColoredItemFrameEntityType();
    net.minecraft.world.entity.EntityType<?> getSeatEntityType();
    default net.minecraft.world.entity.EntityType<?> getCushionEntityType() {
        return null;
    }
    net.minecraft.world.entity.EntityType<?> getPoplarBoatEntityType();
    net.minecraft.world.entity.EntityType<?> getWanderingHomemakerEntityType();
    net.minecraft.world.entity.EntityType<?> getFestiveWanderingHomemakerEntityType();

    Level getEntityLevel(Entity entity);
    void dropPlayerItem(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, boolean randomThrow);
    void swingPlayerHand(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand);
    void resetSwingAnimation(net.minecraft.world.entity.LivingEntity entity);
    boolean isEnderman(Entity entity);
    boolean isLargeFireball(Entity entity);

    Iterable<Item> getAllItems();
    java.util.Collection<String> getAllItemTagIds();
    net.minecraft.resources.ResourceKey<net.minecraft.core.Registry<Item>> getItemRegistryKey();

    <V> void register(net.minecraft.core.Registry<V> registry, CommonId id, V value);
    default void wrapRegistryAction(Runnable action) { action.run(); }

    void registerWorldGen();
    void registerParticleType(CommonId id, net.minecraft.core.particles.ParticleType<?> type);
    void registerCopperFireFlameParticle();
    void registerParticleProviders();
    void rotateX(com.mojang.blaze3d.vertex.PoseStack poseStack, float degrees);
    void rotateY(com.mojang.blaze3d.vertex.PoseStack poseStack, float degrees);
    void rotateZ(com.mojang.blaze3d.vertex.PoseStack poseStack, float degrees);
    void fill(Object poseStackOrGraphics, int minX, int minY, int maxX, int maxY, int color);
    void drawShadow(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, String text, int x, int y, int color);
    void draw(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, String text, float x, float y, int color);
    void drawCenteredString(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, net.minecraft.network.chat.Component component, int x, int y, int color);
    void drawCenteredString(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, String text, int x, int y, int color);
    void bindTexture(CommonId id);
    void blit(Object poseStackOrGraphics, CommonId texture, int x, int y, float u, float v, int width, int height, int sheetW, int sheetH);
    void blit(Object poseStackOrGraphics, CommonId texture, int x, int y, int width, int height, float u, float v, int uWidth, int vHeight, int sheetW, int sheetH);
    void blitTinted(Object graphics, CommonId texture, int x, int y, int width, int height,
                    int textureWidth, int textureHeight, int color);
    void renderComponentTooltip(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, java.util.List<net.minecraft.network.chat.Component> components, int mouseX, int mouseY);
    java.util.List<net.minecraft.network.chat.Component> getTooltipFromItem(net.minecraft.world.item.ItemStack stack);
    com.mojang.blaze3d.vertex.PoseStack toPoseStack(Object poseStackOrGraphics);
    void pushGuiPose(Object poseStackOrGraphics);
    void popGuiPose(Object poseStackOrGraphics);
    void translateGuiPose(Object poseStackOrGraphics, float x, float y, float z);
    void scaleGuiPose(Object poseStackOrGraphics, float x, float y);
    void renderClientOverlay(Object poseStackOrGraphics, int width, int height);
    void renderWidget(Object poseStackOrGraphics, net.minecraft.client.gui.components.AbstractWidget widget, int mouseX, int mouseY, float partialTick);
    net.minecraft.client.gui.components.Button createButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress);
    net.minecraft.client.gui.components.Button createCustomButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress, com.kingodogo.buildscape.client.screen.widget.CustomButtonRenderer renderer);
    net.minecraft.client.gui.components.AbstractWidget wrapCustomWidget(int x, int y, int width, int height, net.minecraft.network.chat.Component message, com.kingodogo.buildscape.client.screen.widget.ICustomWidget customWidget);
    CommonId getEntityTypeId(net.minecraft.world.entity.EntityType<?> entityType);
    boolean hasCustomHoverName(net.minecraft.world.item.ItemStack stack);
    net.minecraft.world.entity.EquipmentSlot getEquipmentSlot(net.minecraft.world.item.ItemStack stack);
    net.minecraft.world.phys.AABB getModelBounds(Object model);
    void renderItemFixed(net.minecraft.world.item.ItemStack stack, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int combinedLight, int combinedOverlay, Object model);
    void renderItemStatic(net.minecraft.world.item.ItemStack stack, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int combinedLight, int combinedOverlay, int seed);
    void registerRecipeSerializers();
    byte[] readResourceBytes(net.minecraft.server.packs.resources.ResourceManager resourceManager, CommonId location);
    default net.minecraft.server.packs.resources.PreparableReloadListener createRecipeReloadListener() {
        return createRecipeReloadListener(com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader.INSTANCE);
    }
    net.minecraft.server.packs.resources.PreparableReloadListener createRecipeReloadListener(
            com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader loader);
    void injectRecipes(net.minecraft.world.item.crafting.RecipeManager recipeManager, java.util.List<com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe> recipes);

    net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider createRandomStateProvider(java.util.List<net.minecraft.world.level.block.state.BlockState> states);
    net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider createSimpleStateProvider(net.minecraft.world.level.block.state.BlockState state);
    net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator getCreakingHeartTreeDecorator();
    net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator createMangroveLeaveVineDecorator(float probability);
    net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator createMangroveMossCarpetDecorator(float probability);
    net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator createMangrovePropaguleDecorator(float probability, net.minecraft.util.valueproviders.IntProvider p1, net.minecraft.util.valueproviders.IntProvider p2, int requiredEmptyBlocks);
    net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator createMangroveRootDecorator(net.minecraft.util.valueproviders.IntProvider p1, net.minecraft.util.valueproviders.IntProvider p2, float probability, net.minecraft.util.valueproviders.IntProvider p3);
    net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer createMangroveUpwardsBranchingTrunkPlacer(int baseHeight, int heightRandA, int heightRandB, net.minecraft.util.valueproviders.IntProvider extraBranchSteps, float placeBranchPerLogProbability, net.minecraft.util.valueproviders.IntProvider extraBranchLength);
    net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer createMangroveRandomSpreadFoliagePlacer(net.minecraft.util.valueproviders.IntProvider radius, net.minecraft.util.valueproviders.IntProvider offset, net.minecraft.util.valueproviders.IntProvider foliageHeight, int leafPlacementAttempts);
    /** Cluster-owned tree configuration; callers pass it only to createTreeFeature. */
    Object createTreeConfiguration(
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider trunkProvider,
            net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer trunkPlacer,
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider foliageProvider,
            net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer foliagePlacer,
            net.minecraft.world.level.levelgen.feature.featuresize.FeatureSize featureSize,
            java.util.List<net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator> decorators,
            boolean ignoreVines
    );
    net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider createWeightedStateProvider(
            java.util.List<net.minecraft.world.level.block.state.BlockState> states,
            java.util.List<java.lang.Integer> weights
    );
    Object createTreeFeature(Object configuration);
    Object createSimpleBlockConfiguration(net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider stateProvider);
    Object createSimpleBlockFeature(Object configuration);
    Object createPatchFeature(
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider stateProvider,
            int tries,
            int xzSpread,
            int ySpread
    );
    void registerConfiguredFeature(CommonId id, Object configuredFeature);
    net.minecraft.world.item.CreativeModeTab createCreativeTab(CommonId tabId, String titleKey, java.util.function.Supplier<net.minecraft.world.item.ItemStack> iconSupplier, java.util.List<String> orderedItemIds, java.util.Map<String, Item> items);
    Item createBiomeBrushItem(com.kingodogo.buildscape.item.BiomeBrushItem.BiomeBrushTier tier, Item.Properties properties);
    boolean supportsBiomeBrushEnchantment(net.minecraft.world.item.ItemStack stack, Object enchantment);
    Item createSawItem(com.kingodogo.buildscape.item.SawItem.SawTier tier, Item.Properties properties);
    boolean supportsSawEnchantment(net.minecraft.world.item.ItemStack stack, Object enchantment);
    Item createSawTemplateItem(com.kingodogo.buildscape.block.StringLightShape shape, Item.Properties properties);
    default Item createStarSawTemplateItem(com.kingodogo.buildscape.block.StarShape shape, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.SawShapeTemplateItem(shape, properties);
    }
    net.minecraft.world.item.BlockItem createTrophyBlockItem(com.kingodogo.buildscape.trophy.TrophyBlock block, com.kingodogo.buildscape.trophy.TrophyDefinition definition, Item.Properties properties);
    com.kingodogo.buildscape.trophy.TrophyBlock createTrophyBlock(com.kingodogo.buildscape.trophy.TrophyDefinition definition);

    net.minecraft.sounds.SoundEvent createSoundEvent(CommonId id);
    void playBlockSound(Level level, net.minecraft.core.BlockPos pos, CommonId soundId);
    void neighborChanged(Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state, Block fromBlock, net.minecraft.core.BlockPos fromPos);

    void hurtAndBreak(net.minecraft.world.item.ItemStack stack, int amount, net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.InteractionHand hand);

    void sendActionBarMessage(net.minecraft.world.entity.player.Player player, net.minecraft.network.chat.Component message);
    void sendSystemMessage(net.minecraft.world.entity.player.Player player, net.minecraft.network.chat.Component message);
    void sendCommandSuccess(net.minecraft.commands.CommandSourceStack source, String message, boolean broadcastToOps);
    void sendCommandFailure(net.minecraft.commands.CommandSourceStack source, String message);
    boolean hasCommandPermission(net.minecraft.commands.CommandSourceStack source, int level);

    net.minecraft.network.chat.MutableComponent literal(String text);
    net.minecraft.network.chat.MutableComponent translatable(String key);
    net.minecraft.network.chat.MutableComponent translatable(String key, Object... args);
    void setItemCustomName(net.minecraft.world.item.ItemStack stack, net.minecraft.network.chat.Component name);
    String getItemCustomName(net.minecraft.world.item.ItemStack stack);

    void playButtonClick(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playButtonClick(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, float pitch);
    void playNoteHarp(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, float pitch);
    void playEatSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playDrinkSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playHoneyDrinkSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playFlintAndSteelSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playCandleExtinguishSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playCandleAmbientSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, float pitch);
    void playCandleAmbientLocalSound(net.minecraft.world.level.Level level, double x, double y, double z, float volume, float pitch);
    void playVegetationStepSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.Entity entity, com.kingodogo.buildscape.block.CustomSoundType sounds);

    void spawnDustParticles(net.minecraft.server.level.ServerLevel level, double x, double y, double z, int color, float scale);

    net.minecraft.world.item.DyeColor getDyeColor(net.minecraft.world.item.ItemStack stack);
    int getDyeColorValue(net.minecraft.world.item.DyeColor color);

    void syncChunk(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk);

    void markChunkUnsaved(net.minecraft.world.level.chunk.LevelChunk chunk);

    void setSectionBiome(net.minecraft.world.level.chunk.LevelChunkSection section, int localQx, int localQy, int localQz, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome);

    CommonId getBiomeId(net.minecraft.world.level.Level level, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biomeHolder);

    net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> getBiomeHolder(net.minecraft.server.level.ServerLevel level, CommonId id);

    int getUnbreakingLevel(net.minecraft.world.item.ItemStack stack);
    boolean isArmorItem(net.minecraft.world.item.ItemStack stack);
    net.minecraft.world.item.ItemStack getCraftingRemainingItem(net.minecraft.world.item.ItemStack stack);
    int getEfficiencyLevel(net.minecraft.world.item.ItemStack stack);
    float getHoeMiningSpeed(net.minecraft.world.item.ItemStack stack);
    boolean isAxeItem(net.minecraft.world.item.ItemStack stack);
    boolean isHoeItem(net.minecraft.world.item.ItemStack stack);
    boolean hasSilkTouch(net.minecraft.world.item.ItemStack stack);
    boolean isReplaceable(net.minecraft.world.level.block.state.BlockState state);
    /** Writes the solved colour row into a shulker's ghost filters; null when this version has no exact implementation. */
    default Boolean writeSolvedToShulker(net.minecraft.world.item.ItemStack shulker, java.util.List<net.minecraft.world.item.ItemStack> solved) {
        return null;
    }
    /** Main's "solid material" test; 1.18.2 uses Material.isSolid, other versions fall back to a full collision cube. */
    default boolean isSolidMaterial(net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        return state.isCollisionShapeFullBlock(level, pos);
    }
    boolean isGlassBlock(net.minecraft.world.level.block.Block block);

    void awardAdvancement(net.minecraft.server.level.ServerPlayer player, CommonId advancementId, String criterion);
    void awardStat(net.minecraft.server.level.ServerPlayer player, CommonId statId);

    net.minecraft.stats.Stat<?> registerCustomStat(String registryName, CommonId statId);

    net.minecraft.nbt.CompoundTag getCustomData(net.minecraft.world.item.ItemStack stack, boolean create);

    void updateCustomData(net.minecraft.world.item.ItemStack stack, java.util.function.Consumer<net.minecraft.nbt.CompoundTag> updater);

    void configureFireworkStar(net.minecraft.world.item.ItemStack stack, byte shapeId, int[] colors, boolean flicker, boolean trail);

    void configureFireworkRocket(net.minecraft.world.item.ItemStack stack, int flight, byte shapeId, int[] colors, boolean flicker, boolean trail);

    int[] getFireworkStarColors(net.minecraft.world.item.ItemStack stack);

    int getDyeFireworkColor(net.minecraft.world.item.ItemStack stack);
    CommonId getDimensionId(net.minecraft.world.level.Level level);
    boolean isNight(net.minecraft.world.level.Level level);
    long packChunkPos(int chunkX, int chunkZ);
    long packChunkPos(net.minecraft.world.level.ChunkPos chunkPos);
    long packChunkPos(net.minecraft.core.BlockPos pos);
    boolean isItemInTag(net.minecraft.world.item.ItemStack stack, CommonId tagId);

    boolean isBlockInTag(net.minecraft.world.level.block.Block block, CommonId tagId);

    boolean isEntityTypeInTag(net.minecraft.world.entity.Entity entity, CommonId tagId);

    void markEntityVelocityChanged(net.minecraft.world.entity.Entity entity);

    default void markGeyserVelocityChanged(net.minecraft.world.entity.Entity entity) {
        markEntityVelocityChanged(entity);
    }

    net.minecraft.world.InteractionResult sidedSuccess(boolean clientSide);
    boolean doesBedExplode(net.minecraft.world.level.Level level);
    default boolean doesWaterEvaporate(Level level, net.minecraft.core.BlockPos pos) { return false; }
    default net.minecraft.world.level.material.FluidState getWaterSourceFluidState() {
        return net.minecraft.world.level.material.Fluids.WATER.defaultFluidState();
    }
    net.minecraft.world.item.trading.MerchantOffer createMerchantOffer(net.minecraft.world.item.ItemStack cost, net.minecraft.world.item.ItemStack result, int maxUses, int xp, float priceMultiplier);
    net.minecraft.world.item.crafting.Ingredient createTagIngredient(CommonId id);
    net.minecraft.tags.TagKey<net.minecraft.world.item.Item> createItemTagKey(CommonId id);

    boolean isGlassBaseBlock(net.minecraft.world.level.block.Block block);

    boolean isEnchantingTableBlock(net.minecraft.world.level.block.Block block);
    boolean isFood(net.minecraft.world.item.ItemStack stack);
    boolean isWaterPotion(net.minecraft.world.item.ItemStack stack);

    boolean isEnchantedItem(net.minecraft.world.item.ItemStack stack);
    net.minecraft.world.item.ItemStack createWaterPotion();
    void applyFoodEffects(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level level, net.minecraft.world.item.ItemStack foodStack);
    void applyPotionEffects(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.item.ItemStack potionStack);
    String getTagString(net.minecraft.nbt.CompoundTag tag, String key, String defaultValue);
    int getTagInt(net.minecraft.nbt.CompoundTag tag, String key, int defaultValue);
    boolean getTagBoolean(net.minecraft.nbt.CompoundTag tag, String key, boolean defaultValue);
    long getTagLong(net.minecraft.nbt.CompoundTag tag, String key, long defaultValue);
    default int[] getTagIntArray(net.minecraft.nbt.CompoundTag tag, String key) { return new int[0]; }
    boolean hasTagUUID(net.minecraft.nbt.CompoundTag tag, String key);
    java.util.UUID getTagUUID(net.minecraft.nbt.CompoundTag tag, String key);
    void putTagUUID(net.minecraft.nbt.CompoundTag tag, String key, java.util.UUID uuid);
    int getMaxBuildHeight(net.minecraft.world.level.Level level);
    net.minecraft.core.BlockPos getSharedSpawnPos(net.minecraft.world.level.Level level);
    net.minecraft.world.item.Item createConfettiItem(net.minecraft.world.item.Item.Properties properties);
    default net.minecraft.world.item.Item createCustomizableConfettiItem(net.minecraft.world.item.Item.Properties properties) {
        return new com.kingodogo.buildscape.item.CustomizableConfettiItem(properties);
    }
    net.minecraft.world.item.Item createBottleOfMistItem(net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.Item createWrenchItem(net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.Item createFestiveGlintShardItem(net.minecraft.world.item.Item.Properties properties);
    void setEnchantmentGlintOverride(net.minecraft.world.item.ItemStack stack, boolean override);
    net.minecraft.world.item.Item createBigOrnamentTemplateItem(net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.Item createStringlightFrameItem(net.minecraft.world.item.Item.Properties properties);
    net.minecraft.nbt.CompoundTag getTagCompound(net.minecraft.nbt.CompoundTag tag, String key);
    java.util.Set<String> getTagKeys(net.minecraft.nbt.CompoundTag tag);
    net.minecraft.nbt.CompoundTag readCompressedTag(java.io.File file) throws java.io.IOException;
    void writeCompressedTag(java.io.File file, net.minecraft.nbt.CompoundTag tag) throws java.io.IOException;
    java.util.List<String> getTagStringList(net.minecraft.nbt.CompoundTag tag, String key);
    void putTagStringList(net.minecraft.nbt.CompoundTag tag, String key, java.util.List<String> list);
    void spawnMob(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.EntityType<?> type, net.minecraft.world.item.ItemStack stack, net.minecraft.core.BlockPos pos);
    boolean isSameItemSameComponents(net.minecraft.world.item.ItemStack a, net.minecraft.world.item.ItemStack b);
    /** True when the tool shatters a decorated pot (vanilla: the breaks_decorated_pots item tag, else its item-class equivalent). */
    boolean breaksDecoratedPot(net.minecraft.world.item.ItemStack tool);
    void applyNauseaEffect(net.minecraft.world.entity.LivingEntity entity, int durationTicks, int amplifier);
    void hurtFreezeDamage(net.minecraft.world.entity.LivingEntity entity, float amount);
    void hurtGenericDamage(net.minecraft.world.entity.LivingEntity entity, float amount);
    int getSelectedSlot(net.minecraft.world.entity.player.Inventory inventory);
    <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityType<T> createBlockEntityType(BlockEntityFactory<T> factory, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> isValid);
    boolean isOnGround(net.minecraft.world.entity.Entity entity);
    void spawnMobFromEgg(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, net.minecraft.world.item.ItemStack eggStack);
    net.minecraft.world.item.Item createBuildersPouchItem(net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.Item createMusicDiscItem(String id, net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.Item createHammerItem(com.kingodogo.buildscape.item.HammerItem.HammerTier tier, net.minecraft.world.item.Item.Properties properties);
    boolean supportsHammerEnchantment(net.minecraft.world.item.ItemStack stack, Object enchantment);
    default boolean canHammerHarvest(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.item.ItemStack hammer, com.kingodogo.buildscape.item.HammerItem.HammerTier tier) { return true; }
    default boolean canPlayerBreakBlock(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos) { return true; }
    default void afterPlayerBlockBreak(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.block.entity.BlockEntity blockEntity) { }
    default boolean canRotateBlock(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos) { return true; }
    default boolean isKeyDown(int key) { return false; }
    default boolean isSameFluid(net.minecraft.world.level.material.Fluid a, net.minecraft.world.level.material.Fluid b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (com.kingodogo.buildscape.fluid.ModFluids.isExperience(a)
                && com.kingodogo.buildscape.fluid.ModFluids.isExperience(b)) {
            return true;
        }
        if (a instanceof net.minecraft.world.level.material.FlowingFluid fa && b instanceof net.minecraft.world.level.material.FlowingFluid fb) {
            return fa.getSource() == fb.getSource();
        }
        return a.defaultFluidState().is(b);
    }
    default int beforeHammerReplacement(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState replacement) { return 0; }
    default void afterHammerReplacement(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState oldState, net.minecraft.world.item.ItemStack hammer,
            com.kingodogo.buildscape.item.HammerItem.HammerTier tier) {}
    default void awardHammerExperience(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos, int experience) { }
    default java.util.List<net.minecraft.world.item.ItemStack> hammerDrops(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.block.entity.BlockEntity entity, net.minecraft.server.level.ServerPlayer player, net.minecraft.world.item.ItemStack hammer, com.kingodogo.buildscape.item.HammerItem.HammerTier tier) {
        return net.minecraft.world.level.block.Block.getDrops(state, level, pos, entity, player, hammer);
    }
    void playNoteBlockChime(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, float pitch);
    net.minecraft.nbt.CompoundTag getEntityData(net.minecraft.world.entity.Entity entity);
    net.minecraft.nbt.CompoundTag getBlockEntityData(net.minecraft.world.level.block.entity.BlockEntity be);

    boolean hasEntityTag(net.minecraft.world.entity.Entity entity, String tag);

    boolean addEntityTag(net.minecraft.world.entity.Entity entity, String tag);

    boolean removeEntityTag(net.minecraft.world.entity.Entity entity, String tag);
    void loadAllItems(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items);
    void saveAllItems(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items);
    net.minecraft.world.item.ItemStack loadSingleItemStack(net.minecraft.nbt.CompoundTag tag);
    net.minecraft.nbt.CompoundTag saveSingleItemStack(net.minecraft.world.item.ItemStack stack);
    net.minecraft.world.item.Item createPatternItem(net.minecraft.world.item.Item.Properties properties, String tooltipKey);
    net.minecraft.world.item.BlockItem createGlassJarItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.BlockItem createGoldenJarItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.BlockItem createFestiveStarItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.BlockItem createMuffBlockItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.BlockItem createMistBlockItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.BlockItem createFestiveStockingItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties, String colorVariant);
    net.minecraft.world.item.Item createInfinitePhoenixFireworkStarItem(net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.Item createColoredItemFrameItem(net.minecraft.world.item.Item.Properties properties, String colorVariant);
    net.minecraft.world.item.Item createExperienceBucketItem(net.minecraft.world.item.Item.Properties properties);
    default net.minecraft.world.item.Item createHomemakerSpawnEggItem(net.minecraft.world.item.Item.Properties properties, boolean festive) {
        return new net.minecraft.world.item.Item(properties);
    }
    net.minecraft.world.item.Item createPoplarBoatItem(net.minecraft.world.item.Item.Properties properties);
    net.minecraft.world.item.ItemStack removeItem(java.util.List<net.minecraft.world.item.ItemStack> items, int slot, int amount);
    net.minecraft.world.item.ItemStack takeItem(java.util.List<net.minecraft.world.item.ItemStack> items, int slot);
    int applyBiomeToArea(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos1, net.minecraft.core.BlockPos pos2, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biomeHolder, net.minecraft.world.item.ItemStack stack, boolean creative);
    void scanChunkForBlock(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> predicate, java.util.function.BiConsumer<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> action);
    void markChunkUnsaved(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playWoolBreak(net.minecraft.world.level.Level level, double x, double y, double z);
    void playExperienceOrbPickup(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playExperienceOrbPickup(net.minecraft.world.level.Level level, double x, double y, double z);
    void playExperienceOrbPickup(net.minecraft.world.level.Level level, double x, double y, double z, float volume, float pitch);
    void playDispenserFail(net.minecraft.world.level.Level level, double x, double y, double z);
    void playBoneMealUse(net.minecraft.world.level.Level level, double x, double y, double z);
    void playDragonBreathFill(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playFireExtinguish(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos);
    void playFireExtinguish(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playFireExtinguish(net.minecraft.world.level.Level level, double x, double y, double z);
    void playWaterAmbient(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playPowderSnowStep(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playWaxOn(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos);
    default void playWaxOn(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player) {
        playWaxOn(level, player, pos);
    }
    void playWaxOff(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos);
    default void playWaxOff(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player) {
        playWaxOff(level, player, pos);
    }
    void playAxeScrape(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos);
    default void playAxeScrape(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player) {
        playAxeScrape(level, player, pos);
    }
    void playAxeStrip(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playBottleFill(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playBottleEmpty(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playBucketFill(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playBucketEmpty(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playBucketFillFluid(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, boolean isLava);
    void playBucketEmptyFluid(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, boolean isLava);
    void playItemPickup(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, float pitch);
    void playItemPickup(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, float volume, float pitch);
    void playLeverClick(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, float pitch);
    void playStoneButtonClick(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, boolean on);
    void playStoneButtonClick(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, boolean on, float volume, float pitch);
    void playEvokerPrepareSummon(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos);
    void playDyeUse(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playItemFrameAdd(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playItemFrameRemove(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playItemFrameRotate(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playEyeblossomTransition(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, boolean night);
    void playBoneDiceSet(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playBoneDiceRoll(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playShear(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playGlassPlace(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playGrassPlace(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playStonePlace(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playGlassBreak(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playGrassBreak(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playAnvilUse(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    void playButtonClick();
    void playNoteBlockBell();
    void playNoteBlockDidgeridoo();

    boolean hasPermission(net.minecraft.world.entity.player.Player player, int permissionLevel);
    net.minecraft.server.MinecraftServer getServer(net.minecraft.world.entity.player.Player player);
    void updateGameRule(net.minecraft.world.entity.player.Player player, String ruleName, boolean value);
    float[] getDyeDiffuseColors(net.minecraft.world.item.DyeColor dyeColor);
    float getWalkDist(net.minecraft.world.entity.player.Player player);
    float getWalkDistO(net.minecraft.world.entity.player.Player player);
    void registerCommonLifecycleInteractions();
    void renderModelPart(net.minecraft.client.model.geom.ModelPart part, com.mojang.blaze3d.vertex.PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha);
    int getRenderDistanceChunks();
    void renderLineBox(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a);
    boolean isScreenOpen();
    net.minecraft.world.phys.Vec3 getCameraPosition(net.minecraft.client.Camera camera);
    net.minecraft.world.phys.Vec3 getMainCameraPosition();
    void renderFallingIcicleBlock(net.minecraft.world.level.Level level, net.minecraft.world.level.block.state.BlockState blockState, net.minecraft.core.BlockPos blockPos, net.minecraft.core.BlockPos startPos, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource);
    int getLightColor(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    boolean isMapItemWithData(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level);
    void renderColoredFrame(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight, Object backTexture, boolean hasMap);
    void renderColoredFrameItem(com.kingodogo.buildscape.entity.ColoredItemFrameEntity entity, net.minecraft.world.item.ItemStack itemStack, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight, boolean isMap, boolean isInvisible);
    void renderStockingQuad(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight, Object texture, boolean flipped);
    void renderBlockModel(net.minecraft.world.level.block.state.BlockState blockState, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay);
    void renderColoredQuad(com.mojang.blaze3d.vertex.PoseStack poseStack, Object buffer,
                           float x0, float y0, float z0, float u0, float v0,
                           float x1, float y1, float z1, float u1, float v1,
                           float x2, float y2, float z2, float u2, float v2,
                           float x3, float y3, float z3, float u3, float v3,
                           float r, float g, float b, float a,
                           int light, int overlay,
                           float nx, float ny, float nz);
    void renderJarFluid(com.kingodogo.buildscape.block.GlassJarBlockEntity blockEntity, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay);
    void renderBlockModelWithTint(net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos, net.minecraft.world.level.Level level, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay);
    void renderGlassJar(com.kingodogo.buildscape.block.GlassJarBlockEntity blockEntity, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int combinedLight, int combinedOverlay);
    void renderWobblyBlock(net.minecraft.world.level.block.state.BlockState state, long currentTick, long wobbleStartTick, boolean hasWobble, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay);
    void registerMenuScreens();

    default void registerRenderers() {
    }

    default void registerLayerDefinitions(java.util.function.BiConsumer<Object, java.util.function.Supplier<Object>> registrar) {
    }

    default void registerEntityAttributes(java.util.function.BiConsumer<net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>, net.minecraft.world.entity.ai.attributes.AttributeSupplier> consumer) {
    }

    default void renderEntity(net.minecraft.world.entity.Entity entity, double x, double y, double z, float yaw, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight) {
    }

    /** Translucent filled box in camera-relative coordinates; versions without an implementation draw nothing. */
    default void renderFillBox(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) {
    }

    default com.mojang.blaze3d.vertex.VertexConsumer getTranslucentBuffer(Object bufferSource) {
        return null;
    }

    default net.minecraft.client.renderer.texture.TextureAtlasSprite getBlockAtlasSprite(CommonId id) {
        return null;
    }

    default Object getItemModel(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level, int seed) {
        return null;
    }

    default boolean isGui3dModel(Object model) {
        return false;
    }

    default void applyMobState(net.minecraft.world.entity.Entity entity, Object mobState) {
    }

    default int getWaterColor(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return 0x3F76E4;
    }

    default boolean isArmor(net.minecraft.world.item.ItemStack stack) {
        return false;
    }

    default boolean isSpawnEgg(net.minecraft.world.item.ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.SpawnEggItem;
    }

    default boolean isElytra(net.minecraft.world.item.ItemStack stack) {
        return stack != null && stack.is(net.minecraft.world.item.Items.ELYTRA);
    }

    default boolean isArmorStand(net.minecraft.world.item.ItemStack stack) {
        return stack != null && stack.is(net.minecraft.world.item.Items.ARMOR_STAND);
    }

    default boolean isSwordLike(net.minecraft.world.item.ItemStack stack) {
        return false;
    }

    default boolean isAxeLike(net.minecraft.world.item.ItemStack stack) {
        return false;
    }

    default boolean isWeaponOrTool(net.minecraft.world.item.ItemStack stack) {
        return isSwordLike(stack) || isAxeLike(stack);
    }

    default void setupArmorStand(net.minecraft.world.entity.Entity stand) {
    }

    default void updateArmorStand(net.minecraft.world.entity.Entity armorStand, net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot, boolean isStandItem) {
    }

    default void configureHollowArmorStand(net.minecraft.world.entity.Entity entity, boolean showArms,
                                           boolean noBasePlate, int posePreset,
                                           net.minecraft.world.item.ItemStack[] slots) {
        if (!(entity instanceof net.minecraft.world.entity.decoration.ArmorStand stand)) return;
        updateArmorStand(stand, net.minecraft.world.item.ItemStack.EMPTY, null, true);
        stand.setInvisible(false);
        stand.setNoGravity(true);
        stand.setShowArms(showArms);
        stand.setNoBasePlate(noBasePlate);
        for (net.minecraft.world.entity.EquipmentSlot eq : net.minecraft.world.entity.EquipmentSlot.values()) {
            int idx = com.kingodogo.buildscape.block.hollow.HollowLogArmorStandData.indexFor(eq);
            if (idx < 0) continue;
            net.minecraft.world.item.ItemStack item = (slots != null && idx < slots.length && slots[idx] != null)
                    ? slots[idx].copy() : net.minecraft.world.item.ItemStack.EMPTY;
            stand.setItemSlot(eq, item);
        }
        switch (posePreset) {
            case 1 -> {
                stand.setHeadPose(new net.minecraft.core.Rotations(-5.0F, 0.0F, 0.0F));
                stand.setRightArmPose(new net.minecraft.core.Rotations(-110.0F, -10.0F, 10.0F));
                stand.setLeftArmPose(new net.minecraft.core.Rotations(15.0F, 0.0F, -10.0F));
            }
            case 2 -> {
                stand.setHeadPose(new net.minecraft.core.Rotations(0.0F, -10.0F, 0.0F));
                stand.setRightArmPose(new net.minecraft.core.Rotations(-60.0F, -20.0F, 0.0F));
                stand.setLeftArmPose(new net.minecraft.core.Rotations(-35.0F, 25.0F, 0.0F));
            }
            case 3 -> {
                stand.setHeadPose(new net.minecraft.core.Rotations(-10.0F, 12.0F, 0.0F));
                stand.setRightArmPose(new net.minecraft.core.Rotations(-140.0F, 10.0F, 20.0F));
                stand.setLeftArmPose(new net.minecraft.core.Rotations(-15.0F, 0.0F, -10.0F));
            }
            case 4 -> {
                stand.setHeadPose(new net.minecraft.core.Rotations(5.0F, 10.0F, -5.0F));
                stand.setRightArmPose(new net.minecraft.core.Rotations(-15.0F, 0.0F, 12.0F));
                stand.setLeftArmPose(new net.minecraft.core.Rotations(-10.0F, 0.0F, -12.0F));
            }
            default -> {
                stand.setHeadPose(new net.minecraft.core.Rotations(0.0F, 0.0F, 0.0F));
                stand.setRightArmPose(new net.minecraft.core.Rotations(-15.0F, 0.0F, 10.0F));
                stand.setLeftArmPose(new net.minecraft.core.Rotations(-10.0F, 0.0F, -10.0F));
            }
        }
    }

    default net.minecraft.world.entity.Entity createMobPillarEntity(net.minecraft.world.item.ItemStack spawnEggStack, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Object mobState) {
        return null;
    }

    record BlockColorSample(int rgb, boolean transparent, boolean singleTexture) {}
    default BlockColorSample sampleBlockColor(net.minecraft.world.level.block.state.BlockState state) { return null; }
    default void clearSpriteCache() {}
    default boolean isTranslucent(net.minecraft.world.level.block.state.BlockState state) { return false; }
    default net.minecraft.client.gui.screens.Screen createConfigScreen(net.minecraft.client.gui.screens.Screen parent) { return null; }
    default net.minecraft.client.gui.screens.Screen wrapScreen(net.minecraft.network.chat.Component title, net.minecraft.client.gui.screens.Screen parent, com.kingodogo.buildscape.client.screen.IScreenDelegate delegate) { return null; }
    void renderGuiItem(Object poseStackOrGraphics, net.minecraft.world.item.ItemStack stack, int x, int y);
    default void renderScaledGuiItem(Object graphics, net.minecraft.world.item.ItemStack stack, int x, int y, float scale) {
        renderGuiItem(graphics, stack, x, y);
    }
    default void renderHudScaledItem(Object graphics, net.minecraft.world.item.ItemStack stack, int x, int y, float scale) {
        renderGuiItem(graphics, stack, x, y);
    }
    void renderGuiItemDecorations(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, net.minecraft.world.item.ItemStack stack, int x, int y);

    default void setSawTemplateModelData(net.minecraft.world.item.ItemStack stack, com.kingodogo.buildscape.block.StringLightShape shape) {}
    default void setSawTemplateModelDataId(net.minecraft.world.item.ItemStack stack, String templateId) {}

    default net.minecraft.world.item.ItemStack createStringLightPreviewStack(net.minecraft.world.level.block.state.BlockState state, com.kingodogo.buildscape.block.StringLightShape shape) {
        return new net.minecraft.world.item.ItemStack(state.getBlock());
    }

    default net.minecraft.world.item.ItemStack createStringLightDropStack(net.minecraft.world.level.block.state.BlockState state) {
        return new net.minecraft.world.item.ItemStack(state.getBlock());
    }

    default com.kingodogo.buildscape.block.StringLightShape getStringLightItemShape(net.minecraft.world.item.ItemStack stack) {
        return null;
    }

    default net.minecraft.world.item.BlockItem createStringLightBlockItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties) {
        return new net.minecraft.world.item.BlockItem(block, properties);
    }

    default net.minecraft.world.item.BlockItem createStarBlockItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties) {
        return new net.minecraft.world.item.BlockItem(block, properties);
    }

    default boolean hasVanillaRegistryEntry(String path) {
        return false;
    }

    default com.kingodogo.buildscape.block.StarShape getStarItemShape(net.minecraft.world.item.ItemStack stack) {
        return com.kingodogo.buildscape.rewards.StarShapeItemHelper.getStarItemShape(stack);
    }
    default void setStarItemShape(net.minecraft.world.item.ItemStack stack, com.kingodogo.buildscape.block.StarShape shape) {
        com.kingodogo.buildscape.rewards.StarShapeItemHelper.setStarItemShape(stack, shape);
    }
    default boolean isConnectedPoweredShelf(net.minecraft.world.level.block.state.BlockState state) { return false; }

    default boolean areItemComponentsBound(net.minecraft.world.item.Item item) {
        return true;
    }
}
