package com.kingodogo.buildscape.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SplashPotionItem;
import com.kingodogo.buildscape.block.entity.IBlockEntityReadData;
import com.kingodogo.buildscape.block.entity.IBlockEntityWriteData;
import com.kingodogo.buildscape.block.entity.IDataSerializable;
import com.kingodogo.buildscape.block.entity.DataBlockEntity;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
public class GlassJarBlockEntity extends DataBlockEntity implements IDataSerializable {
    public static final int MAX_LIQUID_LEVEL = 16;
    public static final int XP_BOTTLE_MAX = 3;

    private ItemStack storedItem = ItemStack.EMPTY;
    private ItemStack storedLiquidItem = ItemStack.EMPTY;
    private int liquidLevel = 0;
    private long wobbleStartedAtTick = 0;

    public GlassJarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GLASS_JAR_TYPE, pos, state);
    }
    public ItemStack getStoredItem() {
        return storedItem;
    }
    public ItemStack getStoredLiquidItem() {
        return storedLiquidItem;
    }
    public int getLiquidLevel() {
        return liquidLevel;
    }
    public boolean hasLiquid() {
        return storedLiquidItem != null && !storedLiquidItem.isEmpty() && liquidLevel > 0;
    }
    public static boolean isXpLiquid(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.EXPERIENCE_BOTTLE)
                || stack.getItem() == Services.PLATFORM.getItem(com.kingodogo.buildscape.util.CommonId.of("buildscape", "experience_bucket"));
    }
    public static int getLiquidCap(ItemStack stack) {
        return isXpLiquid(stack) ? XP_BOTTLE_MAX : MAX_LIQUID_LEVEL;
    }
    static boolean shouldGlow(ItemStack liquid, int liquidLevel) {
        return liquidLevel > 0 && liquid != null && !liquid.isEmpty()
                && (isXpLiquid(liquid) || liquid.is(Items.LAVA_BUCKET)
                || liquid.getItem() instanceof BucketItem
                && Services.PLATFORM.getBucketFluid(liquid.getItem()) == net.minecraft.world.level.material.Fluids.LAVA);
    }
    public boolean isBucketLiquid() {
        if (!hasLiquid()) return false;
        ItemStack bucket = getBucketRepresentation();
        return !bucket.isEmpty();
    }
    public ItemStack getBucketRepresentation() {
        if (!hasLiquid()) return ItemStack.EMPTY;
        if (isXpLiquid(storedLiquidItem)) {
            return new ItemStack(Services.PLATFORM.getItem(com.kingodogo.buildscape.util.CommonId.of("buildscape", "experience_bucket")));
        }
        if (isWater(storedLiquidItem)) {
            return new ItemStack(Items.WATER_BUCKET);
        }
        if (storedLiquidItem.is(Items.LAVA_BUCKET)) {
            return new ItemStack(Items.LAVA_BUCKET);
        }
        if (storedLiquidItem.is(Items.MILK_BUCKET)) {
            return new ItemStack(Items.MILK_BUCKET);
        }
        if (storedLiquidItem.getItem() instanceof BucketItem) {
            ItemStack copy = storedLiquidItem.copy();
            copy.setCount(1);
            return copy;
        }
        return ItemStack.EMPTY;
    }
    public ItemStack getBottleRepresentation() {
        if (!hasLiquid()) return ItemStack.EMPTY;
        if (isXpLiquid(storedLiquidItem)) {
            return new ItemStack(Items.EXPERIENCE_BOTTLE);
        }
        if (isWater(storedLiquidItem)) {
            return com.kingodogo.buildscape.platform.Services.PLATFORM.createWaterPotion();
        }
        if (storedLiquidItem.is(Items.HONEY_BOTTLE)) {
            return new ItemStack(Items.HONEY_BOTTLE);
        }
        if (storedLiquidItem.getItem() instanceof PotionItem) {
            ItemStack copy = storedLiquidItem.copy();
            copy.setCount(1);
            return copy;
        }
        return ItemStack.EMPTY;
    }
    private static boolean isWater(ItemStack stack) {
        return com.kingodogo.buildscape.platform.Services.PLATFORM.isWaterPotion(stack);
    }
    public boolean isEmpty() {
        return (storedItem == null || storedItem.isEmpty() || storedItem.getCount() <= 0) && !hasLiquid();
    }
    public int getItemCount() {
        return (storedItem == null || storedItem.isEmpty()) ? 0 : storedItem.getCount();
    }
    public long getWobbleStartedAtTick() {
        return wobbleStartedAtTick;
    }
    public void triggerWobble() {
        if (level != null) {
            this.wobbleStartedAtTick = level.getGameTime();
        }
    }
    public static boolean isFoodItem(ItemStack stack) {
        return com.kingodogo.buildscape.platform.Services.PLATFORM.isFood(stack);
    }
    public static boolean isLiquidItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        net.minecraft.world.item.Item item = stack.getItem();
        if (item instanceof MobBucketItem) {
            return false;
        }
        if (item instanceof BucketItem) {
            return Services.PLATFORM.getBucketFluid(item) != net.minecraft.world.level.material.Fluids.EMPTY;
        }
        if (stack.is(Items.MILK_BUCKET)) {
            return true;
        }
        if (item instanceof SplashPotionItem || item instanceof LingeringPotionItem) {
            return false;
        }
        if (stack.is(Items.EXPERIENCE_BOTTLE)) {
            return true;
        }
        return item instanceof PotionItem || stack.is(Items.HONEY_BOTTLE);
    }
    public static boolean isSameLiquid(ItemStack a, ItemStack b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) return false;
        if (isXpLiquid(a) && isXpLiquid(b)) return true;
        boolean aIsWater = isWater(a);
        boolean bIsWater = isWater(b);
        if (aIsWater && bIsWater) return true;
        if (a.getItem() != b.getItem()) return false;
        return Services.PLATFORM.isSameItemSameComponents(a, b);
    }
    public boolean canAcceptFood(ItemStack stack) {
        if (hasLiquid()) return false;
        if (!isFoodItem(stack)) return false;
        if (isEmpty()) return true;
        return Services.PLATFORM.isSameItemSameComponents(storedItem, stack) && storedItem.getCount() < 64;
    }
    public boolean canAcceptLiquid(ItemStack stack) {
        if (!isEmpty() && !storedItem.isEmpty()) return false;
        if (!isLiquidItem(stack)) return false;
        if (isEmpty() || !hasLiquid()) return true;
        if (stack.getItem() instanceof BucketItem || stack.is(Items.MILK_BUCKET)) return false;
        int cap = getLiquidCap(stack);
        if (liquidLevel >= cap) return false;
        return isSameLiquid(storedLiquidItem, stack);
    }
    public int addFood(ItemStack stack) {
        if (!isFoodItem(stack) || hasLiquid()) {
            return 0;
        }
        int added = 0;
        if (isEmpty()) {
            int toAdd = Math.min(stack.getCount(), 64);
            storedItem = stack.copy();
            storedItem.setCount(toAdd);
            added = toAdd;
        } else if (Services.PLATFORM.isSameItemSameComponents(storedItem, stack)) {
            int space = 64 - storedItem.getCount();
            if (space <= 0) {
                return 0;
            }
            int toAdd = Math.min(stack.getCount(), space);
            storedItem.grow(toAdd);
            added = toAdd;
        }

        if (added > 0) {
            triggerWobble();
            sync();
        }
        return added;
    }
    public boolean addLiquid(ItemStack stack) {
        if (!canAcceptLiquid(stack)) {
            return false;
        }

        if (stack.getItem() instanceof BucketItem || stack.is(Items.MILK_BUCKET)) {
            storedLiquidItem = stack.copy();
            storedLiquidItem.setCount(1);
            liquidLevel = getLiquidCap(stack);
            triggerWobble();
            sync();
            return true;
        } else if (stack.getItem() instanceof PotionItem || stack.is(Items.HONEY_BOTTLE) || stack.is(Items.EXPERIENCE_BOTTLE)) {
            if (isEmpty() || !hasLiquid()) {
                storedLiquidItem = stack.copy();
                storedLiquidItem.setCount(1);
                liquidLevel = 1;
            } else {
                liquidLevel = Math.min(getLiquidCap(stack), liquidLevel + 1);
            }
            triggerWobble();
            sync();
            return true;
        }
        return false;
    }
    public ItemStack extractFood(int amount) {
        if (isEmpty() || storedItem.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int toExtract = Math.min(amount, storedItem.getCount());
        ItemStack extracted = storedItem.copy();
        extracted.setCount(toExtract);

        storedItem.shrink(toExtract);
        if (storedItem.getCount() <= 0) {
            storedItem = ItemStack.EMPTY;
        }

        triggerWobble();
        sync();
        return extracted;
    }
    public ItemStack extractBucket() {
        int required = isXpLiquid(storedLiquidItem) ? XP_BOTTLE_MAX : MAX_LIQUID_LEVEL;
        if (!hasLiquid() || liquidLevel < required) {
            return ItemStack.EMPTY;
        }
        ItemStack result = getBucketRepresentation();
        if (!result.isEmpty()) {
            storedLiquidItem = ItemStack.EMPTY;
            liquidLevel = 0;
            triggerWobble();
            sync();
        }
        return result;
    }
    public ItemStack extractBottle() {
        if (!hasLiquid() || liquidLevel <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack result = getBottleRepresentation();
        if (!result.isEmpty()) {
            liquidLevel--;
            if (liquidLevel <= 0) {
                storedLiquidItem = ItemStack.EMPTY;
                liquidLevel = 0;
            }
            triggerWobble();
            sync();
        }
        return result;
    }

    public boolean consumeLiquidUnit() {
        if (!hasLiquid() || liquidLevel <= 0) {
            return false;
        }
        liquidLevel--;
        if (liquidLevel <= 0) {
            storedLiquidItem = ItemStack.EMPTY;
            liquidLevel = 0;
        }
        triggerWobble();
        sync();
        return true;
    }

    /**
     * The jar count, 1 to 64. RealCount only extends the saved count, so it applies only while it still matches the
     * {@code count} or legacy byte {@code Count} tag; otherwise it is stale (data merge) and {@code savedCount} wins.
     */
    public static int resolveRealCount(int savedCount, int realCount, Integer count, Integer legacyCount) {
        boolean current = realCount > 0 && (count != null
                ? count == Math.min(realCount, 99) || count == realCount
                : legacyCount != null && (byte) realCount == legacyCount.byteValue());
        return Math.max(1, Math.min(64, current ? realCount : savedCount));
    }

    /** Splits {@code total} items into stack sizes no larger than {@code maxStack}; the sizes add up to {@code total}. */
    static int[] splitStackSizes(int total, int maxStack) {
        if (total <= 0) return new int[0];
        int max = Math.max(1, maxStack);
        int[] sizes = new int[(total + max - 1) / max];
        int left = total;
        for (int i = 0; i < sizes.length; i++) {
            sizes[i] = Math.min(max, left);
            left -= sizes[i];
        }
        return sizes;
    }

    /**
     * The items a broken jar gives back for what it holds: the stored food in stacks, and the liquid as one bucket
     * when the jar is full (the same rule as {@link #extractBucket()}) or as one bottle per liquid unit otherwise.
     */
    public java.util.List<ItemStack> collectContentDrops() {
        java.util.List<ItemStack> drops = new java.util.ArrayList<>();
        if (storedItem != null && !storedItem.isEmpty() && !hasLiquid()) {
            for (int size : splitStackSizes(storedItem.getCount(), storedItem.getMaxStackSize())) {
                ItemStack part = storedItem.copy();
                part.setCount(size);
                drops.add(part);
            }
        }
        // Liquid shells (empty bucket/bottle) are already returned on insert; do not mint new shells on break.
        return drops;
    }

    /** Drops what the jar holds at {@code pos} and empties it, so a second removal hook cannot drop it twice. */
    public void dropContents(BlockPos pos) {
        if (this.level == null || this.level.isClientSide() || isEmpty()) {
            return;
        }
        for (ItemStack drop : collectContentDrops()) {
            net.minecraft.world.Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
        }
        this.storedItem = ItemStack.EMPTY;
        this.storedLiquidItem = ItemStack.EMPTY;
        this.liquidLevel = 0;
    }

    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            updateGlowingState();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    void updateGlowingState() {
        if (level == null || level.isClientSide() || level.getBlockEntity(worldPosition) != this) {
            return;
        }
        BlockState state = level.getBlockState(worldPosition);
        boolean glowing = shouldGlow(storedLiquidItem, liquidLevel);
        if (state.getBlock() instanceof GlassJarBlock && state.getValue(GlassJarBlock.GLOWING) != glowing) {
            level.setBlock(worldPosition, state.setValue(GlassJarBlock.GLOWING, glowing), Block.UPDATE_ALL);
        }
    }

    private void scheduleGlowingUpdate() {
        if (level instanceof net.minecraft.server.level.ServerLevel sl && sl.getServer() != null) {
            sl.getServer().execute(() -> {
                if (sl.isLoaded(worldPosition) && !this.isRemoved()) {
                    sl.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
                }
            });
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        scheduleGlowingUpdate();
    }

    @Override
    public void readData(IBlockEntityReadData data) {
        if (data.getBooleanOr("IsEmpty", false)) {
            this.storedItem = ItemStack.EMPTY;
            this.storedLiquidItem = ItemStack.EMPTY;
            this.liquidLevel = 0;
        } else {
            this.storedItem = data.getItemOrEmpty("StoredItem");
            // Jar saves may carry the quantity in RealCount, including legacy item tags.
            var storedItemData = data.getSubData("StoredItem");
            // setCount on ItemStack.EMPTY would mutate the shared instance.
            if (!this.storedItem.isEmpty() && storedItemData.isPresent()) {
                var itemData = storedItemData.get();
                int savedCount = this.storedItem.getCount();
                // The 1.x adapters read only int tags, so a byte Count falls back to the loaded stack's count.
                this.storedItem.setCount(resolveRealCount(savedCount,
                        itemData.getIntOr("RealCount", 0),
                        itemData.contains("count") ? itemData.getIntOr("count", savedCount) : null,
                        itemData.contains("Count") ? itemData.getIntOr("Count", savedCount) : null));
            }
            this.storedLiquidItem = data.getItemOrEmpty("StoredLiquidItem");
            if (this.storedLiquidItem.getItem() instanceof BucketItem
                    && Services.PLATFORM.getBucketFluid(this.storedLiquidItem.getItem()) == net.minecraft.world.level.material.Fluids.EMPTY) {
                this.storedLiquidItem = ItemStack.EMPTY;
                this.liquidLevel = 0;
            } else {
                this.liquidLevel = Math.max(0, Math.min(getLiquidCap(this.storedLiquidItem), data.getIntOr("LiquidLevel", 0)));
            }
        }
        this.wobbleStartedAtTick = data.getLongOr("WobbleStartTick", 0L);
        scheduleGlowingUpdate();
    }

    @Override
    public void writeData(IBlockEntityWriteData data) {
        if (!isEmpty()) {
            data.putBoolean("IsEmpty", false);
            if (!storedItem.isEmpty()) {
                data.putItem("StoredItem", storedItem);
            }
            if (hasLiquid()) {
                data.putItem("StoredLiquidItem", storedLiquidItem);
                data.putInt("LiquidLevel", liquidLevel);
            }
        } else {
            data.putBoolean("IsEmpty", true);
        }
        data.putLong("WobbleStartTick", wobbleStartedAtTick);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
