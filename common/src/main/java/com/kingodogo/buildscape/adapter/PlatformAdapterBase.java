package com.kingodogo.buildscape.adapter;
import com.kingodogo.buildscape.entity.ColoredItemFrameEntity;
import com.kingodogo.buildscape.entity.CushionEntity;
import com.kingodogo.buildscape.entity.FallingIcicleEntity;
import com.kingodogo.buildscape.entity.FestiveStockingEntity;
import com.kingodogo.buildscape.entity.FestiveWanderingHomemakerEntity;
import com.kingodogo.buildscape.entity.PoplarBoatEntity;
import com.kingodogo.buildscape.entity.SeatEntity;
import com.kingodogo.buildscape.entity.WanderingHomemakerEntity;
import com.kingodogo.buildscape.entity.WanderingHomemakerTrades;
import com.kingodogo.buildscape.platform.Services;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;

import com.kingodogo.buildscape.platform.BlockEntityFactory;
import com.kingodogo.buildscape.platform.IPlatformAdapter;
import com.kingodogo.buildscape.util.CommonId;
import com.mojang.math.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import net.minecraft.world.ContainerHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
public abstract class PlatformAdapterBase implements IPlatformAdapter {
    @Override
    public Map<String, BlockEntityType<?>> createClusterBlockEntityTypes(Map<String, Block> blocks) {
        return RestoredContentTypes.createBlockEntities(blocks);
    }

    @Override
    public Map<String, EntityType<?>> createClusterEntityTypes() {
        return RestoredContentTypes.createEntities();
    }

    @Override
    public abstract <T extends BlockEntity> BlockEntityType<T> createBlockEntityTypeForBlocks(
            BlockEntityFactory<T> factory, Block... blocks);

