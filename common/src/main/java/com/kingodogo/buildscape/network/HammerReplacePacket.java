package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.block.StackedCakeBlock;
import com.kingodogo.buildscape.block.StackedCandleCakeBlock;
import com.kingodogo.buildscape.event.AdvancementMilestoneLogic;
import com.kingodogo.buildscape.item.HammerItem;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.List;

public class HammerReplacePacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "hammer_replace");

    private final BlockPos pos;

    public HammerReplacePacket(BlockPos pos) {
        this.pos = pos;
    }

    public static HammerReplacePacket decode(FriendlyByteBuf buf) {
        return new HammerReplacePacket(buf.readBlockPos());
    }

    @Override
    public CommonId getId() {
        return ID;
    }

    @Override
    public PacketDirection getDirection() {
        return PacketDirection.CLIENT_TO_SERVER;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
    }

    /**
     * True when the stack would put a block entity down with stored data (a filled shulker box, a renamed
     * chest, a block_entity_data component). The hammer places the default state, so that data would be
     * deleted with the stack. From 1.20.5 the contents live in components, not under a BlockEntityTag key, so
     * the key guard alone never fires there; comparing against a plain stack of the same item works on every version.
     */
    static boolean carriesStoredBlockData(ItemStack stack, Block replacementBlock) {
        if (!(replacementBlock instanceof net.minecraft.world.level.block.EntityBlock)) return false;
        return !ItemStack.matches(stack, new ItemStack(stack.getItem(), stack.getCount()));
    }

    @Override
    public void handle(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        ServerLevel level = (ServerLevel) com.kingodogo.buildscape.platform.Services.PLATFORM.getEntityLevel(serverPlayer);
        if (level == null || !level.isLoaded(pos)) return;
        if (serverPlayer.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) return;
        if (!serverPlayer.mayBuild() || serverPlayer.blockActionRestricted(level, pos, serverPlayer.gameMode.getGameModeForPlayer())) return;
        if (!level.mayInteract(serverPlayer, pos)) return;

        ItemStack hammerStack = serverPlayer.getMainHandItem();
        if (hammerStack.isEmpty() || !(hammerStack.getItem() instanceof HammerItem hammer)) return;

        ItemStack offhandStack = serverPlayer.getOffhandItem();
        if (offhandStack.isEmpty() || !(offhandStack.getItem() instanceof BlockItem blockItem)
                || blockItem instanceof SolidBucketItem) return;

        BlockState targetState = level.getBlockState(pos);
        if (targetState.isAir() || targetState.getBlock() instanceof LiquidBlock) return;

        float destroyTime = targetState.getDestroySpeed(level, pos);
        if (destroyTime < 0) return;

        HammerItem.HammerTier tier = hammer.getHammerTier();
        if (!tier.canReplaceObsidianLevel() && destroyTime >= 50.0f) return;
        if (!Services.PLATFORM.canHammerHarvest(targetState, hammerStack, tier)) return;
        net.minecraft.nbt.CompoundTag itemData = Services.PLATFORM.getCustomData(offhandStack, false);
        if (itemData != null && itemData.contains("BlockEntityTag")) return;

        Block replacementBlock = blockItem.getBlock();
        if (carriesStoredBlockData(offhandStack, replacementBlock)) return;
        if (targetState.getBlock() == replacementBlock) return;
        if (isMultiBlockPart(targetState)) return;

        BlockState newState = replacementBlock.defaultBlockState();
        if (replacementBlock instanceof com.kingodogo.buildscape.block.HazeBushBlock
                && com.kingodogo.buildscape.item.HazeBushItem.isDrained(offhandStack)) {
            newState = newState.setValue(com.kingodogo.buildscape.block.HazeBushBlock.HAS_HAZE, false);
        }
        var starShape = Services.PLATFORM.getStarItemShape(offhandStack);
        if (starShape != null && newState.hasProperty(com.kingodogo.buildscape.block.StarBlock.SHAPE)) {
            newState = newState.setValue(com.kingodogo.buildscape.block.StarBlock.SHAPE, starShape);
        }
        var stringLightShape = Services.PLATFORM.getStringLightItemShape(offhandStack);
        if (stringLightShape != null && newState.hasProperty(com.kingodogo.buildscape.block.StringLightBlock.SHAPE)) {
            newState = newState.setValue(com.kingodogo.buildscape.block.StringLightBlock.SHAPE, stringLightShape);
        }
        if (newState.hasProperty(BlockStateProperties.PERSISTENT)) {
            newState = newState.setValue(BlockStateProperties.PERSISTENT, true);
        }
        boolean wasWaterlogged = targetState.getFluidState().getType() == Fluids.WATER
                && targetState.getFluidState().isSource();
        if (newState.hasProperty(BlockStateProperties.WATERLOGGED)) {
            newState = newState.setValue(BlockStateProperties.WATERLOGGED, wasWaterlogged);
            if (wasWaterlogged && replacementBlock instanceof net.minecraft.world.level.block.CampfireBlock
                    && newState.hasProperty(BlockStateProperties.LIT)) {
                newState = newState.setValue(BlockStateProperties.LIT, false);
            }
        }
        if (isMultiBlockPart(newState) || !newState.canSurvive(level, pos)) return;
        newState = Block.updateFromNeighbourShapes(newState, level, pos);
        if (newState.isAir() || !level.isUnobstructed(newState, pos, CollisionContext.of(serverPlayer))) return;
        // Vanilla keeps command, structure and jigsaw blocks to players who may use game-master blocks.
        if (isGameMasterBlock(replacementBlock) && !serverPlayer.canUseGameMasterBlocks()) return;
        // Same locked-reward / DEV-only gate as the Forge and NeoForge placement event.
        if (com.kingodogo.buildscape.event.ModCommonEvents.shouldBlockPlacement(level, pos, newState, serverPlayer)) return;
        // Preflight adjacent stackable pillars so hammer replacement cannot eject or merge across protected claims.
        if (replacementBlock instanceof com.kingodogo.buildscape.block.PillarBlock
                && !(replacementBlock instanceof com.kingodogo.buildscape.block.AshenKingPillarBlock)) {
            for (BlockPos neighbor : new BlockPos[] {pos.above(), pos.below()}) {
                if (level.isOutsideBuildHeight(neighbor)) continue;
                if (!level.isLoaded(neighbor)) return;
                BlockState neighborState = level.getBlockState(neighbor);
                if (neighborState.getBlock() instanceof com.kingodogo.buildscape.block.PillarBlock
                        && !(neighborState.getBlock() instanceof com.kingodogo.buildscape.block.AshenKingPillarBlock)
                        && (!level.mayInteract(serverPlayer, neighbor)
                                || !Services.PLATFORM.canRotateBlock(serverPlayer, neighbor))) {
                    return;
                }
            }
        }

        int experience = Services.PLATFORM.beforeHammerReplacement(serverPlayer, pos, newState);
        if (experience < 0 || level.getBlockState(pos) != targetState) return;

        BlockEntity blockEntity = level.getBlockEntity(pos);
        // As in vanilla, Creative yields no loot, except that a filled shulker box keeps its contents.
        boolean dropsLoot = !serverPlayer.isCreative()
                || (blockEntity instanceof ShulkerBoxBlockEntity shulker && !shulker.isEmpty());
        List<ItemStack> drops = dropsLoot
                ? Services.PLATFORM.hammerDrops(level, pos, targetState, blockEntity, serverPlayer, hammerStack, tier)
                : List.of();
        ItemStack placedFrom = offhandStack.copy();

        if (!level.setBlock(pos, newState, 3)) return;
        com.kingodogo.buildscape.block.HollowPipeBlock.PLACED_FLUID.remove();
        try {
            newState.getBlock().setPlacedBy(level, pos, newState, serverPlayer, placedFrom);
        } finally {
            com.kingodogo.buildscape.block.HollowPipeBlock.PLACED_FLUID.remove();
        }
        Services.PLATFORM.afterPlayerBlockBreak(serverPlayer, pos, targetState, blockEntity);
        Services.PLATFORM.afterHammerReplacement(serverPlayer, pos, targetState, hammerStack, tier);
        AdvancementMilestoneLogic.onHammerReplace(serverPlayer);

        if (!serverPlayer.isCreative()) {
            offhandStack.shrink(1);
        }

        for (ItemStack drop : drops) {
            Block.popResource(level, pos, drop);
        }
        if (!serverPlayer.isCreative()) {
            Services.PLATFORM.awardHammerExperience(serverPlayer, pos, experience);
        }

        if (!serverPlayer.isCreative()) {
            Services.PLATFORM.hurtAndBreak(hammerStack, 1, serverPlayer, InteractionHand.MAIN_HAND);
        }

        level.playSound(null, pos, com.kingodogo.buildscape.block.CustomSoundType.ANVIL.getPlaceSound(), SoundSource.BLOCKS, 0.5f, 1.2f);
        level.sendParticles(
                ParticleTypes.CRIT,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                8, 0.3, 0.3, 0.3, 0.05
        );
    }

    /** The GameMasterBlock marker interface (1.21.5+, also covers the test blocks); absent on older versions. */
    private static final Class<?> GAME_MASTER_MARKER = findGameMasterMarker();

    private static Class<?> findGameMasterMarker() {
        try {
            return Class.forName("net.minecraft.world.level.block.GameMasterBlock");
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    static boolean isGameMasterBlock(Block block) {
        return block instanceof net.minecraft.world.level.block.CommandBlock
                || block instanceof net.minecraft.world.level.block.StructureBlock
                || block instanceof net.minecraft.world.level.block.JigsawBlock
                || (GAME_MASTER_MARKER != null && GAME_MASTER_MARKER.isInstance(block));
    }

    private static boolean isMultiBlockPart(BlockState state) {
        return state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                || state.hasProperty(BlockStateProperties.BED_PART)
                || state.getBlock() instanceof net.minecraft.world.level.block.piston.PistonHeadBlock
                || (state.hasProperty(BlockStateProperties.EXTENDED) && state.getValue(BlockStateProperties.EXTENDED))
                || state.hasProperty(BlockStateProperties.CHEST_TYPE)
                || state.hasProperty(BlockStateProperties.DOOR_HINGE)
                || state.getBlock() instanceof StackedCandleCakeBlock
                || (state.getBlock() instanceof StackedCakeBlock
                        && state.getValue(StackedCakeBlock.PART) != StackedCakeBlock.Part.DOUBLE);
    }

    public BlockPos getPos() {
        return pos;
    }
}
