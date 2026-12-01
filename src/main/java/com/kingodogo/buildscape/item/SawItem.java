package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.block.StringLightBlock;
import com.kingodogo.buildscape.block.StringLightShape;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

/**
 * Saw tool for cycling or applying {@link StringLightShape} variants on {@link StringLightBlock}.
 * Supports Unbreaking & Mending, crafting-attached Shape Templates, and Pos1/Pos2 area selection.
 */
public class SawItem extends Item {

    public enum SawTier {
        IRON(2048),
        DIAMOND(4096),
        NETHERITE(8192);

        private final int durability;

        SawTier(int durability) {
            this.durability = durability;
        }

        public int getDurability() {
            return durability;
        }
    }

    public static final String KEY_TEMPLATE = "AttachedTemplate";
    public static final String KEY_POS1 = "Pos1";
    public static final String KEY_POS1_DIM = "Pos1Dim";
    public static final String KEY_POS2 = "Pos2";
    public static final String KEY_POS2_DIM = "Pos2Dim";
    public static final int MAX_REGION_VOLUME = 32768;

    private final SawTier tier;

    public SawItem(SawTier tier, Properties properties) {
        super(properties.stacksTo(1).durability(tier.getDurability()));
        this.tier = tier;
    }

    public SawTier getTier() {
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
            case IRON -> repair.is(Items.IRON_INGOT);
            case DIAMOND -> repair.is(Items.DIAMOND);
            case NETHERITE -> repair.is(Items.NETHERITE_INGOT);
        };
    }

    public boolean supportsEnchantment(ItemStack stack, Object enchantment) {
        return Services.PLATFORM.supportsSawEnchantment(stack, enchantment);
    }

    public static StringLightShape getAttachedTemplate(ItemStack stack) {
        CompoundTag tag = Services.PLATFORM.getCustomData(stack, false);
        if (tag == null || !tag.contains(KEY_TEMPLATE)) {
            return null;
        }
        String raw = Services.PLATFORM.getTagString(tag, KEY_TEMPLATE, null);
        StringLightShape shape = StringLightShape.fromId(raw);
        return (shape != null && shape != StringLightShape.DEFAULT) ? shape : null;
    }

    public static void setAttachedTemplate(ItemStack stack, StringLightShape shape) {
        if (shape == null || shape == StringLightShape.DEFAULT) {
            Services.PLATFORM.updateCustomData(stack, tag -> tag.remove(KEY_TEMPLATE));
            Services.PLATFORM.setSawTemplateModelData(stack, null);
        } else {
            Services.PLATFORM.updateCustomData(stack, tag -> tag.putString(KEY_TEMPLATE, shape.getId()));
            Services.PLATFORM.setSawTemplateModelData(stack, shape);
        }
    }

    public static BlockPos getPos(ItemStack stack, String key, String dimKey, String currentDim) {
        CompoundTag tag = Services.PLATFORM.getCustomData(stack, false);
        if (tag == null || !tag.contains(key)) {
            return null;
        }
        if (currentDim != null) {
            String storedDim = Services.PLATFORM.getTagString(tag, dimKey, "");
            if (!storedDim.equals(currentDim)) {
                return null;
            }
        }
        return BlockPos.of(Services.PLATFORM.getTagLong(tag, key, 0L));
    }

    public static void setPos1(ItemStack stack, BlockPos pos, String dimId) {
        Services.PLATFORM.updateCustomData(stack, tag -> {
            tag.putLong(KEY_POS1, pos.asLong());
            tag.putString(KEY_POS1_DIM, dimId);
        });
    }

    public static void setPos2(ItemStack stack, BlockPos pos, String dimId) {
        Services.PLATFORM.updateCustomData(stack, tag -> {
            tag.putLong(KEY_POS2, pos.asLong());
            tag.putString(KEY_POS2_DIM, dimId);
        });
    }

    public static void clearSelection(ItemStack stack) {
        Services.PLATFORM.updateCustomData(stack, tag -> {
            tag.remove(KEY_POS1);
            tag.remove(KEY_POS1_DIM);
            tag.remove(KEY_POS2);
            tag.remove(KEY_POS2_DIM);
        });
    }

    private static String getDimensionId(Level level) {
        return level.dimension().toString();
    }

    public boolean doesSneakBypassUse(ItemStack stack, net.minecraft.world.level.LevelReader level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        ItemStack stack = context.getItemInHand();
        BlockPos clickedPos = context.getClickedPos();
        InteractionHand hand = context.getHand();

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                setPos1(stack, clickedPos, getDimensionId(level));
                StringLightShape template = getAttachedTemplate(stack);
                String msg = "Saw Position 1 set: " + clickedPos.getX() + ", " + clickedPos.getY() + ", " + clickedPos.getZ();
                if (template != null) {
                    msg += " [Template: " + template.getDisplayName() + "]";
                }
                Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.literal(msg).withStyle(ChatFormatting.AQUA));
                Services.PLATFORM.playStoneButtonClick(level, clickedPos, true);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }

        String dimId = getDimensionId(level);
        BlockPos pos1 = getPos(stack, KEY_POS1, KEY_POS1_DIM, dimId);
        BlockPos pos2 = getPos(stack, KEY_POS2, KEY_POS2_DIM, dimId);
        BlockState clickedState = level.getBlockState(clickedPos);
        boolean isStringLight = clickedState.getBlock() instanceof StringLightBlock;

        if (pos1 != null && pos2 != null) {
            if (!level.isClientSide()) {
                applyRegion(stack, level, player, hand, pos1, pos2, clickedState);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }

        if (!isStringLight) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            StringLightShape template = getAttachedTemplate(stack);
            StringLightShape current = clickedState.getValue(StringLightBlock.SHAPE);
            StringLightShape target = (template != null) ? template : current.nextSawShape();

            if (current == target) {
                Services.PLATFORM.sendActionBarMessage(player,
                        ComponentHelper.literal("String Light already " + target.getDisplayName()).withStyle(ChatFormatting.YELLOW));
            } else {
                level.setBlock(clickedPos, clickedState.setValue(StringLightBlock.SHAPE, target), 3);
                if (!player.getAbilities().instabuild) {
                    Services.PLATFORM.hurtAndBreak(stack, 1, player, hand);
                }
                level.playSound(null, clickedPos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.8f, 1.2f);
                String msg = (template != null)
                        ? "Applied Template [" + target.getDisplayName() + "]"
                        : "String Light Shape: " + target.getDisplayName();
                Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.literal(msg).withStyle(ChatFormatting.GREEN));
            }
        }
        return Services.PLATFORM.sidedSuccess(level.isClientSide());
    }

    public void handleLeftClickBlock(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) {
            return;
        }
        setPos2(stack, pos, getDimensionId(level));
        StringLightShape template = getAttachedTemplate(stack);
        String msg = "Saw Position 2 set: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
        if (template != null) {
            msg += " [Template: " + template.getDisplayName() + "]";
        }
        Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.literal(msg).withStyle(ChatFormatting.AQUA));
        Services.PLATFORM.playStoneButtonClick(level, pos, false);
    }

    private void applyRegion(ItemStack stack, Level level, Player player, InteractionHand hand,
                             BlockPos pos1, BlockPos pos2, BlockState clickedState) {
        int minX = Math.min(pos1.getX(), pos2.getX());
        int minY = Math.min(pos1.getY(), pos2.getY());
        int minZ = Math.min(pos1.getZ(), pos2.getZ());
        int maxX = Math.max(pos1.getX(), pos2.getX());
        int maxY = Math.max(pos1.getY(), pos2.getY());
        int maxZ = Math.max(pos1.getZ(), pos2.getZ());

        long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (volume > MAX_REGION_VOLUME) {
            Services.PLATFORM.sendActionBarMessage(player,
                    ComponentHelper.literal("Selection too large (" + volume + " blocks, max " + MAX_REGION_VOLUME + ")")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        StringLightShape template = getAttachedTemplate(stack);
        StringLightShape target;
        if (template != null) {
            target = template;
        } else if (clickedState.getBlock() instanceof StringLightBlock) {
            target = clickedState.getValue(StringLightBlock.SHAPE).nextSawShape();
        } else {
            target = StringLightShape.CUBE;
        }

        int updated = 0;
        boolean creative = player.getAbilities().instabuild;
        for (BlockPos p : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            if (!creative && (stack.isEmpty() || stack.getDamageValue() >= stack.getMaxDamage())) {
                break;
            }
            BlockState st = level.getBlockState(p);
            if (st.getBlock() instanceof StringLightBlock && st.getValue(StringLightBlock.SHAPE) != target) {
                level.setBlock(p, st.setValue(StringLightBlock.SHAPE, target), 3);
                updated++;
                if (!creative) {
                    Services.PLATFORM.hurtAndBreak(stack, 1, player, hand);
                }
            }
        }

        clearSelection(stack);
        if (updated > 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.9f, 1.15f);
            Services.PLATFORM.sendActionBarMessage(player,
                    ComponentHelper.literal("Applied " + target.getDisplayName() + " to " + updated + " String Light(s)")
                            .withStyle(ChatFormatting.GREEN));
        } else {
            Services.PLATFORM.sendActionBarMessage(player,
                    ComponentHelper.literal("No String Lights updated in selection").withStyle(ChatFormatting.YELLOW));
        }
    }

    public void appendSawTooltip(ItemStack stack, Consumer<Component> tooltip) {
        StringLightShape template = getAttachedTemplate(stack);
        if (template != null) {
            tooltip.accept(ComponentHelper.literal("Template: " + template.getDisplayName()).withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.accept(ComponentHelper.literal("Template: None (Cycles shapes)").withStyle(ChatFormatting.GRAY));
        }

        BlockPos pos1 = getPos(stack, KEY_POS1, KEY_POS1_DIM, null);
        BlockPos pos2 = getPos(stack, KEY_POS2, KEY_POS2_DIM, null);
        if (pos1 != null) {
            tooltip.accept(ComponentHelper.literal("Pos 1: " + pos1.getX() + ", " + pos1.getY() + ", " + pos1.getZ()).withStyle(ChatFormatting.DARK_AQUA));
        }
        if (pos2 != null) {
            tooltip.accept(ComponentHelper.literal("Pos 2: " + pos2.getX() + ", " + pos2.getY() + ", " + pos2.getZ()).withStyle(ChatFormatting.DARK_AQUA));
        }
        tooltip.accept(ComponentHelper.literal("Right-click String Light: Cycle/Apply shape").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(ComponentHelper.literal("Shift + Right/Left-click: Set Pos 1 / Pos 2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
