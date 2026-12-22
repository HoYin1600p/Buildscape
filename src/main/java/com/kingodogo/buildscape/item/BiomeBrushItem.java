package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.List;
public class BiomeBrushItem extends BiomeBrushItemBase {

    public enum BiomeBrushTier {
        COPPER(1024),
        DIAMOND(2048),
        NETHERITE(4096);

        private final int durability;

        BiomeBrushTier(int durability) {
            this.durability = durability;
        }

        public int getDurability() {
            return durability;
        }
    }

    public static final String KEY_BIOME = "CapturedBiome";
    public static final String KEY_POS1 = "Pos1";
    public static final String KEY_POS2 = "Pos2";
    public static final String KEY_POS1_DIMENSION = "Pos1Dimension";
    public static final String KEY_POS2_DIMENSION = "Pos2Dimension";
    public static final int MAX_HORIZONTAL_SIZE = 64;
    private static final int PAINT_COOLDOWN_TICKS = 5;
    private static final java.util.Map<java.util.UUID, Long> LAST_PAINT_TICK = new java.util.concurrent.ConcurrentHashMap<>();

    public static void clearCooldown(java.util.UUID playerId) {
        if (playerId != null) LAST_PAINT_TICK.remove(playerId);
    }

    public static void clearAllCooldowns() {
        LAST_PAINT_TICK.clear();
    }

    private final BiomeBrushTier tier;

    public BiomeBrushItem(BiomeBrushTier tier, Properties properties) {
        super(properties.stacksTo(1).durability(tier.getDurability()));
        this.tier = tier;
    }

    public BiomeBrushTier getTier() {
        return tier;
    }

