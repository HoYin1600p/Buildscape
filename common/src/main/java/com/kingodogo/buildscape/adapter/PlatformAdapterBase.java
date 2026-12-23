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
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.kingodogo.buildscape.platform.IPlatformAdapter;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import com.kingodogo.buildscape.block.CustomSoundType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import com.mojang.serialization.MapCodec;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
public abstract class PlatformAdapterBase implements IPlatformAdapter, com.kingodogo.buildscape.world.GameRuleAccess {
    @Override
    public <T extends net.minecraft.world.inventory.AbstractContainerMenu> net.minecraft.world.inventory.MenuType<T>
    createMenuType(com.kingodogo.buildscape.menu.MenuTypeBridge.MenuFactory<T> factory) {
        return LegacyMenuTypes.create(factory);
    }

    // Preserve this cluster's existing feature-flag constructor behavior.
    private static final class LegacyMenuTypes {
        private static final java.lang.reflect.Constructor<?> CONSTRUCTOR;
        private static final Class<?> SUPPLIER_CLASS;
        private static final Object FEATURE_FLAGS;
    
        static {
            try {
                Class<?> supplierClass = null;
                for (Class<?> inner : net.minecraft.world.inventory.MenuType.class.getDeclaredClasses()) {
                    if (inner.getSimpleName().equals("MenuSupplier")) {
                        supplierClass = inner;
                        break;
                    }
                }
                SUPPLIER_CLASS = supplierClass;
    
                java.lang.reflect.Constructor<?> ctor = null;
                Object flags = null;
                try {
                    Class<?> flagsClass = Class.forName("net.minecraft.world.flag.FeatureFlagSet");
                    Class<?> featuresClass = Class.forName("net.minecraft.world.flag.FeatureFlags");
                    java.lang.reflect.Field vanillaSetField = featuresClass.getField("VANILLA_SET");
                    flags = vanillaSetField.get(null);
                    ctor = net.minecraft.world.inventory.MenuType.class.getDeclaredConstructor(SUPPLIER_CLASS, flagsClass);
                } catch (ClassNotFoundException ignored) {
                    ctor = net.minecraft.world.inventory.MenuType.class.getDeclaredConstructor(SUPPLIER_CLASS);
                }
                CONSTRUCTOR = ctor;
                CONSTRUCTOR.setAccessible(true);
                FEATURE_FLAGS = flags;
            } catch (Exception e) {
                throw new RuntimeException("Failed to access MenuType constructor", e);
            }
        }
        @SuppressWarnings("unchecked")
        public static <T extends net.minecraft.world.inventory.AbstractContainerMenu> net.minecraft.world.inventory.MenuType<T> create(com.kingodogo.buildscape.menu.MenuTypeBridge.MenuFactory<T> factory) {
            try {
                Object supplierProxy = java.lang.reflect.Proxy.newProxyInstance(
                        net.minecraft.world.inventory.MenuType.class.getClassLoader(),
                        new Class<?>[]{SUPPLIER_CLASS},
                        (proxy, method, args) -> {
                            if ("create".equals(method.getName())) {
                                return factory.create((Integer) args[0], (net.minecraft.world.entity.player.Inventory) args[1]);
                            }
                            return null;
                        });
                if (FEATURE_FLAGS != null) {
                    return (net.minecraft.world.inventory.MenuType<T>) CONSTRUCTOR.newInstance(supplierProxy, FEATURE_FLAGS);
                } else {
                    return (net.minecraft.world.inventory.MenuType<T>) CONSTRUCTOR.newInstance(supplierProxy);
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to create MenuType", e);
            }
        }
    }

    @Override
    public void dropPlayerItem(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, boolean randomThrow) {
        player.drop(stack, randomThrow, net.minecraft.util.Prediction.SERVER_ONLY);
    }
    @Override
    public void swingPlayerHand(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        player.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
    }
    @Override
    public void resetSwingAnimation(net.minecraft.world.entity.LivingEntity entity) {
        SwingAnimationAccess.reset(entity);
    }
    @Override
    public boolean isEnderman(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.monster.Enderman;
    }
    @Override
    public boolean isLargeFireball(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
    }
    private static final class SwingAnimationAccess {
        private static final java.lang.reflect.Field STATE = field(LivingEntity.class, "swingState");
        private static final java.lang.reflect.Field TICKS = field(LivingEntity.SwingState.class, "ticks");
        private static final java.lang.reflect.Field ANIMATION = field(LivingEntity.SwingState.class, "animation");
        private static final java.lang.reflect.Field OLD_ANIMATION = field(LivingEntity.SwingState.class, "oldAnimation");

        private static java.lang.reflect.Field field(Class<?> type, String name) {
            try {
                java.lang.reflect.Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Unable to access the display entity swing state", exception);
            }
        }

        static void reset(LivingEntity entity) {
            try {
                Object state = STATE.get(entity);
                // Like the older swingTime/attackAnim reset, retain the current swing.
                TICKS.setInt(state, 0);
                ANIMATION.setFloat(state, 0.0F);
                OLD_ANIMATION.setFloat(state, 0.0F);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Unable to reset the display entity swing animation", exception);
            }
        }
    }
    @Override public boolean isReplaceable(net.minecraft.world.level.block.state.BlockState state) { return state.canBeReplaced(); }
    @Override public Boolean writeSolvedToShulker(net.minecraft.world.item.ItemStack shulker, List<net.minecraft.world.item.ItemStack> solved) {
        net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> shulkerItems = net.minecraft.core.NonNullList.withSize(27, net.minecraft.world.item.ItemStack.EMPTY);
        net.minecraft.world.item.component.ItemContainerContents contents = shulker.get(net.minecraft.core.component.DataComponents.CONTAINER);
        if (contents != null) contents.copyInto(shulkerItems);

        var blockEntityData = shulker.get(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA);
        net.minecraft.nbt.CompoundTag blockEntityTag = blockEntityData != null ? blockEntityData.copyTagWithoutId() : new net.minecraft.nbt.CompoundTag();
        // CUSTOM_DATA is only read to migrate shulkers that stored their filters there.
        List<String> savedFilters = getTagStringList(blockEntityTag.contains("GhostFilters")
                ? blockEntityTag : getCustomData(shulker, false), "GhostFilters");
        List<String> filters = new java.util.ArrayList<>(27);
        boolean removedGhost = false;
        for (int i = 0; i < 27; i++) {
            filters.add(i < savedFilters.size() ? savedFilters.get(i) : "");
            net.minecraft.world.item.ItemStack item = shulkerItems.get(i);
            if (!item.isEmpty() && item.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA) && item.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getBooleanOr("ghost", false)) {
                CommonId id = getItemId(item.getItem());
                if (filters.get(i).isEmpty() && id != null) filters.set(i, id.toString());
                shulkerItems.set(i, net.minecraft.world.item.ItemStack.EMPTY);
                removedGhost = true;
            }
        }