    @Override
    public Item createRegisteredItem(com.kingodogo.buildscape.item.ItemDefinition definition, Block block) {
        String id = definition.getId();
        Item.Properties properties = com.kingodogo.buildscape.item.ItemFactory.createProperties(id, definition.getProperties());
        if (id.equals("snowy_leaves")) return new BlockItem(block,
                com.kingodogo.buildscape.item.ItemFactory.createProperties(definition.getProperties()));
        if (block != null && id.endsWith("_vertical_slab")) {
            return new BlockItem(block, properties) {
                @Override
                public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> stacks) {
                    super.fillItemCategory(tab, stacks);
                    if (tab == CreativeModeTab.TAB_BUILDING_BLOCKS || tab == CreativeModeTab.TAB_DECORATIONS) {
                        com.kingodogo.buildscape.mixinsupport.MixinFactory.arrangeCreativeTabs(tab, stacks);
                    }
                }
            };
        }
        if (block instanceof net.minecraft.world.level.block.BedBlock) return new net.minecraft.world.item.BedItem(block, properties);
        // The loader's item renderer hook (Forge render properties, Fabric builtin renderer) matches this class.
        if (block != null && id.endsWith("copper_chest")) return new com.kingodogo.buildscape.item.CopperChestItem(block, properties);
        if (id.equals("mangrove_boat")) return new com.kingodogo.buildscape.item.MangroveBoatItem(properties.stacksTo(1));
        if (id.equals("mangrove_sign") || id.equals("bamboo_sign")) {
            Block wall = com.kingodogo.buildscape.block.ModBlocks.get(id.equals("mangrove_sign")
                    ? com.kingodogo.buildscape.block.ModBlocks.MANGROVE_WALL_SIGN
                    : com.kingodogo.buildscape.block.ModBlocks.BAMBOO_WALL_SIGN);
            return new net.minecraft.world.item.SignItem(properties.stacksTo(16), block, wall);
        }
        if (id.equals("copper_torch")) {
            return new net.minecraft.world.item.StandingAndWallBlockItem(block,
                    com.kingodogo.buildscape.block.ModBlocks.get(com.kingodogo.buildscape.block.ModBlocks.COPPER_WALL_TORCH), properties);
        }
        if (block instanceof net.minecraft.world.level.block.DoorBlock) {
            return new net.minecraft.world.item.DoubleHighBlockItem(block, properties);
        }
        return IPlatformAdapter.super.createRegisteredItem(definition, block);
    }

    @Override
    public Item.Properties prepareItemProperties(CommonId id, Item.Properties properties) {
        return properties.tab(CreativeTabs.tabFor(id));
    }
    @Override
    public void dropPlayerItem(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, boolean randomThrow) {
        player.drop(stack, randomThrow);
    }
    @Override
    public void swingPlayerHand(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        player.swing(hand);
    }
    @Override
    public void resetSwingAnimation(net.minecraft.world.entity.LivingEntity entity) {
        entity.swingTime = 0;
        entity.attackAnim = 0.0F;
        entity.oAttackAnim = 0.0F;
    }
    @Override
    public boolean isEnderman(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.monster.EnderMan;
    }
    @Override
    public boolean isLargeFireball(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.projectile.LargeFireball;
    }
    @Override public boolean isReplaceable(net.minecraft.world.level.block.state.BlockState state) { return state.getMaterial().isReplaceable(); }
    @Override public Boolean writeSolvedToShulker(net.minecraft.world.item.ItemStack shulker, List<net.minecraft.world.item.ItemStack> solved) {
        NonNullList<net.minecraft.world.item.ItemStack> shulkerItems = NonNullList.withSize(27, net.minecraft.world.item.ItemStack.EMPTY);
        net.minecraft.nbt.CompoundTag blockEntityTag = shulker.getTagElement("BlockEntityTag");
        if (blockEntityTag != null && blockEntityTag.contains("Items", 9)) {
            ContainerHelper.loadAllItems(blockEntityTag, shulkerItems);
        }

        net.minecraft.nbt.CompoundTag beTag = shulker.getOrCreateTagElement("BlockEntityTag");
        net.minecraft.nbt.ListTag savedFilters = beTag.getList("GhostFilters", 8);
        List<String> filters = new ArrayList<>(27);
        for (int i = 0; i < 27; i++) {
            filters.add(i < savedFilters.size() ? savedFilters.getString(i) : "");
            net.minecraft.world.item.ItemStack item = shulkerItems.get(i);
            if (!item.isEmpty() && item.hasTag() && item.getTag().getBoolean("ghost")) {
                net.minecraft.resources.ResourceLocation id = net.minecraft.core.Registry.ITEM.getKey(item.getItem());
                if (filters.get(i).isEmpty() && id != null) filters.set(i, id.toString());
                shulkerItems.set(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }

        int targetRow = -1;
        for (int row = 0; row < 3; row++) {
            boolean rowCanFit = true;
            boolean rowHasAnyConflict = false;
            for (int col = 0; col < 9; col++) {
                int slot = row * 9 + col;
                net.minecraft.world.item.ItemStack solvedStack = solved.get(col);
                boolean slotOccupied = !shulkerItems.get(slot).isEmpty() || !filters.get(slot).isEmpty();
                if (slotOccupied) rowHasAnyConflict = true;
                if (!solvedStack.isEmpty() && slotOccupied) {
                    rowCanFit = false;
                    break;
                }
            }
            if (rowCanFit) {
                if (!rowHasAnyConflict || targetRow < 0) {
                    targetRow = row;
                    if (!rowHasAnyConflict) break;
                }
            }
        }

        if (targetRow < 0) return false;

        boolean wroteAnyFilter = false;
        for (int i = 0; i < 9; i++) {
            int slot = targetRow * 9 + i;
            net.minecraft.world.item.ItemStack solvedStack = solved.get(i);
            if (!solvedStack.isEmpty()) {
                net.minecraft.resources.ResourceLocation itemId = net.minecraft.core.Registry.ITEM.getKey(solvedStack.getItem());
                if (itemId != null) {
                    filters.set(slot, itemId.toString());
                    wroteAnyFilter = true;
                }
            }
        }

        if (!wroteAnyFilter) return false;

        boolean hasFilter = false;
        net.minecraft.nbt.ListTag newGhostFiltersList = new net.minecraft.nbt.ListTag();
        for (String filter : filters) {
            if (!filter.isEmpty()) hasFilter = true;
            newGhostFiltersList.add(net.minecraft.nbt.StringTag.valueOf(filter));
        }
        ContainerHelper.saveAllItems(beTag, shulkerItems);
        if (hasFilter) {
            beTag.put("GhostFilters", newGhostFiltersList);
        } else {
            beTag.remove("GhostFilters");
        }
        return true;
    }
    @Override public boolean isSolidMaterial(net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) { return state.getMaterial().isSolid(); }
    @Override public boolean isGlassBlock(net.minecraft.world.level.block.Block block) { return block instanceof net.minecraft.world.level.block.AbstractGlassBlock; }
    @Override
    public net.minecraft.world.level.block.RenderShape getEntityBlockRenderShape() { return net.minecraft.world.level.block.RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override
    public int getClientParticleSetting() {
        return net.minecraft.client.Minecraft.getInstance().options.particles().get().ordinal();
    }

    @Override
    public Player getClientPlayer() {
        return com.kingodogo.buildscape.adapter.client.ClientAccess.player();
    }

    @Override
    public boolean hasShiftDown() {
        return net.minecraft.client.gui.screens.Screen.hasShiftDown();
    }

    @Override
    public boolean hasControlDown() {
        return com.kingodogo.buildscape.adapter.client.ClientAccess.hasControlDown();
    }

    @Override
    public String getClipboardText() {
        return com.kingodogo.buildscape.adapter.client.ClientAccess.getClipboardText();
    }

    @Override
    public boolean widgetMouseClicked(net.minecraft.client.gui.components.AbstractWidget widget, double mouseX, double mouseY, int button) {
        return widget != null && widget.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean widgetKeyPressed(net.minecraft.client.gui.components.AbstractWidget widget, int keyCode, int scanCode, int modifiers) {
        return widget != null && widget.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean widgetCharTyped(net.minecraft.client.gui.components.AbstractWidget widget, char codePoint, int modifiers) {
        return widget != null && widget.charTyped(codePoint, modifiers);
    }

    @Override
    public void setEditBoxFilter(net.minecraft.client.gui.components.EditBox editBox, java.util.function.Predicate<String> filter) {
        editBox.setFilter(filter);
    }

    private final java.util.Deque<int[]> scissorStack = new java.util.ArrayDeque<>();

    @Override
    public void enableScissor(Object graphics, int x, int y, int width, int height) {
        int[] parent = scissorStack.peek();
        if (parent != null) {
            int right = Math.min(x + width, parent[0] + parent[2]);
            int top = Math.min(y + height, parent[1] + parent[3]);
            x = Math.max(x, parent[0]);
            y = Math.max(y, parent[1]);
            width = Math.max(0, right - x);
            height = Math.max(0, top - y);
        }
        scissorStack.push(new int[] {x, y, width, height});
        com.mojang.blaze3d.systems.RenderSystem.enableScissor(x, y, width, height);
    }

    @Override
    public void disableScissor(Object graphics) {
        scissorStack.poll();
        int[] parent = scissorStack.peek();
        if (parent != null) {
            com.mojang.blaze3d.systems.RenderSystem.enableScissor(parent[0], parent[1], parent[2], parent[3]);
        } else {
            com.mojang.blaze3d.systems.RenderSystem.disableScissor();
        }
    }

    @Override
    public CommonId registerDynamicTexture(String name, net.minecraft.client.renderer.texture.DynamicTexture texture) {
        return com.kingodogo.buildscape.adapter.client.ClientAccess.registerDynamicTexture(name, texture);
    }

    @Override
    public CommonId registerExternalTexture(String name, java.io.InputStream stream) {
        return com.kingodogo.buildscape.adapter.client.ClientAccess.registerExternalTexture(name, stream);
    }

    @Override
    public net.minecraft.client.renderer.texture.DynamicTexture createDynamicTexture(String name, int width, int height, boolean clear) {
        net.minecraft.client.renderer.texture.DynamicTexture texture = new net.minecraft.client.renderer.texture.DynamicTexture(width, height, clear);
        texture.setFilter(false, false);
        return texture;
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean getGameRuleBoolean(net.minecraft.world.level.Level level, Object ruleKey, boolean fallback) {
        if (level != null && level.isClientSide()) return fallback;
        if (level != null && ruleKey instanceof net.minecraft.world.level.GameRules.Key<?> key) {
            return level.getGameRules().getBoolean((net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue>) key);
        }
        return fallback;
    }

    @Override public Iterable<net.minecraft.world.item.ItemStack> getInventoryItems(net.minecraft.world.entity.player.Inventory inventory) { return inventory.items; }
    @Override public boolean hasPlayerPermissions(net.minecraft.world.entity.player.Player player, int level) { return player != null && player.hasPermissions(level); }
    @Override public void openScreen(net.minecraft.client.gui.screens.Screen screen) { net.minecraft.client.Minecraft.getInstance().setScreen(screen); }
    @Override public void openUri(java.net.URI uri) { net.minecraft.Util.getPlatform().openUri(uri); }
    @Override public void setNativeImagePixel(com.mojang.blaze3d.platform.NativeImage image, int x, int y, int abgr) { image.setPixelRGBA(x, y, abgr); }
    @Override public void beginGuiOverlayRender() { com.mojang.blaze3d.systems.RenderSystem.disableDepthTest(); com.mojang.blaze3d.systems.RenderSystem.enableBlend(); com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc(); }
    @Override public void endGuiOverlayRender() { com.mojang.blaze3d.systems.RenderSystem.disableBlend(); com.mojang.blaze3d.systems.RenderSystem.enableDepthTest(); }
    @Override public void resetShaderColor() { com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F); }
    @Override public void renderScreen(net.minecraft.client.gui.screens.Screen screen, Object graphics, int mouseX, int mouseY, float partialTick) {
        if (graphics instanceof com.mojang.blaze3d.vertex.PoseStack pose) screen.render(pose, mouseX, mouseY, partialTick);
    }
    @Override public void renderPillarMarkers(com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.Camera camera) { com.kingodogo.buildscape.adapter.client.ClientAccess.renderPillarMarkers(poseStack, camera); }
    @Override public float getWalkDistance(net.minecraft.world.entity.player.Player player) { return player.walkDist; }
    @Override public boolean isWalkAnimationMoving(net.minecraft.world.entity.player.Player player) { return player.walkDist > player.walkDistO; }
    @Override public net.minecraft.network.chat.Component parseComponentJson(String json) { return net.minecraft.network.chat.Component.Serializer.fromJson(json); }
    @Override public net.minecraft.client.KeyMapping createKeyMapping(String translationKey, int keyCode, String categoryTranslationKey) { return new net.minecraft.client.KeyMapping(translationKey, com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, keyCode, categoryTranslationKey); }
    @Override
    public boolean hasCurrentUser() {
        return net.minecraft.client.Minecraft.getInstance().getUser() != null;
    }

    @Override
    public net.minecraft.world.item.ItemStack createGivePreviewStack(net.minecraft.commands.arguments.item.ItemInput input) {
        if (input == null) return net.minecraft.world.item.ItemStack.EMPTY;
        try {
            return input.createItemStack(1, false);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }
    }

    @Override
    public Object getMinecraftSessionService() {
        return net.minecraft.client.Minecraft.getInstance().getMinecraftSessionService();
    }

    @Override
    public String getCurrentUserUuid() {
        net.minecraft.client.User user = net.minecraft.client.Minecraft.getInstance().getUser();
        return user != null ? user.getUuid() : null;
    }

    @Override
    public Block getBlock(CommonId id) {
        return clusterBlock(id);
    }

    /** Registry lookup in which a retired buildscape id answers with its vanilla replacement. */
    public static Block clusterBlock(CommonId id) {
        if (id == null) return null;
        ResourceLocation rl = new ResourceLocation(id.getNamespace(), id.getPath());
        if (!Registry.BLOCK.containsKey(rl) && "buildscape".equals(id.getNamespace())) {
            for (var alias : com.kingodogo.buildscape.registry.VanillaReplacementAliases.forCluster("minecraft1192")) {
                if (alias.block() && alias.source().equals(id.toString())) {
                    return Registry.BLOCK.get(new ResourceLocation(alias.target()));
                }
            }
        }
        return Registry.BLOCK.get(rl);
    }

    @Override
    public CommonId getBlockId(Block block) {
        if (block == null) return null;
        ResourceLocation rl = Registry.BLOCK.getKey(block);
        return rl != null ? new CommonId(rl.getNamespace(), rl.getPath()) : null;
    }

    @Override
    public Item getItem(CommonId id) {
        return clusterItem(id);
    }

    public static Item clusterItem(CommonId id) {
        if (id == null) return null;
        ResourceLocation rl = new ResourceLocation(id.getNamespace(), id.getPath());
        if (!Registry.ITEM.containsKey(rl) && "buildscape".equals(id.getNamespace())) {
            for (var alias : com.kingodogo.buildscape.registry.VanillaReplacementAliases.forCluster("minecraft1192")) {
                if (alias.item() && alias.source().equals(id.toString())) {
                    return Registry.ITEM.get(new ResourceLocation(alias.target()));
                }
            }
        }
        return Registry.ITEM.get(rl);
    }

    @Override
    public CommonId getItemId(Item item) {
        if (item == null) return null;
        ResourceLocation rl = Registry.ITEM.getKey(item);
        return rl != null ? new CommonId(rl.getNamespace(), rl.getPath()) : null;
    }

    @Override
    public int getItemRawId(Item item) {
        return item != null ? Registry.ITEM.getId(item) : -1;
    }

    @Override
    public Item getItemByRawId(int rawId) {
        return Registry.ITEM.byId(rawId);
    }

    @Override
    public Fluid getFluid(CommonId id) {
        if (id == null) return null;
        ResourceLocation rl = new ResourceLocation(id.getNamespace(), id.getPath());
        return Registry.FLUID.get(rl);
    }

    @Override
    public CommonId getFluidId(Fluid fluid) {
        if (fluid == null) return null;
        Fluid xpStill = com.kingodogo.buildscape.fluid.ModFluids.getStill();
        Fluid xpFlow = com.kingodogo.buildscape.fluid.ModFluids.getFlowing();
        if (xpStill != null && fluid == xpStill) return new CommonId("buildscape", "experience_still");
        if (xpFlow != null && fluid == xpFlow) return new CommonId("buildscape", "experience_flowing");
        ResourceLocation rl = Registry.FLUID.getKey(fluid);
        return rl != null ? new CommonId(rl.getNamespace(), rl.getPath()) : null;
    }

    @Override
    public abstract Fluid getBucketFluid(Item item);

    @Override
    public boolean doesWaterEvaporate(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return level != null && level.dimensionType().ultraWarm();
    }

    @Override
    public net.minecraft.world.level.material.FluidState getWaterSourceFluidState() {
        return net.minecraft.world.level.material.Fluids.WATER.getSource(false);
    }

    @Override
    public Block getFlowerPotPlant(net.minecraft.world.level.block.FlowerPotBlock pot) {
        return pot.getContent();
    }

    @Override
    public Entity createSeatEntity(Level level, double x, double y, double z) {
        return new SeatEntityImpl(level, x, y, z);
    }

    @Override
    public Entity createFallingIcicleEntity(Level level, double x, double y, double z, net.minecraft.world.level.block.state.BlockState state) {
        return new FallingIcicleEntityImpl(level, x, y, z, state);
    }

    @Override
    public Entity createWanderingHomemakerEntity(Level level, boolean festive) {
        return (festive ? getFestiveWanderingHomemakerEntityType() : getWanderingHomemakerEntityType()).create(level);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Item createHomemakerSpawnEggItem(Item.Properties properties, boolean festive) {
        EntityType<? extends net.minecraft.world.entity.Mob> type =
                (EntityType<? extends net.minecraft.world.entity.Mob>) (festive
                        ? getFestiveWanderingHomemakerEntityType() : getWanderingHomemakerEntityType());
        return new SpawnEggItem(type, festive ? 0x990000 : 0x5c3c24, festive ? 0x009900 : 0xe4b484, properties) {
            @Override public int getColor(int tintIndex) { return -1; }

            @Override
            public void appendHoverText(ItemStack stack, @javax.annotation.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, level, tooltip, flag);
                tooltip.add(Component.translatable("tooltip.buildscape." + (festive
                        ? "festive_wandering_homemaker_spawn_egg" : "wandering_homemaker_spawn_egg") + ".spawn_info"));
                if (level != null) {
                    long remaining = com.kingodogo.buildscape.client.HomemakerCooldownTracker.cooldownEndTime
                            - System.currentTimeMillis();
                    if (remaining > 0) {
                        long seconds = remaining / 1000;
                        tooltip.add(Component.translatable("tooltip.buildscape.wandering_homemaker_spawn_egg.cooldown_active",
                                seconds / 60, seconds % 60).withStyle(net.minecraft.ChatFormatting.RED));
                    } else {
                        tooltip.add(Component.translatable("tooltip.buildscape.wandering_homemaker_spawn_egg.cooldown_ready")
                                .withStyle(net.minecraft.ChatFormatting.GREEN));
                    }
                }
            }
        };
    }

    @Override
    public Entity createBoatEntity(Level level, double x, double y, double z) {
        return new PoplarBoatEntityImpl(level, x, y, z);
    }

    @Override
    public Entity createColoredItemFrameEntity(Level level, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction direction, String color) {
        return new ColoredItemFrameEntityImpl(level, pos, direction, color);
    }

    @Override
    public Entity createFestiveStockingEntity(Level level, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction direction, String color) {
        return new FestiveStockingEntityImpl(level, pos, direction, color);
    }

    private EntityType<?> fallingIcicleType;
    private EntityType<?> festiveStockingType;
    private EntityType<?> coloredItemFrameType;
    private EntityType<?> seatType;
    private EntityType<?> poplarBoatType;
    private EntityType<?> wanderingHomemakerType;
    private EntityType<?> festiveWanderingHomemakerType;

    @Override
    public EntityType<?> getFallingIcicleEntityType() {
        if (fallingIcicleType == null) {
            fallingIcicleType = EntityType.Builder.<FallingIcicleEntityImpl>of(FallingIcicleEntityImpl::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F).clientTrackingRange(10).updateInterval(20).build("falling_icicle");
        }
        return fallingIcicleType;
    }

    @Override
    public EntityType<?> getFestiveStockingEntityType() {
        if (festiveStockingType == null) {
            festiveStockingType = EntityType.Builder.<FestiveStockingEntityImpl>of(FestiveStockingEntityImpl::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(20).build("festive_stocking");
        }
        return festiveStockingType;
    }


    @Override
    public EntityType<?> getColoredItemFrameEntityType() {
        if (coloredItemFrameType == null) {
            coloredItemFrameType = EntityType.Builder.<ColoredItemFrameEntityImpl>of(ColoredItemFrameEntityImpl::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(20).build("colored_item_frame");
        }
        return coloredItemFrameType;
    }

    @Override
    public EntityType<?> getSeatEntityType() {
        if (seatType == null) {
            seatType = EntityType.Builder.<SeatEntityImpl>of(SeatEntityImpl::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(10).updateInterval(20).build("seat");
        }
        return seatType;
    }

    protected EntityType<CushionEntityImpl> cushionType;

    @Override
    public Entity createCushionEntity(Level level, BlockPos supportPos, double localX, double localZ, double supportHeight, net.minecraft.world.item.DyeColor color) {
        return new CushionEntityImpl(level, supportPos, localX, localZ, supportHeight, color);
    }

    @Override
    public EntityType<?> getCushionEntityType() {
        if (cushionType == null) {
            cushionType = EntityType.Builder.<CushionEntityImpl>of(CushionEntityImpl::new, MobCategory.MISC)
                    .sized(1.0F, 0.1875F).clientTrackingRange(10).updateInterval(20).build("cushion");
        }
        return cushionType;
    }

    @Override
    public EntityType<?> getPoplarBoatEntityType() {
        if (poplarBoatType == null) {
            poplarBoatType = EntityType.Builder.<PoplarBoatEntityImpl>of(PoplarBoatEntityImpl::new, MobCategory.MISC)
                    .sized(1.375F, 0.5625F).clientTrackingRange(10).updateInterval(3).build("poplar_boat");
        }
        return poplarBoatType;
    }

    @Override
    public EntityType<?> getWanderingHomemakerEntityType() {
        if (wanderingHomemakerType == null) {
            wanderingHomemakerType = EntityType.Builder.<WanderingHomemakerEntityImpl>of(WanderingHomemakerEntityImpl::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).updateInterval(3).build("wandering_homemaker");
        }
        return wanderingHomemakerType;
    }

    @Override
    public EntityType<?> getFestiveWanderingHomemakerEntityType() {
        if (festiveWanderingHomemakerType == null) {
            festiveWanderingHomemakerType = EntityType.Builder.<FestiveWanderingHomemakerEntityImpl>of(FestiveWanderingHomemakerEntityImpl::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).updateInterval(3).build("festive_wandering_homemaker");
        }
        return festiveWanderingHomemakerType;
    }

    @Override
    public Level getEntityLevel(Entity entity) {
        if (entity == null) return null;
        return entity.level;
    }

    @Override
    public Iterable<Item> getAllItems() {
        return Registry.ITEM;
    }

    @Override
    public java.util.Collection<String> getAllItemTagIds() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        net.minecraft.core.Registry.ITEM.getTags()
                .forEach(entry -> ids.add(entry.getFirst().location().toString()));
        return ids;
    }

    @Override
    public net.minecraft.resources.ResourceKey<Registry<Item>> getItemRegistryKey() {
        return Registry.ITEM_REGISTRY;
    }

    @Override
    public <V> void register(Registry<V> registry, CommonId id, V value) {
        ResourceLocation rl = new ResourceLocation(id.getNamespace(), id.getPath());
        Registry.register(registry, rl, value);
    }

    @Override
    public net.minecraft.stats.Stat<?> registerCustomStat(String registryName, CommonId statId) {
        ResourceLocation value = new ResourceLocation(statId.getNamespace(), statId.getPath());
        Registry.register(Registry.CUSTOM_STAT, registryName, value);
        return net.minecraft.stats.Stats.CUSTOM.get(value, net.minecraft.stats.StatFormatter.DEFAULT);
    }

    @Override
    public void registerParticleType(CommonId id, ParticleType<?> type) {
        ResourceLocation rl = new ResourceLocation(id.getNamespace(), id.getPath());
        Registry.register(Registry.PARTICLE_TYPE, rl, type);
    }


    @Override
    public abstract void registerParticleProviders();

    @Override
    public void registerCopperFireFlameParticle() {
        registerParticleProviders();
    }

    @Override
    public void rotateX(com.mojang.blaze3d.vertex.PoseStack poseStack, float degrees) {
        poseStack.mulPose(com.mojang.math.Vector3f.XP.rotationDegrees(degrees));
    }

    @Override
    public void rotateY(com.mojang.blaze3d.vertex.PoseStack poseStack, float degrees) {
        poseStack.mulPose(com.mojang.math.Vector3f.YP.rotationDegrees(degrees));
    }

    @Override
    public void rotateZ(com.mojang.blaze3d.vertex.PoseStack poseStack, float degrees) {
        poseStack.mulPose(com.mojang.math.Vector3f.ZP.rotationDegrees(degrees));
    }

    @Override
    public void fill(Object poseStackOrGraphics, int minX, int minY, int maxX, int maxY, int color) {
        if (poseStackOrGraphics instanceof com.mojang.blaze3d.vertex.PoseStack ps) {
            net.minecraft.client.gui.GuiComponent.fill(ps, minX, minY, maxX, maxY, color);
        }
    }

    @Override
    public void drawShadow(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, String text, int x, int y, int color) {
        if (poseStackOrGraphics instanceof com.mojang.blaze3d.vertex.PoseStack ps) {
            font.drawShadow(ps, text, x, y, color);
        }
    }

    @Override
    public void draw(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, String text, float x, float y, int color) {
        if (poseStackOrGraphics instanceof com.mojang.blaze3d.vertex.PoseStack ps) {
            font.draw(ps, text, x, y, color);
        }
    }

    @Override
    public void drawCenteredString(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, net.minecraft.network.chat.Component component, int x, int y, int color) {
        if (poseStackOrGraphics instanceof com.mojang.blaze3d.vertex.PoseStack ps) {
            net.minecraft.client.gui.GuiComponent.drawCenteredString(ps, font, component, x, y, color);
        }
    }

    @Override
    public void drawCenteredString(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, String text, int x, int y, int color) {
        if (poseStackOrGraphics instanceof com.mojang.blaze3d.vertex.PoseStack ps) {
            net.minecraft.client.gui.GuiComponent.drawCenteredString(ps, font, text, x, y, color);
        }
    }

    @Override
    public void bindTexture(CommonId id) {
        if (id != null) {
            com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, new ResourceLocation(id.getNamespace(), id.getPath()));
        }
    }

    @Override
    public void blit(Object poseStackOrGraphics, CommonId texture, int x, int y, float u, float v, int width, int height, int sheetW, int sheetH) {
        if (poseStackOrGraphics instanceof com.mojang.blaze3d.vertex.PoseStack ps && texture != null) {
            bindTexture(texture);
            net.minecraft.client.gui.GuiComponent.blit(ps, x, y, u, v, width, height, sheetW, sheetH);
        }
    }

    @Override
    public void blit(Object poseStackOrGraphics, CommonId texture, int x, int y, int width, int height, float u, float v, int uWidth, int vHeight, int sheetW, int sheetH) {
        if (poseStackOrGraphics instanceof com.mojang.blaze3d.vertex.PoseStack ps && texture != null) {
            bindTexture(texture);
            net.minecraft.client.gui.GuiComponent.blit(ps, x, y, width, height, u, v, uWidth, vHeight, sheetW, sheetH);
        }
    }

    @Override
    public void blitTinted(Object graphics, CommonId texture, int x, int y, int width, int height,
                           int textureWidth, int textureHeight, int color) {
        if (!(graphics instanceof com.mojang.blaze3d.vertex.PoseStack pose) || texture == null) return;
        boolean wasBlendEnabled = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
        try {
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
            com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(((color >> 16) & 255) / 255f,
                    ((color >> 8) & 255) / 255f, (color & 255) / 255f, ((color >>> 24) & 255) / 255f);
            bindTexture(texture);
            net.minecraft.client.gui.GuiComponent.blit(pose, x, y, width, height, 0, 0,
                    textureWidth, textureHeight, textureWidth, textureHeight);
        } finally {
            resetShaderColor();
            if (!wasBlendEnabled) com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
    }

    @Override
    public void renderComponentTooltip(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, java.util.List<net.minecraft.network.chat.Component> components, int mouseX, int mouseY) {
        if (poseStackOrGraphics instanceof com.mojang.blaze3d.vertex.PoseStack ps) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.screen != null) {
                mc.screen.renderComponentTooltip(ps, components, mouseX, mouseY);
            }
        }
    }

    @Override
    public com.mojang.blaze3d.vertex.PoseStack toPoseStack(Object poseStackOrGraphics) {
        return com.kingodogo.buildscape.adapter.GuiProvider.toPoseStack(poseStackOrGraphics);
    }

    @Override
    public void registerWorldGen() {
        WorldGenFactory.register();
    }

    @Override
    public net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider createRandomStateProvider(List<BlockState> states) {
        return WorldGenFactory.createRandomStateProvider(states);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider createSimpleStateProvider(BlockState state) {
        return net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(state);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator getCreakingHeartTreeDecorator() {
        return WorldGenFactory.getCreakingHeartTreeDecorator();
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator createMangroveLeaveVineDecorator(float probability) {
        return WorldGenFactory.createMangroveLeaveVineDecorator(probability);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator createMangroveMossCarpetDecorator(float probability) {
        return WorldGenFactory.createMangroveMossCarpetDecorator(probability);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator createMangrovePropaguleDecorator(float probability, net.minecraft.util.valueproviders.IntProvider p1, net.minecraft.util.valueproviders.IntProvider p2, int requiredEmptyBlocks) {
        return WorldGenFactory.createMangrovePropaguleDecorator(probability, p1, p2, requiredEmptyBlocks);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator createMangroveRootDecorator(net.minecraft.util.valueproviders.IntProvider p1, net.minecraft.util.valueproviders.IntProvider p2, float probability, net.minecraft.util.valueproviders.IntProvider p3) {
        return WorldGenFactory.createMangroveRootDecorator(p1, p2, probability, p3);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer createMangroveUpwardsBranchingTrunkPlacer(int baseHeight, int heightRandA, int heightRandB, net.minecraft.util.valueproviders.IntProvider extraBranchSteps, float placeBranchPerLogProbability, net.minecraft.util.valueproviders.IntProvider extraBranchLength) {
        return WorldGenFactory.createMangroveUpwardsBranchingTrunkPlacer(baseHeight, heightRandA, heightRandB, extraBranchSteps, placeBranchPerLogProbability, extraBranchLength);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer createMangroveRandomSpreadFoliagePlacer(net.minecraft.util.valueproviders.IntProvider radius, net.minecraft.util.valueproviders.IntProvider offset, net.minecraft.util.valueproviders.IntProvider foliageHeight, int leafPlacementAttempts) {
        return WorldGenFactory.createMangroveRandomSpreadFoliagePlacer(radius, offset, foliageHeight, leafPlacementAttempts);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration createTreeConfiguration(
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider trunkProvider,
            net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer trunkPlacer,
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider foliageProvider,
            net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer foliagePlacer,
            net.minecraft.world.level.levelgen.feature.featuresize.FeatureSize featureSize,
            List<net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator> decorators,
            boolean ignoreVines
    ) {
        net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration.TreeConfigurationBuilder builder =
                new net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration.TreeConfigurationBuilder(
                        trunkProvider, trunkPlacer, foliageProvider, foliagePlacer, featureSize);
        if (decorators != null && !decorators.isEmpty()) {
            builder.decorators(decorators);
        }
        if (ignoreVines) {
            builder.ignoreVines();
        }
        return builder.build();
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider createWeightedStateProvider(
            List<BlockState> states,
            List<Integer> weights
    ) {
        net.minecraft.util.random.SimpleWeightedRandomList.Builder<BlockState> builder = net.minecraft.util.random.SimpleWeightedRandomList.builder();
        for (int i = 0; i < states.size(); i++) {
            builder.add(states.get(i), weights.get(i));
        }
        return new net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider(builder);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?> createTreeFeature(Object configuration) {
        return WorldGenFactory.createTreeFeature(configuration);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration createSimpleBlockConfiguration(
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider stateProvider) {
        return WorldGenFactory.createSimpleBlockConfiguration(stateProvider);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?> createSimpleBlockFeature(Object configuration) {
        return WorldGenFactory.createSimpleBlockFeature(configuration);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?> createPatchFeature(
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider stateProvider,
            int tries,
            int xzSpread,
            int ySpread
    ) {
        return WorldGenFactory.createPatchFeature(stateProvider, tries, xzSpread, ySpread);
    }
    @Override
    public void registerConfiguredFeature(CommonId id, Object configuredFeature) {
        try {
            net.minecraft.data.BuiltinRegistries.register(
                    net.minecraft.data.BuiltinRegistries.CONFIGURED_FEATURE,
                    new net.minecraft.resources.ResourceLocation(id.getNamespace(), id.getPath()),
                    (net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>) configuredFeature
            );
        } catch (Throwable ignored) {}
    }

    @Override public void pushGuiPose(Object context) { if (context instanceof com.mojang.blaze3d.vertex.PoseStack pose) pose.pushPose(); }
    @Override public void popGuiPose(Object context) { if (context instanceof com.mojang.blaze3d.vertex.PoseStack pose) pose.popPose(); }
    @Override public void translateGuiPose(Object context, float x, float y, float z) { if (context instanceof com.mojang.blaze3d.vertex.PoseStack pose) pose.translate(x, y, z); }
    @Override public void scaleGuiPose(Object context, float x, float y) { if (context instanceof com.mojang.blaze3d.vertex.PoseStack pose) pose.scale(x, y, 1.0f); }
    @Override public void renderClientOverlay(Object context, int width, int height) { if (context instanceof com.mojang.blaze3d.vertex.PoseStack pose) com.kingodogo.buildscape.client.ClientEvents.renderOverlay(pose, width, height); }

    @Override
    public void renderWidget(Object poseStackOrGraphics, net.minecraft.client.gui.components.AbstractWidget widget, int mouseX, int mouseY, float partialTick) {
        com.kingodogo.buildscape.adapter.GuiProvider.renderWidget(poseStackOrGraphics, widget, mouseX, mouseY, partialTick);
    }

    @Override
    public CommonId getEntityTypeId(net.minecraft.world.entity.EntityType<?> entityType) {
        ResourceLocation key = net.minecraft.core.Registry.ENTITY_TYPE.getKey(entityType);
        return key != null ? new CommonId(key.getNamespace(), key.getPath()) : new CommonId("minecraft", "pig");
    }

    @Override
    public boolean hasCustomHoverName(ItemStack stack) {
        return stack != null && stack.hasCustomHoverName();
    }

    @Override
    public net.minecraft.world.entity.EquipmentSlot getEquipmentSlot(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return net.minecraft.world.entity.LivingEntity.getEquipmentSlotForItem(stack);
    }

    private final java.util.Map<net.minecraft.client.resources.model.BakedModel, net.minecraft.world.phys.AABB> modelBoundsCache = new java.util.WeakHashMap<>();

    @Override
    public net.minecraft.world.phys.AABB getModelBounds(Object model) {
        if (!(model instanceof net.minecraft.client.resources.model.BakedModel bakedModel)) return new net.minecraft.world.phys.AABB(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5);
        return modelBoundsCache.computeIfAbsent(bakedModel, m -> {
            double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            net.minecraft.util.RandomSource rand = net.minecraft.util.RandomSource.create(42L);
            try {
                for (net.minecraft.core.Direction dir : new net.minecraft.core.Direction[]{null, net.minecraft.core.Direction.DOWN, net.minecraft.core.Direction.UP, net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.EAST}) {
                    java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> quads = m.getQuads(null, dir, rand);
                    for (net.minecraft.client.renderer.block.model.BakedQuad quad : quads) {
                        if (quad == null || quad.getVertices().length < 12) continue;
                        int[] vertices = quad.getVertices();
                        int step = vertices.length / 4;
                        for (int i = 0; i < 4; i++) {
                            float x = Float.intBitsToFloat(vertices[i * step]);
                            float y = Float.intBitsToFloat(vertices[i * step + 1]);
                            float z = Float.intBitsToFloat(vertices[i * step + 2]);
                            if (x < minX) minX = x;
                            if (y < minY) minY = y;
                            if (z < minZ) minZ = z;
                            if (x > maxX) maxX = x;
                            if (y > maxY) maxY = y;
                            if (z > maxZ) maxZ = z;
                        }
                    }
                }
            } catch (RuntimeException ignored) {
                return new net.minecraft.world.phys.AABB(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5);
            }
            if (minX == Double.MAX_VALUE) return new net.minecraft.world.phys.AABB(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5);
            // Item rendering offsets the 0..1 model by -0.5, so report bounds in that space.
            return new net.minecraft.world.phys.AABB(minX, minY, minZ, maxX, maxY, maxZ).move(-0.5, -0.5, -0.5);
        });
    }

    @Override
    public void renderItemFixed(ItemStack stack, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int combinedLight, int combinedOverlay, Object model) {
        if (bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource mbs && model instanceof net.minecraft.client.resources.model.BakedModel bm) {
            net.minecraft.client.Minecraft.getInstance().getItemRenderer().render(
                    stack, net.minecraft.client.renderer.block.model.ItemTransforms.TransformType.FIXED, false, poseStack, mbs, combinedLight, combinedOverlay, bm);
        }
    }

    @Override
    public void renderItemStatic(ItemStack stack, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int combinedLight, int combinedOverlay, int seed) {
        if (bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource mbs) {
            net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(
                    stack, net.minecraft.client.renderer.block.model.ItemTransforms.TransformType.NONE, combinedLight, combinedOverlay, poseStack, mbs, seed);
        }
    }

    @Override
    public void registerRecipeSerializers() {
        RecipeFactory.register();
    }

    /**
     * Loader hook: builds the concrete RecipeSerializer for neutral serializer logic. Forge 1.18.2
     * patches RecipeSerializer to extend IForgeRegistryEntry, so only the loader can implement it.
     */
    public <T extends net.minecraft.world.item.crafting.Recipe<?>> net.minecraft.world.item.crafting.RecipeSerializer<T>
    createRecipeSerializer(RecipeFactory.SerializerLogic<T> logic) {
        throw new UnsupportedOperationException("This loader does not provide recipe serializers");
    }

    @Override
    public byte[] readResourceBytes(net.minecraft.server.packs.resources.ResourceManager resourceManager, CommonId location) {
        if (resourceManager == null || location == null) return null;
        try {
            net.minecraft.resources.ResourceLocation rl = new net.minecraft.resources.ResourceLocation(location.getNamespace(), location.getPath());
            var resOpt = resourceManager.getResource(rl);
            if (resOpt.isPresent()) {
                try (java.io.InputStream stream = resOpt.get().open()) {
                    return stream.readAllBytes();
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    @Override
    public net.minecraft.server.packs.resources.PreparableReloadListener createRecipeReloadListener(
            com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader loader) {
        return new net.minecraft.server.packs.resources.PreparableReloadListener() {
            @Override
            public java.util.concurrent.CompletableFuture<Void> reload(
                    PreparationBarrier barrier,
                    net.minecraft.server.packs.resources.ResourceManager resourceManager,
                    net.minecraft.util.profiling.ProfilerFiller preparationsProfiler,
                    net.minecraft.util.profiling.ProfilerFiller reloadProfiler,
                    java.util.concurrent.Executor backgroundExecutor,
                    java.util.concurrent.Executor gameExecutor
            ) {
                var reloadLoader = loader == com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader.INSTANCE
                        ? com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader.forResourceReload(resourceManager) : loader;
                return java.util.concurrent.CompletableFuture.supplyAsync(() -> reloadLoader.prepareRecipes(resourceManager), backgroundExecutor)
                        .thenCompose(barrier::wait)
                        .thenAcceptAsync(reloadLoader::applyRecipes, gameExecutor);
            }
        };
    }

    @Override
    public void injectRecipes(net.minecraft.world.item.crafting.RecipeManager recipeManager, java.util.List<com.kingodogo.buildscape.recipe.framework.parser.RecipeIR.CompiledRecipe> recipes) {
        RecipeFactory.injectRecipes(recipeManager, recipes);
    }

    @Override
    public CreativeModeTab createCreativeTab(CommonId tabId, String titleKey, Supplier<ItemStack> iconSupplier, List<String> orderedItemIds, Map<String, Item> items) {
        return CreativeTabs.configure(iconSupplier, orderedItemIds, items);
    }

    @Override
    public boolean supportsBiomeBrushEnchantment(ItemStack stack, Object enchantment) {
        if (enchantment instanceof net.minecraft.world.item.enchantment.Enchantment e) {
            return e == net.minecraft.world.item.enchantment.Enchantments.UNBREAKING
                    || e == net.minecraft.world.item.enchantment.Enchantments.MENDING;
        }
        return false;
    }

    @Override
    public Item createBiomeBrushItem(com.kingodogo.buildscape.item.BiomeBrushItem.BiomeBrushTier tier, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.BiomeBrushItem(tier, properties) {
            public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) {
                return supportsBiomeBrushEnchantment(stack, enchantment);
            }

            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, level, tooltip, flag);
                addHoverText(stack, tooltip::add);
            }
        };
    }

    @Override
    public net.minecraft.world.item.BlockItem createTrophyBlockItem(com.kingodogo.buildscape.trophy.TrophyBlock block, com.kingodogo.buildscape.trophy.TrophyDefinition definition, Item.Properties properties) {
        return new com.kingodogo.buildscape.trophy.TrophyBlockItem(block, definition,
                properties.tab(CreativeTabs.tabFor(new CommonId("buildscape", definition.getId())))) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, level, tooltip, flag);
                addHoverText(stack, tooltip::add);
            }
        };
    }

    @Override
    public com.kingodogo.buildscape.trophy.TrophyBlock createTrophyBlock(com.kingodogo.buildscape.trophy.TrophyDefinition definition) {
        return new com.kingodogo.buildscape.trophy.TrophyBlock(definition, BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.STONE)
                .strength(definition.getHardness(), definition.getResistance())
                .sound(definition.getSoundType())
                .lightLevel(state -> definition.getLightEmission())
                .emissiveRendering((state, getter, pos) -> true)
                .noOcclusion()) {
            @Override
            public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
                return createTrophyStack(level.getBlockEntity(pos));
            }

            @Override
            public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootContext.Builder builder) {
                return java.util.Collections.singletonList(createTrophyStack(builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)));
            }
        };
    }

    @Override
    public SoundEvent createSoundEvent(CommonId id) {
        ResourceLocation rl = new ResourceLocation(id.getNamespace(), id.getPath());
        return new SoundEvent(rl);
    }

    @Override
    public void playBlockSound(Level level, net.minecraft.core.BlockPos pos, CommonId soundId) {
        ResourceLocation rl = new ResourceLocation(soundId.getNamespace(), soundId.getPath());
        SoundEvent se = Registry.SOUND_EVENT.get(rl);
        if (se != null) {
            level.playSound(null, pos, se, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    @Override
    public void neighborChanged(Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state, Block fromBlock, net.minecraft.core.BlockPos fromPos) {
        level.neighborChanged(pos, fromBlock, fromPos);
    }

    @Override
    public void hurtAndBreak(ItemStack stack, int amount, LivingEntity entity, InteractionHand hand) {
        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        stack.hurtAndBreak(amount, entity, e -> e.broadcastBreakEvent(slot));
    }

    @Override
    public void sendActionBarMessage(Player player, Component message) {
        player.displayClientMessage(message, true);
    }

    @Override
    public void sendSystemMessage(Player player, Component message) {
        player.sendSystemMessage(message);
    }

    @Override
    public void sendCommandSuccess(net.minecraft.commands.CommandSourceStack source, String message, boolean broadcastToOps) {
        source.sendSuccess(Component.literal(message), broadcastToOps);
    }

    @Override
    public void sendCommandFailure(net.minecraft.commands.CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
    }

    @Override
    public MutableComponent literal(String text) {
        return Component.literal(text);
    }

    @Override
    public MutableComponent translatable(String key) {
        return Component.translatable(key);
    }

    @Override
    public void setItemCustomName(ItemStack stack, Component name) {
        stack.setHoverName(name);
    }

    @Override
    public String getItemCustomName(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.hasCustomHoverName()) {
            return stack.getHoverName().getString();
        }
        return null;
    }

    @Override
    public MutableComponent translatable(String key, Object... args) {
        return Component.translatable(key, args);
    }

    @Override
    public void playButtonClick(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK, SoundSource.BLOCKS, 0.5f, 1.0f);
    }

    @Override
    public void playButtonClick(Level level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK, SoundSource.BLOCKS, 0.5f, pitch);
    }

    @Override
    public void playNoteHarp(Level level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_HARP, SoundSource.RECORDS, 3.0F, pitch);
    }

    @Override
    public void spawnDustParticles(ServerLevel level, double x, double y, double z, int color, float scale) {
        Vec3 rgb = Vec3.fromRGB24(color);
        level.sendParticles(new DustParticleOptions(new Vector3f((float) rgb.x, (float) rgb.y, (float) rgb.z), scale), x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public void playEatSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    @Override
    public void playDrinkSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    @Override
    public void playHoneyDrinkSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    @Override
    public void playFlintAndSteelSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playCandleExtinguishSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playCandleAmbientSound(Level level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.CANDLE_AMBIENT, SoundSource.BLOCKS, 0.8F, pitch);
    }

    @Override
    public void playCandleAmbientLocalSound(Level level, double x, double y, double z, float volume, float pitch) {
        level.playLocalSound(x, y, z, SoundEvents.CANDLE_AMBIENT, SoundSource.BLOCKS, volume, pitch, false);
    }

    @Override
    public DyeColor getDyeColor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof DyeItem dye) {
            return dye.getDyeColor();
        }
        return null;
    }

    @Override
    public int getDyeColorValue(DyeColor color) {
        if (color == null) return 0xFFFFFF;
        // The reference's glow light dye palette (not the vanilla firework colors).
        return switch (color) {
            case WHITE -> 0xE8FEFD;
            case ORANGE -> 0xFF5C00;
            case MAGENTA -> 0xFF00FF;
            case LIGHT_BLUE -> 0x3CDFFF;
            case YELLOW -> 0xFFFF00;
            case LIME -> 0xBFFE00;
            case PINK -> 0xF686B7;
            case GRAY -> 0x232526;
            case LIGHT_GRAY -> 0xB1B8C5;
            case CYAN -> 0x00FFFF;
            case PURPLE -> 0xAB87FF;
            case BLUE -> 0x1919EA;
            case BROWN -> 0x411900;
            case GREEN -> 0x39FF14;
            case RED -> 0xFF0000;
            case BLACK -> 0x07010C;
        };
    }

    @Override
    public void syncChunk(ServerLevel level, LevelChunk chunk) {
        ClientboundLevelChunkWithLightPacket packet =
                new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null, true);
        level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false).forEach(player -> player.connection.send(packet));
    }

    @Override
    public void markChunkUnsaved(LevelChunk chunk) {
        chunk.setUnsaved(true);
    }

    @Override
    public void markChunkUnsaved(Level level, BlockPos pos) {
        if (level != null && pos != null) {
            markChunkUnsaved(level.getChunkAt(pos));
        }
    }

    @Override
    public void setSectionBiome(LevelChunkSection section, int localQx, int localQy, int localQz, Holder<Biome> biome) {
        PalettedContainer<Holder<Biome>> container = (PalettedContainer<Holder<Biome>>) section.getBiomes();
        container.set(localQx, localQy, localQz, biome);
    }

    @Override
    public CommonId getBiomeId(Level level, Holder<Biome> biomeHolder) {
        if (biomeHolder == null) return null;
        ResourceLocation rl = level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getKey(biomeHolder.value());
        return rl != null ? new CommonId(rl.getNamespace(), rl.getPath()) : null;
    }

    @Override
    public Holder<Biome> getBiomeHolder(ServerLevel level, CommonId id) {
        if (id == null) return null;
        ResourceLocation rl = new ResourceLocation(id.getNamespace(), id.getPath());
        ResourceKey<Biome> key = ResourceKey.create(Registry.BIOME_REGISTRY, rl);
        return level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getHolder(key).orElse(null);
    }

    @Override
    public int getUnbreakingLevel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.UNBREAKING, stack);
    }

    @Override
    public int getEfficiencyLevel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_EFFICIENCY, stack);
    }

    @Override
    public boolean isAxeItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.getItem() instanceof net.minecraft.world.item.AxeItem
                || stack.is(createItemTagKey(new CommonId("minecraft", "axes")))
                || stack.is(createItemTagKey(new CommonId("forge", "tools/axes")))
                || stack.is(createItemTagKey(new CommonId("c", "tools/axe")))
                || stack.is(createItemTagKey(new CommonId("c", "tools/axes")));
    }

    @Override
    public boolean isHoeItem(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.HoeItem;
    }

    @Override
    public float getHoeMiningSpeed(ItemStack stack) {
        if (stack != null && stack.getItem() instanceof net.minecraft.world.item.DiggerItem digger) {
            return digger.getTier().getSpeed();
        }
        return 2.0F;
    }

    @Override
    public boolean hasSilkTouch(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack) > 0;
    }

    @Override
    public void awardAdvancement(ServerPlayer player, CommonId advancementId, String criterion) {
        ResourceLocation id = new ResourceLocation(advancementId.getNamespace(), advancementId.getPath());
        net.minecraft.advancements.Advancement adv = player.getServer().getAdvancements().getAdvancement(id);
        if (adv != null) {
            player.getAdvancements().award(adv, criterion);
        }
    }

    @Override
    public void awardStat(ServerPlayer player, CommonId statId) {
        if (player == null || statId == null) return;
        ResourceLocation id = new ResourceLocation(statId.getNamespace(), statId.getPath());
        // 1.18.2's custom-stat registry and StatType map are identity-keyed: main awards with the registered
        // instance, so use that one rather than an equal copy (which cannot be found and fails with an NPE).
        ResourceLocation registered = Registry.CUSTOM_STAT.getOptional(new ResourceLocation(statId.getPath()))
                .filter(id::equals).orElse(null);
        if (registered == null) {
            for (ResourceLocation candidate : Registry.CUSTOM_STAT) {
                if (candidate.equals(id)) { registered = candidate; break; }
            }
        }
        if (registered != null) id = registered;
        net.minecraft.stats.Stat<ResourceLocation> stat = net.minecraft.stats.Stats.CUSTOM.get(id);
        if (stat != null) {
            player.awardStat(stat);
        }
    }

    @Override
    public CompoundTag getCustomData(ItemStack stack, boolean create) {
        return create ? stack.getOrCreateTag() : stack.getTag();
    }

    @Override
    public void updateCustomData(ItemStack stack, Consumer<CompoundTag> updater) {
        updater.accept(stack.getOrCreateTag());
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.getItem().hasCraftingRemainingItem()) return ItemStack.EMPTY;
        return new ItemStack(stack.getItem().getCraftingRemainingItem());
    }

    @Override
    public boolean isArmorItem(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof net.minecraft.world.item.ArmorItem;
    }

    @Override
    public void configureFireworkStar(ItemStack stack, byte shapeId, int[] colors, boolean flicker, boolean trail) {
        CompoundTag explosion = stack.getOrCreateTagElement("Explosion");
        explosion.putByte("Type", shapeId);
        explosion.putIntArray("Colors", colors);
        explosion.putBoolean("Flicker", flicker);
        explosion.putBoolean("Trail", trail);
    }

    @Override
    public void configureFireworkRocket(ItemStack stack, int flight, byte shapeId, int[] colors, boolean flicker, boolean trail) {
        CompoundTag fireworks = stack.getOrCreateTagElement("Fireworks");
        net.minecraft.nbt.ListTag explosions = new net.minecraft.nbt.ListTag();
        CompoundTag explosion = new CompoundTag();
        explosion.putByte("Type", shapeId);
        explosion.putIntArray("Colors", colors);
        explosion.putBoolean("Flicker", flicker);
        explosion.putBoolean("Trail", trail);
        explosions.add(explosion);
        fireworks.put("Explosions", explosions);
        fireworks.putByte("Flight", (byte) Math.max(0, Math.min(3, flight)));
    }

    @Override
    public int[] getFireworkStarColors(ItemStack stack) {
        CompoundTag explosion = stack.getTagElement("Explosion");
        return explosion != null && explosion.contains("Colors") ? explosion.getIntArray("Colors") : new int[0];
    }

    @Override
    public int getDyeFireworkColor(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.DyeItem dye ? dye.getDyeColor().getFireworkColor() : 0;
    }

    @Override
    public CommonId getDimensionId(Level level) {
        if (level == null) return CommonId.of("minecraft", "overworld");
        ResourceLocation id = level.dimension().location();
        return CommonId.of(id.getNamespace(), id.getPath());
    }

    @Override
    public boolean isNight(Level level) {
        return level != null && level.isNight();
    }

    @Override
    public long packChunkPos(int chunkX, int chunkZ) {
        return ChunkPos.asLong(chunkX, chunkZ);
    }

    @Override
    public long packChunkPos(ChunkPos chunkPos) {
        return chunkPos != null ? chunkPos.toLong() : 0L;
    }

    @Override
    public long packChunkPos(BlockPos pos) {
        return new ChunkPos(pos).toLong();
    }

    @Override
    public boolean isItemInTag(ItemStack stack, CommonId tagId) {
        if (stack == null || stack.isEmpty() || tagId == null) return false;
        try {
            ResourceLocation id = new ResourceLocation(tagId.getNamespace(), tagId.getPath());
            return stack.is(net.minecraft.tags.TagKey.create(Registry.ITEM_REGISTRY, id));
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean isBlockInTag(Block block, CommonId tagId) {
        if (block == null || tagId == null) return false;
        try {
            ResourceLocation id = new ResourceLocation(tagId.getNamespace(), tagId.getPath());
            return block.defaultBlockState().is(net.minecraft.tags.TagKey.create(Registry.BLOCK_REGISTRY, id));
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean isEntityTypeInTag(Entity entity, CommonId tagId) {
        if (entity == null || tagId == null) return false;
        try {
            ResourceLocation id = new ResourceLocation(tagId.getNamespace(), tagId.getPath());
            return entity.getType().is(net.minecraft.tags.TagKey.create(Registry.ENTITY_TYPE_REGISTRY, id));
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void markEntityVelocityChanged(Entity entity) {
        entity.hasImpulse = true;
    }

    @Override
    public void markGeyserVelocityChanged(Entity entity) {
        markEntityVelocityChanged(entity);
        if (!getEntityLevel(entity).isClientSide()) entity.hurtMarked = true;
    }

    @Override
    public net.minecraft.world.InteractionResult sidedSuccess(boolean clientSide) {
        return net.minecraft.world.InteractionResult.sidedSuccess(clientSide);
    }

    @Override
    public boolean doesBedExplode(Level level) {
        return !net.minecraft.world.level.block.BedBlock.canSetSpawn(level);
    }

    @Override
    public net.minecraft.world.item.trading.MerchantOffer createMerchantOffer(net.minecraft.world.item.ItemStack cost, net.minecraft.world.item.ItemStack result, int maxUses, int xp, float priceMultiplier) {
        return new net.minecraft.world.item.trading.MerchantOffer(cost, result, maxUses, xp, priceMultiplier);
    }

    @Override
    public net.minecraft.world.item.crafting.Ingredient createTagIngredient(CommonId id) {
        return net.minecraft.world.item.crafting.Ingredient.of(net.minecraft.tags.TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation(id.getNamespace(), id.getPath())));
    }

    @Override
    public net.minecraft.tags.TagKey<net.minecraft.world.item.Item> createItemTagKey(CommonId id) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.Registry.ITEM_REGISTRY,
                new net.minecraft.resources.ResourceLocation(id.getNamespace(), id.getPath()));
    }

    @Override
    public boolean isGlassBaseBlock(Block block) {
        return block instanceof net.minecraft.world.level.block.AbstractGlassBlock;
    }

    @Override
    public boolean isEnchantingTableBlock(Block block) {
        return block instanceof net.minecraft.world.level.block.EnchantmentTableBlock;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.isEdible();
    }

    @Override
    public boolean isWaterPotion(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(Items.WATER_BUCKET)) return true;
        return stack.getItem() instanceof net.minecraft.world.item.PotionItem && PotionUtils.getPotion(stack) == Potions.WATER;
    }

    @Override
    public boolean isEnchantedItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.isEnchanted() || stack.hasFoil()) return true;
        if (!net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(stack).isEmpty()) return true;
        return stack.getItem() instanceof net.minecraft.world.item.EnchantedBookItem
                && !net.minecraft.world.item.EnchantedBookItem.getEnchantments(stack).isEmpty();
    }

    @Override
    public ItemStack createWaterPotion() {
        return PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
    }

    @Override
    public void applyFoodEffects(Player player, Level level, ItemStack foodStack) {
        if (player == null || foodStack == null || foodStack.isEmpty()) return;
        foodStack.getItem().finishUsingItem(foodStack, level, player);
    }

    @Override
    public void applyPotionEffects(LivingEntity entity, ItemStack potionStack) {
        if (entity == null || potionStack == null || potionStack.isEmpty()) return;
        PotionUtils.getMobEffects(potionStack).forEach(effect -> entity.addEffect(new MobEffectInstance(effect)));
    }

    @Override
    public String getTagString(CompoundTag tag, String key, String defaultValue) {
        if (tag == null || !tag.contains(key)) return defaultValue;
        return tag.getString(key);
    }

    @Override
    public int getTagInt(CompoundTag tag, String key, int defaultValue) {
        if (tag == null || !tag.contains(key)) return defaultValue;
        return tag.getInt(key);
    }

    @Override
    public boolean getTagBoolean(CompoundTag tag, String key, boolean defaultValue) {
        if (tag == null || !tag.contains(key)) return defaultValue;
        return tag.getBoolean(key);
    }

    @Override
    public CompoundTag getTagCompound(CompoundTag tag, String key) {
        if (tag == null || !tag.contains(key)) return null;
        return tag.getCompound(key);
    }

    @Override
    public java.util.Set<String> getTagKeys(CompoundTag tag) {
        return tag != null ? tag.getAllKeys() : java.util.Collections.emptySet();
    }

    @Override
    public CompoundTag readCompressedTag(java.io.File file) throws java.io.IOException {
        return net.minecraft.nbt.NbtIo.readCompressed(file);
    }

    @Override
    public void writeCompressedTag(java.io.File file, CompoundTag tag) throws java.io.IOException {
        net.minecraft.nbt.NbtIo.writeCompressed(tag, file);
    }

    @Override
    public List<String> getTagStringList(CompoundTag tag, String key) {
        List<String> result = new ArrayList<>();
        if (tag == null || !tag.contains(key)) return result;
        ListTag list = tag.getList(key, 8);
        for (int i = 0; i < list.size(); i++) {
            result.add(list.getString(i));
        }
        return result;
    }

    @Override
    public void putTagStringList(CompoundTag tag, String key, List<String> list) {
        if (tag == null) return;
        ListTag listTag = new ListTag();
        if (list != null) {
            for (String s : list) {
                listTag.add(StringTag.valueOf(s));
            }
        }
        tag.put(key, listTag);
    }

    @Override
    public void spawnMob(ServerLevel level, EntityType<?> type, ItemStack stack, BlockPos pos) {
        if (level == null || type == null) return;
        type.spawn(level, stack, null, pos, MobSpawnType.SPAWN_EGG, true, false);
    }

    @Override
    public boolean isSameItemSameComponents(ItemStack a, ItemStack b) {
        // The name and every caller mean the same item and tags regardless of count (ItemStack.matches also compares counts).
        return ItemStack.isSameItemSameTags(a, b);
    }

    @Override
    public boolean breaksDecoratedPot(ItemStack tool) {
        return breaksDecoratedPotItem(tool);
    }

    /** Static so the unit-test platform stub can answer breaksDecoratedPot with the real rule. */
    public static boolean breaksDecoratedPotItem(ItemStack tool) {
        // Vanilla has no decorated pots or breaks_decorated_pots tag before 1.20: use its tool classes.
        if (tool == null || tool.isEmpty()) return false;
        net.minecraft.world.item.Item item = tool.getItem();
        return item instanceof net.minecraft.world.item.SwordItem
                || item instanceof net.minecraft.world.item.AxeItem
                || item instanceof net.minecraft.world.item.PickaxeItem
                || item instanceof net.minecraft.world.item.ShovelItem
                || item instanceof net.minecraft.world.item.HoeItem
                || item instanceof net.minecraft.world.item.TridentItem;
    }

    @Override
    public void applyNauseaEffect(LivingEntity entity, int durationTicks, int amplifier) {
        if (entity != null) {
            entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, durationTicks, amplifier, true, true));
        }
    }

    @Override
    public void hurtGenericDamage(LivingEntity entity, float amount) {
        if (entity != null) {
            entity.hurt(DamageSource.GENERIC, amount);
        }
    }

    @Override
    public void hurtFreezeDamage(LivingEntity entity, float amount) {
        if (entity != null) {
            entity.hurt(DamageSource.FREEZE, amount);
        }
    }

    @Override
    public int getSelectedSlot(Inventory inventory) {
        return inventory != null ? inventory.selected : 0;
    }

    @Override
    public abstract <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(
            BlockEntityFactory<T> factory, Predicate<BlockState> isValid);

    @Override
    public boolean isOnGround(Entity entity) {
        return entity.isOnGround();
    }

    @Override
    public void spawnMobFromEgg(ServerLevel level, BlockPos pos, ItemStack eggStack) {
        if (eggStack.getItem() instanceof SpawnEggItem spawnEgg) {
            EntityType<?> entityType = spawnEgg.getType(eggStack.getTag());
            if (entityType != null) {
                Vec3 spawnPos = Vec3.atCenterOf(pos).add(0, 0.5, 0);
                spawnMob(level, entityType, eggStack, pos.above());
                level.sendParticles(ParticleTypes.POOF, spawnPos.x, spawnPos.y + 0.5, spawnPos.z, 8, 0.3, 0.3, 0.3, 0.05);
            }
        }
    }

    @Override
    public Item createMusicDiscItem(String id, Item.Properties properties) {
        SoundEvent sound = com.kingodogo.buildscape.sound.ModSounds.getDiscSound(id);
        int comparator = id.equals("music_disc_builder") ? 15 : (id.equals("music_disc_snowfall") ? 14 : 13);
        int lengthSeconds = id.equals("music_disc_celebration") ? 184 : (id.equals("music_disc_snowfall") ? 156 : 42);
        return new net.minecraft.world.item.RecordItem(comparator, sound, properties.stacksTo(1), lengthSeconds) {};
    }

    @Override
    public Item createBuildersPouchItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.BuildersPouchItem(properties) {
            @Override
            public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                ItemStack pouch = player.getItemInHand(hand);
                if (!level.isClientSide) {
                    Component title = com.kingodogo.buildscape.util.ComponentHelper.translatable("container.buildscape.builders_pouch");
                    player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, ignored) ->
                            new com.kingodogo.buildscape.menu.BuildersPouchMenu(id, inventory, hand), title));
                }
                return InteractionResultHolder.sidedSuccess(pouch, level.isClientSide);
            }

            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                com.kingodogo.buildscape.item.BuildersPouchItem.appendBuildersPouchTooltip(stack, tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public boolean supportsHammerEnchantment(ItemStack stack, Object enchantment) {
        if (enchantment instanceof net.minecraft.world.item.enchantment.Enchantment e) {
            return e == net.minecraft.world.item.enchantment.Enchantments.UNBREAKING
                    || e == net.minecraft.world.item.enchantment.Enchantments.MENDING
                    || e == net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH;
        }
        return false;
    }

    @Override
    public boolean supportsSawEnchantment(ItemStack stack, Object enchantment) {
        if (enchantment instanceof net.minecraft.world.item.enchantment.Enchantment e) {
            return e == net.minecraft.world.item.enchantment.Enchantments.UNBREAKING
                    || e == net.minecraft.world.item.enchantment.Enchantments.MENDING;
        }
        return false;
    }

    @Override
    public Item createSawItem(com.kingodogo.buildscape.item.SawItem.SawTier tier, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.SawItem(tier, properties) {
            public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) {
                return supportsSawEnchantment(stack, enchantment);
            }

            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendSawTooltip(stack, tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }

        };
    }

    @Override
    public Item createSawTemplateItem(com.kingodogo.buildscape.block.StringLightShape shape, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.SawShapeTemplateItem(shape, properties) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendTemplateTooltip(tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public Item createStarSawTemplateItem(com.kingodogo.buildscape.block.StarShape shape, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.SawShapeTemplateItem(shape, properties) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendTemplateTooltip(tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public Item createHammerItem(com.kingodogo.buildscape.item.HammerItem.HammerTier tier, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.HammerItem(tier, properties) {
            @Override
            public boolean isCorrectToolForDrops(BlockState state) {
                return tier.getHarvestToolItem().isCorrectToolForDrops(state);
            }

            public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) {
                return supportsHammerEnchantment(stack, enchantment);
            }

            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendHammerTooltip(tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }

            @Override
            public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                ItemStack stack = player.getItemInHand(hand);
                if (hand == InteractionHand.MAIN_HAND) {
                    ItemStack offHand = player.getOffhandItem();
                    if (!offHand.isEmpty() && offHand.getItem() instanceof net.minecraft.world.item.BlockItem) {
                        return InteractionResultHolder.success(stack);
                    }
                }
                return InteractionResultHolder.pass(stack);
            }
        };
    }

    @Override
    public List<ItemStack> hammerDrops(ServerLevel level, BlockPos pos, BlockState state,
            net.minecraft.world.level.block.entity.BlockEntity entity, net.minecraft.server.level.ServerPlayer player,
            ItemStack hammer, com.kingodogo.buildscape.item.HammerItem.HammerTier tier) {
        ItemStack tool = new ItemStack(tier.getHarvestToolItem());
        net.minecraft.world.item.enchantment.EnchantmentHelper.setEnchantments(
                net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(hammer), tool);
        net.minecraft.world.level.storage.loot.LootContext.Builder context = new net.minecraft.world.level.storage.loot.LootContext.Builder(level)
                .withRandom(level.getRandom())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, tool)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, player)
                .withOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY, entity);
        return state.getDrops(context);
    }

    @Override
    public boolean canHammerHarvest(BlockState state, ItemStack hammer, com.kingodogo.buildscape.item.HammerItem.HammerTier tier) {
        return !state.requiresCorrectToolForDrops() || new ItemStack(tier.getHarvestToolItem()).isCorrectToolForDrops(state);
    }

    @Override
    public void playNoteBlockChime(Level level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, pitch);
    }

    private static final java.util.Map<java.util.UUID, CompoundTag> MINECRAFT_1182_ENTITY_DATA = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<net.minecraft.world.level.block.entity.BlockEntity, CompoundTag> MINECRAFT_1182_BLOCK_ENTITY_DATA = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public CompoundTag getEntityData(Entity entity) {
        if (entity == null) return new CompoundTag();
        return MINECRAFT_1182_ENTITY_DATA.computeIfAbsent(entity.getUUID(), k -> new CompoundTag());
    }

    @Override
    public CompoundTag getBlockEntityData(net.minecraft.world.level.block.entity.BlockEntity be) {
        if (be == null) return new CompoundTag();
        return MINECRAFT_1182_BLOCK_ENTITY_DATA.computeIfAbsent(be, k -> new CompoundTag());
    }

    @Override
    public long getTagLong(CompoundTag tag, String key, long defaultValue) {
        return tag != null && tag.contains(key) ? tag.getLong(key) : defaultValue;
    }

    @Override
    public int[] getTagIntArray(CompoundTag tag, String key) {
        return tag != null && tag.contains(key) ? tag.getIntArray(key) : new int[0];
    }

    @Override
    public boolean hasTagUUID(CompoundTag tag, String key) {
        return tag != null && tag.hasUUID(key);
    }

    @Override
    public java.util.UUID getTagUUID(CompoundTag tag, String key) {
        return tag != null ? tag.getUUID(key) : null;
    }

    @Override
    public void putTagUUID(CompoundTag tag, String key, java.util.UUID uuid) {
        if (tag != null && uuid != null) tag.putUUID(key, uuid);
    }

    @Override
    public int getMaxBuildHeight(Level level) {
        return level != null ? level.getMaxBuildHeight() : 320;
    }

    @Override
    public BlockPos getSharedSpawnPos(Level level) {
        if (level == null) return BlockPos.ZERO;
        return new BlockPos(level.getLevelData().getXSpawn(), level.getLevelData().getYSpawn(), level.getLevelData().getZSpawn());
    }

    @Override
    public Item createConfettiItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.ConfettiItem(properties) {
            private static final int USE_COOLDOWN_TICKS = 10;

            @Override
            public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                ItemStack itemstack = player.getItemInHand(hand);
                if (!level.isClientSide()) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 1.4F);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.6F, 1.6F);
                    if (!player.getAbilities().instabuild) {
                        itemstack.shrink(1);
                    }
                    player.getCooldowns().addCooldown(this, USE_COOLDOWN_TICKS);
                }
                return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
            }

            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                com.kingodogo.buildscape.item.ConfettiItem.appendConfettiTooltip(stack, tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public Item createCustomizableConfettiItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.CustomizableConfettiItem(properties) {
            private static final int USE_COOLDOWN_TICKS = 10;

            @Override
            public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                ItemStack itemstack = player.getItemInHand(hand);
                if (!level.isClientSide()) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 1.4F);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.6F, 1.6F);
                    if (!player.getAbilities().instabuild) {
                        itemstack.shrink(1);
                    }
                    player.getCooldowns().addCooldown(this, USE_COOLDOWN_TICKS);
                }
                return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
            }

            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                com.kingodogo.buildscape.item.CustomizableConfettiItem.appendCustomizableConfettiTooltip(stack, tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public Item createBottleOfMistItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.BottleOfMistItem(properties) {
            @Override
            public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                ItemStack stack = player.getItemInHand(hand);
                useBuildscape(level, player, stack);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }

            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendBuildscapeTooltip(tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public Item createWrenchItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.WrenchItem(properties) {
            @Override public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendBuildscapeTooltip(tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public Item createFestiveGlintShardItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.FestiveGlintShardItem(properties) {
            @Override public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendBuildscapeTooltip(tooltip::add);
            }
        };
    }

    @Override
    public void setEnchantmentGlintOverride(ItemStack stack, boolean override) {}

    @Override
    public Item createBigOrnamentTemplateItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.BigOrnamentTemplateItem(properties) {
            @Override public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, level, tooltip, flag);
                appendBuildscapeTooltip(tooltip::add);
            }
        };
    }

    @Override
    public Item createStringlightFrameItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.StringlightFrameItem(properties) {
            @Override public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendBuildscapeTooltip(tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public boolean hasEntityTag(Entity entity, String tag) {
        return entity != null && entity.getTags().contains(tag);
    }

    @Override
    public boolean addEntityTag(Entity entity, String tag) {
        return entity != null && entity.addTag(tag);
    }

    @Override
    public boolean removeEntityTag(Entity entity, String tag) {
        return entity != null && entity.removeTag(tag);
    }

    @Override
    public void loadAllItems(CompoundTag tag, NonNullList<ItemStack> items) {
        net.minecraft.world.ContainerHelper.loadAllItems(tag, items);
    }

    @Override
    public void saveAllItems(CompoundTag tag, NonNullList<ItemStack> items) {
        net.minecraft.world.ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public ItemStack loadSingleItemStack(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) return ItemStack.EMPTY;
        return ItemStack.of(tag);
    }

    @Override
    public CompoundTag saveSingleItemStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new CompoundTag();
        return stack.save(new CompoundTag());
    }

    @Override
    public Item createPatternItem(Item.Properties properties, String tooltipKey) {
        return new com.kingodogo.buildscape.item.PatternItem(properties, tooltipKey) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, level, tooltip, flag);
                appendPatternTooltip(stack, tooltip::add);
            }
        };
    }

    @Override
    public BlockItem createGlassJarItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.GlassJarItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, level, tooltip, flag);
                com.kingodogo.buildscape.item.GlassJarItem.appendStoredTooltipFromTag(stack.getTagElement("BlockEntityTag"), tooltip::add);
            }
        };
    }

    @Override
    public BlockItem createGoldenJarItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.GoldenJarItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, level, tooltip, flag);
                com.kingodogo.buildscape.item.GoldenJarItem.addAdvancementTooltip(stack, tooltip::add);
            }
        };
    }

    @Override
    public BlockItem createFestiveStarItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.FestiveStarItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, level, tooltip, flag);
                com.kingodogo.buildscape.item.FestiveStarItem.appendFestiveStarTooltip(stack, tooltip::add);
            }
        };
    }

    @Override
    public BlockItem createMuffBlockItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.MuffBlockItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                com.kingodogo.buildscape.item.MuffBlockItem.appendMuffBlockTooltip(tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public BlockItem createMistBlockItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.MistBlockItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendMistBlockTooltip(tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public BlockItem createFestiveStockingItem(Block block, Item.Properties properties, String colorVariant) {
        return new com.kingodogo.buildscape.item.FestiveStockingItem(block, properties, colorVariant);
    }


    @Override
    public Item createInfinitePhoenixFireworkStarItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.InfinitePhoenixFireworkStarItem(properties) {
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, level, tooltip, flag);
                net.minecraft.nbt.CompoundTag explosion = stack.getTagElement("Explosion");
                if (explosion != null) {
                    net.minecraft.world.item.FireworkStarItem.appendHoverText(explosion, tooltip);
                }
                com.kingodogo.buildscape.item.InfinitePhoenixFireworkStarItem.appendInfiniteUsesTooltip(tooltip::add);
            }
        };
    }

    @Override
    public Item createColoredItemFrameItem(Item.Properties properties, String colorVariant) {
        return new com.kingodogo.buildscape.item.ColoredItemFrameItem(properties, colorVariant) {
            @Override
            public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
                BlockPos placePos = context.getClickedPos().relative(context.getClickedFace());
                Direction face = context.getClickedFace();
                Player player = context.getPlayer();
                ItemStack stack = context.getItemInHand();
                Level level = context.getLevel();
                if (player != null && (player.level.isOutsideBuildHeight(placePos)
                        || !player.mayUseItemAt(placePos, face, stack))) {
                    return InteractionResult.FAIL;
                }
                ColoredItemFrameEntityImpl frame = (ColoredItemFrameEntityImpl)
                        createColoredItemFrameEntity(level, placePos, face, colorVariant);
                CompoundTag tag = stack.getTag();
                if (tag != null) EntityType.updateCustomEntityTag(level, player, frame, tag);
                if (!frame.survives()) return InteractionResult.CONSUME;
                if (!level.isClientSide) {
                    frame.playPlacementSound();
                    level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.ENTITY_PLACE, placePos);
                    level.addFreshEntity(frame);
                }
                stack.shrink(1);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            @Override
            public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                appendColoredItemFrameTooltip(stack, tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public Item createExperienceBucketItem(Item.Properties properties) {
        return new BucketItem(com.kingodogo.buildscape.fluid.ModFluids.getStill(), properties.stacksTo(1)) {
            @Override
            public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                if (!player.isShiftKeyDown()) {
                    InteractionResultHolder<ItemStack> placementResult = super.use(level, player, hand);
                    if (placementResult.getResult() != InteractionResult.PASS) {
                        return placementResult;
                    }
                }
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(player.getItemInHand(hand));
            }

            @Override
            public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
                if (entity instanceof Player player) {
                    if (!level.isClientSide) {
                        int xp = 25 + level.getRandom().nextInt(6);
                        player.giveExperiencePoints(xp);
                    }

                    if (entity instanceof ServerPlayer serverPlayer) {
                        net.minecraft.advancements.CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
                        serverPlayer.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
                    }

                    if (!player.getAbilities().instabuild) {
                        return new ItemStack(Items.BUCKET);
                    }
                }
                return stack;
            }

            @Override
            public int getUseDuration(ItemStack stack) {
                return 32;
            }

            @Override
            public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) {
                return net.minecraft.world.item.UseAnim.DRINK;
            }

            @Override
            public SoundEvent getDrinkingSound() {
                return SoundEvents.GENERIC_DRINK;
            }
        };
    }


    @Override
    public Item createPoplarBoatItem(Item.Properties properties) {
        return new Item(properties.stacksTo(1)) {
            @Override
            public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
                ItemStack stack = player.getItemInHand(hand);
                return switch (Services.PLATFORM.placePoplarBoat(this, level, player, hand)) {
                    case FAIL -> net.minecraft.world.InteractionResultHolder.fail(stack);
                    case SUCCESS -> net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                    case PASS -> net.minecraft.world.InteractionResultHolder.pass(stack);
                };
            }
        };
    }

    @Override
    public net.minecraft.world.InteractionResult handleCopperRightClick(Level level, BlockPos pos, BlockState state,
            ItemStack held, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        // The restored table lacks the shared families (bit copper among them); the shared handler covers those.
        return RestoredCopperOxidation.firstHandled(
                () -> RestoredCopperOxidation.handleRightClick(level, pos, state, held, player, hand),
                () -> com.kingodogo.buildscape.block.CopperOxidationHandler.handleRightClick(level, pos, state, held, player, hand));
    }

    @Override
    public ItemStack removeItem(List<ItemStack> items, int slot, int amount) {
        return ContainerHelper.removeItem(items, slot, amount);
    }

    @Override
    public ItemStack takeItem(List<ItemStack> items, int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public int applyBiomeToArea(ServerLevel serverLevel, BlockPos pos1, BlockPos pos2, Holder<Biome> biomeHolder, ItemStack stack, boolean creative) {
        int minX = Math.min(pos1.getX(), pos2.getX());
        int maxX = Math.max(pos1.getX(), pos2.getX());
        int minY = Math.min(pos1.getY(), pos2.getY());
        int maxY = Math.max(pos1.getY(), pos2.getY());
        int minZ = Math.min(pos1.getZ(), pos2.getZ());
        int maxZ = Math.max(pos1.getZ(), pos2.getZ());

        int unbreakingLevel = getUnbreakingLevel(stack);
        int affectedBlocks = 0;
        Set<LevelChunk> modifiedChunks = new HashSet<>();

        LevelChunk lastChunk = null;
        int lastChunkX = Integer.MIN_VALUE;
        int lastChunkZ = Integer.MIN_VALUE;

        LevelChunkSection lastSection = null;
        int lastSectionIndex = Integer.MIN_VALUE;

        int lastQuartX = Integer.MIN_VALUE;
        int lastQuartY = Integer.MIN_VALUE;
        int lastQuartZ = Integer.MIN_VALUE;

        boolean broken = false;
        for (int x = minX; x <= maxX; x++) {
            int shiftedX = x - 2;
            int chunkX = shiftedX >> 4;
            int qX = shiftedX >> 2;
            int localQx = qX & 3;

            for (int z = minZ; z <= maxZ; z++) {
                int shiftedZ = z - 2;
                int chunkZ = shiftedZ >> 4;
                int qZ = shiftedZ >> 2;
                int localQz = qZ & 3;

                LevelChunk chunk;
                if (chunkX == lastChunkX && chunkZ == lastChunkZ && lastChunk != null) {
                    chunk = lastChunk;
                } else {
                    chunk = serverLevel.getChunkSource().getChunkNow(chunkX, chunkZ);
                    lastChunk = chunk;
                    lastChunkX = chunkX;
                    lastChunkZ = chunkZ;
                    lastSection = null;
                    lastSectionIndex = Integer.MIN_VALUE;
                    lastQuartX = Integer.MIN_VALUE;
                    lastQuartY = Integer.MIN_VALUE;
                    lastQuartZ = Integer.MIN_VALUE;
                    if (chunk != null) {
                        modifiedChunks.add(chunk);
                    }
                }

                if (chunk == null) {
                    continue;
                }

                for (int y = minY; y <= maxY; y++) {
                    if (!creative && stack != null && !stack.isEmpty() && stack.getDamageValue() >= stack.getMaxDamage()) {
                        broken = true;
                        break;
                    }

                    int shiftedY = y - 2;
                    int sectionIndex = chunk.getSectionIndex(shiftedY);
                    int qY = shiftedY >> 2;
                    int localQy = qY & 3;

                    LevelChunkSection section;
                    if (sectionIndex == lastSectionIndex && lastSection != null) {
                        section = lastSection;
                    } else {
                        if (sectionIndex >= 0 && sectionIndex < chunk.getSections().length) {
                            section = chunk.getSections()[sectionIndex];
                        } else {
                            section = null;
                        }
                        lastSection = section;
                        lastSectionIndex = sectionIndex;
                        lastQuartX = Integer.MIN_VALUE;
                        lastQuartY = Integer.MIN_VALUE;
                        lastQuartZ = Integer.MIN_VALUE;
                    }

                    if (section != null) {
                        if (qX != lastQuartX || qY != lastQuartY || qZ != lastQuartZ) {
                            setSectionBiome(section, localQx, localQy, localQz, biomeHolder);
                            lastQuartX = qX;
                            lastQuartY = qY;
                            lastQuartZ = qZ;
                        }
                    }

                    affectedBlocks++;

                    if (!creative && stack != null && !stack.isEmpty()) {
                        boolean shouldDamage = true;
                        if (unbreakingLevel > 0) {
                            shouldDamage = serverLevel.getRandom().nextInt(unbreakingLevel + 1) == 0;
                        }
                        if (shouldDamage) {
                            stack.setDamageValue(stack.getDamageValue() + 1);
                        }
                    }
                }
                if (broken) {
                    break;
                }
            }
            if (broken) {
                break;
            }
        }

        for (LevelChunk chunk : modifiedChunks) {
            markChunkUnsaved(chunk);
            syncChunk(serverLevel, chunk);
        }

        return affectedBlocks;
    }

    @Override
    public void scanChunkForBlock(ServerLevel level, LevelChunk chunk, Predicate<BlockState> predicate, BiConsumer<BlockPos, BlockState> action) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            LevelChunkSection section = sections[sectionIndex];
            if (section.hasOnlyAir() || !section.maybeHas(predicate)) {
                continue;
            }
            int bottomY = chunk.getSectionYFromSectionIndex(sectionIndex) << 4;

            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (predicate.test(state)) {
                            BlockPos pos = new BlockPos(
                                    chunk.getPos().getMinBlockX() + x,
                                    bottomY + y,
                                    chunk.getPos().getMinBlockZ() + z
                            );
                            action.accept(pos, state);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void playWoolBreak(Level level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    @Override
    public void playExperienceOrbPickup(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.5f, 1.0f);
    }

    @Override
    public void playExperienceOrbPickup(Level level, double x, double y, double z) {
        playExperienceOrbPickup(level, x, y, z, 0.5f, 0.8f);
    }

    @Override
    public void playExperienceOrbPickup(Level level, double x, double y, double z, float volume, float pitch) {
        level.playSound(null, x, y, z, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public void playDispenserFail(Level level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0f, 0.8f);
    }

    @Override
    public void playBoneMealUse(Level level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    public void playDragonBreathFill(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    @Override
    public void playFireExtinguish(Level level, Player player, BlockPos pos) {
        level.playSound(player, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.8f);
    }

    @Override
    public void playFireExtinguish(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playFireExtinguish(Level level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.1f, 0.1f);
    }

    @Override
    public void playWaterAmbient(Level level, BlockPos pos) {
        level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.1F, 1.2F, false);
    }

    @Override
    public void playPowderSnowStep(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.POWDER_SNOW_STEP, SoundSource.BLOCKS, 0.5F, 1.0F);
    }

    @Override
    public void playWaxOn(Level level, Player player, BlockPos pos) {
        level.playSound(player, pos, SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playWaxOff(Level level, Player player, BlockPos pos) {
        level.playSound(player, pos, SoundEvents.AXE_WAX_OFF, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playAxeScrape(Level level, Player player, BlockPos pos) {
        level.playSound(player, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playAxeStrip(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playBottleFill(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playBottleEmpty(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playBucketFill(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playBucketEmpty(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playBucketFillFluid(Level level, BlockPos pos, boolean isLava) {
        level.playSound(null, pos, isLava ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playBucketEmptyFluid(Level level, BlockPos pos, boolean isLava) {
        level.playSound(null, pos, isLava ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playItemPickup(Level level, BlockPos pos, float pitch) {
        playItemPickup(level, pos, 0.8F, pitch);
    }

    @Override
    public void playItemPickup(Level level, BlockPos pos, float volume, float pitch) {
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    public void playLeverClick(Level level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, pitch);
    }

    @Override
    public void playStoneButtonClick(Level level, BlockPos pos, boolean on) {
        level.playSound(null, pos, on ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.3F, 1.0F);
    }

    @Override
    public void playStoneButtonClick(Level level, BlockPos pos, boolean on, float volume, float pitch) {
        level.playSound(null, pos, on ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    public void playEvokerPrepareSummon(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    @Override
    public void playDyeUse(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playItemFrameAdd(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playItemFrameRemove(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playItemFrameRotate(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playEyeblossomTransition(Level level, BlockPos pos, boolean night) {
        level.playSound(null, pos, night ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, night ? 1.0F : 0.8F, night ? 1.2F : 0.9F);
    }

    @Override
    public void playBoneDiceSet(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.8F, 1.2F);
        level.playSound(null, pos, SoundEvents.BONE_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playBoneDiceRoll(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.8F, 1.2F);
        level.playSound(null, pos, SoundEvents.BONE_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
    }

    @Override
    public void playShear(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    @Override
    public void playGlassPlace(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playGrassPlace(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playStonePlace(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playGlassBreak(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playGrassBreak(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playAnvilUse(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 1.5F);
    }

    @Override
    public void playButtonClick() {
        com.kingodogo.buildscape.adapter.client.UiSounds.play(SoundEvents.UI_BUTTON_CLICK);
    }

    @Override
    public void playNoteBlockBell() {
        com.kingodogo.buildscape.adapter.client.UiSounds.play(SoundEvents.NOTE_BLOCK_BELL);
    }

    @Override
    public void playNoteBlockDidgeridoo() {
        com.kingodogo.buildscape.adapter.client.UiSounds.play(SoundEvents.NOTE_BLOCK_DIDGERIDOO);
    }

    @Override
    public void playVegetationStepSound(Level level, BlockPos pos, Entity entity, SoundType sounds) {
        if (entity instanceof Player player && player.isOnGround() && level.isClientSide()) {
            float stepInterval = 2.0f;
            int currentStep = (int) (player.walkDist / stepInterval);
            int lastStep = (int) (player.walkDistO / stepInterval);

            if (currentStep != lastStep && player.walkDist > player.walkDistO) {
                float volume = 0.25f;
                float pitch = 1.2f;
                if (sounds instanceof com.kingodogo.buildscape.block.CustomSoundType customSounds) {
                    volume = customSounds.getStepVolume();
                    pitch = customSounds.getStepPitch();
                }

                level.playLocalSound(
                        pos.getX() + 0.5,
                        pos.getY() + 0.5,
                        pos.getZ() + 0.5,
                        sounds.getStepSound(),
                        SoundSource.BLOCKS,
                        volume,
                        pitch,
                        false
                );
            }
        }
    }

    @Override
    public boolean hasPermission(Player player, int permissionLevel) {
        if (player instanceof ServerPlayer serverPlayer) {
            return serverPlayer.hasPermissions(permissionLevel);
        }
        return false;
    }

    @Override
    public boolean hasCommandPermission(net.minecraft.commands.CommandSourceStack source, int level) {
        return source.hasPermission(level);
    }

    @Override
    public net.minecraft.server.MinecraftServer getServer(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return serverPlayer.getServer();
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void updateGameRule(Player player, String ruleName, boolean value) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        net.minecraft.server.MinecraftServer server = serverPlayer.getServer();
        if (server == null) return;
        net.minecraft.world.level.GameRules rules = server.getGameRules();
        if (rules == null) return;

        Object rawKey = com.kingodogo.buildscape.world.ModGameRules.ruleByName(ruleName);
        if (rawKey instanceof net.minecraft.world.level.GameRules.Key<?> key) {
            rules.getRule((net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue>) key).set(value, server);
        }
    }

    @Override
    public float[] getDyeDiffuseColors(net.minecraft.world.item.DyeColor dyeColor) {
        return dyeColor.getTextureDiffuseColors();
    }

    @Override
    public float getWalkDist(Player player) {
        return player.walkDist;
    }

    @Override
    public float getWalkDistO(Player player) {
        return player.walkDistO;
    }

    @Override
    public void registerCommonLifecycleInteractions() {
        // Restored copper counts as a weathering neighbour from the first random tick.
        RestoredCopperOxidation.init();
        registerFlowerPotPlants();
        registerCompostables();
        registerCauldronInteractions();
    }

    protected abstract void registerFlowerPotPlants();

    private void registerCompostables() {
        registerCompost("red_rose_vines", 0.5f);
        registerCompost("black_rose_vines", 0.5f);
        registerCompost("blue_rose_vines", 0.5f);
        registerCompost("white_rose_vines", 0.5f);
        registerCompost("frost_rose", 0.65f);
        registerCompost("red_monets", 0.65f);
        registerCompost("blue_monets", 0.65f);
        registerCompost("purple_monets", 0.65f);
        registerCompost("light_blue_monets", 0.65f);
        registerCompost("pink_monets", 0.65f);
        registerCompost("yellow_monets", 0.65f);
        registerCompost("red_petal", 0.65f);
        registerCompost("blue_petal", 0.65f);
        registerCompost("orange_petal", 0.65f);
        registerCompost("purple_petal", 0.65f);
        registerCompost("red_spore_blossom", 0.65f);
        registerCompost("cyan_spore_blossom", 0.65f);
        registerCompost("blue_spore_blossom", 0.65f);
        registerCompost("purple_spore_blossom", 0.65f);
        registerCompost("orange_spore_blossom", 0.65f);
        registerCompost("snowy_short_grass", 0.3f);
        registerCompost("snowy_tall_grass", 0.3f);
        registerCompost("snowy_fern", 0.3f);
        registerCompost("snowy_large_fern", 0.3f);
        registerCompost("snowy_bush", 0.3f);
        registerCompost("snowy_oak_leaves", 0.3f);
        registerCompost("snowy_spruce_leaves", 0.3f);
        registerCompost("snowy_birch_leaves", 0.3f);
        registerCompost("snowy_jungle_leaves", 0.3f);
        registerCompost("snowy_acacia_leaves", 0.3f);
        registerCompost("snowy_dark_oak_leaves", 0.3f);
        registerCompost("snowy_mangrove_leaves", 0.3f);
        registerCompost("snowy_azalea_leaves", 0.3f);
        registerCompost("snowy_flowering_azalea_leaves", 0.3f);
        registerCompost("snowy_leaves", 0.3f);
        registerCompost("snowy_cherry_leaves", 0.3f);
        registerCompost("snowy_pale_oak_leaves", 0.3f);
        registerCompost("snowy_orange_poplar_leaves", 0.3f);
        registerCompost("snowy_red_poplar_leaves", 0.3f);
        registerCompost("snowy_yellow_poplar_leaves", 0.3f);
        registerCompost("brown_mushroom_shelves", 0.65f);
        registerCompost("red_mushroom_shelves", 0.65f);
    }

    private void registerCompost(String itemId, float chance) {
        Item item = getItem(new CommonId("buildscape", itemId));
        if (item != null && item != Items.AIR) {
            net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.put(item, chance);
        }
    }

    protected void registerCauldronInteractions() {
        try {
            Item xpBucket = getItem(new CommonId("buildscape", "experience_bucket"));
            Block xpCauldron = getBlock(new CommonId("buildscape", "experience_cauldron"));
            if (xpBucket != null && xpCauldron != null) {
                net.minecraft.core.cauldron.CauldronInteraction.EMPTY.put(xpBucket, (state, level, pos, player, hand, stack) -> {
                    if (!level.isClientSide()) {
                        player.awardStat(net.minecraft.stats.Stats.FILL_CAULDRON);
                        level.setBlockAndUpdate(pos, xpCauldron.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
                        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                        if (!player.getAbilities().instabuild) {
                            player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                        }
                    }
                    return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide());
                });

                net.minecraft.core.cauldron.CauldronInteraction.EMPTY.put(Items.EXPERIENCE_BOTTLE, (state, level, pos, player, hand, stack) -> {
                    if (!level.isClientSide()) {
                        player.awardStat(net.minecraft.stats.Stats.FILL_CAULDRON);
                        level.setBlockAndUpdate(pos, xpCauldron.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 1));
                        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                        if (!player.getAbilities().instabuild) {
                            stack.shrink(1);
                            ItemStack returnStack = new ItemStack(Items.GLASS_BOTTLE);
                            if (!player.getInventory().add(returnStack)) {
                                player.drop(returnStack, false);
                            }
                        }
                    }
                    return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide());
                });
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void renderModelPart(net.minecraft.client.model.geom.ModelPart part, com.mojang.blaze3d.vertex.PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (part != null) {
            part.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        }
    }

    @Override
    public int getRenderDistanceChunks() {
        return net.minecraft.client.Minecraft.getInstance().options.renderDistance().get();
    }

    @Override
    public void renderLineBox(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) {
        if (bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource mbs) {
            com.mojang.blaze3d.vertex.VertexConsumer consumer = mbs.getBuffer(net.minecraft.client.renderer.RenderType.lines());
            net.minecraft.client.renderer.LevelRenderer.renderLineBox(poseStack, consumer, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, a);
        }
    }

    @Override
    public void renderFillBox(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) {
        if (bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource mbs) {
            com.mojang.blaze3d.vertex.VertexConsumer buffer = mbs.getBuffer(net.minecraft.client.renderer.RenderType.lightning());
            com.mojang.math.Matrix4f pose = poseStack.last().pose();
            float x0 = (float) minX, y0 = (float) minY, z0 = (float) minZ, x1 = (float) maxX, y1 = (float) maxY, z1 = (float) maxZ;
            float[][] quads = {
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
                {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
                {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0},
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
                {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}};
            for (float[] q : quads) {
                for (int i = 0; i < 12; i += 3) {
                    buffer.vertex(pose, q[i], q[i + 1], q[i + 2]).color(r, g, b, a).endVertex();
                }
            }
        }
    }

    @Override
    public boolean isScreenOpen() {
        return net.minecraft.client.Minecraft.getInstance().screen != null;
    }

    @Override
    public net.minecraft.world.phys.Vec3 getCameraPosition(net.minecraft.client.Camera camera) {
        return camera != null ? camera.getPosition() : net.minecraft.world.phys.Vec3.ZERO;
    }

    @Override
    public net.minecraft.world.phys.Vec3 getMainCameraPosition() {
        return net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }

    @Override
    public void renderFallingIcicleBlock(net.minecraft.world.level.Level level, net.minecraft.world.level.block.state.BlockState blockState, net.minecraft.core.BlockPos blockPos, net.minecraft.core.BlockPos startPos, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource) {
        if (bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource mbs) {
            net.minecraft.client.renderer.block.BlockRenderDispatcher blockRenderer = net.minecraft.client.Minecraft.getInstance().getBlockRenderer();
            net.minecraft.client.renderer.RenderType renderType = net.minecraft.client.renderer.RenderType.cutout();
            blockRenderer.getModelRenderer().tesselateBlock(
                    level,
                    blockRenderer.getBlockModel(blockState),
                    blockState,
                    blockPos,
                    poseStack,
                    mbs.getBuffer(renderType),
                    false,
                    level.getRandom(),
                    blockState.getSeed(startPos),
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY
            );
        }
    }

    @Override
    public int getLightColor(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.client.renderer.LevelRenderer.getLightColor(level, pos);
    }

    @Override
    public boolean isMapItemWithData(ItemStack stack, net.minecraft.world.level.Level level) {
        return stack != null && !stack.isEmpty() && net.minecraft.world.item.MapItem.getSavedData(stack, level) != null;
    }

    private static final net.minecraft.resources.ResourceLocation BIRCH_PLANKS_118 = new net.minecraft.resources.ResourceLocation("minecraft", "textures/block/birch_planks.png");

    private void renderQuadWithUV118(com.mojang.blaze3d.vertex.VertexConsumer consumer, com.mojang.math.Matrix4f pose, com.mojang.math.Matrix3f normal, int packedLight,
                                     float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4,
                                     float u1, float v1, float u2, float v2, float nx, float ny, float nz) {
        consumer.vertex(pose, x1, y1, z1).color(255, 255, 255, 255).uv(u1, v1).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, nx, ny, nz).endVertex();
        consumer.vertex(pose, x2, y2, z2).color(255, 255, 255, 255).uv(u2, v1).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, nx, ny, nz).endVertex();
        consumer.vertex(pose, x3, y3, z3).color(255, 255, 255, 255).uv(u2, v2).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, nx, ny, nz).endVertex();
        consumer.vertex(pose, x4, y4, z4).color(255, 255, 255, 255).uv(u1, v2).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, nx, ny, nz).endVertex();
    }

    private void renderBoxFaces118(com.mojang.blaze3d.vertex.VertexConsumer consumer, com.mojang.math.Matrix4f pose, com.mojang.math.Matrix3f normal, int packedLight,
                                   float x1, float y1, float z1, float x2, float y2, float z2) {
        renderQuadWithUV118(consumer, pose, normal, packedLight, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, x1, 1F - y2, x2, 1F - y1, 0, 0, -1);
        renderQuadWithUV118(consumer, pose, normal, packedLight, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, x1, 1F - y2, x2, 1F - y1, 0, 0, 1);
        renderQuadWithUV118(consumer, pose, normal, packedLight, x1, y1, z2, x2, y1, z2, x2, y1, z1, x1, y1, z1, x1, z1, x2, z2, 0, -1, 0);
        renderQuadWithUV118(consumer, pose, normal, packedLight, x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2, x1, z1, x2, z2, 0, 1, 0);
        renderQuadWithUV118(consumer, pose, normal, packedLight, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, z1, 1F - y2, z2, 1F - y1, -1, 0, 0);
        renderQuadWithUV118(consumer, pose, normal, packedLight, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, z1, 1F - y2, z2, 1F - y1, 1, 0, 0);
    }

    @Override
    public void renderColoredFrame(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight, Object backTexture, boolean hasMap) {
        if (!(bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource buffer && backTexture instanceof net.minecraft.resources.ResourceLocation resLoc)) return;
        poseStack.pushPose();
        try {
            poseStack.translate(-0.5D, -0.5D, -0.5D);
            emitColoredFrame(poseStack.last(), buffer, packedLight, resLoc, hasMap);
        } finally {
            poseStack.popPose();
        }
    }

    private void emitColoredFrame(com.mojang.blaze3d.vertex.PoseStack.Pose lastPose, net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight, net.minecraft.resources.ResourceLocation resLoc, boolean hasMap) {
        com.mojang.math.Matrix4f pose = lastPose.pose();
        com.mojang.math.Matrix3f normal = lastPose.normal();

        float backZ1 = hasMap ? 15.001F / 16F : 15.5F / 16F;
        float backZ2 = 1.0F;
        float frameZ1 = hasMap ? 15.001F / 16F : 15F / 16F;
        float frameZ2 = 1.0F;

        com.mojang.blaze3d.vertex.VertexConsumer backConsumer = buffer.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(resLoc));

        float x1 = hasMap ? 1F / 16F : 3F / 16F;
        float x2 = hasMap ? 15F / 16F : 13F / 16F;
        float y1 = hasMap ? 1F / 16F : 3F / 16F;
        float y2 = hasMap ? 15F / 16F : 13F / 16F;

        renderQuadWithUV118(backConsumer, pose, normal, packedLight, x1, y1, backZ1, x2, y1, backZ1, x2, y2, backZ1, x1, y2, backZ1, x1, y2, x2, y1, 0, 0, -1);
        renderQuadWithUV118(backConsumer, pose, normal, packedLight, x2, y1, backZ2, x1, y1, backZ2, x1, y2, backZ2, x2, y2, backZ2, x1, y2, x2, y1, 0, 0, 1);

        com.mojang.blaze3d.vertex.VertexConsumer frameConsumer = buffer.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(BIRCH_PLANKS_118));
        if (hasMap) {
            renderBoxFaces118(frameConsumer, pose, normal, packedLight, 1F / 16F, 0F, frameZ1, 15F / 16F, 1F / 16F, frameZ2);
            renderBoxFaces118(frameConsumer, pose, normal, packedLight, 1F / 16F, 15F / 16F, frameZ1, 15F / 16F, 1F, frameZ2);
            renderBoxFaces118(frameConsumer, pose, normal, packedLight, 0F, 0F, frameZ1, 1F / 16F, 1F, frameZ2);
            renderBoxFaces118(frameConsumer, pose, normal, packedLight, 15F / 16F, 0F, frameZ1, 1F, 1F, frameZ2);
        } else {
            renderBoxFaces118(frameConsumer, pose, normal, packedLight, 3F / 16F, 2F / 16F, frameZ1, 13F / 16F, 3F / 16F, frameZ2);
            renderBoxFaces118(frameConsumer, pose, normal, packedLight, 3F / 16F, 13F / 16F, frameZ1, 13F / 16F, 14F / 16F, frameZ2);
            renderBoxFaces118(frameConsumer, pose, normal, packedLight, 2F / 16F, 2F / 16F, frameZ1, 3F / 16F, 14F / 16F, frameZ2);
            renderBoxFaces118(frameConsumer, pose, normal, packedLight, 13F / 16F, 2F / 16F, frameZ1, 14F / 16F, 14F / 16F, frameZ2);
        }
    }

    @Override
    public void renderColoredFrameItem(com.kingodogo.buildscape.entity.ColoredItemFrameEntity entity, ItemStack itemStack, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight, boolean isMap, boolean isInvisible) {
        if (!(bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource buffer)) return;
        net.minecraft.world.level.saveddata.maps.MapItemSavedData mapData = isMap ? net.minecraft.world.item.MapItem.getSavedData(itemStack, entity.asEntity().level) : null;
        poseStack.translate(0.0D, 0.0D, isInvisible ? 0.5D : 0.4375D);

        int rotation = (mapData != null) ? (entity.getRotation() % 4 * 2) : entity.getRotation();
        rotateZ(poseStack, (float) rotation * 360.0F / 8.0F);

        if (mapData != null) {
            rotateZ(poseStack, 180.0F);
            poseStack.scale(0.0078125F, 0.0078125F, 0.0078125F);
            poseStack.translate(-64.0D, -64.0D, 0.0D);
            poseStack.translate(0.0D, 0.0D, -1.0D);
            Integer mapId = net.minecraft.world.item.MapItem.getMapId(itemStack);
            if (mapId != null) {
                net.minecraft.client.Minecraft.getInstance().gameRenderer.getMapRenderer().render(poseStack, buffer, mapId, mapData, true, packedLight);
            }
        } else {
            poseStack.scale(0.5F, 0.5F, 0.5F);
            net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(
                    itemStack,
                    net.minecraft.client.renderer.block.model.ItemTransforms.TransformType.FIXED,
                    packedLight,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                    poseStack,
                    buffer,
                    entity.getId()
            );
        }
    }

    @Override
    public void renderStockingQuad(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight, Object texture, boolean flipped) {
        if (!(bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource buffer && texture instanceof net.minecraft.resources.ResourceLocation resLoc)) return;
        com.mojang.blaze3d.vertex.VertexConsumer vertexConsumer = buffer.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(resLoc));
        float width = 0.5F;
        float height = 0.5F;
        float uMin = flipped ? 1.0F : 0.0F;
        float uMax = flipped ? 0.0F : 1.0F;
        float vMin = 0.0F;
        float vMax = 1.0F;

        com.mojang.math.Matrix4f pose = poseStack.last().pose();
        com.mojang.math.Matrix3f normal = poseStack.last().normal();

        vertexConsumer.vertex(pose, -width, -height, 0.0F).color(255, 255, 255, 255).uv(uMin, vMax).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, 0.0F, 0.0F, 1.0F).endVertex();
        vertexConsumer.vertex(pose, width, -height, 0.0F).color(255, 255, 255, 255).uv(uMax, vMax).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, 0.0F, 0.0F, 1.0F).endVertex();
        vertexConsumer.vertex(pose, width, height, 0.0F).color(255, 255, 255, 255).uv(uMax, vMin).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, 0.0F, 0.0F, 1.0F).endVertex();
        vertexConsumer.vertex(pose, -width, height, 0.0F).color(255, 255, 255, 255).uv(uMin, vMin).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, 0.0F, 0.0F, 1.0F).endVertex();
    }

    @Override
    public void renderBlockModel(net.minecraft.world.level.block.state.BlockState blockState, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay) {
        if (!(bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource buffer)) return;
        net.minecraft.client.renderer.block.BlockRenderDispatcher dispatcher = net.minecraft.client.Minecraft.getInstance().getBlockRenderer();
        net.minecraft.client.resources.model.BakedModel model = dispatcher.getBlockModel(blockState);
        net.minecraft.client.renderer.RenderType renderType = blockModelRenderType(blockState);
        dispatcher.getModelRenderer().renderModel(poseStack.last(), buffer.getBuffer(renderType), blockState, model, 1.0F, 1.0F, 1.0F, light, overlay);
    }

    private static net.minecraft.client.renderer.RenderType blockModelRenderType(net.minecraft.world.level.block.state.BlockState state) {
        net.minecraft.resources.ResourceLocation id = net.minecraft.core.Registry.BLOCK.getKey(state.getBlock());
        if ("buildscape".equals(id.getNamespace())
                && com.kingodogo.buildscape.adapter.client.BuildscapeRenderLayers.getRenderType(id.getPath()) == net.minecraft.client.renderer.RenderType.translucent()) {
            return net.minecraft.client.renderer.Sheets.translucentCullBlockSheet();
        }
        return net.minecraft.client.renderer.ItemBlockRenderTypes.getRenderType(state, true);
    }

    @Override
    public void renderBlockModelWithTint(net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos, net.minecraft.world.level.Level level, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay) {
        if (!(bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource buffer)) return;
        net.minecraft.client.renderer.block.BlockRenderDispatcher dispatcher = net.minecraft.client.Minecraft.getInstance().getBlockRenderer();
        net.minecraft.client.resources.model.BakedModel model = dispatcher.getBlockModel(state);
        net.minecraft.client.renderer.RenderType renderType = blockModelRenderType(state);
        float r = 1.0F, g = 1.0F, b = 1.0F;
        int color = (level != null && pos != null)
                ? net.minecraft.client.Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0)
                : net.minecraft.client.Minecraft.getInstance().getBlockColors().getColor(state, null, null, 0);
        if (color != -1) {
            r = ((color >> 16) & 0xFF) / 255.0F;
            g = ((color >> 8) & 0xFF) / 255.0F;
            b = (color & 0xFF) / 255.0F;
        }
        dispatcher.getModelRenderer().renderModel(poseStack.last(), buffer.getBuffer(renderType), state, model, r, g, b, light, overlay);
    }

    @Override
    public void renderColoredQuad(com.mojang.blaze3d.vertex.PoseStack poseStack, Object buffer,
                                  float x0, float y0, float z0, float u0, float v0,
                                  float x1, float y1, float z1, float u1, float v1,
                                  float x2, float y2, float z2, float u2, float v2,
                                  float x3, float y3, float z3, float u3, float v3,
                                  float r, float g, float b, float a,
                                  int light, int overlay,
                                  float nx, float ny, float nz) {
        if (!(buffer instanceof com.mojang.blaze3d.vertex.VertexConsumer vc)) return;
        com.mojang.math.Matrix4f matrix = poseStack.last().pose();
        vc.vertex(matrix, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
        vc.vertex(matrix, x1, y1, z1).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
        vc.vertex(matrix, x2, y2, z2).color(r, g, b, a).uv(u2, v2).overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
        vc.vertex(matrix, x3, y3, z3).color(r, g, b, a).uv(u3, v3).overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
        if (ny > 0) {
            vc.vertex(matrix, x3, y3, z3).color(r, g, b, a).uv(u3, v3).overlayCoords(overlay).uv2(light).normal(-nx, -ny, -nz).endVertex();
            vc.vertex(matrix, x2, y2, z2).color(r, g, b, a).uv(u2, v2).overlayCoords(overlay).uv2(light).normal(-nx, -ny, -nz).endVertex();
            vc.vertex(matrix, x1, y1, z1).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(-nx, -ny, -nz).endVertex();
            vc.vertex(matrix, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(-nx, -ny, -nz).endVertex();
        }
    }

    @Override
    public void renderJarFluid(com.kingodogo.buildscape.block.GlassJarBlockEntity blockEntity, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay) {
        if (!(bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource mbs)) return;
        ItemStack liquidItem = blockEntity.getStoredLiquidItem();
        int level = blockEntity.getLiquidLevel();
        if (liquidItem == null || liquidItem.isEmpty() || level <= 0) return;

        net.minecraft.resources.ResourceLocation textureLoc = new net.minecraft.resources.ResourceLocation("minecraft", "block/water_still");
        int color = 0xFF3F76E4;

        if (com.kingodogo.buildscape.block.GlassJarBlockEntity.isXpLiquid(liquidItem)) {
            color = 0xFFFFFFFF;
            textureLoc = new net.minecraft.resources.ResourceLocation("buildscape", "fluid/experience_flow");
        } else if (liquidItem.getItem() instanceof net.minecraft.world.item.PotionItem) {
            color = net.minecraft.world.item.alchemy.PotionUtils.getColor(liquidItem);
            if ((color & 0xFF000000) == 0) color |= 0xFF000000;
        } else if (liquidItem.getItem() instanceof net.minecraft.world.item.HoneyBottleItem) {
            color = 0xFFFF9600;
            textureLoc = new net.minecraft.resources.ResourceLocation("minecraft", "block/honey_block_top");
        } else if (liquidItem.is(net.minecraft.world.item.Items.MILK_BUCKET)) {
            color = 0xFFFFFFFF;
            textureLoc = new net.minecraft.resources.ResourceLocation("minecraft", "block/white_concrete");
        } else if (liquidItem.is(net.minecraft.world.item.Items.LAVA_BUCKET)) {
            color = 0xFFFFFFFF;
            textureLoc = new net.minecraft.resources.ResourceLocation("minecraft", "block/lava_still");
        } else if (liquidItem.getItem() instanceof net.minecraft.world.item.BucketItem) {
            net.minecraft.world.level.material.Fluid fluid = getBucketFluid(liquidItem.getItem());
            if (fluid == net.minecraft.world.level.material.Fluids.LAVA || fluid == net.minecraft.world.level.material.Fluids.FLOWING_LAVA) {
                color = 0xFFFFFFFF;
                textureLoc = new net.minecraft.resources.ResourceLocation("minecraft", "block/lava_still");
            } else {
                color = 0xFF3F76E4;
                textureLoc = new net.minecraft.resources.ResourceLocation("minecraft", "block/water_still");
            }
        }

        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = net.minecraft.client.Minecraft.getInstance().getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(textureLoc);
        com.mojang.blaze3d.vertex.VertexConsumer vc = mbs.getBuffer(net.minecraft.client.renderer.RenderType.translucent());

        int maxLevel = com.kingodogo.buildscape.block.GlassJarBlockEntity.isXpLiquid(liquidItem) ? com.kingodogo.buildscape.block.GlassJarBlockEntity.XP_BOTTLE_MAX : 16;
        float fillRatio = Math.min(maxLevel, level) / (float) maxLevel;
        boolean isCreeperJar = blockEntity.getBlockState().getBlock() instanceof com.kingodogo.buildscape.block.ClassicCreeperJarBlock;

        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float a = ((color >> 24) & 0xFF) / 255.0F;
        if (a == 0.0F) a = 0.88F;

        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
        com.mojang.math.Matrix4f matrix = poseStack.last().pose();

        if (isCreeperJar) {
            float torsoBottom = 0.03F;
            float splitY = 0.502F;
            float headTop = 0.92F;
            float top = torsoBottom + fillRatio * (headTop - torsoBottom);
            if (top <= splitY) {
                emitJarFluidBox(vc, matrix, 0.33F, 0.67F, torsoBottom, top, 0.33F, 0.67F, r, g, b, a, u0, u1, v0, v1, light, overlay);
            } else {
                emitJarFluidBox(vc, matrix, 0.33F, 0.67F, torsoBottom, splitY, 0.33F, 0.67F, r, g, b, a, u0, u1, v0, v1, light, overlay);
                emitJarFluidBox(vc, matrix, 0.275F, 0.725F, splitY, top, 0.275F, 0.725F, r, g, b, a, u0, u1, v0, v1, light, overlay);
            }
        } else {
            float y1 = 0.07F;
            float y2 = y1 + (fillRatio * 0.65F);
            emitJarFluidBox(vc, matrix, 0.27F, 0.73F, y1, y2, 0.27F, 0.73F, r, g, b, a, u0, u1, v0, v1, light, overlay);
        }
    }

    private static void emitJarFluidBox(
            com.mojang.blaze3d.vertex.VertexConsumer vc, com.mojang.math.Matrix4f matrix,
            float x1, float x2, float y1, float y2, float z1, float z2,
            float r, float g, float b, float a,
            float u0, float u1, float v0, float v1,
            int light, int overlay) {
        vc.vertex(matrix, x1, y2, z1).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(0, 1, 0).endVertex();
        vc.vertex(matrix, x1, y2, z2).color(r, g, b, a).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(0, 1, 0).endVertex();
        vc.vertex(matrix, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(0, 1, 0).endVertex();
        vc.vertex(matrix, x2, y2, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(0, 1, 0).endVertex();

        vc.vertex(matrix, x1, y2, z1).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(0, 0, -1).endVertex();
        vc.vertex(matrix, x2, y2, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(0, 0, -1).endVertex();
        vc.vertex(matrix, x2, y1, z1).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(0, 0, -1).endVertex();
        vc.vertex(matrix, x1, y1, z1).color(r, g, b, a).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(0, 0, -1).endVertex();

        vc.vertex(matrix, x1, y1, z2).color(r, g, b, a).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(0, 0, 1).endVertex();
        vc.vertex(matrix, x2, y1, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(0, 0, 1).endVertex();
        vc.vertex(matrix, x2, y2, z2).color(r, g, b, a).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(0, 0, 1).endVertex();
        vc.vertex(matrix, x1, y2, z2).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(0, 0, 1).endVertex();

        vc.vertex(matrix, x1, y1, z1).color(r, g, b, a).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(-1, 0, 0).endVertex();
        vc.vertex(matrix, x1, y1, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(-1, 0, 0).endVertex();
        vc.vertex(matrix, x1, y2, z2).color(r, g, b, a).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(-1, 0, 0).endVertex();
        vc.vertex(matrix, x1, y2, z1).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(-1, 0, 0).endVertex();

        vc.vertex(matrix, x2, y2, z1).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(1, 0, 0).endVertex();
        vc.vertex(matrix, x2, y2, z2).color(r, g, b, a).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(1, 0, 0).endVertex();
        vc.vertex(matrix, x2, y1, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(1, 0, 0).endVertex();
        vc.vertex(matrix, x2, y1, z1).color(r, g, b, a).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(1, 0, 0).endVertex();
    }

    @Override
    public void renderGlassJar(com.kingodogo.buildscape.block.GlassJarBlockEntity blockEntity, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int combinedLight, int combinedOverlay) {
        if (blockEntity == null || !(bufferSource instanceof net.minecraft.client.renderer.MultiBufferSource mbs)) return;

        Level level = blockEntity.getLevel();
        BlockPos pos = blockEntity.getBlockPos();
        BlockState blockState = blockEntity.getBlockState();
        int light = (level != null) ? net.minecraft.client.renderer.LevelRenderer.getLightColor(level, pos) : combinedLight;

        long currentTick = (level != null) ? level.getGameTime() : 0;
        long wobbleStartTick = blockEntity.getWobbleStartedAtTick();

        float wobbleProgress = 0.0F;
        float wobbleDuration = 10.0F;
        if (wobbleStartTick > 0) {
            float ticksSinceWobble = (float) (currentTick - wobbleStartTick) + partialTicks;
            if (ticksSinceWobble < wobbleDuration) {
                wobbleProgress = ticksSinceWobble / wobbleDuration;
            }
        }

        poseStack.pushPose();
        try {
            if (wobbleProgress > 0.0F && wobbleProgress < 1.0F) {
                float dampening = 1.0F - wobbleProgress;
                float oscillation = (float) Math.sin(wobbleProgress * Math.PI * 6);
                float rotationAngle = 8.0F * dampening * oscillation;

                poseStack.translate(0.5D, 0.0D, 0.5D);
                poseStack.mulPose(com.mojang.math.Vector3f.ZP.rotationDegrees(rotationAngle));
                poseStack.translate(-0.5D, 0.0D, -0.5D);
            }

            if (blockEntity.hasLiquid()) {
                renderJarFluid(blockEntity, poseStack, mbs, light, combinedOverlay);
            } else if (!blockEntity.isEmpty()) {
                ItemStack storedItem = blockEntity.getStoredItem();
                if (storedItem != null && !storedItem.isEmpty()
                        && !(storedItem.getItem() instanceof com.kingodogo.buildscape.item.GlassJarItem)) {
                    int count = storedItem.getCount();
                    int renderCount = Math.min(32, count);

                    boolean isCreeperJar = blockState.getBlock() instanceof com.kingodogo.buildscape.block.ClassicCreeperJarBlock;
                    float startY = isCreeperJar ? 0.06F : 0.07F;
                    float yStep = isCreeperJar ? 0.024F : 0.019F;
                    net.minecraft.client.renderer.entity.ItemRenderer itemRenderer = net.minecraft.client.Minecraft.getInstance().getItemRenderer();
                    net.minecraft.client.resources.model.BakedModel itemModel = itemRenderer.getModel(storedItem, level, null, 0);

                    for (int i = 0; i < renderCount; i++) {
                        poseStack.pushPose();
                        try {
                            long seed = (pos.getX() * 3129871L) ^ (pos.getZ() * 116129781L) ^ (pos.getY() * 9999991L) + i * 10007L;
                            long h1 = (seed ^ (seed >>> 16)) * 0x45d9f3bL;
                            h1 = (h1 ^ (h1 >>> 16)) * 0x45d9f3bL;
                            h1 = h1 ^ (h1 >>> 16);
                            float randomAngle = (float) Math.floorMod(h1, 360L);

                            long seedX = seed + 17L;
                            long hx = (seedX ^ (seedX >>> 16)) * 0x45d9f3bL;
                            hx = (hx ^ (hx >>> 16)) * 0x45d9f3bL;
                            hx = hx ^ (hx >>> 16);
                            float offsetX = ((Math.floorMod(hx, 100L) - 50) / 50.0F) * 0.025F;

                            long seedZ = seed + 34L;
                            long hz = (seedZ ^ (seedZ >>> 16)) * 0x45d9f3bL;
                            hz = (hz ^ (hz >>> 16)) * 0x45d9f3bL;
                            hz = hz ^ (hz >>> 16);
                            float offsetZ = ((Math.floorMod(hz, 100L) - 50) / 50.0F) * 0.025F;

                            float currentY = startY + (i * yStep);

                            poseStack.translate(0.5D + offsetX, currentY, 0.5D + offsetZ);
                            poseStack.mulPose(com.mojang.math.Vector3f.YP.rotationDegrees(randomAngle));
                            poseStack.mulPose(com.mojang.math.Vector3f.XP.rotationDegrees(90.0F));
                            float itemScale = isCreeperJar ? (currentY < 0.502F ? 0.26F : 0.32F) : 0.42F;
                            poseStack.scale(itemScale, itemScale, itemScale);

                            itemRenderer.render(storedItem, net.minecraft.client.renderer.block.model.ItemTransforms.TransformType.FIXED, false, poseStack, mbs, light, combinedOverlay, itemModel);
                        } finally {
                            poseStack.popPose();
                        }
                    }
                }
            }

            renderBlockModel(blockState, poseStack, mbs, light, combinedOverlay);
        } finally {
            poseStack.popPose();
        }
    }

    @Override
    public void renderWobblyBlock(net.minecraft.world.level.block.state.BlockState state, long currentTick, long wobbleStartTick, boolean hasWobble, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay) {
        poseStack.pushPose();
        if (hasWobble && wobbleStartTick > 0) {
            float ticksSinceWobble = (float) (currentTick - wobbleStartTick) + partialTicks;
            if (ticksSinceWobble < 10.0F) {
                float wobbleProgress = ticksSinceWobble / 10.0F;
                float dampening = 1.0F - wobbleProgress;
                float oscillation = (float) Math.sin(wobbleProgress * Math.PI * 6);
                float rotationAngle = 8.0F * dampening * oscillation;

                poseStack.translate(0.5D, 0.0D, 0.5D);
                poseStack.mulPose(com.mojang.math.Vector3f.YP.rotationDegrees(rotationAngle));
                poseStack.translate(-0.5D, 0.0D, -0.5D);
            }
        }
        renderBlockModel(state, poseStack, bufferSource, light, overlay);
        poseStack.popPose();
    }





    @Override
    public abstract void registerMenuScreens();

    @Override
    public void registerRenderers() {
        if (!isClient()) return;
        RenderFactory.registerRenderers();
    }

    @Override
    public void registerLayerDefinitions(java.util.function.BiConsumer<Object, java.util.function.Supplier<Object>> registrar) {
        if (!isClient()) return;
        registrar.accept(RenderFactory.HOMEMAKER_LAYER, RenderFactory::createBodyLayer);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void registerEntityAttributes(java.util.function.BiConsumer<net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>, net.minecraft.world.entity.ai.attributes.AttributeSupplier> consumer) {
        net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity> homemaker = (net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>) getWanderingHomemakerEntityType();
        net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity> festive = (net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>) getFestiveWanderingHomemakerEntityType();
        net.minecraft.world.entity.ai.attributes.AttributeSupplier supplier = WanderingHomemakerEntityImpl.createAttributes().build();
        if (homemaker != null) consumer.accept(homemaker, supplier);
        if (festive != null) consumer.accept(festive, supplier);
    }

    @Override
    public void renderEntity(net.minecraft.world.entity.Entity entity, double x, double y, double z, float yaw, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight) {
        RenderFactory.renderEntity(entity, x, y, z, yaw, partialTicks, poseStack, bufferSource, packedLight);
    }

    @Override
    public com.mojang.blaze3d.vertex.VertexConsumer getTranslucentBuffer(Object bufferSource) {
        return RenderFactory.getTranslucentBuffer(bufferSource);
    }

    @Override
    public boolean isTranslucent(net.minecraft.world.level.block.state.BlockState state) {
        try {
            return net.minecraft.client.renderer.ItemBlockRenderTypes.getChunkRenderType(state) == net.minecraft.client.renderer.RenderType.translucent();
        } catch (Throwable t) {
            return false;
        }
    }

    private static final int COLOR_MAX_SAMPLES = 32;
    private final Map<String, double[]> spriteCache = new java.util.concurrent.ConcurrentHashMap<>();

    private static com.mojang.blaze3d.platform.NativeImage getSpriteImage(net.minecraft.client.renderer.texture.TextureAtlasSprite sprite) {
        var images = ((com.kingodogo.buildscape.mixin.SpriteAccessor) sprite).buildscape$getImages();
        return images != null && images.length > 0 ? images[0] : null;
    }

    @Override
    public void clearSpriteCache() {
        spriteCache.clear();
    }

    @Override
    public BlockColorSample sampleBlockColor(net.minecraft.world.level.block.state.BlockState state) {
        if (state == null) return null;
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc == null || mc.getBlockRenderer() == null) return null;
            net.minecraft.client.resources.model.BakedModel model = mc.getBlockRenderer().getBlockModel(state);
            if (model == null) return null;

            net.minecraft.client.color.block.BlockColors blockColors = mc.getBlockColors();
            double red = 0, green = 0, blue = 0;
            int weight = 0;
            boolean transparent = false;
            java.util.Set<String> textures = new java.util.HashSet<>();

            for (Direction side : new Direction[]{Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null}) {
                List<net.minecraft.client.renderer.block.model.BakedQuad> quads;
                try {
                    quads = model.getQuads(state, side, net.minecraft.util.RandomSource.create(42L));
                } catch (Throwable ignored) {
                    continue;
                }
                if (quads == null) continue;
                for (net.minecraft.client.renderer.block.model.BakedQuad quad : quads) {
                    net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = quad.getSprite();
                    if (sprite == null) continue;
                    String spriteName = sprite.getName().toString();
                    if (spriteName.contains("missingno")) continue;
                    textures.add(spriteName);

                    int tint = 0xFFFFFF;
                    if (quad.isTinted() && blockColors != null) {
                        try {
                            int resolved = blockColors.getColor(state, null, null, quad.getTintIndex());
                            if (resolved != -1) tint = resolved & 0xFFFFFF;
                        } catch (Throwable ignored) {}
                    }

                    int tintR = (tint >> 16) & 255;
                    int tintG = (tint >> 8) & 255;
                    int tintB = tint & 255;

                    String cacheKey = spriteName + "#" + tint;
                    double[] sample = spriteCache.computeIfAbsent(cacheKey, k -> {
                        com.mojang.blaze3d.platform.NativeImage img = getSpriteImage(sprite);
                        if (img == null) return new double[]{0, 0, 0, 0, 0};
                        int w = sprite.getWidth();
                        int h = sprite.getHeight();
                        int stepX = Math.max(1, (w + COLOR_MAX_SAMPLES - 1) / COLOR_MAX_SAMPLES);
                        int stepY = Math.max(1, (h + COLOR_MAX_SAMPLES - 1) / COLOR_MAX_SAMPLES);
                        double rAcc = 0, gAcc = 0, bAcc = 0, wAcc = 0;
                        boolean trans = false;
                        for (int y = 0; y < h; y += stepY) {
                            for (int x = 0; x < w; x += stepX) {
                                int pixel = img.getPixelRGBA(x, y);
                                int a = com.mojang.blaze3d.platform.NativeImage.getA(pixel);
                                if (a < 250) trans = true;
                                if (a < 16) continue;
                                double aw = a / 255.0;
                                int pr = (com.mojang.blaze3d.platform.NativeImage.getR(pixel) * tintR) / 255;
                                int pg = (com.mojang.blaze3d.platform.NativeImage.getG(pixel) * tintG) / 255;
                                int pb = (com.mojang.blaze3d.platform.NativeImage.getB(pixel) * tintB) / 255;
                                rAcc += srgbToLinearColor(pr / 255.0) * aw;
                                gAcc += srgbToLinearColor(pg / 255.0) * aw;
                                bAcc += srgbToLinearColor(pb / 255.0) * aw;
                                wAcc += aw;
                            }
                        }
                        if (wAcc == 0) return new double[]{0, 0, 0, 0, trans ? 1 : 0};
                        return new double[]{rAcc / wAcc, gAcc / wAcc, bAcc / wAcc, 1.0, trans ? 1 : 0};
                    });

                    if (sample[3] > 0) {
                        red += sample[0];
                        green += sample[1];
                        blue += sample[2];
                        if (sample[4] > 0.5) transparent = true;
                        weight++;
                    }
                }
            }

            if (weight == 0) return null;
            int finalR = linearToSrgbColor(red / weight);
            int finalG = linearToSrgbColor(green / weight);
            int finalB = linearToSrgbColor(blue / weight);
            int rgb = (finalR << 16) | (finalG << 8) | finalB;
            return new BlockColorSample(rgb, transparent, textures.size() == 1);
        } catch (Throwable t) {
            return null;
        }
    }

    private static double srgbToLinearColor(double val) {
        return val <= 0.04045 ? val / 12.92 : Math.pow((val + 0.055) / 1.055, 2.4);
    }

    private static int linearToSrgbColor(double val) {
        double clamped = Math.max(0.0, Math.min(1.0, val));
        double srgb = clamped <= 0.0031308 ? clamped * 12.92 : 1.055 * Math.pow(clamped, 1.0 / 2.4) - 0.055;
        return Math.max(0, Math.min(255, (int) Math.round(srgb * 255.0)));
    }
    public static class ColoredItemFrameEntityImpl extends HangingEntity implements ColoredItemFrameEntity {

        private static final EntityDataAccessor<ItemStack> DATA_ITEM = SynchedEntityData
                .defineId(ColoredItemFrameEntityImpl.class, EntityDataSerializers.ITEM_STACK);
        private static final EntityDataAccessor<Integer> DATA_ROTATION = SynchedEntityData
                .defineId(ColoredItemFrameEntityImpl.class, EntityDataSerializers.INT);
        private static final EntityDataAccessor<String> DATA_COLOR = SynchedEntityData
                .defineId(ColoredItemFrameEntityImpl.class, EntityDataSerializers.STRING);
        private static final EntityDataAccessor<String> DATA_PARTICLE_PATTERN = SynchedEntityData
                .defineId(ColoredItemFrameEntityImpl.class, EntityDataSerializers.STRING);
        private static final EntityDataAccessor<String> DATA_PARTICLE_COLORS = SynchedEntityData
                .defineId(ColoredItemFrameEntityImpl.class, EntityDataSerializers.STRING);

        private float dropChance = 1.0F;
        private boolean fixed = false;

        public ColoredItemFrameEntityImpl(EntityType<? extends HangingEntity> entityType, Level level) {
            super(entityType, level);
        }

        public ColoredItemFrameEntityImpl(EntityType<? extends HangingEntity> entityType, Level level, BlockPos pos, Direction direction) {
            super(entityType, level, pos);
            this.setDirection(direction);
        }

        @SuppressWarnings("unchecked")
        public ColoredItemFrameEntityImpl(Level level, BlockPos pos, Direction direction, String color) {
            super((EntityType<? extends HangingEntity>) Services.PLATFORM.getColoredItemFrameEntityType(), level, pos);
            this.setDirection(direction);
            this.setColorVariant(color);
            if ("invisible".equals(color)) {
                this.setInvisible(true);
            }
        }

        @Override
        protected void defineSynchedData() {
            this.getEntityData().define(DATA_ITEM, ItemStack.EMPTY);
            this.getEntityData().define(DATA_ROTATION, 0);
            this.getEntityData().define(DATA_COLOR, "white");
            this.getEntityData().define(DATA_PARTICLE_PATTERN, "none");
            this.getEntityData().define(DATA_PARTICLE_COLORS, "");
        }

        @Override
        protected void setDirection(Direction direction) {
            Objects.requireNonNull(direction);
            this.direction = direction;
            if (direction.getAxis().isHorizontal()) {
                this.setXRot(0.0F);
                this.setYRot((float) (this.direction.get2DDataValue() * 90));
            } else {
                this.setXRot((float) (-90 * direction.getAxisDirection().getStep()));
                this.setYRot(0.0F);
            }
            this.xRotO = this.getXRot();
            this.yRotO = this.getYRot();
            this.recalculateBoundingBox();
        }

        @Override
        protected void recalculateBoundingBox() {
            if (this.direction == null || this.pos == null) {
                return;
            }

            double x = (double) this.pos.getX() + 0.5D - (double) this.direction.getStepX() * 0.46875D;
            double y = (double) this.pos.getY() + 0.5D - (double) this.direction.getStepY() * 0.46875D;
            double z = (double) this.pos.getZ() + 0.5D - (double) this.direction.getStepZ() * 0.46875D;
            this.setPosRaw(x, y, z);

            double w = this.getWidth();
            double h = this.getHeight();
            double d = this.getWidth();

            Direction.Axis axis = this.direction.getAxis();
            switch (axis) {
                case X -> w = 1.0D;
                case Y -> h = 1.0D;
                case Z -> d = 1.0D;
            }

            w /= 32.0D;
            h /= 32.0D;
            d /= 32.0D;

            this.setBoundingBox(new AABB(x - w, y - h, z - d, x + w, y + h, z + d));
        }

        @Override
        public int getWidth() {
            return 12;
        }

        @Override
        public int getHeight() {
            return 12;
        }

        @Override
        public Direction getFrameDirection() {
            return this.getDirection();
        }

        @Override
        public String getColorVariant() {
            return this.getEntityData().get(DATA_COLOR);
        }

        @Override
        public void setColorVariant(String color) {
            this.getEntityData().set(DATA_COLOR, color);
        }

        @Override
        public String getParticlePattern() {
            return this.getEntityData().get(DATA_PARTICLE_PATTERN);
        }

        @Override
        public void setParticlePattern(String pattern) {
            this.getEntityData().set(DATA_PARTICLE_PATTERN, (pattern == null || pattern.isEmpty()) ? "none" : pattern);
        }

        @Override
        public String getParticleColorsRaw() {
            return this.getEntityData().get(DATA_PARTICLE_COLORS);
        }

        @Override
        public void setParticleColorsRaw(String colors) {
            this.getEntityData().set(DATA_PARTICLE_COLORS, colors == null ? "" : colors);
        }

        @Override
        public ItemStack getItem() {
            return this.getEntityData().get(DATA_ITEM);
        }

        @Override
        public void setItem(ItemStack stack) {
            this.setItem(stack, true);
        }

        public void setItem(ItemStack stack, boolean playSound) {
            if (!stack.isEmpty()) {
                stack = stack.copy();
                stack.setCount(1);
                stack.setEntityRepresentation(this);
            }
            this.getEntityData().set(DATA_ITEM, stack);
            if (!stack.isEmpty() && playSound) {
                this.playSound(SoundEvents.ITEM_FRAME_ADD_ITEM, 1.0F, 1.0F);
            }
            if (this.pos != null) {
                this.level.updateNeighbourForOutputSignal(this.pos, Blocks.AIR);
            }
        }

        @Override
        public int getRotation() {
            return this.getEntityData().get(DATA_ROTATION);
        }

        @Override
        public void setRotation(int rotation) {
            this.setRotation(rotation, true);
        }

        public void setRotation(int rotation, boolean playSound) {
            this.getEntityData().set(DATA_ROTATION, rotation % 8);
            if (playSound && !this.getItem().isEmpty()) {
                this.playSound(SoundEvents.ITEM_FRAME_ROTATE_ITEM, 1.0F, 1.0F);
            }
            if (this.pos != null) {
                this.level.updateNeighbourForOutputSignal(this.pos, Blocks.AIR);
            }
        }

        private final java.util.Map<java.util.UUID, Long> syncedMapViewers = new java.util.HashMap<>();
        private final java.util.Map<java.util.UUID, Object> syncedMapIds = new java.util.HashMap<>();

        @Override
        public void remove(RemovalReason reason) {
            this.syncedMapViewers.clear();
                this.syncedMapIds.clear();
            super.remove(reason);
        }

        @Override
        public void tick() {
            super.tick();
            if (!this.level.isClientSide && this.tickCount % 10 == 0) {
                this.syncFramedMap();
            }
        }

        /** Vanilla's ServerEntity only sends map data for its own item frames; track viewers separately. */
        private void syncFramedMap() {
            ItemStack stack = this.getItem();
            if (!(stack.getItem() instanceof net.minecraft.world.item.MapItem)) {
                this.syncedMapViewers.clear();
                this.syncedMapIds.clear();
                return;
            }
            Integer mapId = net.minecraft.world.item.MapItem.getMapId(stack);
            net.minecraft.world.level.saveddata.maps.MapItemSavedData savedData = mapId == null ? null
                    : net.minecraft.world.item.MapItem.getSavedData(stack, this.level);
            if (savedData == null) {
                this.syncedMapViewers.clear();
                this.syncedMapIds.clear();
                return;
            }
            java.util.List<net.minecraft.world.level.saveddata.maps.MapDecoration> decorations = new java.util.ArrayList<>();
            for (var decoration : savedData.getDecorations()) {
                decorations.add(decoration);
            }
            int colorHash = java.util.Arrays.hashCode(savedData.colors);
            int metaHash = 31 * decorations.hashCode() + ((savedData.scale & 0xFF) << 1) + (savedData.locked ? 1 : 0);
            long stateKey = ((long) colorHash << 32) | (metaHash & 0xFFFFFFFFL);
            java.util.Set<java.util.UUID> nearbyIds = new java.util.HashSet<>();
            net.minecraft.network.protocol.game.ClientboundMapItemDataPacket fullPacket = null;
            net.minecraft.network.protocol.game.ClientboundMapItemDataPacket decorationPacket = null;
            for (net.minecraft.world.entity.player.Player player : this.level.players()) {
                if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                        && !serverPlayer.isRemoved()
                        && serverPlayer.distanceToSqr(this) <= 160.0D * 160.0D) {
                    java.util.UUID playerId = serverPlayer.getUUID();
                    nearbyIds.add(playerId);
                    boolean sameMap = java.util.Objects.equals(this.syncedMapIds.get(playerId), mapId);
                    Long sent = sameMap ? this.syncedMapViewers.get(playerId) : null;
                    if (sent != null && sent == stateKey) continue;
                    if (sent != null && (int) (sent >>> 32) == colorHash) {
                        if (decorationPacket == null) {
                            decorationPacket = new net.minecraft.network.protocol.game.ClientboundMapItemDataPacket(
                                    mapId, savedData.scale, savedData.locked, decorations, null);
                        }
                        serverPlayer.connection.send(decorationPacket);
                    } else {
                        if (fullPacket == null) {
                            fullPacket = new net.minecraft.network.protocol.game.ClientboundMapItemDataPacket(
                                    mapId, savedData.scale, savedData.locked, decorations,
                                    new net.minecraft.world.level.saveddata.maps.MapItemSavedData.MapPatch(
                                            0, 0, 128, 128, savedData.colors.clone()));
                        }
                        serverPlayer.connection.send(fullPacket);
                    }
                    this.syncedMapViewers.put(playerId, stateKey);
                    this.syncedMapIds.put(playerId, mapId);
                }
            }
            this.syncedMapViewers.keySet().retainAll(nearbyIds);
            this.syncedMapIds.keySet().retainAll(nearbyIds);
        }

        @Override
        public InteractionResult interact(Player player, InteractionHand hand) {
            ItemStack heldItem = player.getItemInHand(hand);
            ItemStack frameItem = this.getItem();
            boolean hasItemInFrame = !frameItem.isEmpty();
            boolean hasItemInHand = !heldItem.isEmpty();

            if (this.fixed) {
                return InteractionResult.PASS;
            } else if (!this.level.isClientSide) {
                if (!hasItemInFrame) {
                    if (hasItemInHand && !this.isRemoved()) {
                        if (heldItem.is(Items.FILLED_MAP)) {
                            MapItemSavedData mapData = MapItem.getSavedData(heldItem, this.level);
                            if (mapData != null && mapData.isTrackedCountOverLimit(256)) {
                                return InteractionResult.FAIL;
                            }
                        }
                        this.setItem(heldItem);
                        if (!player.getAbilities().instabuild) {
                            heldItem.shrink(1);
                        }
                    }
                } else {
                    this.setRotation(this.getRotation() + 1);
                }
                return InteractionResult.CONSUME;
            } else {
                return !hasItemInFrame && !hasItemInHand ? InteractionResult.PASS : InteractionResult.SUCCESS;
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (this.fixed) {
                return (source == DamageSource.OUT_OF_WORLD || source.isCreativePlayer()) && super.hurt(source, amount);
            } else if (this.isInvulnerableTo(source)) {
                return false;
            } else if (!source.isExplosion() && !this.getItem().isEmpty()) {
                if (!this.level.isClientSide) {
                    this.dropItem(source.getEntity(), false);
                    this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0F, 1.0F);
                    this.gameEvent(net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE, source.getEntity());
                }
                return true;
            } else {
                return super.hurt(source, amount);
            }
        }

        @Override
        public boolean isPickable() {
            return true;
        }

        @Override
        public boolean skipAttackInteraction(Entity entity) {
            if (entity instanceof Player player) {
                return !this.level.mayInteract(player, this.pos);
            }
            return false;
        }

        @Override
        public void dropItem(@Nullable Entity entity) {
            this.playSound(SoundEvents.ITEM_FRAME_BREAK, 1.0F, 1.0F);
            this.dropItem(entity, true);
        }

        private void dropItem(@Nullable Entity entity, boolean dropSelf) {
            if (!this.fixed) {
                ItemStack itemstack = this.getItem();
                this.setItem(ItemStack.EMPTY);

                if (!this.level.getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
                    if (entity == null) {
                        this.removeFramedMap(itemstack);
                    }
                } else {
                    if (entity instanceof Player player) {
                        if (player.getAbilities().instabuild) {
                            this.removeFramedMap(itemstack);
                            return;
                        }
                    }

                    if (dropSelf) {
                        this.spawnAtLocation(this.getFrameItemForColor(this.getColorVariant()));
                    }

                    if (!itemstack.isEmpty()) {
                        itemstack = itemstack.copy();
                        this.removeFramedMap(itemstack);
                        if (this.random.nextFloat() < this.dropChance) {
                            this.spawnAtLocation(itemstack);
                        }
                    }
                }
            }
        }

        private void removeFramedMap(ItemStack stack) {
            if (stack.is(Items.FILLED_MAP)) {
                MapItemSavedData mapData = MapItem.getSavedData(stack, this.level);
                if (mapData != null) {
                    mapData.removedFromFrame(this.pos, this.getId());
                    mapData.setDirty(true);
                }
            }
            stack.setEntityRepresentation(null);
        }

        @Override
        public void playPlacementSound() {
            this.playSound(SoundEvents.ITEM_FRAME_PLACE, 1.0F, 1.0F);
        }

        @Override
        public boolean survives() {
            if (this.fixed) {
                return true;
            } else if (!this.level.noCollision(this)) {
                return false;
            } else {
                BlockState blockstate = this.level.getBlockState(this.pos.relative(this.direction.getOpposite()));
                return (blockstate.getMaterial().isSolid()
                        || (this.direction.getAxis().isHorizontal() && DiodeBlock.isDiode(blockstate)))
                        && this.level.getEntities(this, this.getBoundingBox(), HANGING_ENTITY).isEmpty();
            }
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            if (!this.getItem().isEmpty()) {
                tag.put("Item", this.getItem().save(new CompoundTag()));
                tag.putByte("ItemRotation", (byte) this.getRotation());
                tag.putFloat("ItemDropChance", this.dropChance);
            }
            tag.putString("ColorVariant", this.getColorVariant());
            tag.putByte("Facing", (byte) this.direction.get3DDataValue());
            tag.putBoolean("Invisible", this.isInvisible());
            tag.putBoolean("Fixed", this.fixed);

            tag.putString("BuildScapeParticlePattern", this.getParticlePattern());
            tag.putString("BuildScapeParticleColorsRaw", this.getParticleColorsRaw());

            CompoundTag persistentData = Services.PLATFORM.getEntityData(this);
            if (persistentData != null && persistentData.contains("BuildScapeFrameId")) {
                tag.putString("BuildScapeFrameId", persistentData.getString("BuildScapeFrameId"));
            }
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);

            CompoundTag itemTag = tag.getCompound("Item");
            if (itemTag != null && !itemTag.isEmpty()) {
                ItemStack itemstack = ItemStack.of(itemTag);
                if (itemstack.isEmpty()) {
                    this.setItem(ItemStack.EMPTY, false);
                } else {
                    this.setItem(itemstack, false);
                }
                this.setRotation(tag.getByte("ItemRotation"), false);
                if (tag.contains("ItemDropChance", 99)) {
                    this.dropChance = tag.getFloat("ItemDropChance");
                }
            }

            if (tag.contains("BuildScapeParticlePattern", 8)) {
                this.setParticlePattern(tag.getString("BuildScapeParticlePattern"));
            }
            if (tag.contains("BuildScapeParticleColorsRaw", 8)) {
                this.setParticleColorsRaw(tag.getString("BuildScapeParticleColorsRaw"));
            }

            CompoundTag persistentData = Services.PLATFORM.getEntityData(this);
            if (persistentData != null && tag.contains("BuildScapeFrameId", 8)) {
                persistentData.putString("BuildScapeFrameId", tag.getString("BuildScapeFrameId"));
            }

            if (tag.contains("PATTERN", 8)) {
                this.setParticlePattern(tag.getString("PATTERN"));
            }

            if (tag.contains("COLORS", 9)) {
                ListTag colorList = tag.getList("COLORS", 8);
                if (colorList.size() > 0) {
                    List<String> colors = new ArrayList<>();
                    for (int i = 0; i < colorList.size(); i++) {
                        colors.add(colorList.getString(i));
                    }
                    this.setParticleColorsRaw(String.join(";", colors));
                }
            }

            if (tag.contains("ColorVariant")) {
                this.setColorVariant(tag.getString("ColorVariant"));
            }

            this.setDirection(Direction.from3DDataValue(tag.getByte("Facing")));
            this.setInvisible(tag.getBoolean("Invisible"));
            this.fixed = tag.getBoolean("Fixed");
        }

        @Override
        public Packet<?> getAddEntityPacket() {
            return new ClientboundAddEntityPacket(this, this.direction.get3DDataValue(), this.getPos());
        }

        @Override
        public void recreateFromPacket(ClientboundAddEntityPacket packet) {
            super.recreateFromPacket(packet);
            this.setDirection(Direction.from3DDataValue(packet.getData()));
        }

        @Override
        public ItemStack getPickResult() {
            ItemStack frameItem = this.getFrameItemForColor(this.getColorVariant());
            ItemStack displayedItem = this.getItem();
            CompoundTag tag = frameItem.getOrCreateTag();
            boolean hasCustomData = false;

            if (!displayedItem.isEmpty()) {
                CommonId itemId = Services.PLATFORM.getItemId(displayedItem.getItem());
                if (itemId != null) {
                    tag.putString("ITEM", itemId.toString());
                    hasCustomData = true;
                }
            }

            CompoundTag persistentData = Services.PLATFORM.getEntityData(this);
            if (persistentData != null && persistentData.contains("BuildScapeParticlePattern", 8)) {
                tag.putString("PATTERN", persistentData.getString("BuildScapeParticlePattern"));
                hasCustomData = true;
            }

            if (persistentData != null && persistentData.contains("BuildScapeParticleColors", 9)) {
                ListTag colorList = persistentData.getList("BuildScapeParticleColors", 8);
                if (colorList.size() > 0) {
                    tag.put("COLORS", colorList.copy());
                    hasCustomData = true;
                }
            }

            if (hasCustomData) {
                frameItem.setTag(tag);
            }

            return frameItem;
        }

        public int getAnalogOutput() {
            return this.getItem().isEmpty() ? 0 : this.getRotation() % 8 + 1;
        }

        private ItemStack getFrameItemForColor(String color) {
            String c = (color == null || color.isEmpty()) ? "white" : color.toLowerCase(java.util.Locale.ROOT);
            return new ItemStack(Services.PLATFORM.getItem(new CommonId("buildscape", c + "_item_frame")));
        }
    }

    public static class FallingIcicleEntityImpl extends Entity implements FallingIcicleEntity {

        private BlockState blockState = Blocks.AIR.defaultBlockState();
        private boolean hasLanded = false;
        private int fallTime = 0;
        private BlockPos startPos;

        public FallingIcicleEntityImpl(EntityType<?> entityType, Level level) {
            super(entityType, level);
        }

        public FallingIcicleEntityImpl(Level level, double x, double y, double z, BlockState state) {
            this(Services.PLATFORM.getFallingIcicleEntityType(), level);
            this.blockState = state;
            this.setPos(x, y, z);
            this.setDeltaMovement(Vec3.ZERO);
            this.xo = x;
            this.yo = y;
            this.zo = z;
            this.blocksBuilding = true;
            this.startPos = this.blockPosition();
        }

        @Override
        public BlockPos getStartPos() {
            return this.startPos != null ? this.startPos : this.blockPosition();
        }

        @Override
        public BlockState getBlockState() {
            return this.blockState;
        }

        @Override
        protected void defineSynchedData() {}

        @Override
        public void tick() {
            if (!this.isNoGravity()) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.04D, 0.0D));
            }

            this.move(MoverType.SELF, this.getDeltaMovement());

            if (!this.level.isClientSide && fallTime > 2) {
                checkEntityCollision();
                if (this.isRemoved()) return;
            }

            this.setDeltaMovement(this.getDeltaMovement().scale(0.98D));
            fallTime++;

            if (this.onGround && !hasLanded) {
                hasLanded = true;
                if (!this.level.isClientSide && !blockState.isAir()) {
                    breakAndDrop();
                }
                this.discard();
                return;
            }

            if (fallTime > 600 || this.getY() < this.level.getMinBuildHeight() - 64) {
                this.discard();
            }
        }

        private void checkEntityCollision() {
            AABB boundingBox = this.getBoundingBox().inflate(0.25, 0.5, 0.25);
            Vec3 motion = this.getDeltaMovement();
            if (motion.y < 0) {
                boundingBox = boundingBox.expandTowards(0, motion.y, 0);
            }

            List<LivingEntity> entities = this.level.getEntitiesOfClass(LivingEntity.class, boundingBox);
            for (LivingEntity entity : entities) {
                float fallDistance = (float) (this.startPos != null ? this.startPos.getY() - this.getY() : fallTime * 0.04);
                float damage = Math.min(Math.max(2.0f, fallDistance * 2.0f), 40.0f);

                boolean damaged = entity.hurt(DamageSource.FALLING_STALACTITE, damage);
                if (damaged) {
                    entity.setDeltaMovement(entity.getDeltaMovement().add(0, -0.3, 0));
                }

                if (!blockState.isAir()) {
                    breakAndDrop();
                }

                this.discard();
                return;
            }
        }

        private void breakAndDrop() {
            ItemStack itemStack = new ItemStack(blockState.getBlock().asItem(), 1);
            ItemEntity itemEntity = new ItemEntity(this.level, this.getX(), this.getY(), this.getZ(), itemStack);
            itemEntity.setDefaultPickUpDelay();
            this.level.addFreshEntity(itemEntity);

            this.level.playSound(null, this.blockPosition(), blockState.getSoundType().getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
            this.level.levelEvent(2001, this.blockPosition(), Block.getId(blockState));
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {
            this.blockState = NbtUtils.readBlockState(tag.getCompound("BlockState"));
            this.fallTime = tag.getInt("FallTime");
            if (tag.contains("StartX")) {
                this.startPos = new BlockPos(tag.getInt("StartX"), tag.getInt("StartY"), tag.getInt("StartZ"));
            }
            if (this.blockState.isAir()) {
                this.blockState = Blocks.ICE.defaultBlockState();
            }
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {
            tag.put("BlockState", NbtUtils.writeBlockState(this.blockState));
            tag.putInt("FallTime", this.fallTime);
            if (this.startPos != null) {
                tag.putInt("StartX", this.startPos.getX());
                tag.putInt("StartY", this.startPos.getY());
                tag.putInt("StartZ", this.startPos.getZ());
            }
        }

        @Override
        public Packet<?> getAddEntityPacket() {
            return new ClientboundAddEntityPacket(this, Block.getId(this.blockState));
        }

        @Override
        public void recreateFromPacket(ClientboundAddEntityPacket packet) {
            super.recreateFromPacket(packet);
            this.blockState = Block.stateById(packet.getData());
        }

        @Override
        public boolean isAttackable() {
            return false;
        }
    }

    public static class FestiveStockingEntityImpl extends HangingEntity implements FestiveStockingEntity {

        private static final EntityDataAccessor<ItemStack> DATA_ITEM = SynchedEntityData
                .defineId(FestiveStockingEntityImpl.class, EntityDataSerializers.ITEM_STACK);
        private static final EntityDataAccessor<String> DATA_COLOR = SynchedEntityData
                .defineId(FestiveStockingEntityImpl.class, EntityDataSerializers.STRING);

        public FestiveStockingEntityImpl(EntityType<? extends HangingEntity> entityType, Level level) {
            super(entityType, level);
        }

        public FestiveStockingEntityImpl(EntityType<? extends HangingEntity> entityType, Level level, BlockPos pos) {
            super(entityType, level, pos);
        }

        @SuppressWarnings("unchecked")
        public FestiveStockingEntityImpl(Level level, BlockPos pos, Direction direction, String color) {
            super((EntityType<? extends HangingEntity>) Services.PLATFORM.getFestiveStockingEntityType(), level, pos);
            this.setColorVariant(color);
            if (direction != null) {
                this.setDirection(direction);
                if (this.pos != null) {
                    this.recalculateBoundingBox();
                }
            }
        }

        @Override
        public Direction getFrameDirection() {
            return this.getDirection();
        }

        @Override
        public String getColorVariant() {
            return this.getEntityData().get(DATA_COLOR);
        }

        @Override
        public void setColorVariant(String color) {
            this.getEntityData().set(DATA_COLOR, color != null ? color : "festive");
        }

        @Override
        public void setDirection(Direction direction) {
            if (direction != null) {
                this.direction = direction;
                if (this.pos != null) {
                    this.recalculateBoundingBox();
                }
            }
        }

        @Override
        protected void defineSynchedData() {
            this.getEntityData().define(DATA_ITEM, ItemStack.EMPTY);
            this.getEntityData().define(DATA_COLOR, "festive");
        }

        @Override
        public void setPos(double x, double y, double z) {
            super.setPos(x, y, z);
            this.recalculateBoundingBox();
        }

        @Override
        protected void recalculateBoundingBox() {
            if (this.direction != null && this.pos != null) {
                double d0 = (double) this.pos.getX() + 0.5D;
                double d1 = (double) this.pos.getY() + 0.5D;
                double d2 = (double) this.pos.getZ() + 0.5D;
                double d4 = this.offs(this.getWidth());
                double d5 = this.offs(this.getHeight());

                d0 -= (double) this.direction.getStepX() * 0.46875D;
                d1 -= (double) this.direction.getStepY() * 0.46875D;
                d2 -= (double) this.direction.getStepZ() * 0.46875D;

                Direction offsetDir;
                if (this.direction.getAxis() == Direction.Axis.Y) {
                    offsetDir = Direction.NORTH;
                } else {
                    offsetDir = switch (this.direction) {
                        case NORTH -> Direction.EAST;
                        case SOUTH -> Direction.WEST;
                        case EAST -> Direction.SOUTH;
                        case WEST -> Direction.NORTH;
                        default -> Direction.NORTH;
                    };
                }

                d0 += d4 * (double) offsetDir.getStepX();
                d1 += d5 * (double) offsetDir.getStepY();
                d2 += d4 * (double) offsetDir.getStepZ();

                this.setPosRaw(d0, d1, d2);

                double d6, d7, d8;
                if (this.direction.getAxis() == Direction.Axis.Z) {
                    d6 = (double) this.getWidth();
                    d7 = (double) this.getHeight();
                    d8 = 2.0D;
                } else if (this.direction.getAxis() == Direction.Axis.X) {
                    d6 = 2.0D;
                    d7 = (double) this.getHeight();
                    d8 = (double) this.getWidth();
                } else {
                    d6 = (double) this.getWidth();
                    d7 = 2.0D;
                    d8 = (double) this.getHeight();
                }

                d6 /= 32.0D;
                d7 /= 32.0D;
                d8 /= 32.0D;

                this.setBoundingBox(new AABB(d0 - d6, d1 - d7, d2 - d8, d0 + d6, d1 + d7, d2 + d8));
            }
        }

        private double offs(int val) {
            return val % 32 == 0 ? 0.5D : 0.0D;
        }

        @Override
        public int getWidth() {
            return 12;
        }

        @Override
        public int getHeight() {
            return 16;
        }

        @Override
        public void dropItem(@Nullable Entity entity) {
            this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0F, 1.0F);
            this.dropItem(entity, true);
        }

        private void dropItem(@Nullable Entity entity, boolean dropSelf) {
            if (this.level.isClientSide) return;
            if (!this.level.getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
                if (dropSelf) {
                    this.setItem(ItemStack.EMPTY);
                }
                return;
            }
            ItemStack storedItem = this.getItem().copy();
            this.setItem(ItemStack.EMPTY);
            if (entity instanceof Player player && player.getAbilities().instabuild) return;

            if (dropSelf) {
                ItemStack stockingItem = getStockingItemForColor(this.getColorVariant());
                if (!storedItem.isEmpty() && entity instanceof Player player
                        && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, player.getMainHandItem()) > 0) {
                    CompoundTag storedTag = new CompoundTag();
                    storedItem.save(storedTag);
                    stockingItem.getOrCreateTag().put("StoredItem", storedTag);
                    this.spawnAtLocation(stockingItem);
                    return;
                }
                this.spawnAtLocation(stockingItem);
            }

            if (!storedItem.isEmpty()) {
                this.spawnAtLocation(storedItem);
            }
        }

        @Override
        public void playPlacementSound() {
            this.playSound(SoundEvents.ITEM_FRAME_ADD_ITEM, 1.0F, 1.0F);
        }

        @Override
        public InteractionResult interact(Player player, InteractionHand hand) {
            ItemStack heldItem = player.getItemInHand(hand);
            ItemStack storedItem = this.getItem();

            if (heldItem.isEmpty() && player.isShiftKeyDown() && !storedItem.isEmpty()) {
                if (!this.level.isClientSide) {
                    ItemStack toGive = storedItem.copy();
                    this.setItem(ItemStack.EMPTY);

                    if (!player.getInventory().add(toGive)) {
                        ItemEntity itemEntity = new ItemEntity(this.level, this.getX(), this.getY(), this.getZ(), toGive);
                        itemEntity.setDefaultPickUpDelay();
                        this.level.addFreshEntity(itemEntity);
                    }

                    this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0F, 1.0F);
                }
                return InteractionResult.sidedSuccess(this.level.isClientSide);
            }

            if (!heldItem.isEmpty()) {
                if (storedItem.isEmpty()) {
                    if (!this.level.isClientSide) {
                        ItemStack toStore = heldItem.copy();
                        int maxStack = toStore.getMaxStackSize();
                        int toTake = player.isShiftKeyDown() ? Math.min(heldItem.getCount(), maxStack) : 1;
                        toStore.setCount(toTake);
                        this.setItem(toStore, true);
                        if (!player.getAbilities().instabuild) heldItem.shrink(toTake);
                        if (heldItem.isEmpty()) {
                            player.setItemInHand(hand, ItemStack.EMPTY);
                        }
                    }
                    return InteractionResult.sidedSuccess(this.level.isClientSide);
                } else if (ItemStack.isSameItemSameTags(storedItem, heldItem)
                        && storedItem.getCount() < storedItem.getMaxStackSize()) {
                    if (!this.level.isClientSide) {
                        int maxStack = storedItem.getMaxStackSize();
                        int spaceAvailable = maxStack - storedItem.getCount();
                        int toAdd = player.isShiftKeyDown() ? Math.min(heldItem.getCount(), spaceAvailable) : 1;
                        int canAdd = Math.min(toAdd, spaceAvailable);
                        storedItem.grow(canAdd);
                        this.setItem(storedItem, true);
                        if (!player.getAbilities().instabuild) heldItem.shrink(canAdd);
                        if (heldItem.isEmpty()) {
                            player.setItemInHand(hand, ItemStack.EMPTY);
                        }
                    }
                    return InteractionResult.sidedSuccess(this.level.isClientSide);
                }
            }

            return InteractionResult.PASS;
        }

        @Override
        public ItemStack getItem() {
            return this.getEntityData().get(DATA_ITEM);
        }

        @Override
        public void setItem(ItemStack stack) {
            this.setItem(stack, true);
        }

        public void setItem(ItemStack stack, boolean update) {
            if (!stack.isEmpty()) {
                stack = stack.copy();
                stack.setEntityRepresentation(this);
            }
            this.getEntityData().set(DATA_ITEM, stack.isEmpty() ? ItemStack.EMPTY : stack);
            if (!stack.isEmpty() && update) {
                this.playSound(SoundEvents.ITEM_FRAME_ADD_ITEM, 1.0F, 1.0F);
            }
            if (update && this.pos != null) {
                this.level.updateNeighbourForOutputSignal(this.pos, Blocks.AIR);
            }
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            ItemStack storedItem = this.getItem();
            if (!storedItem.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                storedItem.save(itemTag);
                tag.put("Item", itemTag);
            }
            tag.putString("ColorVariant", this.getColorVariant());
            Direction facing = this.direction != null ? this.direction : Direction.SOUTH;
            tag.putByte("Facing", (byte) facing.get3DDataValue());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            CompoundTag itemTag = tag.getCompound("Item");
            if (itemTag != null && !itemTag.isEmpty()) {
                ItemStack item = ItemStack.of(itemTag);
                if (item.isEmpty()) {
                    this.setItem(ItemStack.EMPTY, false);
                } else {
                    this.setItem(item, false);
                }
            } else {
                this.setItem(ItemStack.EMPTY, false);
            }
            if (tag.contains("ColorVariant")) {
                this.setColorVariant(tag.getString("ColorVariant"));
            }
            this.setDirection(tag.contains("Facing")
                    ? Direction.from3DDataValue(tag.getByte("Facing"))
                    : Direction.SOUTH);
        }

        @Override
        public boolean survives() {
            if (!this.level.noCollision(this)) {
                return false;
            } else {
                BlockPos blockpos = this.pos.relative(this.direction.getOpposite());
                if (!this.level.getBlockState(blockpos).isSolidRender(this.level, blockpos)) {
                    return false;
                } else {
                    List<Entity> entities = this.level.getEntities(this, this.getBoundingBox());
                    for (Entity entity : entities) {
                        if (entity instanceof HangingEntity && entity != this) {
                            return false;
                        }
                    }
                    return true;
                }
            }
        }

        @Override
        public Packet<?> getAddEntityPacket() {
            Direction facing = this.direction != null ? this.direction : Direction.SOUTH;
            return new ClientboundAddEntityPacket(this, facing.get3DDataValue(), this.getPos());
        }

        @Override
        public void recreateFromPacket(ClientboundAddEntityPacket packet) {
            super.recreateFromPacket(packet);
            this.setDirection(Direction.from3DDataValue(packet.getData()));
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (this.isInvulnerableTo(source)) {
                return false;
            } else if (!source.isExplosion() && !this.getItem().isEmpty()
                    && this.level.getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)
                    && !(source.getEntity() instanceof Player silkPlayer && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, silkPlayer.getMainHandItem()) > 0)) {
                if (!this.level.isClientSide) {
                    this.dropItem(source.getEntity(), false);
                    this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0F, 1.0F);
                }
                return true;
            } else {
                return super.hurt(source, amount);
            }
        }

        @Override
        public ItemStack getPickResult() {
            ItemStack result = getStockingItemForColor(this.getColorVariant());
            ItemStack storedItem = this.getItem();
            if (!storedItem.isEmpty()) {
                CompoundTag tag = result.getOrCreateTag();
                CompoundTag storedTag = new CompoundTag();
                storedItem.save(storedTag);
                tag.put("StoredItem", storedTag);
            }
            return result;
        }

        private ItemStack getStockingItemForColor(String color) {
            String c = (color == null || color.isEmpty()) ? "festive" : color.toLowerCase(java.util.Locale.ROOT);
            String name = "festive".equals(c) ? "festive_stocking" : c + "_festive_stocking";
            return new ItemStack(Services.PLATFORM.getItem(new CommonId("buildscape", name)));
        }
    }

    public static class FestiveWanderingHomemakerEntityImpl extends WanderingTrader implements FestiveWanderingHomemakerEntity {
        private int despawnDelay = 48000;
        private boolean allTradesExhausted = false;

        public FestiveWanderingHomemakerEntityImpl(EntityType<? extends WanderingTrader> type, Level level) {
            super(type, level);
        }

        @SuppressWarnings("unchecked")
        public FestiveWanderingHomemakerEntityImpl(Level level) {
            this((EntityType<? extends WanderingTrader>) Services.PLATFORM.getFestiveWanderingHomemakerEntityType(), level);
        }

        public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
            return net.minecraft.world.entity.Mob.createMobAttributes()
                    .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.5D)
                    .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 20.0D)
                    .add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, 16.0D);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!this.level.isClientSide) {
                if (this.getTradingPlayer() == null) {
                    if (!this.allTradesExhausted) {
                        MerchantOffers offers = this.getOffers();
                        if (!offers.isEmpty() && offers.stream().allMatch(MerchantOffer::isOutOfStock)) {
                            this.allTradesExhausted = true;
                            int delayTicks = Math.max(20, com.kingodogo.buildscape.world.ModGameRules.getHomemakerDespawnDelayMinutes() * 1200);
                            this.despawnDelay = Math.min(this.despawnDelay, delayTicks);
                        }
                    }
                    if (--this.despawnDelay <= 0) {
                        this.discard();
                    }
                }
            }
        }

        @Override
        public void addAdditionalSaveData(CompoundTag compound) {
            super.addAdditionalSaveData(compound);
            compound.putInt("DespawnDelay", this.despawnDelay);
            compound.putBoolean("AllTradesExhausted", this.allTradesExhausted);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag compound) {
            super.readAdditionalSaveData(compound);
            if (compound.contains("DespawnDelay")) {
                this.despawnDelay = compound.getInt("DespawnDelay");
            }
            this.allTradesExhausted = compound.getBoolean("AllTradesExhausted");
        }

        @Override
        protected void updateTrades() {
            MerchantOffers offers = this.getOffers();
            offers.clear();

            java.util.Random utilRand = new java.util.Random(this.random.nextLong());
            List<MerchantOffer> list = WanderingHomemakerTrades.getFestiveTrades(utilRand);
            Collections.shuffle(list, utilRand);
            for (int j = 0; j < Math.min(6, list.size()); j++) {
                offers.add(list.get(j));
            }

            LocalDate today = LocalDate.now();
            int month = today.getMonthValue();
            int day = today.getDayOfMonth();
            int rareChance = (month == 12 && day == 25) ? 15 : 250;
            if (this.random.nextInt(rareChance) == 0) {
                offers.add(Services.PLATFORM.createMerchantOffer(
                        new ItemStack(Items.DIAMOND, 5),
                        new ItemStack(Services.PLATFORM.getItem(new CommonId("buildscape", "frost_rose")), 1),
                        5, 1, 0.05f));
            }
        }
    }


    public static class PoplarBoatEntityImpl extends Boat implements PoplarBoatEntity {

        public PoplarBoatEntityImpl(EntityType<? extends Boat> entityType, Level level) {
            super(entityType, level);
            this.setType(Boat.Type.OAK);
        }

        @SuppressWarnings("unchecked")
        public PoplarBoatEntityImpl(Level level, double x, double y, double z) {
            this((EntityType<? extends Boat>) Services.PLATFORM.getPoplarBoatEntityType(), level);
            this.setPos(x, y, z);
            this.xo = x;
            this.yo = y;
            this.zo = z;
            this.setType(Boat.Type.OAK);
        }

        @Override
        public Item getDropItem() {
            return Services.PLATFORM.getItem(new CommonId("buildscape", "poplar_boat"));
        }
    }

    public static class SeatEntityImpl extends Entity implements SeatEntity {

        public SeatEntityImpl(EntityType<?> type, Level level) {
            super(type, level);
            this.noPhysics = true;
        }

        public SeatEntityImpl(Level level, double x, double y, double z) {
            this(Services.PLATFORM.getSeatEntityType(), level);
            this.setPos(x, y, z);
        }

        @Override
        public double getPassengersRidingOffset() {
            return 0.0;
        }

        @Override
        protected void defineSynchedData() {}

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return false;
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {}

        @Override
        public Packet<?> getAddEntityPacket() {
            return new ClientboundAddEntityPacket(this);
        }

        @Override
        public void tick() {
            super.tick();
            if (!this.level.isClientSide()) {
                if (this.getPassengers().isEmpty()
                        || !com.kingodogo.buildscape.entity.SeatEntity.isSeatSupported(this.level, this)) {
                    this.ejectPassengers();
                    this.discard();
                }
            }
        }

        @Override
        public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
            BlockPos pos = new BlockPos((int) Math.floor(this.getX()), (int) Math.floor(this.getY() + 0.1), (int) Math.floor(this.getZ()));
            double topY = this.level.getBlockState(pos).getCollisionShape(this.level, pos).max(Direction.Axis.Y);
            if (topY > 0.0D) {
                Vec3 target = new Vec3(this.getX(), pos.getY() + topY, this.getZ());
                if (this.level.noCollision(passenger, passenger.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(target))) {
                    return target;
                }
            }
            return super.getDismountLocationForPassenger(passenger);
        }
    }

    public static class CushionEntityImpl extends Entity implements CushionEntity {
        private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(CushionEntityImpl.class, EntityDataSerializers.INT);
        private static final int SUPPORT_CHECK_INTERVAL = 20;

        private BlockPos supportPos = BlockPos.ZERO;
        private double supportLocalX = 0.5;
        private double supportLocalZ = 0.5;

        public CushionEntityImpl(EntityType<?> type, Level level) {
            super(type, level);
            this.noPhysics = false;
        }

        public CushionEntityImpl(Level level, BlockPos supportPos, double localX, double localZ, double supportHeight, net.minecraft.world.item.DyeColor color) {
            this(Services.PLATFORM.getCushionEntityType(), level);
            this.supportPos = supportPos.immutable();
            this.supportLocalX = localX;
            this.supportLocalZ = localZ;
            this.entityData.set(COLOR, color.getId());
            this.setPos(supportPos.getX() + 0.5, supportPos.getY() + supportHeight, supportPos.getZ() + 0.5);
        }

        @Override
        protected void defineSynchedData() {
            this.entityData.define(COLOR, net.minecraft.world.item.DyeColor.WHITE.getId());
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {
            this.supportPos = BlockPos.of(tag.getLong("SupportPos"));
            this.supportLocalX = tag.getDouble("SupportLocalX");
            this.supportLocalZ = tag.getDouble("SupportLocalZ");
            this.entityData.set(COLOR, tag.getInt("Color"));
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {
            tag.putLong("SupportPos", this.supportPos.asLong());
            tag.putDouble("SupportLocalX", this.supportLocalX);
            tag.putDouble("SupportLocalZ", this.supportLocalZ);
            tag.putInt("Color", this.entityData.get(COLOR));
        }

        @Override
        public Packet<?> getAddEntityPacket() {
            return new ClientboundAddEntityPacket(this);
        }

        @Override
        public void tick() {
            super.tick();
            if (!this.level.isClientSide() && this.tickCount % SUPPORT_CHECK_INTERVAL == 0) {
                this.refreshSupport();
            }
        }

        private void refreshSupport() {
            net.minecraft.world.level.block.state.BlockState support = this.level.getBlockState(this.supportPos);
            double supportHeight = com.kingodogo.buildscape.block.CushionSurface.topAt(
                    support.getShape(this.level, this.supportPos), this.supportLocalX, this.supportLocalZ);
            if (Double.isNaN(supportHeight)) {
                this.dropAndDiscard(true);
                return;
            }
            this.setPos(this.supportPos.getX() + 0.5, this.supportPos.getY() + supportHeight, this.supportPos.getZ() + 0.5);
        }

        @Override
        public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
            if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || player.isShiftKeyDown()) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            if (player.isPassenger() && !(player.getVehicle() instanceof SeatEntity)) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            java.util.List<Entity> seats = this.level.getEntitiesOfClass(Entity.class, this.getBoundingBox(),
                    seat -> seat instanceof SeatEntity && !seat.getPassengers().isEmpty());
            if (!seats.isEmpty()) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            if (!this.level.isClientSide()) {
                SeatEntity.createSeat(this.level, this.getX(), this.getY() - 0.075, this.getZ(), player);
            }
            return Services.PLATFORM.sidedSuccess(this.level.isClientSide());
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (this.isInvulnerableTo(source)) return false;
            if (!this.level.isClientSide && !this.isRemoved()) {
                boolean creative = source.getEntity() instanceof net.minecraft.world.entity.player.Player player
                        && player.getAbilities().instabuild;
                this.dropAndDiscard(!creative);
            }
            return true;
        }

        private void dropAndDiscard(boolean drop) {
            String itemId = this.getColor().getName() + "_cushion";
            net.minecraft.world.item.Item item = Services.PLATFORM.getItem(new com.kingodogo.buildscape.util.CommonId("buildscape", itemId));
            if (drop && item != null && this.level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOENTITYDROPS)) {
                this.spawnAtLocation(new net.minecraft.world.item.ItemStack(item));
            }
            this.discard();
        }

        @Override
        public boolean isPickable() {
            return !this.isRemoved();
        }

        @Override
        public boolean isNoGravity() {
            return false;
        }

        @Override
        public net.minecraft.world.item.DyeColor getColor() {
            return net.minecraft.world.item.DyeColor.byId(this.entityData.get(COLOR));
        }

        @Override
        public BlockPos getSupportPos() {
            return this.supportPos;
        }

        @Override
        public net.minecraft.world.level.block.state.BlockState getRenderState() {
            String blockId = this.getColor().getName() + "_cushion";
            net.minecraft.world.level.block.Block block = Services.PLATFORM.getBlock(new com.kingodogo.buildscape.util.CommonId("buildscape", blockId));
            return block != null ? block.defaultBlockState() : net.minecraft.world.level.block.Blocks.WHITE_WOOL.defaultBlockState();
        }
    }

    public static class WanderingHomemakerEntityImpl extends WanderingTrader implements WanderingHomemakerEntity {
        private int despawnDelay = 48000;
        private boolean allTradesExhausted = false;

        public WanderingHomemakerEntityImpl(EntityType<? extends WanderingTrader> type, Level level) {
            super(type, level);
        }

        @SuppressWarnings("unchecked")
        public WanderingHomemakerEntityImpl(Level level) {
            this((EntityType<? extends WanderingTrader>) Services.PLATFORM.getWanderingHomemakerEntityType(), level);
        }

        public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
            return net.minecraft.world.entity.Mob.createMobAttributes()
                    .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.5D)
                    .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 20.0D)
                    .add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, 16.0D);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!this.level.isClientSide) {
                if (this.getTradingPlayer() == null) {
                    if (!this.allTradesExhausted) {
                        MerchantOffers offers = this.getOffers();
                        if (!offers.isEmpty() && offers.stream().allMatch(MerchantOffer::isOutOfStock)) {
                            this.allTradesExhausted = true;
                            int delayTicks = Math.max(20, com.kingodogo.buildscape.world.ModGameRules.getHomemakerDespawnDelayMinutes() * 1200);
                            this.despawnDelay = Math.min(this.despawnDelay, delayTicks);
                        }
                    }
                    if (--this.despawnDelay <= 0) {
                        this.discard();
                    }
                }
            }
        }

        @Override
        public void addAdditionalSaveData(CompoundTag compound) {
            super.addAdditionalSaveData(compound);
            compound.putInt("DespawnDelay", this.despawnDelay);
            compound.putBoolean("AllTradesExhausted", this.allTradesExhausted);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag compound) {
            super.readAdditionalSaveData(compound);
            if (compound.contains("DespawnDelay")) {
                this.despawnDelay = compound.getInt("DespawnDelay");
            }
            this.allTradesExhausted = compound.getBoolean("AllTradesExhausted");
        }

        @Override
        protected void updateTrades() {
            MerchantOffers offers = this.getOffers();
            offers.clear();

            List<MerchantOffer> list = WanderingHomemakerTrades.getStandardTrades();
            Collections.shuffle(list, new java.util.Random(this.random.nextLong()));
            for (int j = 0; j < Math.min(5, list.size()); j++) {
                offers.add(list.get(j));
            }

            if (this.random.nextInt(5000) == 0) {
                offers.add(Services.PLATFORM.createMerchantOffer(
                        new ItemStack(Items.DIAMOND, 12),
                        new ItemStack(Services.PLATFORM.getItem(new CommonId("buildscape", "ancient_ashen_scroll")), 1),
                        1, 1, 0.0f));
            }
        }
    }

    @Override
    public net.minecraft.client.gui.screens.Screen createConfigScreen(net.minecraft.client.gui.screens.Screen parent) {
        return com.kingodogo.buildscape.adapter.GuiProvider.createConfigScreen(parent);
    }

    @Override
    public net.minecraft.client.gui.components.Button createButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress) {
        return com.kingodogo.buildscape.adapter.GuiProvider.createButton(x, y, width, height, message, onPress);
    }

    @Override
    public net.minecraft.client.gui.components.Button createCustomButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress, com.kingodogo.buildscape.client.screen.widget.CustomButtonRenderer renderer) {
        return com.kingodogo.buildscape.adapter.GuiProvider.createCustomButton(x, y, width, height, message, onPress, renderer);
    }

    @Override
    public net.minecraft.client.gui.screens.Screen wrapScreen(net.minecraft.network.chat.Component title, net.minecraft.client.gui.screens.Screen parent, com.kingodogo.buildscape.client.screen.IScreenDelegate delegate) {
        return com.kingodogo.buildscape.adapter.GuiProvider.wrapScreen(title, parent, delegate);
    }

    @Override
    public void renderGuiItem(Object poseStackOrGraphics, net.minecraft.world.item.ItemStack stack, int x, int y) {
        com.kingodogo.buildscape.adapter.GuiProvider.renderGuiItem(poseStackOrGraphics, stack, x, y);
    }

    @Override
    public void renderScaledGuiItem(Object graphics, net.minecraft.world.item.ItemStack stack, int x, int y, float scale) {
        if (Math.abs(scale - 1.0f) < 0.001f) {
            renderGuiItem(graphics, stack, x, y);
            return;
        }
        com.mojang.blaze3d.vertex.PoseStack modelView = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.scale(scale, scale, 1.0f);
        com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        try {
            renderGuiItem(graphics, stack, x, y);
        } finally {
            modelView.popPose();
            com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        }
    }

    @Override
    public boolean hasVanillaRegistryEntry(String path) {
        ResourceLocation id = new ResourceLocation("minecraft", path);
        return Registry.BLOCK.containsKey(id) || Registry.ITEM.containsKey(id);
    }

    @Override
    public void renderHudScaledItem(Object graphics, net.minecraft.world.item.ItemStack stack, int x, int y, float scale) {
        if (Math.abs(scale - 1.0f) < 0.001f && !(graphics instanceof com.mojang.blaze3d.vertex.PoseStack)) {
            renderGuiItem(graphics, stack, x, y);
            return;
        }
        com.mojang.blaze3d.vertex.PoseStack modelView = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
        modelView.pushPose();
        if (graphics instanceof com.mojang.blaze3d.vertex.PoseStack pose) {
            modelView.mulPoseMatrix(pose.last().pose());
        }
        modelView.translate(x, y, 0);
        modelView.scale(scale, scale, 1.0f);
        com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        try {
            renderGuiItem(graphics, stack, 0, 0);
        } finally {
            modelView.popPose();
            com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        }
    }

    @Override
    public void renderGuiItemDecorations(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, net.minecraft.world.item.ItemStack stack, int x, int y) {
        com.kingodogo.buildscape.adapter.GuiProvider.renderGuiItemDecorations(poseStackOrGraphics, font, stack, x, y);
    }

    @Override
    public java.util.List<net.minecraft.network.chat.Component> getTooltipFromItem(net.minecraft.world.item.ItemStack stack) {
        return com.kingodogo.buildscape.adapter.GuiProvider.getTooltipFromItem(stack);
    }

    @Override
    public net.minecraft.client.gui.components.AbstractWidget wrapCustomWidget(int x, int y, int width, int height, net.minecraft.network.chat.Component message, com.kingodogo.buildscape.client.screen.widget.ICustomWidget customWidget) {
        return com.kingodogo.buildscape.adapter.GuiProvider.wrapCustomWidget(x, y, width, height, message, customWidget);
    }

    @Override
    public int getWaterColor(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return (level != null && pos != null) ? com.kingodogo.buildscape.adapter.client.ClientAccess.getWaterColor(level, pos) : 0x3F76E4;
    }

    @Override
    public net.minecraft.client.renderer.texture.TextureAtlasSprite getBlockAtlasSprite(CommonId id) {
        return com.kingodogo.buildscape.adapter.client.ClientAccess.getBlockAtlasSprite(id);
    }

    @Override
    public boolean isArmor(net.minecraft.world.item.ItemStack stack) {
        return stack != null && stack.getItem() instanceof net.minecraft.world.item.ArmorItem;
    }

    @Override
    public boolean isSwordLike(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        net.minecraft.world.item.Item item = stack.getItem();
        return item instanceof net.minecraft.world.item.SwordItem ||
                item instanceof net.minecraft.world.item.TridentItem ||
                item instanceof net.minecraft.world.item.ShovelItem;
    }

    @Override
    public boolean isAxeLike(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        net.minecraft.world.item.Item item = stack.getItem();
        return item instanceof net.minecraft.world.item.AxeItem ||
                item instanceof net.minecraft.world.item.PickaxeItem ||
                item instanceof net.minecraft.world.item.HoeItem;
    }

    @Override
    public void setupArmorStand(net.minecraft.world.entity.Entity entity) {
        if (entity instanceof net.minecraft.world.entity.decoration.ArmorStand stand) {
            net.minecraft.nbt.CompoundTag nbt = new net.minecraft.nbt.CompoundTag();
            nbt.putBoolean("ShowArms", true);
            nbt.putBoolean("Small", false);
            nbt.putBoolean("NoGravity", true);
            nbt.putBoolean("NoBasePlate", true);
            nbt.putBoolean("Invisible", true);
            try {
                stand.readAdditionalSaveData(nbt);
            } catch (Exception ignored) {
            }
            stand.setUUID(java.util.UUID.randomUUID());
            stand.noPhysics = true;
        }
    }

    @Override
    public void updateArmorStand(net.minecraft.world.entity.Entity entity, net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot, boolean isStandItem) {
        if (!(entity instanceof net.minecraft.world.entity.decoration.ArmorStand armorStand)) return;
        for (net.minecraft.world.entity.EquipmentSlot s : net.minecraft.world.entity.EquipmentSlot.values()) {
            armorStand.setItemSlot(s, net.minecraft.world.item.ItemStack.EMPTY);
        }
        net.minecraft.nbt.CompoundTag nbt = new net.minecraft.nbt.CompoundTag();
        if (isStandItem) {
            nbt.putBoolean("Invisible", false);
            nbt.putBoolean("NoBasePlate", false);
        } else {
            nbt.putBoolean("Invisible", true);
            nbt.putBoolean("NoBasePlate", true);
            if (slot != null && !stack.isEmpty()) {
                armorStand.setItemSlot(slot, stack.copy());
            } else if (isElytra(stack)) {
                armorStand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, stack.copy());
            }
        }
        try {
            armorStand.readAdditionalSaveData(nbt);
        } catch (Exception ignored) {
        }
    }

    // Pillar and shelf display entities and item models (client-only code lives in ClientPillarEntities).
    @Override
    public net.minecraft.world.entity.Entity createArmorStandEntity(net.minecraft.world.level.Level level, double x, double y, double z) {
        return com.kingodogo.buildscape.adapter.client.ClientPillarEntities.createArmorStand(level, x, y, z);
    }

    @Override
    public Object getItemModel(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level, int seed) {
        return com.kingodogo.buildscape.adapter.client.ClientPillarEntities.getItemModel(stack, level, seed);
    }

    @Override
    public boolean isGui3dModel(Object model) {
        return com.kingodogo.buildscape.adapter.client.ClientPillarEntities.isGui3dModel(model);
    }

    @Override
    public net.minecraft.world.entity.Entity createMobPillarEntity(net.minecraft.world.item.ItemStack egg, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Object state) {
        return com.kingodogo.buildscape.adapter.client.ClientPillarEntities.createMob(egg, level, pos, state);
    }

    @Override
    public void applyMobState(net.minecraft.world.entity.Entity entity, Object state) {
        com.kingodogo.buildscape.adapter.client.ClientPillarEntities.applyMobState(entity, state);
    }

    @Override
    public void setSawTemplateModelData(net.minecraft.world.item.ItemStack stack, com.kingodogo.buildscape.block.StringLightShape shape) {
        setSawTemplateModelDataId(stack, (shape == null || shape == com.kingodogo.buildscape.block.StringLightShape.DEFAULT) ? null : shape.getId());
    }

    @Override
    public void setSawTemplateModelDataId(net.minecraft.world.item.ItemStack stack, String templateId) {
        if (stack == null || stack.isEmpty()) return;
        if (templateId == null || templateId.isEmpty()) {
            net.minecraft.nbt.CompoundTag tag = stack.getTag();
            if (tag != null) tag.remove("CustomModelData");
        } else {
            int idx = switch (templateId) {
                case "cube" -> 1;
                case "tiny_cube" -> 2;
                case "pointed" -> 3;
                case "medium_pointed" -> 4;
                case "tiny_pointed" -> 5;
                case "classic_star" -> 6;
                case "star_no_base" -> 7;
                default -> 0;
            };
            if (idx > 0) stack.getOrCreateTag().putInt("CustomModelData", idx);
        }
    }

    @Override
    public net.minecraft.world.item.ItemStack createStringLightPreviewStack(net.minecraft.world.level.block.state.BlockState state, com.kingodogo.buildscape.block.StringLightShape shape) {
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(state.getBlock());
        boolean lit = state.hasProperty(com.kingodogo.buildscape.block.StringLightBlock.LIT)
                && state.getValue(com.kingodogo.buildscape.block.StringLightBlock.LIT);
        int shapeIdx = switch (shape) {
            case DEFAULT -> 1;
            case CUBE -> 2;
            case TINY_CUBE -> 3;
            case POINTED -> 4;
            case MEDIUM_POINTED -> 5;
            case TINY_POINTED -> 6;
        };
        stack.getOrCreateTag().putInt("CustomModelData", lit ? shapeIdx + 6 : shapeIdx);
        return stack;
    }

    @Override
    public net.minecraft.world.item.ItemStack createStringLightDropStack(net.minecraft.world.level.block.state.BlockState state) {
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(state.getBlock());
        com.kingodogo.buildscape.block.StringLightShape shape = state.hasProperty(com.kingodogo.buildscape.block.StringLightBlock.SHAPE)
                ? state.getValue(com.kingodogo.buildscape.block.StringLightBlock.SHAPE)
                : com.kingodogo.buildscape.block.StringLightShape.DEFAULT;
        if (shape != com.kingodogo.buildscape.block.StringLightShape.DEFAULT) {
            net.minecraft.nbt.CompoundTag tag = stack.getOrCreateTag();
            net.minecraft.nbt.CompoundTag bsTag = new net.minecraft.nbt.CompoundTag();
            bsTag.putString("shape", shape.getId());
            tag.put("BlockStateTag", bsTag);
            int shapeIdx = switch (shape) {
                case DEFAULT -> 1;
                case CUBE -> 2;
                case TINY_CUBE -> 3;
                case POINTED -> 4;
                case MEDIUM_POINTED -> 5;
                case TINY_POINTED -> 6;
            };
            tag.putInt("CustomModelData", shapeIdx);
        }
        return stack;
    }

    @Override
    public com.kingodogo.buildscape.block.StringLightShape getStringLightItemShape(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return null;
        net.minecraft.nbt.CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("BlockStateTag", 10)) {
            String raw = tag.getCompound("BlockStateTag").getString("shape");
            return com.kingodogo.buildscape.block.StringLightShape.fromId(raw);
        }
        return null;
    }

    @Override
    public com.kingodogo.buildscape.block.StarShape getStarItemShape(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return null;
        net.minecraft.nbt.CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("BlockStateTag", 10)) {
            return com.kingodogo.buildscape.block.StarShape.fromId(tag.getCompound("BlockStateTag").getString("shape"));
        }
        return null;
    }

    @Override
    public void setStarItemShape(net.minecraft.world.item.ItemStack stack, com.kingodogo.buildscape.block.StarShape shape) {
        if (stack == null || stack.isEmpty() || shape == null) return;
        if (shape == com.kingodogo.buildscape.block.StarShape.CLASSIC) {
            if (!stack.hasTag()) return;
            net.minecraft.nbt.CompoundTag tag = stack.getTag();
            if (tag != null && tag.contains("BlockStateTag", 10)) {
                net.minecraft.nbt.CompoundTag bsTag = tag.getCompound("BlockStateTag");
                bsTag.remove("shape");
                if (bsTag.isEmpty()) {
                    tag.remove("BlockStateTag");
                }
                if (tag.isEmpty()) {
                    stack.setTag(null);
                }
            }
            return;
        }
        net.minecraft.nbt.CompoundTag tag = stack.getOrCreateTag();
        net.minecraft.nbt.CompoundTag bsTag = tag.getCompound("BlockStateTag");
        bsTag.putString("shape", shape.getSerializedName());
        tag.put("BlockStateTag", bsTag);
    }

    @Override
    public net.minecraft.world.item.BlockItem createStringLightBlockItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties) {
        return new net.minecraft.world.item.BlockItem(block, properties) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level, java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                com.kingodogo.buildscape.block.StringLightBlock.appendShapeTooltip(stack, tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

    @Override
    public net.minecraft.world.item.BlockItem createStarBlockItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties) {
        return new net.minecraft.world.item.BlockItem(block, properties) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level, java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                com.kingodogo.buildscape.block.StarBlock.appendShapeTooltip(stack, tooltip::add);
                super.appendHoverText(stack, level, tooltip, flag);
            }
        };
    }

}