    public int getEnchantmentValue() {
        return 14;
    }

    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return true;
    }

    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return switch (tier) {
            case COPPER -> repair.is(net.minecraft.world.item.Items.COPPER_INGOT);
            case DIAMOND -> repair.is(net.minecraft.world.item.Items.DIAMOND);
            case NETHERITE -> repair.is(net.minecraft.world.item.Items.NETHERITE_SCRAP);
        };
    }

    public boolean supportsEnchantment(ItemStack stack, Object enchantment) {
        return Services.PLATFORM.supportsBiomeBrushEnchantment(stack, enchantment);
    }

    public String getCapturedBiome(ItemStack stack) {
        CompoundTag tag = Services.PLATFORM.getCustomData(stack, false);
        return (tag != null && tag.contains(KEY_BIOME)) ? Services.PLATFORM.getTagString(tag, KEY_BIOME, null) : null;
    }

    public void setCapturedBiome(ItemStack stack, String biomeId) {
        Services.PLATFORM.updateCustomData(stack, tag -> tag.putString(KEY_BIOME, biomeId));
    }

    public void clearCapturedBiome(ItemStack stack, Player player) {
        Services.PLATFORM.updateCustomData(stack, tag -> tag.remove(KEY_BIOME));
        Component clearedMsg = com.kingodogo.buildscape.util.ComponentHelper.translatable("message.buildscape.biome_brush.cleared").withStyle(ChatFormatting.YELLOW);
        Services.PLATFORM.sendActionBarMessage(player, clearedMsg);
        Level pLevel = Services.PLATFORM.getEntityLevel(player);
        if (!pLevel.isClientSide()) {
            Services.PLATFORM.playWoolBreak(pLevel, player.getX(), player.getY(), player.getZ());
        }
    }

    private static boolean isInDimension(ItemStack stack, String key, String dimension) {
        CompoundTag tag = Services.PLATFORM.getCustomData(stack, false);
        if (tag == null || !tag.contains(key)) return true;
        return Services.PLATFORM.getTagString(tag, key, "").equals(dimension);
    }

    /** Reads a corner stored as a nested {X,Y,Z} compound (reference format), or the older flat keys. */
    private static BlockPos readCorner(CompoundTag tag, String key) {
        if (tag == null) return null;
        CompoundTag corner = Services.PLATFORM.getTagCompound(tag, key);
        if (corner != null) {
            return new BlockPos(
                    Services.PLATFORM.getTagInt(corner, "X", 0),
                    Services.PLATFORM.getTagInt(corner, "Y", 0),
                    Services.PLATFORM.getTagInt(corner, "Z", 0)
            );
        }
        if (tag.contains(key + "X")) {
            return new BlockPos(
                    Services.PLATFORM.getTagInt(tag, key + "X", 0),
                    Services.PLATFORM.getTagInt(tag, key + "Y", 0),
                    Services.PLATFORM.getTagInt(tag, key + "Z", 0)
            );
        }
        return null;
    }

    private static void writeCorner(CompoundTag tag, String key, BlockPos pos) {
        tag.remove(key + "X");
        tag.remove(key + "Y");
        tag.remove(key + "Z");
        CompoundTag corner = new CompoundTag();
        corner.putInt("X", pos.getX());
        corner.putInt("Y", pos.getY());
        corner.putInt("Z", pos.getZ());
        tag.put(key, corner);
    }

    public BlockPos getPos1(ItemStack stack) {
        return readCorner(Services.PLATFORM.getCustomData(stack, false), KEY_POS1);
    }

    public void setPos1(ItemStack stack, BlockPos pos, Player player) {
        String dimension = Services.PLATFORM.getDimensionId(Services.PLATFORM.getEntityLevel(player)).toString();
        Services.PLATFORM.updateCustomData(stack, tag -> {
            writeCorner(tag, KEY_POS1, pos);
            tag.putString(KEY_POS1_DIMENSION, dimension);
        });
        Component msg = ComponentHelper.translatable("message.buildscape.biome_brush.pos1", pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.WHITE);
        Services.PLATFORM.sendActionBarMessage(player, msg);
        Services.PLATFORM.playNoteBlockChime(Services.PLATFORM.getEntityLevel(player), pos, 1.0f);
    }

    public BlockPos getPos2(ItemStack stack) {
        return readCorner(Services.PLATFORM.getCustomData(stack, false), KEY_POS2);
    }

    public void setPos2(ItemStack stack, BlockPos pos, Player player) {
        String dimension = Services.PLATFORM.getDimensionId(Services.PLATFORM.getEntityLevel(player)).toString();
        // Holding left-click repeats this; an unchanged corner needs no rewrite, message or sound.
        if (pos.equals(getPos2(stack)) && isInDimension(stack, KEY_POS2_DIMENSION, dimension)) return;
        Services.PLATFORM.updateCustomData(stack, tag -> {
            writeCorner(tag, KEY_POS2, pos);
            tag.putString(KEY_POS2_DIMENSION, dimension);
        });
        Component msg = ComponentHelper.translatable("message.buildscape.biome_brush.pos2", pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.WHITE);
        Services.PLATFORM.sendActionBarMessage(player, msg);
        Services.PLATFORM.playNoteBlockChime(Services.PLATFORM.getEntityLevel(player), pos, 1.2f);

        BlockPos pos1 = getPos1(stack);
        if (pos1 != null) {
            int width = Math.abs(pos.getX() - pos1.getX()) + 1;
            int height = Math.abs(pos.getY() - pos1.getY()) + 1;
            int length = Math.abs(pos.getZ() - pos1.getZ()) + 1;
            long count = (long) width * height * length;
            Services.PLATFORM.playExperienceOrbPickup(Services.PLATFORM.getEntityLevel(player), player.getX(), player.getY(), player.getZ(), 0.5f, 0.8f);
            Services.PLATFORM.sendSystemMessage(player, ComponentHelper.translatable("message.buildscape.biome_brush.selection", width, height, length, count).withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockPos clickedPos = context.getClickedPos();

        if (!player.getAbilities().instabuild && stack.getDamageValue() >= stack.getMaxDamage()) {
            Services.PLATFORM.playDispenserFail(level, player.getX(), player.getY(), player.getZ());
            Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.translatable("message.buildscape.biome_brush.broken").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }

        if (player.isShiftKeyDown()) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }

            String biomeStr = getCapturedBiome(stack);
            BlockPos pos1 = getPos1(stack);
            BlockPos pos2 = getPos2(stack);

            if (biomeStr == null || pos1 == null || pos2 == null) {
                Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.translatable("message.buildscape.biome_brush.cannot_apply").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }

            CommonId biomeKey = CommonId.tryParse(biomeStr);
            if (biomeKey == null) return InteractionResult.FAIL;

            ServerLevel serverLevel = (ServerLevel) level;
            Holder<Biome> biomeHolder = Services.PLATFORM.getBiomeHolder(serverLevel, biomeKey);

            if (biomeHolder == null) {
                Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.translatable("message.buildscape.biome_brush.invalid_biome", biomeStr).withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }

            int minX = Math.min(pos1.getX(), pos2.getX());
            int maxX = Math.max(pos1.getX(), pos2.getX());
            int minY = Math.min(pos1.getY(), pos2.getY());
            int maxY = Math.max(pos1.getY(), pos2.getY());
            int minZ = Math.min(pos1.getZ(), pos2.getZ());
            int maxZ = Math.max(pos1.getZ(), pos2.getZ());

            String currentDimension = Services.PLATFORM.getDimensionId(serverLevel).toString();
            if (!isInDimension(stack, KEY_POS1_DIMENSION, currentDimension)
                    || !isInDimension(stack, KEY_POS2_DIMENSION, currentDimension)) {
                Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.translatable("message.buildscape.biome_brush.wrong_dimension").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
            if ((long) maxX - minX + 1 > MAX_HORIZONTAL_SIZE || (long) maxZ - minZ + 1 > MAX_HORIZONTAL_SIZE) {
                Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.translatable("message.buildscape.biome_brush.too_large", MAX_HORIZONTAL_SIZE).withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }

            if (!(player instanceof ServerPlayer serverPlayer) || !player.mayBuild()
                    || player.distanceToSqr(pos1.getX() + 0.5, pos1.getY() + 0.5, pos1.getZ() + 0.5) > 64.0 * 64.0
                    || player.distanceToSqr(pos2.getX() + 0.5, pos2.getY() + 0.5, pos2.getZ() + 0.5) > 64.0 * 64.0
                    || level.isOutsideBuildHeight(minY) || level.isOutsideBuildHeight(maxY)) {
                Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.literal(
                        "Cannot paint: both corners must be within 64 blocks and you must have build permission.").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
            long now = serverLevel.getGameTime();
            Long lastPaint = LAST_PAINT_TICK.get(serverPlayer.getUUID());
            if (lastPaint != null && now >= lastPaint && now - lastPaint < PAINT_COOLDOWN_TICKS) {
                return InteractionResult.FAIL;
            }
            LAST_PAINT_TICK.put(serverPlayer.getUUID(), now);

            int affectedBlocks = 0;
            if (changesAnyColumn(serverLevel, biomeKey, minX, maxX, minZ, maxZ)) {
                if (!allColumnsPaintable(serverLevel, serverPlayer, stack, context.getClickedFace(),
                        minX, maxX, minY, maxY, minZ, maxZ)) {
                    Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.literal(
                            "Cannot paint: the selection includes an unloaded or protected column.").withStyle(ChatFormatting.RED));
                    return InteractionResult.FAIL;
                }
                affectedBlocks = paintColumns(serverLevel, player, stack, biomeKey, minX, maxX, minZ, maxZ);
            }

            Services.PLATFORM.playBoneMealUse(level, player.getX(), player.getY(), player.getZ());

            Component biomeName = ComponentHelper.translatable("biome." + biomeKey.getNamespace() + "." + biomeKey.getPath());
            Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.translatable("message.buildscape.biome_brush.applied", biomeName).withStyle(ChatFormatting.GREEN));
            Services.PLATFORM.sendSystemMessage(player, ComponentHelper.translatable("message.buildscape.biome_brush.applied_detail", affectedBlocks).withStyle(ChatFormatting.GREEN));

            Services.PLATFORM.updateCustomData(stack, tag -> {
                tag.remove(KEY_POS1);
                tag.remove(KEY_POS2);
                tag.remove(KEY_POS1 + "X");
                tag.remove(KEY_POS1 + "Y");
                tag.remove(KEY_POS1 + "Z");
                tag.remove(KEY_POS2 + "X");
                tag.remove(KEY_POS2 + "Y");
                tag.remove(KEY_POS2 + "Z");
                tag.remove(KEY_POS1_DIMENSION);
                tag.remove(KEY_POS2_DIMENSION);
            });

            return InteractionResult.SUCCESS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        String biomeStr = getCapturedBiome(stack);
        if (biomeStr == null) {
            Holder<Biome> biomeHolder = level.getBiome(clickedPos);
            CommonId biomeKey = Services.PLATFORM.getBiomeId(level, biomeHolder);
            if (biomeKey != null) {
                setCapturedBiome(stack, biomeKey.toString());
                Component biomeName = ComponentHelper.translatable("biome." + biomeKey.getNamespace() + "." + biomeKey.getPath());
                Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.translatable("message.buildscape.biome_brush.captured", biomeName).withStyle(ChatFormatting.GREEN));
                Services.PLATFORM.playDragonBreathFill(level, clickedPos);
                if (player instanceof ServerPlayer serverPlayer) {
                    Services.PLATFORM.awardAdvancement(serverPlayer, new CommonId("buildscape", "touch_grass"), "capture_biome");
                }
            }
        } else {
            setPos1(stack, clickedPos, player);
        }

        return InteractionResult.SUCCESS;
    }

    private static boolean changesAnyColumn(ServerLevel level, CommonId biome,
            int minX, int maxX, int minZ, int maxZ) {
        var tints = com.kingodogo.buildscape.biome.BiomeTintData.get(level);
        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                var columns = tints.getChunk(com.kingodogo.buildscape.biome.BiomeTintStore.chunkKey(chunkX, chunkZ));
                for (int x = Math.max(minX, chunkX << 4); x <= Math.min(maxX, (chunkX << 4) + 15); x++) {
                    for (int z = Math.max(minZ, chunkZ << 4); z <= Math.min(maxZ, (chunkZ << 4) + 15); z++) {
                        if (!biome.equals(columns.get(com.kingodogo.buildscape.biome.BiomeTintStore.columnIndex(x, z)))) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    // Protection checks fire a place event per position, so only a coarse grid (including the edges) is sampled.
    private static boolean allColumnsPaintable(ServerLevel level, ServerPlayer player, ItemStack stack,
            net.minecraft.core.Direction face, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                if (!level.hasChunkAt(new BlockPos(chunkX << 4, minY, chunkZ << 4))) return false;
            }
        }
        int maxWorldY = Services.PLATFORM.getMaxBuildHeight(level);
        if (level.isOutsideBuildHeight(maxWorldY)) maxWorldY--;
        int minWorldY = maxWorldY - level.getHeight() + 1;
        for (int x = minX; ; x = Math.min(maxX, x + 4)) {
            for (int z = minZ; ; z = Math.min(maxZ, z + 4)) {
                BlockPos bottom = new BlockPos(x, minY, z);
                BlockPos top = new BlockPos(x, maxY, z);
                if (!level.getWorldBorder().isWithinBounds(bottom)
                        || !canPaintAt(level, player, bottom, face, stack)
                        || (!bottom.equals(top) && !canPaintAt(level, player, top, face, stack))) return false;
                for (int y = minWorldY; y <= maxWorldY; y += 32) {
                    if (y != minY && y != maxY && !canPaintAt(level, player, new BlockPos(x, y, z), face, stack)) {
                        return false;
                    }
                }
                if (z == maxZ) break;
            }
            if (x == maxX) break;
        }
        return true;
    }

    private static int paintColumns(ServerLevel level, Player player, ItemStack stack, CommonId biome,
            int minX, int maxX, int minZ, int maxZ) {
        var tints = com.kingodogo.buildscape.biome.BiomeTintData.get(level);
        var changedChunks = new java.util.HashSet<Long>();
        int unbreaking = Services.PLATFORM.getUnbreakingLevel(stack);
        boolean creative = player.getAbilities().instabuild;
        int changed = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!creative && stack.getDamageValue() >= stack.getMaxDamage()) break;
                if (!tints.putColumn(x, z, biome)) continue;
                changed++;
                changedChunks.add(com.kingodogo.buildscape.biome.BiomeTintStore.chunkKey(x >> 4, z >> 4));
                if (com.kingodogo.buildscape.biome.BiomeBrushDurability.chargesDurability(
                        creative, unbreaking, level.getRandom()::nextInt)) {
                    stack.setDamageValue(stack.getDamageValue() + 1);
                }
            }
            if (!creative && stack.getDamageValue() >= stack.getMaxDamage()) break;
        }
        for (long chunk : changedChunks) {
            com.kingodogo.buildscape.biome.BiomeTintSync.syncChunk(level, (int) chunk, (int) (chunk >> 32));
        }
        return changed;
    }

    private static boolean canPaintAt(ServerLevel level, ServerPlayer player, BlockPos pos,
            net.minecraft.core.Direction face, ItemStack stack) {
        return level.mayInteract(player, pos) && player.mayUseItemAt(pos, face, stack)
                && !player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())
                && Services.PLATFORM.canRotateBlock(player, pos);
    }

    public void addHoverText(ItemStack stack, java.util.function.Consumer<Component> tooltip) {
        String biomeStr = getCapturedBiome(stack);
        if (biomeStr != null && !biomeStr.isEmpty()) {
            CommonId biomeKey = CommonId.tryParse(biomeStr);
            if (biomeKey != null) {
                Component biomeName = ComponentHelper.translatable("biome." + biomeKey.getNamespace() + "." + biomeKey.getPath());
                tooltip.accept(ComponentHelper.translatable("tooltip.buildscape.biome_brush.biome", biomeName).withStyle(ChatFormatting.GREEN));
            } else {
                tooltip.accept(ComponentHelper.translatable("tooltip.buildscape.biome_brush.biome", ComponentHelper.translatable("tooltip.buildscape.biome_brush.none")).withStyle(ChatFormatting.GRAY));
            }
        } else {
            tooltip.accept(ComponentHelper.translatable("tooltip.buildscape.biome_brush.biome", ComponentHelper.translatable("tooltip.buildscape.biome_brush.none")).withStyle(ChatFormatting.GRAY));
        }

        tooltip.accept(ComponentHelper.translatable("tooltip.buildscape.biome_brush.desc1").withStyle(ChatFormatting.GRAY));
        tooltip.accept(ComponentHelper.translatable("tooltip.buildscape.biome_brush.desc2").withStyle(ChatFormatting.GRAY));
        tooltip.accept(ComponentHelper.translatable("tooltip.buildscape.biome_brush.desc3").withStyle(ChatFormatting.AQUA));
        tooltip.accept(ComponentHelper.translatable("tooltip.buildscape.biome_brush.desc4").withStyle(ChatFormatting.GRAY));
    }
}