        int targetRow = -1;
        for (int row = 0; row < 3; row++) {
            boolean rowCanFit = true;
            boolean rowHasAnyConflict = false;
            for (int col = 0; col < 9; col++) {
                int slot = row * 9 + col;
                boolean slotOccupied = !shulkerItems.get(slot).isEmpty() || !filters.get(slot).isEmpty();
                if (slotOccupied) rowHasAnyConflict = true;
                if (!solved.get(col).isEmpty() && slotOccupied) {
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
            net.minecraft.world.item.ItemStack solvedStack = solved.get(i);
            if (!solvedStack.isEmpty()) {
                CommonId itemId = getItemId(solvedStack.getItem());
                if (itemId != null) {
                    filters.set(targetRow * 9 + i, itemId.toString());
                    wroteAnyFilter = true;
                }
            }
        }
        if (!wroteAnyFilter) return false;

        if (removedGhost) shulker.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(shulkerItems));
        putTagStringList(blockEntityTag, "GhostFilters", filters);
        net.minecraft.world.level.block.entity.BlockEntityType<?> type = blockEntityData != null ? blockEntityData.type()
                : net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("shulker_box"));
        shulker.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(type, blockEntityTag));
        updateCustomData(shulker, root -> root.remove("GhostFilters"));
        return true;
    }
    @Override public boolean isSolidMaterial(net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) { return state.isSolid(); }
    @Override public boolean isGlassBlock(net.minecraft.world.level.block.Block block) { return block == net.minecraft.world.level.block.Blocks.GLASS || block instanceof net.minecraft.world.level.block.StainedGlassBlock || block instanceof net.minecraft.world.level.block.TintedGlassBlock; }
    @Override
    public net.minecraft.world.level.block.RenderShape getEntityBlockRenderShape() { return net.minecraft.world.level.block.RenderShape.INVISIBLE; }
    @Override public int getClientParticleSetting() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getClientParticleSetting(); }

    @Override public Player getClientPlayer() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getClientPlayer(); }

    @Override public boolean hasShiftDown() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.hasShiftDown(); }

    @Override public boolean hasControlDown() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.hasControlDown(); }
    @Override public String getClipboardText() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getClipboardText(); }



    @Override public boolean widgetMouseClicked(net.minecraft.client.gui.components.AbstractWidget widget, double mouseX, double mouseY, int button) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.widgetMouseClicked(widget, mouseX, mouseY, button); }

    @Override public boolean widgetKeyPressed(net.minecraft.client.gui.components.AbstractWidget widget, int keyCode, int scanCode, int modifiers) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.widgetKeyPressed(widget, keyCode, scanCode, modifiers); }

    @Override public boolean widgetCharTyped(net.minecraft.client.gui.components.AbstractWidget widget, char codePoint, int modifiers) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.widgetCharTyped(widget, codePoint, modifiers); }

    @Override public void setEditBoxFilter(net.minecraft.client.gui.components.EditBox editBox, java.util.function.Predicate<String> filter) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.setEditBoxFilter(editBox, filter); }

    @Override public void enableScissor(Object graphics, int x, int y, int width, int height) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.enableScissor(graphics, x, y, width, height); }

    @Override public void disableScissor(Object graphics) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.disableScissor(graphics); }

    @Override public CommonId registerDynamicTexture(String name, com.kingodogo.buildscape.adapter.client.DynamicTextureCompat texture) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.registerDynamicTexture(name, texture); }
    @Override public CommonId registerExternalTexture(String name, java.io.InputStream stream) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.registerExternalTexture(name, stream); }

    @Override public com.kingodogo.buildscape.adapter.client.DynamicTextureCompat createDynamicTexture(String name, int width, int height, boolean clear) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.createDynamicTexture(name, width, height, clear); }

    @Override
    @SuppressWarnings("unchecked")
    public boolean getGameRuleBoolean(net.minecraft.world.level.Level level, Object ruleKey, boolean fallback) {
        if (level instanceof ServerLevel serverLevel
                && ruleKey instanceof net.minecraft.world.level.gamerules.GameRule<?> rule
                && rule.valueClass() == Boolean.class) {
            return serverLevel.getServer().getGameRules().get((net.minecraft.world.level.gamerules.GameRule<Boolean>) rule);
        }
        return fallback;
    }

    @Override
    public Object registerBooleanRule(com.kingodogo.buildscape.world.ModGameRules.Definition definition) {
        net.minecraft.world.level.gamerules.GameRule<Boolean> rule = new net.minecraft.world.level.gamerules.GameRule<>(
                net.minecraft.world.level.gamerules.GameRuleCategory.MISC,
                net.minecraft.world.level.gamerules.GameRuleType.BOOL,
                net.minecraft.commands.arguments.BooleanArgument.INSTANCE,
                net.minecraft.world.level.gamerules.GameRuleTypeVisitor::visitBoolean,
                com.mojang.serialization.Codec.BOOL, value -> value ? 1 : 0,
                definition.defaultValue(), net.minecraft.world.flag.FeatureFlagSet.of());
        Services.PLATFORM.wrapRegistryAction(() -> safeRegister(BuiltInRegistries.GAME_RULE,
                Identifier.fromNamespaceAndPath("buildscape", definition.registryPath()), rule));
        return rule;
    }

    @Override
    public Level currentServerRuleLevel() {
        net.minecraft.server.MinecraftServer server = PacketFactory.getServer();
        return server != null && server.isSameThread() ? server.overworld() : null;
    }

    @Override public Iterable<net.minecraft.world.item.ItemStack> getInventoryItems(net.minecraft.world.entity.player.Inventory inventory) { return inventory.getNonEquipmentItems(); }
    @Override public boolean hasPlayerPermissions(net.minecraft.world.entity.player.Player player, int level) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.hasPlayerPermissions(player, level); }
    @Override public void openScreen(net.minecraft.client.gui.screens.Screen screen) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.openScreen(screen); }
    @Override public void openUri(java.net.URI uri) { com.mojang.blaze3d.Blaze3D.openUri(uri); }
    @Override public void setNativeImagePixel(com.mojang.blaze3d.platform.NativeImage image, int x, int y, int abgr) { image.setPixelABGR(x, y, abgr); }
    @Override public void beginGuiOverlayRender() { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.beginGuiOverlayRender(); }
    @Override public void endGuiOverlayRender() { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.endGuiOverlayRender(); }
    @Override public void resetShaderColor() { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.resetShaderColor(); }
    @Override public void renderScreen(net.minecraft.client.gui.screens.Screen screen, Object graphics, int mouseX, int mouseY, float partialTick) {
        com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderScreen(screen, graphics, mouseX, mouseY, partialTick);
    }
    @Override public void renderPillarMarkers(com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.Camera camera) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderPillarMarkers(poseStack, camera); }
    @Override public float getWalkDistance(net.minecraft.world.entity.player.Player player) { return player.walkAnimation.position(); }
    @Override public boolean isWalkAnimationMoving(net.minecraft.world.entity.player.Player player) { return player.walkAnimation.isMoving(); }
    @Override public net.minecraft.network.chat.Component parseComponentJson(String json) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.parseComponentJson(json); }
    @Override public net.minecraft.client.KeyMapping createKeyMapping(String translationKey, int keyCode, String categoryTranslationKey) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.createKeyMapping(translationKey, keyCode, categoryTranslationKey); }
    @Override public boolean hasCurrentUser() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.hasCurrentUser(); }

    @Override public String getCurrentUserUuid() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getCurrentUserUuid(); }

    @Override
    public Block getBlock(CommonId id) {
        if (id == null) return null;
        Identifier rl = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath());
        if (!BuiltInRegistries.BLOCK.containsKey(rl)) {
            Block replaced = removedBlockReplacement(id);
            if (replaced != null) return replaced;
        }
        return BuiltInRegistries.BLOCK.getValue(rl);
    }

    private static java.util.Map<String, String> blockReplacements;

    private static synchronized Block removedBlockReplacement(CommonId id) {
        if (blockReplacements == null) {
            var map = new java.util.HashMap<String, String>();
            for (var alias : com.kingodogo.buildscape.registry.VanillaReplacementAliases.forCluster("minecraft264")) {
                if (alias.block()) map.put(alias.source(), alias.target());
            }
            blockReplacements = map;
        }
        String target = blockReplacements.get(id.toString());
        if (target == null) {
            String counterpart = switch (id.getNamespace()) {
                case "buildscape" -> "minecraft";
                case "minecraft" -> "buildscape";
                default -> null;
            };
            if (counterpart == null) return null;
            target = counterpart + ":" + id.getPath();
        }
        Identifier replacement = Identifier.parse(target);
        return BuiltInRegistries.BLOCK.containsKey(replacement) ? BuiltInRegistries.BLOCK.getValue(replacement) : null;
    }

    @Override
    public CommonId getBlockId(Block block) {
        if (block == null) return null;
        Identifier rl = BuiltInRegistries.BLOCK.getKey(block);
        return rl != null ? new CommonId(rl.getNamespace(), rl.getPath()) : null;
    }

    @Override
    public Item getItem(CommonId id) {
        if (id == null) return null;
        Identifier rl = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath());
        if (!BuiltInRegistries.ITEM.containsKey(rl)) {
            // Ids removed in favour of vanilla (26.3+) still appear in the shared recipe packs: resolve them
            // through the replacement alias, then to the same path in the other namespace, as 1.20/1.21 do.
            Item replaced = removedItemReplacement(id);
            if (replaced != null) return replaced;
        }
        return BuiltInRegistries.ITEM.getValue(rl);
    }

    private static java.util.Map<String, String> itemReplacements;

    private static synchronized Item removedItemReplacement(CommonId id) {
        if (itemReplacements == null) {
            var map = new java.util.HashMap<String, String>();
            for (var alias : com.kingodogo.buildscape.registry.VanillaReplacementAliases.forCluster("minecraft264")) {
                if (alias.item()) map.put(alias.source(), alias.target());
            }
            itemReplacements = map;
        }
        String target = itemReplacements.get(id.toString());
        if (target == null) {
            String counterpart = switch (id.getNamespace()) {
                case "buildscape" -> "minecraft";
                case "minecraft" -> "buildscape";
                default -> null;
            };
            if (counterpart == null) return null;
            target = counterpart + ":" + id.getPath();
        }
        Identifier replacement = Identifier.parse(target);
        return BuiltInRegistries.ITEM.containsKey(replacement) ? BuiltInRegistries.ITEM.getValue(replacement) : null;
    }

    @Override
    public CommonId getItemId(Item item) {
        if (item == null) return null;
        Identifier rl = BuiltInRegistries.ITEM.getKey(item);
        return rl != null ? new CommonId(rl.getNamespace(), rl.getPath()) : null;
    }

    @Override
    public Item.Properties prepareItemProperties(CommonId id, Item.Properties properties) {
        return itemProperties(id, properties);
    }

    @Override
    public Item.Properties prepareBlockItemProperties(CommonId id, Item.Properties properties) {
        return itemProperties(id, properties).useBlockDescriptionPrefix();
    }

    /** Gives the properties their registry id; 26.x derives the description key (item.* or block.*) from it. */
    public static Item.Properties itemProperties(CommonId id, Item.Properties properties) {
        properties.setId(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.ITEM,
                Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath())));
        if (com.kingodogo.buildscape.BuildscapeCommon.MOD_ID.equals(id.getNamespace())) {
            var compostLayers = COMPOSTABLE_LAYERS.get(id.getPath());
            if (compostLayers != null) {
                properties.compostable(compostLayers);
            }
        }
        return properties;
    }

    @Override
    public int getItemRawId(Item item) {
        return item != null ? BuiltInRegistries.ITEM.getId(item) : -1;
    }

    @Override
    public Item getItemByRawId(int rawId) {
        return BuiltInRegistries.ITEM.byId(rawId);
    }

    @Override
    public Fluid getFluid(CommonId id) {
        if (id == null) return null;
        if ("buildscape".equals(id.getNamespace())) {
            if ("experience_still".equals(id.getPath())) return com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.still();
            if ("experience_flowing".equals(id.getPath())) return com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.flowing();
        }
        Identifier rl = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath());
        return BuiltInRegistries.FLUID.getValue(rl);
    }

    @Override
    public CommonId getFluidId(Fluid fluid) {
        if (fluid == null) return null;
        if (fluid == com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.still()) return new CommonId("buildscape", "experience_still");
        if (fluid == com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.flowing()) return new CommonId("buildscape", "experience_flowing");
        Identifier rl = BuiltInRegistries.FLUID.getKey(fluid);
        return rl != null ? new CommonId(rl.getNamespace(), rl.getPath()) : null;
    }

    @Override
    public Fluid getBucketFluid(Item item) {
        if (item instanceof net.minecraft.world.item.BucketItem bi) {
            return bi.getContent();
        }
        return Fluids.EMPTY;
    }

    @Override
    public Block getFlowerPotPlant(net.minecraft.world.level.block.FlowerPotBlock pot) {
        return pot.getPotted();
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
        return festive
                ? new FestiveWanderingHomemakerEntityImpl((EntityType<? extends WanderingTrader>) getFestiveWanderingHomemakerEntityType(), level)
                : new WanderingHomemakerEntityImpl((EntityType<? extends WanderingTrader>) getWanderingHomemakerEntityType(), level);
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

    private static ResourceKey<EntityType<?>> entityKey(String path) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("buildscape", path));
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
                    .sized(0.98F, 0.98F).clientTrackingRange(10).updateInterval(20).build(entityKey("falling_icicle"));
        }
        return fallingIcicleType;
    }

    @Override
    public EntityType<?> getFestiveStockingEntityType() {
        if (festiveStockingType == null) {
            festiveStockingType = EntityType.Builder.<FestiveStockingEntityImpl>of(FestiveStockingEntityImpl::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(20).build(entityKey("festive_stocking"));
        }
        return festiveStockingType;
    }


    @Override
    public EntityType<?> getColoredItemFrameEntityType() {
        if (coloredItemFrameType == null) {
            coloredItemFrameType = EntityType.Builder.<ColoredItemFrameEntityImpl>of(ColoredItemFrameEntityImpl::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(20).build(entityKey("colored_item_frame"));
        }
        return coloredItemFrameType;
    }

    @Override
    public EntityType<?> getSeatEntityType() {
        if (seatType == null) {
            seatType = EntityType.Builder.<SeatEntityImpl>of(SeatEntityImpl::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(10).updateInterval(20).build(entityKey("seat"));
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
                    .sized(1.0F, 0.1875F).clientTrackingRange(10).updateInterval(20).build(entityKey("cushion"));
        }
        return cushionType;
    }

    @Override
    public EntityType<?> getPoplarBoatEntityType() {
        if (poplarBoatType == null) {
            poplarBoatType = EntityType.Builder.<PoplarBoatEntityImpl>of(PoplarBoatEntityImpl::new, MobCategory.MISC)
                    .sized(1.375F, 0.5625F).clientTrackingRange(10).updateInterval(3).build(entityKey("poplar_boat"));
        }
        return poplarBoatType;
    }

    @Override
    public Item createHomemakerSpawnEggItem(Item.Properties properties, boolean festive) {
        EntityType<?> type = festive ? getFestiveWanderingHomemakerEntityType() : getWanderingHomemakerEntityType();
        return new net.minecraft.world.item.SpawnEggItem(
                properties.spawns(type).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.SPAWN_EGG)) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, display, tooltip, flag);
                tooltip.accept(Component.translatable("tooltip.buildscape." + (festive
                        ? "festive_wandering_homemaker_spawn_egg" : "wandering_homemaker_spawn_egg") + ".spawn_info"));
                long remaining = com.kingodogo.buildscape.client.HomemakerCooldownTracker.cooldownEndTime - System.currentTimeMillis();
                if (remaining > 0) {
                    long seconds = remaining / 1000;
                    tooltip.accept(Component.translatable("tooltip.buildscape.wandering_homemaker_spawn_egg.cooldown_active",
                            seconds / 60, seconds % 60).withStyle(net.minecraft.ChatFormatting.RED));
                } else {
                    tooltip.accept(Component.translatable("tooltip.buildscape.wandering_homemaker_spawn_egg.cooldown_ready")
                            .withStyle(net.minecraft.ChatFormatting.GREEN));
                }
            }
        };
    }

    @Override
    public EntityType<?> getWanderingHomemakerEntityType() {
        if (wanderingHomemakerType == null) {
            wanderingHomemakerType = EntityType.Builder.<WanderingHomemakerEntityImpl>of(WanderingHomemakerEntityImpl::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).updateInterval(3).build(entityKey("wandering_homemaker"));
        }
        return wanderingHomemakerType;
    }

    @Override
    public EntityType<?> getFestiveWanderingHomemakerEntityType() {
        if (festiveWanderingHomemakerType == null) {
            festiveWanderingHomemakerType = EntityType.Builder.<FestiveWanderingHomemakerEntityImpl>of(FestiveWanderingHomemakerEntityImpl::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).updateInterval(3).build(entityKey("festive_wandering_homemaker"));
        }
        return festiveWanderingHomemakerType;
    }

    @Override
    public boolean areItemComponentsBound(Item item) {
        return item != null && item.builtInRegistryHolder().areComponentsBound();
    }

    @Override
    public Level getEntityLevel(Entity entity) {
        return entity == null ? null : entity.level();
    }

    @Override
    public Iterable<Item> getAllItems() {
        return BuiltInRegistries.ITEM;
    }

    @Override
    public java.util.Collection<String> getAllItemTagIds() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getTags()
                .forEach(entry -> ids.add(entry.key().location().toString()));
        return ids;
    }

    @Override
    public net.minecraft.resources.ResourceKey<Registry<Item>> getItemRegistryKey() {
        return net.minecraft.core.registries.Registries.ITEM;
    }

    public static <V, T extends V> T safeRegister(Registry<V> registry, Identifier id, T value) {
        com.kingodogo.buildscape.platform.Services.PLATFORM.register(registry,
                new CommonId(id.getNamespace(), id.getPath()), value);
        return value;
    }

    @Override
    public void wrapRegistryAction(Runnable action) {
        action.run();
    }

    @Override
    public <V> void register(Registry<V> registry, CommonId id, V value) {
        Registry.register(registry, Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath()), value);
    }

    @Override
    public net.minecraft.stats.Stat<?> registerCustomStat(String registryName, CommonId statId) {
        Identifier value = Identifier.fromNamespaceAndPath(statId.getNamespace(), statId.getPath());
        Services.PLATFORM.wrapRegistryAction(() -> {
            if (!BuiltInRegistries.CUSTOM_STAT.containsKey(value)) {
                safeRegister(BuiltInRegistries.CUSTOM_STAT, value, value);
            }
        });
        Identifier registered = BuiltInRegistries.CUSTOM_STAT.getValue(value);
        if (registered == null) throw new IllegalStateException("Custom stat registration did not complete: " + value);
        return net.minecraft.stats.Stats.CUSTOM.get(registered, net.minecraft.stats.StatFormatter.DEFAULT);
    }

    @Override
    public void registerParticleType(CommonId id, net.minecraft.core.particles.ParticleType<?> type) {
        Identifier rl = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath());
        safeRegister(BuiltInRegistries.PARTICLE_TYPE, rl, type);
    }

    @Override
    public void registerParticleProviders() {
        if (!isClient()) return;
        com.kingodogo.buildscape.adapter.ParticleFactory.registerProviders();
    }

    @Override
    public void registerCopperFireFlameParticle() {
        registerParticleProviders();
    }

    @Override
    public void rotateX(com.mojang.blaze3d.vertex.PoseStack poseStack, float degrees) {
        poseStack.rotate(com.mojang.math.Axis.XP.rotationDegrees(degrees));
    }

    @Override
    public void rotateY(com.mojang.blaze3d.vertex.PoseStack poseStack, float degrees) {
        poseStack.rotate(com.mojang.math.Axis.YP.rotationDegrees(degrees));
    }

    @Override
    public void rotateZ(com.mojang.blaze3d.vertex.PoseStack poseStack, float degrees) {
        poseStack.rotate(com.mojang.math.Axis.ZP.rotationDegrees(degrees));
    }

    @Override public void fill(Object poseStackOrGraphics, int minX, int minY, int maxX, int maxY, int color) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.fill(poseStackOrGraphics, minX, minY, maxX, maxY, color); }

    @Override public void drawShadow(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, String text, int x, int y, int color) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.drawShadow(poseStackOrGraphics, font, text, x, y, color); }

    @Override public void draw(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, String text, float x, float y, int color) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.draw(poseStackOrGraphics, font, text, x, y, color); }

    @Override public void drawCenteredString(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, net.minecraft.network.chat.Component component, int x, int y, int color) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.drawCenteredString(poseStackOrGraphics, font, component, x, y, color); }

    @Override public void drawCenteredString(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, String text, int x, int y, int color) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.drawCenteredString(poseStackOrGraphics, font, text, x, y, color); }

    @Override
    public void bindTexture(CommonId id) {
    }

    @Override public void blit(Object poseStackOrGraphics, CommonId texture, int x, int y, float u, float v, int width, int height, int sheetW, int sheetH) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.blit(poseStackOrGraphics, texture, x, y, u, v, width, height, sheetW, sheetH); }

    @Override public void blit(Object poseStackOrGraphics, CommonId texture, int x, int y, int width, int height, float u, float v, int uWidth, int vHeight, int sheetW, int sheetH) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.blit(poseStackOrGraphics, texture, x, y, width, height, u, v, uWidth, vHeight, sheetW, sheetH); }
    @Override public void blitTinted(Object graphics, CommonId texture, int x, int y, int width, int height, int textureWidth, int textureHeight, int color) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.blitTinted(graphics, texture, x, y, width, height, textureWidth, textureHeight, color); }

    @Override public void renderComponentTooltip(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, java.util.List<net.minecraft.network.chat.Component> components, int mouseX, int mouseY) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderComponentTooltip(poseStackOrGraphics, font, components, mouseX, mouseY); }

    @Override
    public void registerWorldGen() {
        wrapRegistryAction(WorldGenFactory::register);
    }

    @Override
    public net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider createRandomStateProvider(List<BlockState> states) {
        return WorldGenFactory.createRandomStateProvider(states);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider createSimpleStateProvider(BlockState state) {
        return net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.of(state);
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
    public net.minecraft.world.level.levelgen.feature.TreeFeature createTreeConfiguration(
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider trunkProvider,
            net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer trunkPlacer,
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider foliageProvider,
            net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer foliagePlacer,
            net.minecraft.world.level.levelgen.feature.featuresize.FeatureSize featureSize,
            List<net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator> decorators,
            boolean ignoreVines
    ) {
        net.minecraft.world.level.levelgen.feature.TreeFeature.Builder builder =
                new net.minecraft.world.level.levelgen.feature.TreeFeature.Builder(
                        trunkProvider, trunkPlacer, foliageProvider, foliagePlacer, featureSize,
                        net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.holderOf(net.minecraft.world.level.block.Blocks.DIRT));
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
        net.minecraft.util.random.WeightedList.Builder<BlockState> builder = net.minecraft.util.random.WeightedList.builder();
        for (int i = 0; i < states.size(); i++) {
            builder.add(states.get(i), weights.get(i));
        }
        return new net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider(builder);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.Feature createTreeFeature(Object configuration) {
        return WorldGenFactory.createTreeFeature(configuration);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.SimpleBlockFeature createSimpleBlockConfiguration(
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider stateProvider) {
        return WorldGenFactory.createSimpleBlockConfiguration(stateProvider);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.Feature createSimpleBlockFeature(Object configuration) {
        return WorldGenFactory.createSimpleBlockFeature(configuration);
    }
    @Override
    public net.minecraft.world.level.levelgen.feature.Feature createPatchFeature(
            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider stateProvider,
            int tries,
            int xzSpread,
            int ySpread
    ) {
        return WorldGenFactory.createPatchFeature(stateProvider, tries, xzSpread, ySpread);
    }
    @Override
    public void registerConfiguredFeature(CommonId id, Object configuredFeature) {
    }

    @Override public com.mojang.blaze3d.vertex.PoseStack toPoseStack(Object poseStackOrGraphics) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.toPoseStack(poseStackOrGraphics); }

    @Override public void pushGuiPose(Object context) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.pushGuiPose(context); }
    @Override public void popGuiPose(Object context) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.popGuiPose(context); }
    @Override public void translateGuiPose(Object context, float x, float y, float z) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.translateGuiPose(context, x, y, z); }
    @Override public void scaleGuiPose(Object context, float x, float y) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.scaleGuiPose(context, x, y); }
    @Override public void renderClientOverlay(Object context, int width, int height) {
        com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderClientOverlay(context, width, height);
    }

    @Override public void renderWidget(Object poseStackOrGraphics, net.minecraft.client.gui.components.AbstractWidget widget, int mouseX, int mouseY, float partialTick) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderWidget(poseStackOrGraphics, widget, mouseX, mouseY, partialTick); }

    @Override
    public CommonId getEntityTypeId(net.minecraft.world.entity.EntityType<?> entityType) {
        Object key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
        return key != null ? CommonId.parse(key.toString()) : new CommonId("minecraft", "pig");
    }

    @Override
    public boolean hasCustomHoverName(ItemStack stack) {
        return stack != null && stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
    }

    @Override
    public net.minecraft.world.entity.EquipmentSlot getEquipmentSlot(ItemStack stack) {
        var equippable = stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
        return equippable == null ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : equippable.slot();
    }

    @Override public net.minecraft.world.phys.AABB getModelBounds(Object model) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getModelBounds(model); }

    @Override public void renderItemFixed(ItemStack stack, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int combinedLight, int combinedOverlay, Object model) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderItemFixed(stack, poseStack, bufferSource, combinedLight, combinedOverlay, model); }

    @Override public void renderItemStatic(ItemStack stack, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int combinedLight, int combinedOverlay, int seed) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderItemStatic(stack, poseStack, bufferSource, combinedLight, combinedOverlay, seed); }



    @Override public Object getItemModel(ItemStack stack, Level level, int seed) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getItemModel(stack, level, seed); }

    @Override
    public void registerRecipeSerializers() {
        RecipeFactory.register();
    }

    @Override
    public byte[] readResourceBytes(net.minecraft.server.packs.resources.ResourceManager resourceManager, CommonId location) {
        if (resourceManager == null || location == null) return null;
        try {
            net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath(location.getNamespace(), location.getPath());
            java.util.Optional<net.minecraft.server.packs.resources.Resource> res = resourceManager.getResource(id);
            if (res.isPresent()) {
                try (java.io.InputStream stream = res.get().open()) {
                    return stream.readAllBytes();
                }
            }
        } catch (Throwable exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed in 26.x readResourceBytes", exception);}
        return null;
    }

    @Override
    public net.minecraft.server.packs.resources.PreparableReloadListener createRecipeReloadListener(
            com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader loader) {
        return new net.minecraft.server.packs.resources.PreparableReloadListener() {
            @Override
            public java.util.concurrent.CompletableFuture<Void> reload(
                    SharedState sharedState,
                    java.util.concurrent.Executor backgroundExecutor,
                    PreparationBarrier barrier,
                    java.util.concurrent.Executor gameExecutor
            ) {
                var reloadLoader = loader == com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader.INSTANCE
                        ? com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader.forResourceReload(sharedState.resourceManager()) : loader;
                return java.util.concurrent.CompletableFuture.supplyAsync(() -> reloadLoader.prepareRecipes(sharedState.resourceManager()), backgroundExecutor)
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
    public CreativeModeTab createCreativeTab(CommonId tabId, String titleKey, java.util.function.Supplier<ItemStack> iconSupplier, java.util.List<String> orderedItemIds, java.util.Map<String, Item> items) {
        return CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                .title(net.minecraft.network.chat.Component.translatable(titleKey))
                .icon(iconSupplier)
                .displayItems(com.kingodogo.buildscape.adapter.CreativeTabBridge.createGenerator(output -> {
                    java.util.Set<String> added = new java.util.HashSet<>();
                    for (String id : orderedItemIds) {
                        if (!com.kingodogo.buildscape.rewards.PlayerUnlockManager.clientCanAccessItemId(id)) continue;
                        Item item = items.get(id);
                        if (item != null && added.add(id)) {
                            output.accept(new ItemStack(item));
                            if (id.equals("music_disc_builder")) {
                                com.kingodogo.buildscape.firework.CustomFireworkShapeRegistry.populateCreativeFireworks(output);
                                added.add("infinite_phoenix_firework_star");
                            }
                        }
                    }
                    for (java.util.Map.Entry<String, Item> entry : items.entrySet()) {
                        if (!com.kingodogo.buildscape.item.ModCreativeTabs.shouldSkipFallback(entry.getKey()) && added.add(entry.getKey())) {
                            output.accept(new ItemStack(entry.getValue()));
                        }
                    }
                }))
                .build();
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean supportsBiomeBrushEnchantment(ItemStack stack, Object enchantment) {
        if (enchantment instanceof net.minecraft.core.Holder) {
            net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> h =
                    (net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>) enchantment;
            return h.is(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING)
                    || h.is(net.minecraft.world.item.enchantment.Enchantments.MENDING);
        }
        return false;
    }

    @Override
    public Item createBiomeBrushItem(com.kingodogo.buildscape.item.BiomeBrushItem.BiomeBrushTier tier, Item.Properties properties) {
        Item repair = switch (tier) {
            case COPPER -> Items.COPPER_INGOT;
            case DIAMOND -> Items.DIAMOND;
            case NETHERITE -> Items.NETHERITE_SCRAP;
        };
        return new com.kingodogo.buildscape.item.BiomeBrushItem(tier, properties.enchantable(14).repairable(repair)) {
            public boolean supportsEnchantment(ItemStack stack, net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
                return supportsBiomeBrushEnchantment(stack, enchantment);
            }

            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, display, tooltip, flag);
                addHoverText(stack, tooltip);
            }
        };
    }

    @Override
    public net.minecraft.world.item.BlockItem createTrophyBlockItem(com.kingodogo.buildscape.trophy.TrophyBlock block, com.kingodogo.buildscape.trophy.TrophyDefinition definition, Item.Properties properties) {
        prepareBlockItemProperties(new CommonId(com.kingodogo.buildscape.BuildscapeCommon.MOD_ID, definition.getId()), properties);
        return new com.kingodogo.buildscape.trophy.TrophyBlockItem(block, definition, properties) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, display, tooltip, flag);
                addHoverText(stack, tooltip);
            }
        };
    }

    @Override
    public com.kingodogo.buildscape.trophy.TrophyBlock createTrophyBlock(com.kingodogo.buildscape.trophy.TrophyDefinition definition) {
        return new com.kingodogo.buildscape.trophy.TrophyBlock(definition, BlockBehaviour.Properties.of()
                .setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,
                        Identifier.fromNamespaceAndPath(com.kingodogo.buildscape.BuildscapeCommon.MOD_ID, definition.getId())))
                .strength(definition.getHardness(), definition.getResistance())
                .mapColor(net.minecraft.world.level.material.MapColor.STONE)
                .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASEDRUM)
                .sound(definition.getSoundType().soundSetKey())
                .lightLevel(state -> definition.getLightEmission())
                .emissiveRendering(state -> true)
                .noOcclusion()) {
            @Override
            public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
                return createTrophyStack(level.getBlockEntity(pos));
            }

            @Override
            public java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                return java.util.Collections.singletonList(createTrophyStack(builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)));
            }
        };
    }

    @Override
    public SoundEvent createSoundEvent(CommonId id) {
        Identifier rl = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath());
        return SoundEvent.createVariableRangeEvent(rl);
    }

    @Override
    public void playBlockSound(Level level, net.minecraft.core.BlockPos pos, CommonId soundId) {
        Identifier rl = Identifier.fromNamespaceAndPath(soundId.getNamespace(), soundId.getPath());
        SoundEvent se = BuiltInRegistries.SOUND_EVENT.getValue(rl);
        if (se != null) {
            level.playSound(null, pos, se, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    @Override
    public void neighborChanged(Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state, Block fromBlock, net.minecraft.core.BlockPos fromPos) {
        level.neighborChanged(state, pos, fromBlock, null, false);
    }

    @Override
    public void hurtAndBreak(net.minecraft.world.item.ItemStack stack, int amount, net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.InteractionHand hand) {
        net.minecraft.world.entity.EquipmentSlot slot = hand == net.minecraft.world.InteractionHand.MAIN_HAND
                ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                : net.minecraft.world.entity.EquipmentSlot.OFFHAND;
        stack.hurtAndBreak(amount, entity, slot);
    }

    @Override
    public void sendActionBarMessage(net.minecraft.world.entity.player.Player player, net.minecraft.network.chat.Component message) {
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(message, true);
        } else {
            player.sendSystemMessage(message);
        }
    }

    @Override
    public void sendSystemMessage(net.minecraft.world.entity.player.Player player, net.minecraft.network.chat.Component message) {
        player.sendSystemMessage(message);
    }

    @Override
    public void sendCommandSuccess(net.minecraft.commands.CommandSourceStack source, String message, boolean broadcastToOps) {
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(message), broadcastToOps);
    }

    @Override
    public void sendCommandFailure(net.minecraft.commands.CommandSourceStack source, String message) {
        source.sendFailure(net.minecraft.network.chat.Component.literal(message));
    }

    @Override
    public net.minecraft.network.chat.MutableComponent literal(String text) {
        return net.minecraft.network.chat.Component.literal(text);
    }

    @Override
    public net.minecraft.network.chat.MutableComponent translatable(String key) {
        return net.minecraft.network.chat.Component.translatable(key);
    }

    @Override
    public void setItemCustomName(net.minecraft.world.item.ItemStack stack, net.minecraft.network.chat.Component name) {
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, name);
    }

    @Override
    public String getItemCustomName(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        net.minecraft.network.chat.Component customName = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        return customName != null ? customName.getString() : null;
    }

    @Override
    public net.minecraft.network.chat.MutableComponent translatable(String key, Object... args) {
        return net.minecraft.network.chat.Component.translatable(key, args);
    }

    @Override
    public void playButtonClick(Level level, net.minecraft.core.BlockPos pos) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.0f);
    }

    @Override
    public void playButtonClick(Level level, net.minecraft.core.BlockPos pos, float pitch) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, pitch);
    }

    @Override
    public void playNoteHarp(Level level, net.minecraft.core.BlockPos pos, float pitch) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HARP.value(), net.minecraft.sounds.SoundSource.RECORDS, 3.0F, pitch);
    }

    @Override
    public void spawnDustParticles(net.minecraft.server.level.ServerLevel level, double x, double y, double z, int color, float scale) {
        level.sendParticles(new DustParticleOptions(color, scale), x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public void playEatSound(Level level, net.minecraft.core.BlockPos pos) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    @Override
    public void playDrinkSound(Level level, net.minecraft.core.BlockPos pos) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.GENERIC_DRINK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    @Override
    public void playHoneyDrinkSound(Level level, net.minecraft.core.BlockPos pos) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.HONEY_DRINK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    @Override
    public void playFlintAndSteelSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.FLINTANDSTEEL_USE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playCandleExtinguishSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.CANDLE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playCandleAmbientSound(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, float pitch) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.CANDLE_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, pitch);
    }

    @Override
    public void playCandleAmbientLocalSound(net.minecraft.world.level.Level level, double x, double y, double z, float volume, float pitch) {
        level.playLocalSound(x, y, z, net.minecraft.sounds.SoundEvents.CANDLE_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, volume, pitch, false);
    }

    @Override
    public net.minecraft.world.item.DyeColor getDyeColor(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return stack.get(net.minecraft.core.component.DataComponents.DYE);
    }

    @Override
    public int getDyeColorValue(net.minecraft.world.item.DyeColor color) {
        if (color == null) return 0xFFFFFF;
        // The reference's glow light dye palette (not the vanilla colors).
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
    public void syncChunk(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk) {
        net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket packet =
                new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null);
        level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false).forEach(player -> player.connection.send(packet));
    }

    @Override
    public void markChunkUnsaved(net.minecraft.world.level.chunk.LevelChunk chunk) {
        chunk.markUnsaved();
    }

    @Override
    public void markChunkUnsaved(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        if (level != null && pos != null) {
            markChunkUnsaved(level.getChunkAt(pos));
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setSectionBiome(net.minecraft.world.level.chunk.LevelChunkSection section, int localQx, int localQy, int localQz, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        if (section.getBiomes() instanceof net.minecraft.world.level.chunk.PalettedContainer<?> container) {
            ((net.minecraft.world.level.chunk.PalettedContainer<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>>) container).set(localQx, localQy, localQz, biome);
        }
    }

    @Override
    public CommonId getBiomeId(net.minecraft.world.level.Level level, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biomeHolder) {
        if (biomeHolder == null) return null;
        Identifier rl = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getKey(biomeHolder.value());
        return rl != null ? new CommonId(rl.getNamespace(), rl.getPath()) : null;
    }

    @Override
    public net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> getBiomeHolder(net.minecraft.server.level.ServerLevel level, CommonId id) {
        if (id == null) return null;
        Identifier rl = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath());
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> key =
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, rl);
        return level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).get(key).orElse(null);
    }

    @Override
    public int getUnbreakingLevel(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        net.minecraft.world.item.enchantment.ItemEnchantments enchantments = stack.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS);
        if (enchantments != null) {
            for (net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> holder : enchantments.keySet()) {
                if (holder.is(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING)) {
                    return enchantments.getLevel(holder);
                }
            }
        }
        return 0;
    }

    @Override
    public int getEfficiencyLevel(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        net.minecraft.world.item.enchantment.ItemEnchantments enchantments = stack.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS);
        if (enchantments != null) {
            for (net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> holder : enchantments.keySet()) {
                if (holder.is(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY)) return enchantments.getLevel(holder);
            }
        }
        return 0;
    }

    @Override
    public boolean isAxeItem(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(net.minecraft.tags.ItemTags.AXES)
                || stack.is(createItemTagKey(new CommonId("forge", "tools/axes")))
                || stack.is(createItemTagKey(new CommonId("c", "tools/axe")))
                || stack.is(createItemTagKey(new CommonId("c", "tools/axes")));
    }

    @Override
    public boolean isHoeItem(net.minecraft.world.item.ItemStack stack) {
        return stack.is(net.minecraft.tags.ItemTags.HOES);
    }

    @Override
    public float getHoeMiningSpeed(net.minecraft.world.item.ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            net.minecraft.world.item.component.Tool tool = stack.get(net.minecraft.core.component.DataComponents.TOOL);
            if (tool != null) {
                return tool.getMiningSpeed(Blocks.HAY_BLOCK.defaultBlockState());
            }
        }
        return 2.0F;
    }

    @Override
    public boolean hasSilkTouch(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        net.minecraft.world.item.enchantment.ItemEnchantments enchantments = stack.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS);
        if (enchantments != null) {
            for (net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> holder : enchantments.keySet()) {
                if (holder.is(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH)) return enchantments.getLevel(holder) > 0;
            }
        }
        return false;
    }

    @Override
    public void awardAdvancement(net.minecraft.server.level.ServerPlayer player, CommonId advancementId, String criterion) {
        Identifier id = Identifier.fromNamespaceAndPath(advancementId.getNamespace(), advancementId.getPath());
        net.minecraft.advancements.AdvancementHolder adv = player.level().getServer().getAdvancements().get(id);
        if (adv != null) {
            player.getAdvancements().award(adv, criterion);
        }
    }

    @Override
    public void awardStat(net.minecraft.server.level.ServerPlayer player, CommonId statId) {
        if (player == null || statId == null) return;
        Identifier id = Identifier.fromNamespaceAndPath(statId.getNamespace(), statId.getPath());
        // StatType keys use the registered identifier instance.
        Identifier registered = BuiltInRegistries.CUSTOM_STAT.getValue(id);
        if (registered != null) id = registered;
        net.minecraft.stats.Stat<Identifier> stat = net.minecraft.stats.Stats.CUSTOM.get(id, net.minecraft.stats.StatFormatter.DEFAULT);
        if (stat != null) {
            player.awardStat(stat);
        }
    }

    @Override
    public net.minecraft.nbt.CompoundTag getCustomData(net.minecraft.world.item.ItemStack stack, boolean create) {
        net.minecraft.world.item.component.CustomData customData = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return (customData != null) ? customData.copyTag() : (create ? new net.minecraft.nbt.CompoundTag() : null);
    }

    @Override
    public void updateCustomData(net.minecraft.world.item.ItemStack stack, java.util.function.Consumer<net.minecraft.nbt.CompoundTag> updater) {
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack, updater);
    }

    @Override
    public net.minecraft.world.item.ItemStack getCraftingRemainingItem(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }
        net.minecraft.world.item.ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
        return remainder == null ? net.minecraft.world.item.ItemStack.EMPTY : remainder.create();
    }

    @Override
    public boolean isArmorItem(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(net.minecraft.tags.ItemTags.HEAD_ARMOR)
                || stack.is(net.minecraft.tags.ItemTags.CHEST_ARMOR)
                || stack.is(net.minecraft.tags.ItemTags.LEG_ARMOR)
                || stack.is(net.minecraft.tags.ItemTags.FOOT_ARMOR);
    }

    @Override
    public void configureFireworkStar(ItemStack stack, byte shapeId, int[] colors, boolean flicker, boolean trail) {
        storeCustomFireworkShape(stack, "Explosion", 0, shapeId, colors, flicker, trail);
        stack.set(net.minecraft.core.component.DataComponents.FIREWORK_EXPLOSION, createNativeFireworkExplosion(colors, flicker, trail));
    }

    @Override
    public void configureFireworkRocket(ItemStack stack, int flight, byte shapeId, int[] colors, boolean flicker, boolean trail) {
        storeCustomFireworkShape(stack, "Fireworks", flight, shapeId, colors, flicker, trail);
        stack.set(net.minecraft.core.component.DataComponents.FIREWORKS, new net.minecraft.world.item.component.Fireworks(
                Math.max(0, Math.min(3, flight)), java.util.List.of(createNativeFireworkExplosion(colors, flicker, trail))));
    }

    @Override
    public int[] getFireworkStarColors(ItemStack stack) {
        net.minecraft.world.item.component.FireworkExplosion explosion = stack.get(net.minecraft.core.component.DataComponents.FIREWORK_EXPLOSION);
        return explosion == null ? new int[0] : explosion.colors().toIntArray();
    }

    @Override
    public int getDyeFireworkColor(ItemStack stack) {
        CommonId id = getItemId(stack.getItem());
        if (id == null) return 0;
        for (net.minecraft.world.item.DyeColor color : net.minecraft.world.item.DyeColor.values()) {
            if ((color.getSerializedName() + "_dye").equals(id.getPath())) return switch (color) { case WHITE -> 15790320; case ORANGE -> 15435844; case MAGENTA -> 12801229; case LIGHT_BLUE -> 6719955; case YELLOW -> 14602026; case LIME -> 4312372; case PINK -> 14188952; case GRAY -> 4408131; case LIGHT_GRAY -> 11250603; case CYAN -> 2651799; case PURPLE -> 8073150; case BLUE -> 2437522; case BROWN -> 5320730; case GREEN -> 3887386; case RED -> 11743532; case BLACK -> 1973019; };
        }
        return 0;
    }

    private static net.minecraft.world.item.component.FireworkExplosion createNativeFireworkExplosion(int[] colors, boolean flicker, boolean trail) {
        return new net.minecraft.world.item.component.FireworkExplosion(
                net.minecraft.world.item.component.FireworkExplosion.Shape.SMALL_BALL,
                new it.unimi.dsi.fastutil.ints.IntArrayList(colors),
                it.unimi.dsi.fastutil.ints.IntLists.emptyList(), trail, flicker);
    }

    private void storeCustomFireworkShape(ItemStack stack, String key, int flight, byte shapeId, int[] colors, boolean flicker, boolean trail) {
        updateCustomData(stack, root -> {
            net.minecraft.nbt.CompoundTag explosion = new net.minecraft.nbt.CompoundTag();
            explosion.putByte("Type", shapeId);
            explosion.putIntArray("Colors", colors);
            explosion.putBoolean("Flicker", flicker);
            explosion.putBoolean("Trail", trail);
            if ("Explosion".equals(key)) root.put(key, explosion);
            else {
                net.minecraft.nbt.CompoundTag fireworks = new net.minecraft.nbt.CompoundTag();
                net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
                list.add(explosion);
                fireworks.put("Explosions", list);
                fireworks.putByte("Flight", (byte) Math.max(0, Math.min(3, flight)));
                root.put(key, fireworks);
            }
        });
    }

    @Override
    public CommonId getDimensionId(net.minecraft.world.level.Level level) {
        if (level == null) return CommonId.of("minecraft", "overworld");
        Identifier id = level.dimension().identifier();
        return CommonId.of(id.getNamespace(), id.getPath());
    }

    @Override
    public boolean isNight(net.minecraft.world.level.Level level) {
        return level != null && level.isDarkOutside();
    }

    @Override
    public long packChunkPos(int chunkX, int chunkZ) {
        return net.minecraft.world.level.ChunkPos.pack(chunkX, chunkZ);
    }

    @Override
    public long packChunkPos(net.minecraft.world.level.ChunkPos chunkPos) {
        return chunkPos != null ? chunkPos.pack() : 0L;
    }

    @Override
    public long packChunkPos(net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.level.ChunkPos.pack(pos);
    }

    @Override
    public boolean isItemInTag(net.minecraft.world.item.ItemStack stack, CommonId tagId) {
        if (stack == null || stack.isEmpty() || tagId == null) return false;
        try {
            Identifier id = Identifier.fromNamespaceAndPath(tagId.getNamespace(), tagId.getPath());
            net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tagKey =
                    net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, id);
            return stack.is(tagKey);
        } catch (Exception exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed in 26.x isItemInTag", exception);
            return false;
        }
    }

    @Override
    public boolean isBlockInTag(net.minecraft.world.level.block.Block block, CommonId tagId) {
        if (block == null || tagId == null) return false;
        try {
            Identifier id = Identifier.fromNamespaceAndPath(tagId.getNamespace(), tagId.getPath());
            net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> tagKey =
                    net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, id);
            return block.defaultBlockState().is(tagKey);
        } catch (Exception exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed in 26.x isBlockInTag", exception);
            return false;
        }
    }

    @Override
    public boolean isEntityTypeInTag(net.minecraft.world.entity.Entity entity, CommonId tagId) {
        if (entity == null || tagId == null) return false;
        try {
            Identifier id = Identifier.fromNamespaceAndPath(tagId.getNamespace(), tagId.getPath());
            net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> tagKey =
                    net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id);
            return entity.getType().builtInRegistryHolder().is(tagKey);
        } catch (Exception exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed in 26.x isEntityTypeInTag", exception);
            return false;
        }
    }

    @Override
    public void markEntityVelocityChanged(net.minecraft.world.entity.Entity entity) {
        entity.syncVelocity = true;
    }

    @Override
    public InteractionResult sidedSuccess(boolean clientSide) {
        return clientSide ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public boolean doesBedExplode(Level level) {
        return level.environmentAttributes().getDimensionValue(net.minecraft.world.attribute.EnvironmentAttributes.BED_RULE).destroyOnUse();
    }

    @Override
    public boolean doesWaterEvaporate(Level level, BlockPos pos) {
        return level != null && pos != null && Boolean.TRUE.equals(level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.WATER_EVAPORATES, pos));
    }

    @Override
    public net.minecraft.world.level.material.FluidState getWaterSourceFluidState() {
        return Fluids.WATER.getSource();
    }

    @Override
    public net.minecraft.world.item.trading.MerchantOffer createMerchantOffer(net.minecraft.world.item.ItemStack cost, net.minecraft.world.item.ItemStack result, int maxUses, int xp, float priceMultiplier) {
        return new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(cost.getItem(), cost.getCount()), result, maxUses, xp, priceMultiplier);
    }

    @Override
    public net.minecraft.world.item.crafting.Ingredient createTagIngredient(CommonId id) {
        var tagKey = createItemTagKey(id);
        var holderSet = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(tagKey)
                .<net.minecraft.core.HolderSet<net.minecraft.world.item.Item>>map(h -> h)
                .orElseGet(() -> net.minecraft.core.HolderSet.emptyNamed(net.minecraft.core.registries.BuiltInRegistries.ITEM, tagKey));
        return net.minecraft.world.item.crafting.Ingredient.of(holderSet);
    }

    @Override
    public net.minecraft.tags.TagKey<net.minecraft.world.item.Item> createItemTagKey(CommonId id) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                net.minecraft.resources.Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath()));
    }

    @Override
    public boolean isGlassBaseBlock(net.minecraft.world.level.block.Block block) {
        return block instanceof net.minecraft.world.level.block.TransparentBlock;
    }

    @Override
    public boolean isEnchantingTableBlock(net.minecraft.world.level.block.Block block) {
        return block instanceof net.minecraft.world.level.block.EnchantingTableBlock;
    }

    @Override
    public boolean isFood(net.minecraft.world.item.ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.has(net.minecraft.core.component.DataComponents.FOOD);
    }

    @Override
    public boolean isWaterPotion(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(net.minecraft.world.item.Items.WATER_BUCKET)) return true;
        if (stack.getItem() instanceof net.minecraft.world.item.PotionItem) {
            net.minecraft.world.item.alchemy.PotionContents contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
            return contents != null && contents.is(net.minecraft.world.item.alchemy.Potions.WATER);
        }
        return false;
    }

    @Override
    public boolean isEnchantedItem(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.isEnchanted() || stack.hasFoil()
                || !stack.getEnchantments().isEmpty()
                || !net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty();
    }

    @Override
    public net.minecraft.world.item.ItemStack createWaterPotion() {
        return net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                net.minecraft.world.item.Items.POTION,
                net.minecraft.world.item.alchemy.Potions.WATER
        );
    }

    @Override
    public void applyFoodEffects(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level level, net.minecraft.world.item.ItemStack foodStack) {
        if (player == null || foodStack == null || foodStack.isEmpty()) return;
        foodStack.finishUsingItem(level, player);
    }

    @Override
    public void applyPotionEffects(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.item.ItemStack potionStack) {
        if (entity == null || potionStack == null || potionStack.isEmpty()) return;
        net.minecraft.world.item.alchemy.PotionContents contents = potionStack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        if (contents != null) {
            contents.applyToLivingEntity(entity, 1.0F);
        }
    }

    @Override
    public String getTagString(net.minecraft.nbt.CompoundTag tag, String key, String defaultValue) {
        if (tag == null || !tag.contains(key)) return defaultValue;
        return tag.getString(key).orElse(defaultValue);
    }

    @Override
    public int getTagInt(net.minecraft.nbt.CompoundTag tag, String key, int defaultValue) {
        if (tag == null || !tag.contains(key)) return defaultValue;
        return tag.getInt(key).orElse(defaultValue);
    }

    @Override
    public boolean getTagBoolean(net.minecraft.nbt.CompoundTag tag, String key, boolean defaultValue) {
        if (tag == null || !tag.contains(key)) return defaultValue;
        return tag.getBoolean(key).orElse(defaultValue);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getTagCompound(net.minecraft.nbt.CompoundTag tag, String key) {
        if (tag == null || !tag.contains(key)) return null;
        return tag.getCompound(key).orElse(null);
    }

    @Override
    public java.util.Set<String> getTagKeys(net.minecraft.nbt.CompoundTag tag) {
        return tag != null ? tag.keySet() : java.util.Collections.emptySet();
    }

    @Override
    public net.minecraft.nbt.CompoundTag readCompressedTag(java.io.File file) throws java.io.IOException {
        return net.minecraft.nbt.NbtIo.readCompressed(file.toPath(), net.minecraft.nbt.NbtAccounter.unlimitedHeap());
    }

    @Override
    public void writeCompressedTag(java.io.File file, net.minecraft.nbt.CompoundTag tag) throws java.io.IOException {
        net.minecraft.nbt.NbtIo.writeCompressed(tag, file.toPath());
    }

    @Override
    public java.util.List<String> getTagStringList(net.minecraft.nbt.CompoundTag tag, String key) {
        java.util.List<String> result = new java.util.ArrayList<>();
        if (tag == null || !tag.contains(key)) return result;
        net.minecraft.nbt.ListTag list = tag.getList(key).orElse(null);
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                result.add(list.getString(i).orElse(""));
            }
        }
        return result;
    }

    @Override
    public void putTagStringList(net.minecraft.nbt.CompoundTag tag, String key, java.util.List<String> list) {
        if (tag == null) return;
        net.minecraft.nbt.ListTag listTag = new net.minecraft.nbt.ListTag();
        if (list != null) {
            for (String s : list) {
                listTag.add(net.minecraft.nbt.StringTag.valueOf(s));
            }
        }
        tag.put(key, listTag);
    }

    @Override
    public void spawnMob(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.EntityType<?> type, net.minecraft.world.item.ItemStack stack, net.minecraft.core.BlockPos pos) {
        if (level == null || type == null) return;
        type.spawn(level, stack, null, pos, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE, true, false);
    }

    @Override
    public boolean isSameItemSameComponents(net.minecraft.world.item.ItemStack a, net.minecraft.world.item.ItemStack b) {
        return net.minecraft.world.item.ItemStack.isSameItemSameComponents(a, b);
    }

    @Override
    public boolean breaksDecoratedPot(net.minecraft.world.item.ItemStack tool) {
        return breaksDecoratedPotItem(tool);
    }

    /** Static so the unit-test platform stub can answer breaksDecoratedPot with the real rule. */
    public static boolean breaksDecoratedPotItem(net.minecraft.world.item.ItemStack tool) {
        return tool != null && !tool.isEmpty() && tool.is(net.minecraft.tags.ItemTags.BREAKS_DECORATED_POTS);
    }

    @Override
    public void applyNauseaEffect(net.minecraft.world.entity.LivingEntity entity, int durationTicks, int amplifier) {
        if (entity != null) {
            entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA, durationTicks, amplifier, true, true));
        }
    }

    @Override
    public void hurtGenericDamage(net.minecraft.world.entity.LivingEntity entity, float amount) {
        if (entity != null) {
            entity.hurt(entity.damageSources().generic(), amount);
        }
    }

    @Override
    public void hurtFreezeDamage(net.minecraft.world.entity.LivingEntity entity, float amount) {
        if (entity != null) {
            entity.hurt(entity.damageSources().freeze(), amount);
        }
    }

    @Override
    public int getSelectedSlot(net.minecraft.world.entity.player.Inventory inventory) {
        return inventory != null ? inventory.getSelectedSlot() : 0;
    }

    @Override
    public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityType<T> createBlockEntityType(com.kingodogo.buildscape.platform.BlockEntityFactory<T> factory, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> isValid) {
        return new net.minecraft.world.level.block.entity.BlockEntityType<>(factory::create, java.util.Set.of()) {
            @Override
            public boolean isValid(net.minecraft.world.level.block.state.BlockState state) {
                return isValid.test(state);
            }
        };
    }

    @Override
    public boolean isOnGround(net.minecraft.world.entity.Entity entity) {
        return entity.onGround();
    }

    @Override
    public void spawnMobFromEgg(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, net.minecraft.world.item.ItemStack eggStack) {
        if (!isSpawnEggStack(eggStack)) return;
        net.minecraft.world.entity.EntityType<?> entityType = net.minecraft.world.item.component.TypedEntityData.getType(eggStack);
        if (entityType != null) {
            net.minecraft.world.phys.Vec3 spawnPos = net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0, 0.5, 0);
            spawnMob(level, entityType, eggStack, pos.above());
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, spawnPos.x, spawnPos.y + 0.5, spawnPos.z, 8, 0.3, 0.3, 0.3, 0.05);
        }
    }

    @Override
    public Item createMusicDiscItem(String id, Item.Properties properties) {
        String songName = id.replace("music_disc_", "");
        var songKey = net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.JUKEBOX_SONG,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("buildscape", songName));
        return new Item(properties.jukeboxPlayable(songKey));
    }

    @Override
    public Item createBuildersPouchItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.BuildersPouchItem(properties) {
            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                if (!level.isClientSide()) {
                    Component title = com.kingodogo.buildscape.util.ComponentHelper.translatable("container.buildscape.builders_pouch");
                    player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, ignored) ->
                            new com.kingodogo.buildscape.menu.BuildersPouchMenu(id, inventory, hand), title));
                }
                return InteractionResult.SUCCESS;
            }

            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                com.kingodogo.buildscape.item.BuildersPouchItem.appendBuildersPouchTooltip(stack, tooltip);
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
            }
        };
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean supportsHammerEnchantment(ItemStack stack, Object enchantment) {
        if (enchantment instanceof net.minecraft.core.Holder) {
            net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> h =
                    (net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>) enchantment;
            return h.is(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING)
                    || h.is(net.minecraft.world.item.enchantment.Enchantments.MENDING)
                    || h.is(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH);
        }
        return false;
    }

    @Override
    public java.util.List<net.minecraft.world.item.ItemStack> hammerDrops(net.minecraft.server.level.ServerLevel level,
            net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.block.entity.BlockEntity entity, net.minecraft.server.level.ServerPlayer player,
            net.minecraft.world.item.ItemStack hammer, com.kingodogo.buildscape.item.HammerItem.HammerTier tier) {
        net.minecraft.world.item.ItemStack tool = new net.minecraft.world.item.ItemStack(tier.getHarvestToolItem());
        tool.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, hammer.getEnchantments());
        return net.minecraft.world.level.block.Block.getDrops(state, level, pos, entity, player, tool);
    }

    @Override
    public boolean canHammerHarvest(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.item.ItemStack hammer, com.kingodogo.buildscape.item.HammerItem.HammerTier tier) {
        return !state.requiresCorrectToolForDrops()
                || new net.minecraft.world.item.ItemStack(tier.getHarvestToolItem()).isCorrectToolForDrops(state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean supportsSawEnchantment(ItemStack stack, Object enchantment) {
        if (enchantment instanceof net.minecraft.core.Holder) {
            net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> h =
                    (net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>) enchantment;
            return h.is(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING)
                    || h.is(net.minecraft.world.item.enchantment.Enchantments.MENDING);
        }
        return false;
    }

    @Override
    public Item createSawItem(com.kingodogo.buildscape.item.SawItem.SawTier tier, Item.Properties properties) {
        Item repair = switch (tier) {
            case IRON -> Items.IRON_INGOT;
            case DIAMOND -> Items.DIAMOND;
            case NETHERITE -> Items.NETHERITE_INGOT;
        };
        return new com.kingodogo.buildscape.item.SawItem(tier, properties.enchantable(14).repairable(repair)) {
            public boolean supportsEnchantment(ItemStack stack, net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
                return supportsSawEnchantment(stack, enchantment);
            }

            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                appendSawTooltip(stack, tooltip);
                super.appendHoverText(stack, context, display, tooltip, flag);
            }

        };
    }

    @Override
    public Item createSawTemplateItem(com.kingodogo.buildscape.block.StringLightShape shape, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.SawShapeTemplateItem(shape, properties) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                appendTemplateTooltip(tooltip);
                super.appendHoverText(stack, context, display, tooltip, flag);
            }
        };
    }

    @Override
    public Item createStarSawTemplateItem(com.kingodogo.buildscape.block.StarShape shape, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.SawShapeTemplateItem(shape, properties) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                appendTemplateTooltip(tooltip);
                super.appendHoverText(stack, context, display, tooltip, flag);
            }
        };
    }

    @Override
    public Item createHammerItem(com.kingodogo.buildscape.item.HammerItem.HammerTier tier, Item.Properties properties) {
        Item repair = switch (tier) {
            case IRON -> Items.IRON_INGOT;
            case DIAMOND -> Items.DIAMOND;
            case NETHERITE -> Items.NETHERITE_INGOT;
        };
        net.minecraft.world.item.ToolMaterial material = switch (tier) {
            case IRON -> net.minecraft.world.item.ToolMaterial.IRON;
            case DIAMOND -> net.minecraft.world.item.ToolMaterial.DIAMOND;
            case NETHERITE -> net.minecraft.world.item.ToolMaterial.NETHERITE;
        };
        properties.delayedComponent(net.minecraft.core.component.DataComponents.TOOL, lookup -> {
            net.minecraft.core.HolderGetter<net.minecraft.world.level.block.Block> blocks =
                    lookup.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK);
            return new net.minecraft.world.item.component.Tool(
                    java.util.List.of(
                            net.minecraft.world.item.component.Tool.Rule.deniesDrops(
                                    blocks.getOrThrow(material.incorrectBlocksForDrops())),
                            net.minecraft.world.item.component.Tool.Rule.minesAndDrops(
                                    blocks.getOrThrow(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE),
                                    material.speed())),
                    1.0F,
                    0,
                    true);
        });
        return new com.kingodogo.buildscape.item.HammerItem(tier, properties.enchantable(14).repairable(repair)) {
            @Override
            public boolean isCorrectToolForDrops(ItemStack stack, net.minecraft.world.level.block.state.BlockState state) {
                net.minecraft.world.item.component.Tool tool = stack.get(net.minecraft.core.component.DataComponents.TOOL);
                return tool != null ? tool.isCorrectForDrops(state) : super.isCorrectToolForDrops(stack, state);
            }

            public boolean supportsEnchantment(ItemStack stack, net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
                return supportsHammerEnchantment(stack, enchantment);
            }

            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                appendHammerTooltip(tooltip);
                super.appendHoverText(stack, context, display, tooltip, flag);
            }

            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                if (hand == InteractionHand.MAIN_HAND) {
                    ItemStack offHand = player.getOffhandItem();
                    if (!offHand.isEmpty() && offHand.getItem() instanceof BlockItem) {
                        return InteractionResult.SUCCESS;
                    }
                }
                return InteractionResult.PASS;
            }
        };
    }

    @Override
    public void playNoteBlockChime(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, float pitch) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, pitch);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getEntityData(net.minecraft.world.entity.Entity entity) {
        if (entity == null) return new net.minecraft.nbt.CompoundTag();
        return com.kingodogo.buildscape.data.PersistentData.get(entity);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getBlockEntityData(net.minecraft.world.level.block.entity.BlockEntity be) {
        if (be == null) return new net.minecraft.nbt.CompoundTag();
        net.minecraft.nbt.CompoundTag data = com.kingodogo.buildscape.data.PersistentData.get(be);
        // The caller mutates the returned tag in place; ensure the containing chunk is saved.
        if (be.getLevel() instanceof ServerLevel && !be.isRemoved()) be.setChanged();
        return data;
    }

    @Override
    public long getTagLong(net.minecraft.nbt.CompoundTag tag, String key, long defaultValue) {
        return tag != null && tag.contains(key) ? tag.getLong(key).orElse(defaultValue) : defaultValue;
    }

    @Override
    public int[] getTagIntArray(CompoundTag tag, String key) {
        return tag != null ? tag.getIntArray(key).orElse(new int[0]) : new int[0];
    }

    public static boolean hasTagUuidValue(net.minecraft.nbt.CompoundTag tag, String key) {
        return tag != null && key != null && tag.read(key, net.minecraft.core.UUIDUtil.LENIENT_CODEC).isPresent();
    }

    public static java.util.UUID getTagUuidValue(net.minecraft.nbt.CompoundTag tag, String key) {
        if (tag == null || key == null) return null;
        return tag.read(key, net.minecraft.core.UUIDUtil.LENIENT_CODEC).orElse(null);
    }

    @Override
    public boolean hasTagUUID(net.minecraft.nbt.CompoundTag tag, String key) {
        return hasTagUuidValue(tag, key);
    }

    @Override
    public java.util.UUID getTagUUID(net.minecraft.nbt.CompoundTag tag, String key) {
        return getTagUuidValue(tag, key);
    }

    @Override
    public void putTagUUID(net.minecraft.nbt.CompoundTag tag, String key, java.util.UUID uuid) {
        if (tag != null && uuid != null) tag.putString(key, uuid.toString());
    }

    @Override
    public int getMaxBuildHeight(net.minecraft.world.level.Level level) {
        return level != null ? level.getMaxY() + 1 : 320;
    }

    @Override
    public net.minecraft.core.BlockPos getSharedSpawnPos(net.minecraft.world.level.Level level) {
        if (level == null) return net.minecraft.core.BlockPos.ZERO;
        return level.getRespawnData().pos();
    }

    @Override
    public Item createConfettiItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.ConfettiItem(properties) {
            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                ItemStack itemstack = player.getItemInHand(hand);
                if (!level.isClientSide()) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 1.4F);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.6F, 1.6F);
                    if (!player.getAbilities().instabuild) {
                        itemstack.shrink(1);
                    }
                    player.getCooldowns().addCooldown(itemstack, 10);
                }
                return InteractionResult.SUCCESS;
            }

            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                com.kingodogo.buildscape.item.ConfettiItem.appendConfettiTooltip(stack, tooltip);
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
            }
        };
    }

    @Override
    public Item createCustomizableConfettiItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.CustomizableConfettiItem(properties) {
            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                ItemStack itemstack = player.getItemInHand(hand);
                if (!level.isClientSide()) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 1.4F);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.6F, 1.6F);
                    if (!player.getAbilities().instabuild) {
                        itemstack.shrink(1);
                    }
                    player.getCooldowns().addCooldown(itemstack, 10);
                }
                return InteractionResult.SUCCESS;
            }

            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                com.kingodogo.buildscape.item.CustomizableConfettiItem.appendCustomizableConfettiTooltip(stack, tooltip);
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
            }
        };
    }

    @Override
    public Item createBottleOfMistItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.BottleOfMistItem(properties) {
            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                ItemStack stack = player.getItemInHand(hand);
                useBuildscape(level, player, stack);
                return sidedSuccess(level.isClientSide());
            }

            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                appendBuildscapeTooltip(tooltip);
                super.appendHoverText(stack, context, display, tooltip, flag);
            }
        };
    }

    @Override
    public Item createWrenchItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.WrenchItem(properties) {
            @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                appendBuildscapeTooltip(tooltip);
                super.appendHoverText(stack, context, display, tooltip, flag);
            }
        };
    }

    @Override
    public Item createFestiveGlintShardItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.FestiveGlintShardItem(properties) {
            @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                appendBuildscapeTooltip(tooltip);
            }
        };
    }

    @Override
    public void setEnchantmentGlintOverride(net.minecraft.world.item.ItemStack stack, boolean override) {
        if (stack != null && !stack.isEmpty()) {
            stack.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, override);
        }
    }

    @Override
    public Item createBigOrnamentTemplateItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.BigOrnamentTemplateItem(properties) {
            @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, display, tooltip, flag);
                appendBuildscapeTooltip(tooltip);
            }
        };
    }

    @Override
    public Item createStringlightFrameItem(Item.Properties properties) {
        return new com.kingodogo.buildscape.item.StringlightFrameItem(properties) {
            @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                appendBuildscapeTooltip(tooltip);
                super.appendHoverText(stack, context, display, tooltip, flag);
            }
        };
    }

    @Override
    public boolean hasEntityTag(net.minecraft.world.entity.Entity entity, String tag) {
        return entity != null && entity.entityTags().contains(tag);
    }

    @Override
    public boolean addEntityTag(net.minecraft.world.entity.Entity entity, String tag) {
        return entity != null && entity.addTag(tag);
    }

    @Override
    public boolean removeEntityTag(net.minecraft.world.entity.Entity entity, String tag) {
        return entity != null && entity.removeTag(tag);
    }

    private static final net.minecraft.util.ProblemReporter LOGGING_REPORTER = new net.minecraft.util.ProblemReporter() {
        @Override
        public net.minecraft.util.ProblemReporter forChild(net.minecraft.util.ProblemReporter.PathElement path) {
            return this;
        }

        @Override
        public void report(net.minecraft.util.ProblemReporter.Problem problem) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Item serialization problem: {}", problem.description());
        }
    };

    private static net.minecraft.core.RegistryAccess currentRegistryAccess() {
        var server = PacketFactory.getServer();
        if (server != null && server.isSameThread()) return server.registryAccess();
        if (Services.PLATFORM != null && Services.PLATFORM.isClient()) {
            try {
                var access = com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getClientRegistryAccess(true);
                if (access != null) return access;
            } catch (RuntimeException | LinkageError e) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.debug("Failed to resolve client registry access (requireLevel=true)", e);
            }
        }
        if (server != null) return server.registryAccess();
        if (Services.PLATFORM != null && Services.PLATFORM.isClient()) {
            try {
                var access = com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getClientRegistryAccess(false);
                if (access != null) return access;
            } catch (RuntimeException | LinkageError e) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.debug("Failed to resolve client registry access (requireLevel=false)", e);
            }
        }
        return net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
    }

    @Override
    public void loadAllItems(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items) {
        if (tag == null || !tag.contains("Items")) return;
        int tagDv = tag.getIntOr("DataVersion", 0);
        int fallbackDv = tagDv;
        net.minecraft.core.HolderLookup.Provider provider = currentRegistryAccess();
        net.minecraft.nbt.ListTag list = tag.getListOrEmpty("Items");
        for (int i = 0; i < list.size(); i++) {
            net.minecraft.nbt.CompoundTag entry = list.getCompound(i).orElse(null);
            if (entry == null || entry.isEmpty()) continue;
            int slot = entry.getByteOr("Slot", (byte) -1) & 255;
            if (slot >= 0 && slot < items.size()) {
                net.minecraft.world.level.storage.ValueInput entryInput =
                        net.minecraft.world.level.storage.TagValueInput.create(LOGGING_REPORTER, provider, entry);
                items.set(slot, ValueInputData.readSavedItem(entryInput, fallbackDv));
            }
        }
    }

    @Override
    public void saveAllItems(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items) {
        net.minecraft.core.HolderLookup.Provider provider = currentRegistryAccess();
        net.minecraft.world.level.storage.TagValueOutput output =
                net.minecraft.world.level.storage.TagValueOutput.createWithContext(LOGGING_REPORTER, provider);
        output.putInt("DataVersion", net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version());
        net.minecraft.world.ContainerHelper.saveAllItems(output, items);
        tag.remove("Items");
        tag.merge(output.buildResult());
    }

    @Override
    public net.minecraft.world.item.ItemStack loadSingleItemStack(net.minecraft.nbt.CompoundTag tag) {
        if (tag == null || tag.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;
        int tagDv = tag.getIntOr("DataVersion", 0);
        int fallbackDv = tagDv;
        net.minecraft.core.HolderLookup.Provider provider = currentRegistryAccess();
        net.minecraft.world.level.storage.ValueInput input =
                net.minecraft.world.level.storage.TagValueInput.create(LOGGING_REPORTER, provider, tag);
        var root = input.child("root");
        if (root.isPresent()) {
            return ValueInputData.readSavedItem(root.get(), fallbackDv);
        }
        if (tag.contains("Items")) {
            net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> list =
                    net.minecraft.core.NonNullList.withSize(1, net.minecraft.world.item.ItemStack.EMPTY);
            loadAllItems(tag, list);
            return list.get(0);
        }
        return ValueInputData.readSavedItem(input, fallbackDv);
    }

    @Override
    public net.minecraft.nbt.CompoundTag saveSingleItemStack(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new net.minecraft.nbt.CompoundTag();
        net.minecraft.core.HolderLookup.Provider provider = currentRegistryAccess();
        net.minecraft.world.level.storage.TagValueOutput output =
                net.minecraft.world.level.storage.TagValueOutput.createWithContext(LOGGING_REPORTER, provider);
        output.putInt("DataVersion", net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version());
        output.store("root", net.minecraft.world.item.ItemStack.CODEC, stack);
        return output.buildResult();
    }

    @Override
    public void clearSpriteCache() {
        if (Services.PLATFORM != null && Services.PLATFORM.isClient()) {
            com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.clearSpriteCache();
        }
    }

    @Override
    public Item createPatternItem(Item.Properties properties, String tooltipKey) {
        return new com.kingodogo.buildscape.item.PatternItem(properties, tooltipKey) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
                appendPatternTooltip(stack, tooltip);
            }
        };
    }

    @Override
    public BlockItem createDoublePlantBlockItem(Block block, Item.Properties properties) {
        return new BlockItem(block, properties) {
            @Override
            protected boolean placeBlock(net.minecraft.world.item.context.BlockPlaceContext context, net.minecraft.world.level.block.state.BlockState state) {
                // Place the upper half before the lower half receives shape updates.
                return context.getLevel().setBlock(context.getClickedPos(), state, 11 | 16);
            }
        };
    }

    @Override
    public BlockItem createGlassJarItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.GlassJarItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
                if (displayContext.shows(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA)) {
                    net.minecraft.world.item.component.TypedEntityData<?> beData = stack.get(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA);
                    com.kingodogo.buildscape.item.GlassJarItem.appendStoredTooltipFromTag(beData != null ? beData.copyTagWithoutId() : null, tooltip);
                }
            }
        };
    }

    @Override
    public BlockItem createGoldenJarItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.GoldenJarItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
                com.kingodogo.buildscape.item.GoldenJarItem.addAdvancementTooltip(stack, tooltip);
            }
        };
    }

    @Override
    public BlockItem createFestiveStarItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.FestiveStarItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
                com.kingodogo.buildscape.item.FestiveStarItem.appendFestiveStarTooltip(stack, tooltip);
            }
        };
    }

    @Override
    public BlockItem createMuffBlockItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.MuffBlockItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                com.kingodogo.buildscape.item.MuffBlockItem.appendMuffBlockTooltip(tooltip);
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
            }
        };
    }

    @Override
    public BlockItem createMistBlockItem(Block block, Item.Properties properties) {
        return new com.kingodogo.buildscape.item.MistBlockItem(block, properties) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                appendMistBlockTooltip(tooltip);
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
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
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
                // ItemStack.addDetailsToTooltip already draws the FIREWORK_EXPLOSION component whenever it is
                // present and shown, so adding it here too would list the explosion twice.
                com.kingodogo.buildscape.item.InfinitePhoenixFireworkStarItem.appendInfiniteUsesTooltip(tooltip);
            }
        };
    }

    @Override
    public Item createColoredItemFrameItem(Item.Properties properties, String colorVariant) {
        return new com.kingodogo.buildscape.item.ColoredItemFrameItem(properties, colorVariant) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay displayContext, Consumer<Component> tooltip, TooltipFlag flag) {
                appendColoredItemFrameTooltip(stack, tooltip);
                super.appendHoverText(stack, context, displayContext, tooltip, flag);
            }
        };
    }

    @Override
    public Item createExperienceBucketItem(Item.Properties properties) {
        return new net.minecraft.world.item.BucketItem(
                com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.still(),
                properties.stacksTo(1).craftRemainder(net.minecraft.world.item.Items.BUCKET).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.FILLED_BUCKET)) {
            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                if (!player.isShiftKeyDown()) {
                    InteractionResult placement = super.use(level, player, hand);
                    if (placement != InteractionResult.PASS) return placement;
                }
                player.startUsingItem(hand);
                return InteractionResult.CONSUME;
            }

            @Override
            public ItemStack finishUsingItem(ItemStack stack, Level level, net.minecraft.world.entity.LivingEntity entity) {
                if (entity instanceof Player player) {
                    if (!level.isClientSide()) {
                        int xp = 25 + player.getRandom().nextInt(6);
                        player.giveExperiencePoints(xp);
                    }

                    if (entity instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                        net.minecraft.advancements.triggers.CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
                        serverPlayer.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
                    }

                    if (!player.getAbilities().instabuild) {
                        return new ItemStack(net.minecraft.world.item.Items.BUCKET);
                    }
                }
                return stack;
            }

            @Override
            public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
                return 32;
            }

            @Override
            public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) {
                return net.minecraft.world.item.ItemUseAnimation.DRINK;
            }
        };
    }


    @Override
    public Item createPoplarBoatItem(Item.Properties properties) {
        return new Item(properties.stacksTo(1)) {
            @Override
            public net.minecraft.world.InteractionResult use(Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
                return switch (Services.PLATFORM.placePoplarBoat(this, level, player, hand)) {
                    case FAIL -> net.minecraft.world.InteractionResult.FAIL;
                    case SUCCESS -> level.isClientSide() ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.SUCCESS_SERVER;
                    case PASS -> net.minecraft.world.InteractionResult.PASS;
                };
            }
        };
    }

    @Override
    public ItemStack removeItem(List<ItemStack> items, int slot, int amount) {
        return net.minecraft.world.ContainerHelper.removeItem(items, slot, amount);
    }

    @Override
    public ItemStack takeItem(List<ItemStack> items, int slot) {
        return net.minecraft.world.ContainerHelper.takeItem(items, slot);
    }

    @Override
    public int applyBiomeToArea(net.minecraft.server.level.ServerLevel serverLevel, BlockPos pos1, BlockPos pos2, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biomeHolder, ItemStack stack, boolean creative) {
        int minX = Math.min(pos1.getX(), pos2.getX());
        int maxX = Math.max(pos1.getX(), pos2.getX());
        int minY = Math.min(pos1.getY(), pos2.getY());
        int maxY = Math.max(pos1.getY(), pos2.getY());
        int minZ = Math.min(pos1.getZ(), pos2.getZ());
        int maxZ = Math.max(pos1.getZ(), pos2.getZ());

        int unbreakingLevel = getUnbreakingLevel(stack);
        int affectedBlocks = 0;
        Set<net.minecraft.world.level.chunk.LevelChunk> modifiedChunks = new HashSet<>();

        net.minecraft.world.level.chunk.LevelChunk lastChunk = null;
        int lastChunkX = Integer.MIN_VALUE;
        int lastChunkZ = Integer.MIN_VALUE;

        net.minecraft.world.level.chunk.LevelChunkSection lastSection = null;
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

                net.minecraft.world.level.chunk.LevelChunk chunk;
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

                    net.minecraft.world.level.chunk.LevelChunkSection section;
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

        for (net.minecraft.world.level.chunk.LevelChunk chunk : modifiedChunks) {
            markChunkUnsaved(chunk);
            syncChunk(serverLevel, chunk);
        }

        return affectedBlocks;
    }

    @Override
    public void scanChunkForBlock(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk, Predicate<BlockState> predicate, BiConsumer<BlockPos, BlockState> action) {
        net.minecraft.world.level.chunk.LevelChunkSection[] sections = chunk.getSections();
        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            net.minecraft.world.level.chunk.LevelChunkSection section = sections[sectionIndex];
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
        level.playSound(null, x, y, z, com.kingodogo.buildscape.block.CustomSoundType.WOOL.getBreakSound(), SoundSource.PLAYERS, 1.0f, 1.2f);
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
        level.playSound(null, pos, com.kingodogo.buildscape.block.CustomSoundType.POWDER_SNOW.getStepSound(), SoundSource.BLOCKS, 0.5F, 1.0F);
    }

    @Override
    public void playWaxOn(Level level, Player player, BlockPos pos) {
        level.playSound(player, pos, SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playWaxOff(Level level, Player player, BlockPos pos) {
        level.playSound(player, pos, SoundEvents.AXE_WAX_OFF.value(), SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playAxeScrape(Level level, Player player, BlockPos pos) {
        level.playSound(player, pos, SoundEvents.AXE_SCRAPE.value(), SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    @Override
    public void playAxeStrip(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.AXE_STRIP.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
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
    public void playEvokerPrepareSummon(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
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
        level.playSound(null, pos, night ? SoundEvents.AMETHYST_BLOCK_CHIME : com.kingodogo.buildscape.block.CustomSoundType.AZALEA_LEAVES.getBreakSound(), SoundSource.BLOCKS, night ? 1.0F : 0.8F, night ? 1.2F : 0.9F);
    }

    @Override
    public void playBoneDiceSet(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.8F, 1.2F);
        level.playSound(null, pos, com.kingodogo.buildscape.block.CustomSoundType.BONE_BLOCK.getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playBoneDiceRoll(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.8F, 1.2F);
        level.playSound(null, pos, com.kingodogo.buildscape.block.CustomSoundType.BONE_BLOCK.getHitSound(), SoundSource.BLOCKS, 1.0F, 1.2F);
    }

    @Override
    public void playShear(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    @Override
    public void playGlassPlace(Level level, BlockPos pos) {
        level.playSound(null, pos, com.kingodogo.buildscape.block.CustomSoundType.GLASS.getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playGrassPlace(Level level, BlockPos pos) {
        level.playSound(null, pos, com.kingodogo.buildscape.block.CustomSoundType.GRASS.getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playStonePlace(Level level, BlockPos pos) {
        level.playSound(null, pos, com.kingodogo.buildscape.block.CustomSoundType.STONE.getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playGlassBreak(Level level, BlockPos pos) {
        level.playSound(null, pos, com.kingodogo.buildscape.block.CustomSoundType.GLASS.getBreakSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playGrassBreak(Level level, BlockPos pos) {
        level.playSound(null, pos, com.kingodogo.buildscape.block.CustomSoundType.GRASS.getBreakSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void playAnvilUse(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 1.5F);
    }

    @Override public void playButtonClick() { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.playButtonClick(); }

    @Override public void playNoteBlockBell() { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.playNoteBlockBell(); }

    @Override public void playNoteBlockDidgeridoo() { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.playNoteBlockDidgeridoo(); }

    @Override
    public void playVegetationStepSound(Level level, BlockPos pos, Entity entity, CustomSoundType sounds) {
        if (entity instanceof Player player && player.onGround() && level.isClientSide()) {
            float stepInterval = 2.0f;
            int currentStep = (int) (player.moveDist / stepInterval);
            int lastStep = (int) ((player.moveDist - (float) player.getDeltaMovement().horizontalDistance()) / stepInterval);

            if (currentStep != lastStep && player.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4) {
                float volume = 0.25f;
                float pitch = 1.2f;
                if (sounds instanceof com.kingodogo.buildscape.block.CustomSoundType customSounds) {
                    volume = customSounds.isBlockDerived() ? 0.25f * customSounds.getStepVolume() : customSounds.getStepVolume();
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
            return hasPermissionLevel(serverPlayer.permissions(), permissionLevel);
        }
        return false;
    }

    @Override
    public boolean hasCommandPermission(net.minecraft.commands.CommandSourceStack source, int level) {
        return hasPermissionLevel(source.permissions(), level);
    }

    private static boolean hasPermissionLevel(net.minecraft.server.permissions.PermissionSet set, int level) {
        if (level <= 0) return true;
        if (set == null) return false;
        if (set == net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS) return true;
        if (set instanceof net.minecraft.server.permissions.LevelBasedPermissionSet lbps) {
            return lbps.level().isEqualOrHigherThan(net.minecraft.server.permissions.PermissionLevel.byId(level));
        }
        return set.hasPermission(new net.minecraft.server.permissions.Permission.HasCommandLevel(
                net.minecraft.server.permissions.PermissionLevel.byId(level)));
    }

    @Override
    public net.minecraft.server.MinecraftServer getServer(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return serverPlayer.level().getServer();
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void updateGameRule(Player player, String ruleName, boolean value) {
        if (!(player instanceof ServerPlayer serverPlayer) || !hasPermission(serverPlayer, 2)) {
            return;
        }
        net.minecraft.server.MinecraftServer server = serverPlayer.level().getServer();
        if (server == null) return;
        net.minecraft.world.level.gamerules.GameRules rules = server.getGameRules();
        if (rules == null) return;

        Object key = com.kingodogo.buildscape.world.ModGameRules.ruleByName(ruleName);
        if (key instanceof net.minecraft.world.level.gamerules.GameRule<?> rule && rule.valueClass() == Boolean.class) {
            rules.set((net.minecraft.world.level.gamerules.GameRule<Boolean>) rule, value, server);
            com.kingodogo.buildscape.world.ModGameRules.syncIfChanged(server.overworld());
        }
    }

    @Override
    public float[] getDyeDiffuseColors(net.minecraft.world.item.DyeColor dyeColor) {
        int color = switch (dyeColor) { case WHITE -> 0xFFF9FFFE; case ORANGE -> 0xFFF9801D; case MAGENTA -> 0xFFC74EBD; case LIGHT_BLUE -> 0xFF3AB3DA; case YELLOW -> 0xFFFED83D; case LIME -> 0xFF80C71F; case PINK -> 0xFFF38BAA; case GRAY -> 0xFF474F52; case LIGHT_GRAY -> 0xFF9D9D97; case CYAN -> 0xFF169C9C; case PURPLE -> 0xFF8932B8; case BLUE -> 0xFF3C44AA; case BROWN -> 0xFF835432; case GREEN -> 0xFF5E7C16; case RED -> 0xFFB02E26; case BLACK -> 0xFF1D1D21; };
        return new float[]{((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F};
    }

    @Override
    public float getWalkDist(Player player) {
        return player.moveDist;
    }

    @Override
    public int getWaterColor(Level level, BlockPos pos) {
        return (level != null && pos != null && level.isClientSide())
                ? com.kingodogo.buildscape.adapter.client.ClientWorldHooks.getWaterColor(level, pos)
                : 0x3F76E4;
    }

    @Override
    public float getWalkDistO(Player player) {
        return Math.max(0.0F, player.moveDist - (float) (Math.hypot(player.getX() - player.xo, player.getZ() - player.zo) * 0.6D));
    }

    @Override
    public void registerCommonLifecycleInteractions() {
        registerFlowerPotPlants();
    }

    /**
     * Registration that needs bound item components. 26.3 binds them only when the server resources
     * load (after mod initialisation) and binds them again on every data reload, so a loader calls this
     * at server starting and after each data pack reload.
     */
    public void registerDeferredServerData(net.minecraft.server.MinecraftServer server) {
        registerCompostables();
        registerCookingFuels();
    }

    private void registerFlowerPotPlants() {
        registerPot(Blocks.BUSH, "potted_bush");
        registerPot(Blocks.SHORT_DRY_GRASS, "potted_dry_grass");
        registerPot(Blocks.TALL_DRY_GRASS, "potted_tall_dry_grass");
        registerPot(Blocks.FIREFLY_BUSH, "potted_firefly_bush");
        registerPot(Blocks.WILDFLOWERS, "potted_wildflowers");
        registerPot(Blocks.LEAF_LITTER, "potted_leaf_litter");
        registerPot(Blocks.CACTUS_FLOWER, "potted_cactus_flower");
        registerPot("red_bush", "potted_red_bush");
        registerPot("frost_rose", "potted_frost_rose");
        registerPot("red_monets", "potted_red_monets");
        registerPot("blue_monets", "potted_blue_monets");
        registerPot("purple_monets", "potted_purple_monets");
        registerPot("light_blue_monets", "potted_light_blue_monets");
        registerPot("pink_monets", "potted_pink_monets");
        registerPot("yellow_monets", "potted_yellow_monets");
        registerPot("poplar_sapling", "potted_poplar_sapling");
        registerPot("clover", "potted_clover");
        registerPot("snowy_bush", "potted_snowy_bush");
        registerPot("snowy_short_grass", "potted_snowy_short_grass");
        registerPot("snowy_tall_grass", "potted_snowy_tall_grass");
        registerPot("snowy_fern", "potted_snowy_fern");
        registerPot("snowy_large_fern", "potted_snowy_large_fern");
    }

    private void registerPot(String flowerId, String pottedId) {
        Block flower = getBlock(new CommonId("buildscape", flowerId));
        registerPot(flower, pottedId);
    }

    private void registerPot(Block flower, String pottedId) {
        Block potted = getBlock(new CommonId("buildscape", pottedId));
        if (flower != null && flower != Blocks.AIR && potted != null && potted != Blocks.AIR) {
            try {
                Identifier flowerKey = BuiltInRegistries.BLOCK.getKey(flower);
                try {
                    java.lang.reflect.Method addPlant = net.minecraft.world.level.block.FlowerPotBlock.class
                            .getMethod("addPlant", Identifier.class, java.util.function.Supplier.class);
                    java.util.function.Supplier<? extends Block> potSupplier = () -> potted;
                    addPlant.invoke(Blocks.FLOWER_POT, flowerKey, potSupplier);
                    return;
                } catch (NoSuchMethodException ignored) {
                    // Fabric / NeoForge / vanilla path uses the static content map.
                }
                for (java.lang.reflect.Field f : net.minecraft.world.level.block.FlowerPotBlock.class.getDeclaredFields()) {
                    if (java.util.Map.class.isAssignableFrom(f.getType()) && java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        @SuppressWarnings("unchecked")
                        java.util.Map<Block, Block> map = (java.util.Map<Block, Block>) f.get(null);
                        if (map != null) {
                            map.put(flower, potted);
                            break;
                        }
                    }
                }
            } catch (Throwable exception) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed in 26.x registerPot", exception);
            }
        }
    }

    private static final java.util.Map<String, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider>> COMPOSTABLE_LAYERS = buildCompostableLayers();

    private static java.util.Map<String, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider>> buildCompostableLayers() {
        var low = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COMPOSTABLE_LOW;
        var lowMedium = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COMPOSTABLE_LOW_MEDIUM;
        var medium = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COMPOSTABLE_MEDIUM;
        var map = new java.util.HashMap<String, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider>>();
        map.put("red_rose_vines", lowMedium);
        map.put("black_rose_vines", lowMedium);
        map.put("blue_rose_vines", lowMedium);
        map.put("white_rose_vines", lowMedium);
        map.put("frost_rose", medium);
        map.put("red_monets", medium);
        map.put("blue_monets", medium);
        map.put("purple_monets", medium);
        map.put("light_blue_monets", medium);
        map.put("pink_monets", medium);
        map.put("yellow_monets", medium);
        map.put("red_petal", medium);
        map.put("blue_petal", medium);
        map.put("orange_petal", medium);
        map.put("purple_petal", medium);
        map.put("red_spore_blossom", medium);
        map.put("cyan_spore_blossom", medium);
        map.put("blue_spore_blossom", medium);
        map.put("purple_spore_blossom", medium);
        map.put("orange_spore_blossom", medium);
        map.put("snowy_short_grass", low);
        map.put("snowy_tall_grass", low);
        map.put("snowy_fern", low);
        map.put("snowy_large_fern", low);
        map.put("snowy_bush", low);
        map.put("snowy_oak_leaves", low);
        map.put("snowy_spruce_leaves", low);
        map.put("snowy_birch_leaves", low);
        map.put("snowy_jungle_leaves", low);
        map.put("snowy_acacia_leaves", low);
        map.put("snowy_dark_oak_leaves", low);
        map.put("snowy_mangrove_leaves", low);
        map.put("snowy_azalea_leaves", low);
        map.put("snowy_flowering_azalea_leaves", low);
        map.put("brown_mushroom_shelves", medium);
        map.put("red_mushroom_shelves", medium);
        return java.util.Collections.unmodifiableMap(map);
    }

    private void registerCompostables() {
        for (var entry : COMPOSTABLE_LAYERS.entrySet()) {
            registerCompost(entry.getKey(), entry.getValue());
        }
    }

    private void registerCompost(String itemId,
            net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider> layers) {
        Item item = getItem(new CommonId("buildscape", itemId));
        if (item != null && item != net.minecraft.world.item.Items.AIR
                && !item.components().has(net.minecraft.core.component.DataComponents.COMPOSTABLE)) {
            var components = net.minecraft.core.component.DataComponentMap.builder().addAll(item.components())
                    .set(net.minecraft.core.component.DataComponents.COMPOSTABLE,
                            new net.minecraft.world.item.component.Compostable(layers)).build();
            item.builtInRegistryHolder().bindComponents(components);
        }
    }

    private void registerCookingFuels() {
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier key = BuiltInRegistries.ITEM.getKey(item);
            if (key == null || !com.kingodogo.buildscape.BuildscapeCommon.MOD_ID.equals(key.getNamespace())) continue;
            if (item == net.minecraft.world.item.Items.AIR) continue;
            if (item.components().has(net.minecraft.core.component.DataComponents.COOKING_FUEL)) continue;
            var holder = item.builtInRegistryHolder();
            String path = key.getPath();
            if (path.contains("crimson") || path.contains("warped")) continue;
            net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider> burnTime = null;
            if (holder.is(net.minecraft.tags.ItemTags.WOODEN_SLABS)) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_WOOD_SLABS;
            } else if (holder.is(net.minecraft.tags.ItemTags.LOGS_THAT_BURN)
                    || holder.is(net.minecraft.tags.ItemTags.PLANKS)
                    || holder.is(net.minecraft.tags.ItemTags.WOODEN_STAIRS)
                    || holder.is(net.minecraft.tags.ItemTags.WOODEN_FENCES)
                    || holder.is(net.minecraft.tags.ItemTags.FENCE_GATES)
                    || holder.is(net.minecraft.tags.ItemTags.WOODEN_TRAPDOORS)
                    || holder.is(net.minecraft.tags.ItemTags.WOODEN_PRESSURE_PLATES)) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_WOOD_BLOCKS;
            } else if (holder.is(net.minecraft.tags.ItemTags.WOODEN_DOORS)
                    || holder.is(net.minecraft.tags.ItemTags.SIGNS)) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_WOOD_ITEMS_SMALL;
            } else if (holder.is(net.minecraft.tags.ItemTags.HANGING_SIGNS)) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_HANGING_SIGNS;
            } else if (holder.is(net.minecraft.tags.ItemTags.WOODEN_BUTTONS)
                    || holder.is(net.minecraft.tags.ItemTags.SAPLINGS)) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL;
            } else if (holder.is(net.minecraft.tags.ItemTags.BOATS)
                    || holder.is(net.minecraft.tags.ItemTags.CHEST_BOATS)) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_BOATS;
            } else if (holder.is(net.minecraft.tags.ItemTags.WOOL)
                    || holder.is(net.minecraft.tags.ItemTags.WOOL_STAIRS)) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_WOOL;
            } else if (holder.is(net.minecraft.tags.ItemTags.WOOL_SLABS)) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_WOOL_SLABS;
            } else if (holder.is(net.minecraft.tags.ItemTags.WOOL_CARPETS)) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_WOOL_CARPETS;
            } else if ((path.contains("ashpen") && path.endsWith("_slab"))
                    || path.equals("bamboo_block_slab")
                    || path.equals("stripped_bamboo_block_slab")) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_WOOD_SLABS;
            } else if (path.endsWith("_fence_gate")) {
                burnTime = net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.COOKING_TIME_WOOD_BLOCKS;
            }
            if (burnTime != null) {
                var components = net.minecraft.core.component.DataComponentMap.builder().addAll(item.components())
                        .set(net.minecraft.core.component.DataComponents.COOKING_FUEL,
                                new net.minecraft.world.item.component.CookingFuel(
                                        burnTime,
                                        net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER))
                        .build();
                holder.bindComponents(components);
            }
        }
    }

    public void registerExperienceCauldronInteractions(java.util.function.BiConsumer<Item,
            net.minecraft.core.cauldron.CauldronInteraction> registrar) {
        Item xpBucket = getItem(new CommonId("buildscape", "experience_bucket"));
        Block xpCauldron = getBlock(new CommonId("buildscape", "experience_cauldron"));
        if (xpBucket == null || xpBucket == net.minecraft.world.item.Items.AIR
                || xpCauldron == null || xpCauldron == net.minecraft.world.level.block.Blocks.AIR) {
            throw new IllegalStateException("Experience cauldron entries are not registered");
        }
        registrar.accept(xpBucket, (net.minecraft.core.cauldron.CauldronInteraction) (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide()) {
                player.awardStat(net.minecraft.stats.Stats.FILL_CAULDRON);
                level.setBlockAndUpdate(pos, xpCauldron.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(
                        stack, player, new ItemStack(net.minecraft.world.item.Items.BUCKET)));
            }
            return sidedSuccess(level.isClientSide());
        });
        registrar.accept(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE, (net.minecraft.core.cauldron.CauldronInteraction) (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide()) {
                player.awardStat(net.minecraft.stats.Stats.FILL_CAULDRON);
                level.setBlockAndUpdate(pos, xpCauldron.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 1));
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(
                        stack, player, new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE)));
            }
            return sidedSuccess(level.isClientSide());
        });
    }

    @Override public void renderModelPart(net.minecraft.client.model.geom.ModelPart part, com.mojang.blaze3d.vertex.PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderModelPart(part, poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha); }

    @Override public int getRenderDistanceChunks() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getRenderDistanceChunks(); }

    @Override public void renderLineBox(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderLineBox(poseStack, bufferSource, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, a); }

    @Override public void renderFillBox(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) { com.kingodogo.buildscape.adapter.client.ClientWorldHooks.renderFillBox(poseStack, bufferSource, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, a); }

    @Override public boolean isScreenOpen() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.isScreenOpen(); }
    @Override public boolean isKeyDown(int key) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.isKeyDown(key); }

    @Override public net.minecraft.world.phys.Vec3 getCameraPosition(net.minecraft.client.Camera camera) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getCameraPosition(camera); }
    @Override public net.minecraft.world.phys.Vec3 getMainCameraPosition() { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getMainCameraPosition(); }

    @Override public void renderFallingIcicleBlock(net.minecraft.world.level.Level level, net.minecraft.world.level.block.state.BlockState blockState, net.minecraft.core.BlockPos blockPos, net.minecraft.core.BlockPos startPos, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderFallingIcicleBlock(level, blockState, blockPos, startPos, poseStack, bufferSource); }

    @Override
    public int getLightColor(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        if (level == null || pos == null) return 0;
        int blockLight = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos);
        int skyLight = level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos);
        return (skyLight << 20) | (blockLight << 4);
    }

    @Override
    public boolean isMapItemWithData(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level) {
        if (stack == null || stack.isEmpty() || level == null) return false;
        return stack.getItem() instanceof net.minecraft.world.item.MapItem && net.minecraft.world.item.MapItem.getSavedData(stack, level) != null;
    }






    @Override public void renderColoredFrame(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight, Object backTexture, boolean hasMap) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderColoredFrame(poseStack, bufferSource, packedLight, backTexture, hasMap); }

    @Override public void renderColoredFrameItem(com.kingodogo.buildscape.entity.ColoredItemFrameEntity entity, net.minecraft.world.item.ItemStack itemStack, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight, boolean isMap, boolean isInvisible) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderColoredFrameItem(entity, itemStack, poseStack, bufferSource, packedLight, isMap, isInvisible); }

    @Override public void renderStockingQuad(com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight, Object texture, boolean flipped) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderStockingQuad(poseStack, bufferSource, packedLight, texture, flipped); }

    @Override public void renderBlockModel(net.minecraft.world.level.block.state.BlockState blockState, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderBlockModel(blockState, poseStack, bufferSource, light, overlay); }

    @Override public void renderBlockModelWithTint(net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos, net.minecraft.world.level.Level level, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderBlockModelWithTint(state, pos, level, poseStack, bufferSource, light, overlay); }

    @Override public void renderColoredQuad(com.mojang.blaze3d.vertex.PoseStack poseStack, Object buffer,
                                  float x0, float y0, float z0, float u0, float v0,
                                  float x1, float y1, float z1, float u1, float v1,
                                  float x2, float y2, float z2, float u2, float v2,
                                  float x3, float y3, float z3, float u3, float v3,
                                  float r, float g, float b, float a,
                                  int light, int overlay,
                                  float nx, float ny, float nz) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderColoredQuad(poseStack, buffer, x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, r, g, b, a, light, overlay, nx, ny, nz); }

    @Override public void renderJarFluid(com.kingodogo.buildscape.block.GlassJarBlockEntity blockEntity, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderJarFluid(blockEntity, poseStack, bufferSource, light, overlay); }

    @Override public void renderGlassJar(com.kingodogo.buildscape.block.GlassJarBlockEntity blockEntity, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int combinedLight, int combinedOverlay) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderGlassJar(blockEntity, partialTicks, poseStack, bufferSource, combinedLight, combinedOverlay); }

    @Override public void renderWobblyBlock(net.minecraft.world.level.block.state.BlockState state, long currentTick, long wobbleStartTick, boolean hasWobble, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int light, int overlay) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderWobblyBlock(state, currentTick, wobbleStartTick, hasWobble, partialTicks, poseStack, bufferSource, light, overlay); }


    @Override public void registerMenuScreens() { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.registerMenuScreens(); }

    @Override public void registerRenderers() { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.registerRenderers(); }

    @Override
    public void registerLayerDefinitions(java.util.function.BiConsumer<Object, java.util.function.Supplier<Object>> registrar) {
    }

    @Override
    @SuppressWarnings("unchecked")
    public void registerEntityAttributes(java.util.function.BiConsumer<net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>, net.minecraft.world.entity.ai.attributes.AttributeSupplier> consumer) {
        net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity> homemaker = (net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>) getWanderingHomemakerEntityType();
        net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity> festive = (net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>) getFestiveWanderingHomemakerEntityType();
        net.minecraft.world.entity.ai.attributes.AttributeSupplier supplier = net.minecraft.world.entity.Mob.createMobAttributes().build();
        if (homemaker != null) consumer.accept(homemaker, supplier);
        if (festive != null) consumer.accept(festive, supplier);
    }

    @Override public void renderEntity(net.minecraft.world.entity.Entity entity, double x, double y, double z, float yaw, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, Object bufferSource, int packedLight) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderEntity(entity, x, y, z, yaw, partialTicks, poseStack, bufferSource, packedLight); }

    @Override public com.mojang.blaze3d.vertex.VertexConsumer getTranslucentBuffer(Object bufferSource) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getTranslucentBuffer(bufferSource); }

    @Override public net.minecraft.client.renderer.texture.TextureAtlasSprite getBlockAtlasSprite(CommonId id) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getBlockAtlasSprite(id); }

    @Override public boolean isTranslucent(net.minecraft.world.level.block.state.BlockState state) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.isTranslucent(state); }


    @Override public BlockColorSample sampleBlockColor(net.minecraft.world.level.block.state.BlockState state) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.sampleBlockColor(state); }



    @Override public net.minecraft.client.gui.screens.Screen createConfigScreen(net.minecraft.client.gui.screens.Screen parent) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.createConfigScreen(parent); }

    @Override public net.minecraft.client.gui.components.Button createButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.createButton(x, y, width, height, message, onPress); }

    @Override public net.minecraft.client.gui.components.Button createCustomButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, net.minecraft.client.gui.components.Button.OnPress onPress, com.kingodogo.buildscape.client.screen.widget.CustomButtonRenderer renderer) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.createCustomButton(x, y, width, height, message, onPress, renderer); }

    @Override public net.minecraft.client.gui.screens.Screen wrapScreen(net.minecraft.network.chat.Component title, net.minecraft.client.gui.screens.Screen parent, com.kingodogo.buildscape.client.screen.IScreenDelegate delegate) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.wrapScreen(title, parent, delegate); }

    @Override public void renderGuiItem(Object poseStackOrGraphics, net.minecraft.world.item.ItemStack stack, int x, int y) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderGuiItem(poseStackOrGraphics, stack, x, y); }

    @Override public void renderGuiItemDecorations(Object poseStackOrGraphics, net.minecraft.client.gui.Font font, net.minecraft.world.item.ItemStack stack, int x, int y) { com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderGuiItemDecorations(poseStackOrGraphics, font, stack, x, y); }

    @Override public java.util.List<net.minecraft.network.chat.Component> getTooltipFromItem(net.minecraft.world.item.ItemStack stack) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.getTooltipFromItem(stack); }

    @Override public net.minecraft.client.gui.components.AbstractWidget wrapCustomWidget(int x, int y, int width, int height, net.minecraft.network.chat.Component message, com.kingodogo.buildscape.client.screen.widget.ICustomWidget customWidget) { return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.wrapCustomWidget(x, y, width, height, message, customWidget); }

    public static class ColoredItemFrameEntityImpl extends ItemFrame implements ColoredItemFrameEntity {

        private static final EntityDataAccessor<String> DATA_COLOR = SynchedEntityData
                .defineId(ColoredItemFrameEntityImpl.class, EntityDataSerializers.STRING);
        private static final EntityDataAccessor<String> DATA_PARTICLE_PATTERN = SynchedEntityData
                .defineId(ColoredItemFrameEntityImpl.class, EntityDataSerializers.STRING);
        private static final EntityDataAccessor<String> DATA_PARTICLE_COLORS = SynchedEntityData
                .defineId(ColoredItemFrameEntityImpl.class, EntityDataSerializers.STRING);

        public ColoredItemFrameEntityImpl(EntityType<? extends ItemFrame> entityType, Level level) {
            super(entityType, level);
        }

        public ColoredItemFrameEntityImpl(EntityType<? extends ItemFrame> entityType, Level level, BlockPos pos, Direction direction) {
            super(entityType, level, pos, direction);
        }

        public ColoredItemFrameEntityImpl(Level level, BlockPos pos, Direction direction, String color) {
            super((EntityType<? extends ItemFrame>) Services.PLATFORM.getColoredItemFrameEntityType(), level, pos, direction);
            this.setColorVariant(color);
            if ("invisible".equals(color)) {
                this.setInvisible(true);
            }
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
            super.defineSynchedData(builder);
            builder.define(DATA_COLOR, "white");
            builder.define(DATA_PARTICLE_PATTERN, "none");
            builder.define(DATA_PARTICLE_COLORS, "");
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
            this.getEntityData().set(DATA_COLOR, color != null ? color : "white");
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
        protected ItemStack getFrameItemStack() {
            return getFrameItemForColor(this.getColorVariant());
        }

        @Override
        public ItemStack getPickResult() {
            ItemStack frameItem = this.getFrameItemStack();
            ItemStack displayedItem = this.getItem();

            Services.PLATFORM.updateCustomData(frameItem, tag -> {
                if (!displayedItem.isEmpty()) {
                    CommonId itemId = Services.PLATFORM.getItemId(displayedItem.getItem());
                    if (itemId != null) {
                        tag.putString("ITEM", itemId.toString());
                    }
                }

                CompoundTag persistentData = Services.PLATFORM.getEntityData(this);
                String pattern = Services.PLATFORM.getTagString(persistentData, "BuildScapeParticlePattern", null);
                if (pattern != null) {
                    tag.putString("PATTERN", pattern);
                }

                List<String> colors = Services.PLATFORM.getTagStringList(persistentData, "BuildScapeParticleColors");
                if (!colors.isEmpty()) {
                    Services.PLATFORM.putTagStringList(tag, "COLORS", colors);
                }
            });

            return frameItem;
        }

        @Override
        protected void addAdditionalSaveData(ValueOutput output) {
            super.addAdditionalSaveData(output);
            output.putInt("DataVersion", net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version());
            output.putString("ColorVariant", this.getColorVariant());
            output.putString("BuildScapeParticlePattern", this.getParticlePattern());
            output.putString("BuildScapeParticleColorsRaw", this.getParticleColorsRaw());

            CompoundTag persistentData = Services.PLATFORM.getEntityData(this);
            String frameId = Services.PLATFORM.getTagString(persistentData, "BuildScapeFrameId", null);
            if (frameId != null) {
                output.putString("BuildScapeFrameId", frameId);
            }
        }

        @Override
        protected void readAdditionalSaveData(ValueInput input) {
            super.readAdditionalSaveData(input);
            int dataVersion = input.getIntOr("DataVersion", ValueInputData.PRE_26_2_ITEM_VERSION);
            input.child("Item").ifPresent(itemInput -> {
                if (ValueInputData.isLegacyStack(itemInput, dataVersion)) {
                    ItemStack upgraded = ValueInputData.readSavedItem(itemInput, dataVersion);
                    this.setItem(upgraded, false);
                }
            });
            this.setColorVariant(input.getStringOr("ColorVariant", "white"));
            this.setParticlePattern(input.getStringOr("BuildScapeParticlePattern", input.getStringOr("PATTERN", "none")));
            this.setParticleColorsRaw(input.getStringOr("BuildScapeParticleColorsRaw", ""));

            String frameId = input.getStringOr("BuildScapeFrameId", "");
            if (!frameId.isEmpty()) {
                CompoundTag persistentData = Services.PLATFORM.getEntityData(this);
                if (persistentData != null) {
                    persistentData.putString("BuildScapeFrameId", frameId);
                }
            }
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
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
            // The reference sends the immutable block state in the spawn packet, with no tracked fields.
        }

        @Override
        public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
            return false;
        }

        @Override
        public void tick() {
            if (!this.isNoGravity()) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.04D, 0.0D));
            }

            this.move(MoverType.SELF, this.getDeltaMovement());

            if (!this.level().isClientSide() && fallTime > 2) {
                checkEntityCollision();
                if (this.isRemoved()) return;
            }

            this.setDeltaMovement(this.getDeltaMovement().scale(0.98D));
            fallTime++;

            if (this.onGround() && !hasLanded) {
                hasLanded = true;
                if (!this.level().isClientSide() && !blockState.isAir()) {
                    breakAndDrop();
                }
                this.discard();
                return;
            }

            if (fallTime > 600 || this.getY() < this.level().getMinY() - 64) {
                this.discard();
            }
        }

        private void checkEntityCollision() {
            AABB boundingBox = this.getBoundingBox().inflate(0.25, 0.5, 0.25);
            Vec3 motion = this.getDeltaMovement();
            if (motion.y < 0) {
                boundingBox = boundingBox.expandTowards(0, motion.y, 0);
            }

            List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class, boundingBox);
            for (LivingEntity entity : entities) {
                float fallDistance = (float) (this.startPos != null ? this.startPos.getY() - this.getY() : fallTime * 0.04);
                float damage = Math.min(Math.max(2.0f, fallDistance * 2.0f), 40.0f);

                entity.hurt(this.level().damageSources().fallingStalactite(this), damage);
                entity.setDeltaMovement(entity.getDeltaMovement().add(0, -0.3, 0));

                if (!blockState.isAir()) {
                    breakAndDrop();
                }

                this.discard();
                return;
            }
        }

        private void breakAndDrop() {
            ItemStack itemStack = new ItemStack(blockState.getBlock().asItem(), 1);
            ItemEntity itemEntity = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), itemStack);
            itemEntity.setDefaultPickUpDelay();
            this.level().addFreshEntity(itemEntity);

            this.level().playSound(null, this.blockPosition(), com.kingodogo.buildscape.block.CustomSoundType.of(blockState, this.level()).getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
            this.level().levelEvent(2001, this.blockPosition(), Block.getId(blockState));
        }

        @Override
        protected void readAdditionalSaveData(ValueInput input) {
            this.blockState = input.read("BlockState", BlockState.CODEC).orElse(Blocks.ICE.defaultBlockState());
            if (this.blockState.isAir()) this.blockState = Blocks.ICE.defaultBlockState();
            this.fallTime = input.getIntOr("FallTime", 0);
            this.startPos = input.getInt("StartX")
                    .map(x -> new BlockPos(x, input.getIntOr("StartY", 0), input.getIntOr("StartZ", 0)))
                    .orElse(null);
        }

        @Override
        protected void addAdditionalSaveData(ValueOutput output) {
            output.store("BlockState", BlockState.CODEC, this.blockState);
            output.putInt("FallTime", this.fallTime);
            if (this.startPos != null) {
                output.putInt("StartX", this.startPos.getX());
                output.putInt("StartY", this.startPos.getY());
                output.putInt("StartZ", this.startPos.getZ());
            }
        }

        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener>
                getAddEntityPacket(net.minecraft.server.level.ServerEntity tracker) {
            return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(this, tracker, Block.getId(this.blockState));
        }

        @Override
        public void recreateFromPacket(net.minecraft.network.protocol.game.ClientboundAddEntityPacket packet) {
            super.recreateFromPacket(packet);
            this.blockState = Block.stateById(packet.getData());
        }

        @Override
        public boolean isAttackable() {
            // Like the reference, falling icicles are hazards rather than attackable targets.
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
            if (direction != null && direction.getAxis().isHorizontal()) {
                super.setDirection(direction);
                if (this.pos != null) {
                    this.recalculateBoundingBox();
                }
            }
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
            super.defineSynchedData(builder);
            builder.define(DATA_ITEM, ItemStack.EMPTY);
            builder.define(DATA_COLOR, "festive");
        }

        @Override
        public void setPos(double x, double y, double z) {
            super.setPos(x, y, z);
            this.recalculateBoundingBox();
        }

        @Override
        protected AABB calculateBoundingBox(BlockPos pos, Direction direction) {
            if (pos == null || direction == null) {
                return new AABB(this.getX(), this.getY(), this.getZ(), this.getX(), this.getY(), this.getZ());
            }

            double d0 = (double) pos.getX() + 0.5D;
            double d1 = (double) pos.getY() + 0.5D;
            double d2 = (double) pos.getZ() + 0.5D;
            double d4 = 12 % 32 == 0 ? 0.5D : 0.0D;
            double d5 = 16 % 32 == 0 ? 0.5D : 0.0D;

            d0 -= (double) direction.getStepX() * 0.46875D;
            d1 -= (double) direction.getStepY() * 0.46875D;
            d2 -= (double) direction.getStepZ() * 0.46875D;

            Direction offsetDir;
            if (direction.getAxis() == Direction.Axis.Y) {
                offsetDir = Direction.NORTH;
            } else {
                offsetDir = switch (direction) {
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

            double d6, d7, d8;
            if (direction.getAxis() == Direction.Axis.Z) {
                d6 = 12.0D;
                d7 = 16.0D;
                d8 = 2.0D;
            } else if (direction.getAxis() == Direction.Axis.X) {
                d6 = 2.0D;
                d7 = 16.0D;
                d8 = 12.0D;
            } else {
                d6 = 12.0D;
                d7 = 2.0D;
                d8 = 16.0D;
            }

            d6 /= 32.0D;
            d7 /= 32.0D;
            d8 /= 32.0D;

            return new AABB(d0 - d6, d1 - d7, d2 - d8, d0 + d6, d1 + d7, d2 + d8);
        }

        public int getWidth() {
            return 12;
        }

        public int getHeight() {
            return 16;
        }

        @Override
        public void dropItem(ServerLevel level, @Nullable Entity entity) {
            this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0F, 1.0F);
            this.dropItem(level, entity, true);
        }

        private void dropItem(ServerLevel level, @Nullable Entity entity, boolean dropSelf) {
            if (!level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ENTITY_DROPS)) {
                if (dropSelf) {
                    this.setItem(ItemStack.EMPTY);
                }
                return;
            }
            ItemStack storedItem = this.getItem().copy();
            this.setItem(ItemStack.EMPTY);
            if (entity instanceof Player player && player.hasInfiniteMaterials()) {
                return;
            }
            boolean hasSilkTouch = false;

            if (dropSelf && entity instanceof Player player) {
                ItemStack tool = player.getMainHandItem();
                if (Services.PLATFORM.hasSilkTouch(tool)) {
                    hasSilkTouch = true;
                }
            }

            if (dropSelf) {
                ItemStack stockingItem = getStockingItemForColor(this.getColorVariant());

                if (hasSilkTouch && !storedItem.isEmpty()) {
                    Services.PLATFORM.updateCustomData(stockingItem, tag -> {
                        CompoundTag storedTag = Services.PLATFORM.saveSingleItemStack(storedItem);
                        tag.put("StoredItem", storedTag);
                    });
                }

                this.spawnAtLocation(level, stockingItem);
            }

            if (!hasSilkTouch && !storedItem.isEmpty()) {
                this.spawnAtLocation(level, storedItem);
            }
        }

        @Override
        public void playPlacementSound() {
            this.playSound(SoundEvents.ITEM_FRAME_ADD_ITEM, 1.0F, 1.0F);
        }

        @Override
        public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
            ItemStack heldItem = player.getItemInHand(hand);
            ItemStack storedItem = this.getItem();

            if (heldItem.isEmpty() && player.isShiftKeyDown() && !storedItem.isEmpty()) {
                if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
                    ItemStack toGive = storedItem.copy();
                    this.setItem(ItemStack.EMPTY);

                    if (!player.getInventory().add(toGive)) {
                        ItemEntity itemEntity = new ItemEntity(serverLevel, this.getX(), this.getY(), this.getZ(), toGive);
                        itemEntity.setDefaultPickUpDelay();
                        serverLevel.addFreshEntity(itemEntity);
                    }

                    this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0F, 1.0F);
                }
                return InteractionResult.SUCCESS;
            }

            if (!heldItem.isEmpty()) {
                if (storedItem.isEmpty()) {
                    if (!this.level().isClientSide()) {
                        ItemStack toStore = heldItem.copy();
                        int maxStack = toStore.getMaxStackSize();
                        int toTake = player.isShiftKeyDown() ? Math.min(heldItem.getCount(), maxStack) : 1;
                        toStore.setCount(toTake);
                        this.setItem(toStore, true);
                        if (!player.getAbilities().instabuild) {
                            heldItem.shrink(toTake);
                            if (heldItem.isEmpty()) {
                                player.setItemInHand(hand, ItemStack.EMPTY);
                            }
                        }
                    }
                    return InteractionResult.SUCCESS;
                } else if (Services.PLATFORM.isSameItemSameComponents(storedItem, heldItem)
                        && storedItem.getCount() < storedItem.getMaxStackSize()) {
                    if (!this.level().isClientSide()) {
                        int maxStack = storedItem.getMaxStackSize();
                        int spaceAvailable = maxStack - storedItem.getCount();
                        int toAdd = player.isShiftKeyDown() ? Math.min(heldItem.getCount(), spaceAvailable) : 1;
                        int canAdd = Math.min(toAdd, spaceAvailable);
                        storedItem.grow(canAdd);
                        this.setItem(storedItem, true);
                        if (!player.getAbilities().instabuild) {
                            heldItem.shrink(canAdd);
                            if (heldItem.isEmpty()) {
                                player.setItemInHand(hand, ItemStack.EMPTY);
                            }
                        }
                    }
                    return InteractionResult.SUCCESS;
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
            this.getEntityData().set(DATA_ITEM, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
            if (!stack.isEmpty() && update) {
                this.playSound(SoundEvents.ITEM_FRAME_ADD_ITEM, 1.0F, 1.0F);
            }
            if (update && this.pos != null) {
                this.level().updateNeighbourForOutputSignal(this.pos, Blocks.AIR);
            }
        }

        @Override
        protected void addAdditionalSaveData(ValueOutput output) {
            super.addAdditionalSaveData(output);
            output.putInt("DataVersion", net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version());
            ItemStack storedItem = this.getItem();
            if (!storedItem.isEmpty()) {
                output.store("Item", ItemStack.CODEC, storedItem);
            }
            output.store("Facing", Direction.LEGACY_ID_CODEC, this.getDirection());
            output.putString("ColorVariant", this.getColorVariant());
        }

        @Override
        protected void readAdditionalSaveData(ValueInput input) {
            super.readAdditionalSaveData(input);
            int dataVersion = input.getIntOr("DataVersion", ValueInputData.PRE_26_2_ITEM_VERSION);
            input.read("Facing", Direction.LEGACY_ID_CODEC).ifPresent(this::setDirection);
            ItemStack item = input.child("Item")
                    .map(itemInput -> ValueInputData.readSavedItem(itemInput, dataVersion))
                    .orElse(ItemStack.EMPTY);
            this.setItem(item, false);
            this.setColorVariant(input.getStringOr("ColorVariant", "festive"));
        }

        @Override
        public boolean survives() {
            if (this.level().noCollision(this, this.getPopBox()) == false) {
                return false;
            } else {
                BlockPos blockpos = this.pos.relative(this.getDirection().getOpposite());
                if (!this.level().getBlockState(blockpos).isSolid()) {
                    return false;
                } else {
                    return this.canCoexist(true);
                }
            }
        }

        @Override
        public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
            if (this.isInvulnerableToBase(source)) {
                return false;
            } else if (level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ENTITY_DROPS)
                    && !source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION) && !this.getItem().isEmpty()
                    && !(source.getEntity() instanceof Player silkPlayer && Services.PLATFORM.hasSilkTouch(silkPlayer.getMainHandItem()))) {
                this.dropItem(level, source.getEntity(), false);
                this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0F, 1.0F);
                return true;
            } else {
                return super.hurtServer(level, source, amount);
            }
        }

        @Override
        public ItemStack getPickResult() {
            ItemStack result = getStockingItemForColor(this.getColorVariant());
            ItemStack storedItem = this.getItem();
            if (!storedItem.isEmpty()) {
                Services.PLATFORM.updateCustomData(result, tag -> {
                    CompoundTag storedTag = Services.PLATFORM.saveSingleItemStack(storedItem);
                    tag.put("StoredItem", storedTag);
                });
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

        public FestiveWanderingHomemakerEntityImpl(Level level) {
            this(EntityTypes.WANDERING_TRADER, level);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!this.level().isClientSide()) {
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
        protected void addAdditionalSaveData(ValueOutput output) {
            if (!this.level().isClientSide()) {
                this.getOffers();
            }
            super.addAdditionalSaveData(output);
            output.putInt("DataVersion", net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version());
            output.putInt("DespawnDelay", this.despawnDelay);
            output.putBoolean("AllTradesExhausted", this.allTradesExhausted);
        }

        @Override
        protected void readAdditionalSaveData(ValueInput input) {
            super.readAdditionalSaveData(input);
            MerchantOffers upgradedOffers = ValueInputData.readUpgradedLegacyOffers(
                    input, ValueInputData.PRE_26_2_ITEM_VERSION);
            if (upgradedOffers != null) {
                this.offers = upgradedOffers;
            }
            this.despawnDelay = input.getIntOr("DespawnDelay", 48000);
            this.allTradesExhausted = input.getBooleanOr("AllTradesExhausted", false);
        }

        @Override
        protected void updateTrades(ServerLevel serverLevel) {
            MerchantOffers offers = this.getOffers();
            offers.clear();

            java.util.Random rand = new java.util.Random(this.getRandom().nextLong());
            List<MerchantOffer> list = WanderingHomemakerTrades.getFestiveTrades(rand, false);
            Collections.shuffle(list, rand);
            for (int j = 0; j < Math.min(6, list.size()); j++) {
                offers.add(list.get(j));
            }

            LocalDate today = LocalDate.now();
            int month = today.getMonthValue();
            int day = today.getDayOfMonth();
            int rareChance = (month == 12 && day == 25) ? 15 : 250;
            if (this.getRandom().nextInt(rareChance) == 0) {
                offers.add(Services.PLATFORM.createMerchantOffer(
                        new ItemStack(Items.DIAMOND, 5),
                        new ItemStack(Services.PLATFORM.getItem(new CommonId("buildscape", "frost_rose")), 1),
                        5, 1, 0.05f));
            }
        }
    }


    public static class PoplarBoatEntityImpl extends Boat implements PoplarBoatEntity {

        public PoplarBoatEntityImpl(EntityType<? extends Boat> entityType, Level level) {
            super(entityType, level, () -> Services.PLATFORM.getItem(new CommonId("buildscape", "poplar_boat")));
        }

        @SuppressWarnings("unchecked")
        public PoplarBoatEntityImpl(Level level, double x, double y, double z) {
            this((EntityType<? extends Boat>) Services.PLATFORM.getPoplarBoatEntityType(), level);
            this.setPos(x, y, z);
            this.xo = x;
            this.yo = y;
            this.zo = z;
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
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
            // The reference seat has no custom synched data; it only carries a passenger.
        }

        @Override
        public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
            return false;
        }

        @Override
        protected void readAdditionalSaveData(ValueInput input) {
            // The reference seat has no custom persistent state beyond Entity's position/passengers.
        }

        @Override
        protected void addAdditionalSaveData(ValueOutput output) {
            // The reference seat has no custom persistent state beyond Entity's position/passengers.
        }

        @Override
        public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
            BlockPos blockPos = new BlockPos(
                    (int) Math.floor(this.getX()),
                    (int) Math.floor(this.getY() + 0.1D),
                    (int) Math.floor(this.getZ()));
            BlockState state = this.level().getBlockState(blockPos);
            double topY = state.getCollisionShape(this.level(), blockPos).max(Direction.Axis.Y);
            if (passenger != null && Double.isFinite(topY) && topY > 0.0D) {
                Vec3 candidate = new Vec3(this.getX(), blockPos.getY() + topY, this.getZ());
                if (net.minecraft.world.entity.vehicle.DismountHelper.canDismountTo(
                        this.level(), candidate, passenger, passenger.getPose())) {
                    return candidate;
                }
            }
            return super.getDismountLocationForPassenger(passenger);
        }

        @Override
        public void tick() {
            super.tick();
            if (!this.level().isClientSide()) {
                if (this.getPassengers().isEmpty()
                        || !com.kingodogo.buildscape.entity.SeatEntity.isSeatSupported(this.level(), this)) {
                    this.ejectPassengers();
                    this.discard();
                }
            }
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
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
            builder.define(COLOR, net.minecraft.world.item.DyeColor.WHITE.getId());
        }

        @Override
        protected void readAdditionalSaveData(ValueInput input) {
            this.supportPos = BlockPos.of(input.getLongOr("SupportPos", 0L));
            this.supportLocalX = input.getDoubleOr("SupportLocalX", 0.5);
            this.supportLocalZ = input.getDoubleOr("SupportLocalZ", 0.5);
            this.entityData.set(COLOR, input.getIntOr("Color", 0));
        }

        @Override
        protected void addAdditionalSaveData(ValueOutput output) {
            output.putLong("SupportPos", this.supportPos.asLong());
            output.putDouble("SupportLocalX", this.supportLocalX);
            output.putDouble("SupportLocalZ", this.supportLocalZ);
            output.putInt("Color", this.entityData.get(COLOR));
        }

        @Override
        public void tick() {
            super.tick();
            if (!this.isNoGravity()) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.04D, 0.0D));
            }
            this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(this.onGround() ? 0.7D : 0.98D));
            if (!this.level().isClientSide() && this.tickCount % SUPPORT_CHECK_INTERVAL == 0) {
                this.refreshSupport();
            }
        }

        private void refreshSupport() {
            BlockState support = this.level().getBlockState(this.supportPos);
            double supportHeight = com.kingodogo.buildscape.block.CushionSurface.topAt(
                    support.getShape(this.level(), this.supportPos), this.supportLocalX, this.supportLocalZ);
            if (Double.isNaN(supportHeight)) {
                this.dropAndDiscard();
                return;
            }
            this.setPos(this.supportPos.getX() + 0.5, this.supportPos.getY() + supportHeight, this.supportPos.getZ() + 0.5);
        }

        @Override
        public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.Vec3 location) {
            if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || player.isShiftKeyDown()) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            if (player.isPassenger() && !(player.getVehicle() instanceof SeatEntity)) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            java.util.List<Entity> seats = this.level().getEntitiesOfClass(Entity.class, this.getBoundingBox(),
                    seat -> seat instanceof SeatEntity && !seat.getPassengers().isEmpty());
            if (!seats.isEmpty()) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            if (!this.level().isClientSide()) {
                SeatEntity.createSeat(this.level(), this.getX(), this.getY() - 0.075, this.getZ(), player);
            }
            return Services.PLATFORM.sidedSuccess(this.level().isClientSide());
        }

        @Override
        public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
            if (this.isInvulnerableToBase(source)) return false;
            if (!this.isRemoved()) {
                if (source.getEntity() instanceof net.minecraft.world.entity.player.Player player
                        && player.getAbilities().instabuild) {
                    this.discard();
                } else {
                    this.dropAndDiscard();
                }
            }
            return true;
        }

        private void dropAndDiscard() {
            String itemId = this.getColor().getName() + "_cushion";
            net.minecraft.world.item.Item item = Services.PLATFORM.getItem(new com.kingodogo.buildscape.util.CommonId("buildscape", itemId));
            if (item != null && this.level() instanceof ServerLevel sLevel
                    && sLevel.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ENTITY_DROPS)) {
                this.spawnAtLocation(sLevel, new net.minecraft.world.item.ItemStack(item));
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
        public BlockState getRenderState() {
            String blockId = this.getColor().getName() + "_cushion";
            net.minecraft.world.level.block.Block block = Services.PLATFORM.getBlock(new com.kingodogo.buildscape.util.CommonId("buildscape", blockId));
            return block != null ? block.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
    }

    public static class WanderingHomemakerEntityImpl extends WanderingTrader implements WanderingHomemakerEntity {
        private int despawnDelay = 48000;
        private boolean allTradesExhausted = false;

        public WanderingHomemakerEntityImpl(EntityType<? extends WanderingTrader> type, Level level) {
            super(type, level);
        }

        public WanderingHomemakerEntityImpl(Level level) {
            this(EntityTypes.WANDERING_TRADER, level);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!this.level().isClientSide()) {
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
        protected void addAdditionalSaveData(ValueOutput output) {
            if (!this.level().isClientSide()) {
                this.getOffers();
            }
            super.addAdditionalSaveData(output);
            output.putInt("DataVersion", net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version());
            output.putInt("DespawnDelay", this.despawnDelay);
            output.putBoolean("AllTradesExhausted", this.allTradesExhausted);
        }

        @Override
        protected void readAdditionalSaveData(ValueInput input) {
            super.readAdditionalSaveData(input);
            MerchantOffers upgradedOffers = ValueInputData.readUpgradedLegacyOffers(
                    input, ValueInputData.PRE_26_2_ITEM_VERSION);
            if (upgradedOffers != null) {
                this.offers = upgradedOffers;
            }
            this.despawnDelay = input.getIntOr("DespawnDelay", 48000);
            this.allTradesExhausted = input.getBooleanOr("AllTradesExhausted", false);
        }

        @Override
        protected void updateTrades(ServerLevel serverLevel) {
            MerchantOffers offers = this.getOffers();
            offers.clear();

            List<MerchantOffer> list = WanderingHomemakerTrades.getStandardTrades();
            java.util.Random rand = new java.util.Random(this.getRandom().nextLong());
            Collections.shuffle(list, rand);
            for (int j = 0; j < Math.min(5, list.size()); j++) {
                offers.add(list.get(j));
            }

            if (this.getRandom().nextInt(5000) == 0) {
                offers.add(Services.PLATFORM.createMerchantOffer(
                        new ItemStack(Items.DIAMOND, 12),
                        new ItemStack(Services.PLATFORM.getItem(new CommonId("buildscape", "ancient_ashen_scroll")), 1),
                        1, 1, 0.0f));
            }
        }
    }

    @Override public Entity createArmorStandEntity(Level level, double x, double y, double z) {
        return com.kingodogo.buildscape.adapter.client.ClientPillarEntities.createArmorStand(level, x, y, z);
    }
    @Override public void setupArmorStand(Entity stand) {
        com.kingodogo.buildscape.adapter.client.ClientPillarEntities.setupArmorStand(stand);
    }
    @Override public void updateArmorStand(Entity stand, ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot, boolean standItem) {
        com.kingodogo.buildscape.adapter.client.ClientPillarEntities.updateArmorStand(stand, stack, slot, standItem);
    }
    // 26.4 attaches default entity_data to ordinary boats and minecarts as well, so gate on SpawnEggItem first.
    public static boolean isSpawnEggStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()
                || !(stack.getItem() instanceof net.minecraft.world.item.SpawnEggItem)) {
            return false;
        }
        net.minecraft.world.entity.EntityType<?> type = net.minecraft.world.item.component.TypedEntityData.getType(stack);
        return type != null && net.minecraft.world.item.SpawnEggItem.spawnsEntity(stack, type);
    }

    @Override public boolean isSpawnEgg(ItemStack stack) {
        return isSpawnEggStack(stack);
    }
    @Override public boolean isArmor(ItemStack stack) {
        return com.kingodogo.buildscape.adapter.client.ClientPillarEntities.isArmor(stack);
    }
    @Override public boolean isGui3dModel(Object model) {
        return com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.isGui3dModel(model);
    }
    @Override public Entity createMobPillarEntity(ItemStack egg, Level level, BlockPos pos, Object state) {
        return com.kingodogo.buildscape.adapter.client.ClientPillarEntities.createMob(egg, level, pos, state);
    }
    @Override public void applyMobState(Entity entity, Object state) {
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
            stack.remove(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
        } else {
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                    new net.minecraft.world.item.component.CustomModelData(
                            java.util.List.of(), java.util.List.of(), java.util.List.of(templateId), java.util.List.of()));
        }
    }

    @Override
    public net.minecraft.world.item.ItemStack createStringLightPreviewStack(net.minecraft.world.level.block.state.BlockState state, com.kingodogo.buildscape.block.StringLightShape shape) {
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(state.getBlock());
        boolean lit = state.hasProperty(com.kingodogo.buildscape.block.StringLightBlock.LIT)
                && state.getValue(com.kingodogo.buildscape.block.StringLightBlock.LIT);
        String key = lit ? shape.getId() + "_on" : shape.getId();
        int color = state.hasProperty(com.kingodogo.buildscape.block.StringLightBlock.STRING_COLOR)
                ? (0xFF000000 | state.getValue(com.kingodogo.buildscape.block.StringLightBlock.STRING_COLOR).getColor())
                : 0xFF07010C;
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                new net.minecraft.world.item.component.CustomModelData(
                        java.util.List.of(), java.util.List.of(), java.util.List.of(key), java.util.List.of(color)));
        return stack;
    }

    @Override
    public net.minecraft.world.item.ItemStack createStringLightDropStack(net.minecraft.world.level.block.state.BlockState state) {
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(state.getBlock());
        com.kingodogo.buildscape.block.StringLightShape shape = state.hasProperty(com.kingodogo.buildscape.block.StringLightBlock.SHAPE)
                ? state.getValue(com.kingodogo.buildscape.block.StringLightBlock.SHAPE)
                : com.kingodogo.buildscape.block.StringLightShape.DEFAULT;
        if (shape != com.kingodogo.buildscape.block.StringLightShape.DEFAULT) {
            stack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                    net.minecraft.world.item.component.BlockItemStateProperties.EMPTY.with(com.kingodogo.buildscape.block.StringLightBlock.SHAPE, shape));
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                    new net.minecraft.world.item.component.CustomModelData(
                            java.util.List.of(), java.util.List.of(), java.util.List.of(shape.getId()), java.util.List.of()));
        }
        return stack;
    }

    @Override
    public com.kingodogo.buildscape.block.StringLightShape getStringLightItemShape(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        net.minecraft.world.item.component.BlockItemStateProperties props = stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
        if (props != null) {
            return props.get(com.kingodogo.buildscape.block.StringLightBlock.SHAPE);
        }
        return null;
    }

    @Override
    public net.minecraft.world.item.BlockItem createStringLightBlockItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties) {
        return new net.minecraft.world.item.BlockItem(block, properties) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                com.kingodogo.buildscape.block.StringLightBlock.appendShapeTooltip(stack, tooltip);
                super.appendHoverText(stack, context, display, tooltip, flag);
            }
        };
    }

    @Override
    public net.minecraft.world.item.BlockItem createStarBlockItem(net.minecraft.world.level.block.Block block, net.minecraft.world.item.Item.Properties properties) {
        return new net.minecraft.world.item.BlockItem(block, properties) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                com.kingodogo.buildscape.block.StarBlock.appendShapeTooltip(stack, tooltip);
                super.appendHoverText(stack, context, display, tooltip, flag);
            }
        };
    }


    @Override
    public boolean hasVanillaRegistryEntry(String path) {
        net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.withDefaultNamespace(path);
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(id)
                || net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id);
    }

    @Override
    public void renderHudScaledItem(Object graphics, net.minecraft.world.item.ItemStack stack, int x, int y, float scale) {
        if (!isClient()) {
            return;
        }
        com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderHudScaledItem(graphics, stack, x, y, scale);
    }

    @Override
    public com.kingodogo.buildscape.block.StarShape getStarItemShape(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        net.minecraft.world.item.component.BlockItemStateProperties props =
                stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
        if (props == null) return null;
        return props.get(com.kingodogo.buildscape.block.StarBlock.SHAPE);
    }

    @Override
    public void setStarItemShape(net.minecraft.world.item.ItemStack stack, com.kingodogo.buildscape.block.StarShape shape) {
        applyStarItemShape(stack, shape);
    }

    static void applyStarItemShape(net.minecraft.world.item.ItemStack stack, com.kingodogo.buildscape.block.StarShape shape) {
        if (stack == null || stack.isEmpty() || shape == null) return;
        if (shape == com.kingodogo.buildscape.block.StarShape.CLASSIC) {
            net.minecraft.world.item.component.BlockItemStateProperties props =
                    stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
            String shapeKey = com.kingodogo.buildscape.block.StarBlock.SHAPE.getName();
            if (props == null || !props.properties().containsKey(shapeKey)) return;
            java.util.Map<String, String> remaining = new java.util.LinkedHashMap<>(props.properties());
            remaining.remove(shapeKey);
            if (remaining.isEmpty()) {
                stack.remove(net.minecraft.core.component.DataComponents.BLOCK_STATE);
            } else {
                stack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                        new net.minecraft.world.item.component.BlockItemStateProperties(remaining));
            }
            return;
        }
        net.minecraft.world.item.component.BlockItemStateProperties props =
                stack.getOrDefault(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                        net.minecraft.world.item.component.BlockItemStateProperties.EMPTY);
        stack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                props.with(com.kingodogo.buildscape.block.StarBlock.SHAPE, shape));
    }

    public static void registerServerConfigReloadBroadcast() {
        com.kingodogo.buildscape.config.PillarParticleConfig.addConfigReloadCallback(remote -> {
            var server = com.kingodogo.buildscape.adapter.PacketFactory.getServer();
            if (!remote && server != null && server.isRunning()) {
                server.execute(() -> com.kingodogo.buildscape.network.PacketFactory.sendToAll(
                        new com.kingodogo.buildscape.network.SyncConfigPacket(
                                com.kingodogo.buildscape.config.PillarParticleConfig.getServerConfig())));
            }
        });
    }

    @Override
    public boolean isConnectedPoweredShelf(net.minecraft.world.level.block.state.BlockState state) {
        if (state == null || !(state.getBlock() instanceof net.minecraft.world.level.block.ShelfBlock)) {
            return false;
        }
        return state.hasProperty(net.minecraft.world.level.block.ShelfBlock.POWERED)
                && state.getValue(net.minecraft.world.level.block.ShelfBlock.POWERED)
                && state.hasProperty(net.minecraft.world.level.block.ShelfBlock.SIDE_CHAIN_PART)
                && state.getValue(net.minecraft.world.level.block.ShelfBlock.SIDE_CHAIN_PART).isConnected();
    }

}
