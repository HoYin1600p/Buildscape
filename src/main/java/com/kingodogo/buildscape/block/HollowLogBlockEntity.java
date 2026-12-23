package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.block.hollow.HollowLogArmorStandData;
import com.kingodogo.buildscape.block.hollow.HollowLogGlassCovers;
import com.kingodogo.buildscape.block.hollow.HollowLogRenderConfig;
import com.kingodogo.buildscape.pipe.transport.HollowPipeTransportManager;
import com.kingodogo.buildscape.pipe.transport.PipeFlowState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.kingodogo.buildscape.block.entity.IBlockEntityReadData;
import com.kingodogo.buildscape.block.entity.IBlockEntityWriteData;
import com.kingodogo.buildscape.block.entity.IDataSerializable;
import com.kingodogo.buildscape.block.entity.DataBlockEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
public class HollowLogBlockEntity extends DataBlockEntity implements IDataSerializable {
    private BlockState decorationState = Blocks.AIR.defaultBlockState();
    private ItemStack decorationItem = ItemStack.EMPTY;
    private final HollowLogArmorStandData armorStandData = new HollowLogArmorStandData();
    private ItemStack displayItem = ItemStack.EMPTY;
    private final HollowLogRenderConfig renderConfig = new HollowLogRenderConfig();
    private BlockState glassCoverNeg = Blocks.AIR.defaultBlockState();
    private BlockState glassCoverPos = Blocks.AIR.defaultBlockState();
    private String fluidType = "none";
    private int lavaTicks = 0;
    private UUID lavaPlacedByPlayer = null;
    private UUID glassPlacedByPlayer = null;
    private PipeFlowState pipeFlowState = new PipeFlowState();
    private PipeFlowState pendingTargetState = null;
    private int flowDelayTicks = 0;

    public HollowLogBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOLLOW_LOG_TYPE, pos, state);
    }

    // Set by client setup, so this common class never links the client-only display cache.
    private static java.util.function.Consumer<BlockPos> clientRemovalListener = pos -> {};

    public static void setClientRemovalListener(java.util.function.Consumer<BlockPos> listener) {
        clientRemovalListener = listener;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && level.isClientSide()) {
            clientRemovalListener.accept(worldPosition);
        }
    }

    @Override
    protected boolean syncCustomData() {
        return true;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level != null && !level.isClientSide()
                && (getBlockState().getBlock() instanceof HollowPipeBlock
                || getBlockState().getBlock() instanceof HollowLogBlock)) {
            HollowPipeTransportManager.markDirty(level, worldPosition);
        }
    }

    public PipeFlowState getPipeFlowState() {
        return pipeFlowState;
    }

    /** The state this pipe is settling into: a delayed change counts before it is shown. */
    public PipeFlowState getTargetFlowState() {
        return pendingTargetState != null ? pendingTargetState : pipeFlowState;
    }

    public void setPipeFlowState(PipeFlowState pipeFlowState) {
        PipeFlowState next = pipeFlowState != null ? pipeFlowState : new PipeFlowState();
        if (this.pendingTargetState == null && this.flowDelayTicks == 0
                && java.util.Objects.equals(this.pipeFlowState, next)) {
            return;
        }
        this.pipeFlowState = next;
        this.pendingTargetState = null;
        this.flowDelayTicks = 0;
        setChanged();
        syncToClient();
    }

    public void setPendingFlowState(PipeFlowState target, int delayTicks) {
        PipeFlowState next = target != null ? target : new PipeFlowState();
        if (delayTicks > 0 && pendingTargetState != null && pendingTargetState.equals(next)) {
            return;
        }
        if (delayTicks <= 0) {
            this.pipeFlowState = next;
            this.pendingTargetState = null;
            this.flowDelayTicks = 0;
            setChanged();
            syncToClient();
        } else {
            this.pendingTargetState = next;
            this.flowDelayTicks = delayTicks;
            if (level != null && !level.isClientSide()) {
                level.scheduleTick(worldPosition, getBlockState().getBlock(), delayTicks);
            }
        }
    }

    public void applyPendingFlowState(Level level, BlockPos pos, BlockState state) {
        if (this.pendingTargetState != null) {
            this.pipeFlowState = this.pendingTargetState;
            this.pendingTargetState = null;
            this.flowDelayTicks = 0;
            setChanged();
            syncToClient();
        }
    }

    public BlockState getDecorationState() {
        return decorationState;
    }

    public void setDecorationState(BlockState state) {
        this.decorationState = state != null ? state : Blocks.AIR.defaultBlockState();
        setChanged();
        syncToClient();
    }

    public ItemStack getDecorationItem() {
        return decorationItem;
    }

    public void setDecorationItem(ItemStack stack) {
        this.decorationItem = (stack != null && !stack.isEmpty()) ? stack.copy() : ItemStack.EMPTY;
        if (!this.decorationItem.isEmpty()) {
            this.decorationItem.setCount(1);
        }
        setChanged();
        syncToClient();
    }

    public HollowLogArmorStandData getArmorStandData() {
        return armorStandData;
    }

    public ItemStack getDisplayItem() {
        return displayItem;
    }

    public void setDisplayItem(ItemStack stack) {
        this.displayItem = (stack != null && !stack.isEmpty()) ? stack.copy() : ItemStack.EMPTY;
        if (!this.displayItem.isEmpty()) {
            this.displayItem.setCount(1);
        }
        setChanged();
        syncToClient();
    }

    public HollowLogRenderConfig getRenderConfig() {
        return renderConfig;
    }

    public boolean hasAnyDecoration() {
        return !decorationState.isAir() || armorStandData.isPresent() || !displayItem.isEmpty();
    }

    public void clearAllDecorations() {
        decorationState = Blocks.AIR.defaultBlockState();
        decorationItem = ItemStack.EMPTY;
        armorStandData.clear();
        displayItem = ItemStack.EMPTY;
        renderConfig.reset();
        setChanged();
        syncToClient();
    }

    /**
     * Empties the covers, decorations and fluid of a log being removed and returns the items to drop. Nothing is
     * synced, and a repeated removal call finds nothing left.
     */
    public List<ItemStack> takeStoredContents() {
        List<ItemStack> drops = new ArrayList<>();
        if (!glassCoverNeg.isAir()) drops.add(new ItemStack(glassCoverNeg.getBlock()));
        if (!glassCoverPos.isAir()) drops.add(new ItemStack(glassCoverPos.getBlock()));
        if (!decorationState.isAir()) {
            drops.addAll(HollowLogBlock.getDecorationDrops(decorationState, decorationItem));
        }
        drops.addAll(armorStandData.getDrops());
        if (!displayItem.isEmpty()) drops.add(displayItem.copy());

        glassCoverNeg = Blocks.AIR.defaultBlockState();
        glassCoverPos = Blocks.AIR.defaultBlockState();
        decorationState = Blocks.AIR.defaultBlockState();
        decorationItem = ItemStack.EMPTY;
        armorStandData.clear();
        displayItem = ItemStack.EMPTY;
        fluidType = "none";
        lavaTicks = 0;
        setChanged();
        return drops;
    }

    public void syncDecorationChange() {
        setChanged();
        syncToClient();
    }

    public BlockState getGlassCoverNeg() {
        return glassCoverNeg;
    }

    public void setGlassCoverNeg(BlockState state) {
        this.glassCoverNeg = state != null ? state : Blocks.AIR.defaultBlockState();
        setChanged();
        syncToClient();
    }

    public BlockState getGlassCoverPos() {
        return glassCoverPos;
    }

    public void setGlassCoverPos(BlockState state) {
        this.glassCoverPos = state != null ? state : Blocks.AIR.defaultBlockState();
        setChanged();
        syncToClient();
    }

    public String getFluidType() {
        return fluidType;
    }

    public void setFluidType(String fluidType) {
        this.fluidType = fluidType != null ? fluidType : "none";
        setChanged();
        syncToClient();
    }

    public int getLavaTicks() {
        return lavaTicks;
    }

    public void setLavaTicks(int lavaTicks) {
        this.lavaTicks = lavaTicks;
        setChanged();
        syncToClient();
    }

    public UUID getLavaPlacedByPlayer() {
        return lavaPlacedByPlayer;
    }

    public void setLavaPlacedByPlayer(UUID uuid) {
        this.lavaPlacedByPlayer = uuid;
        setChanged();
    }

    public UUID getGlassPlacedByPlayer() {
        return glassPlacedByPlayer;
    }

    public void setGlassPlacedByPlayer(UUID uuid) {
        this.glassPlacedByPlayer = uuid;
        setChanged();
    }

    public void syncToClient() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HollowLogBlockEntity blockEntity) {
        if (level == null || level.isClientSide()) {
            return;
        }

        HollowPipeTransportManager.tickLevel(level);

        if (level instanceof ServerLevel serverLevel && state.getBlock() instanceof HollowLogBlock hollowLog) {
            hollowLog.tickFluidOutflow(serverLevel, pos, state);
        }

        if (blockEntity.pendingTargetState != null) {
            blockEntity.flowDelayTicks--;
            if (blockEntity.flowDelayTicks <= 0) {
                blockEntity.pipeFlowState = blockEntity.pendingTargetState;
                blockEntity.pendingTargetState = null;
                blockEntity.setChanged();
                blockEntity.syncToClient();
            }
        }

        if (state.hasProperty(HollowLogBlock.LAVA_LOGGED) && state.getValue(HollowLogBlock.LAVA_LOGGED)) {
            if (blockEntity.lavaTicks > 0) {
                blockEntity.lavaTicks--;
                // Save the countdown now and then without the network sync that setLavaTicks sends.
                if (blockEntity.lavaTicks % 20 == 0) blockEntity.setChanged();
                // The last five seconds crackle and smoke, warning that the lava is about to burn through.
                if (blockEntity.lavaTicks > 0 && blockEntity.lavaTicks <= 100 && blockEntity.lavaTicks % 20 == 0) {
                    level.playSound(null, pos, net.minecraft.sounds.SoundEvents.FIRE_AMBIENT,
                            net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.0F);
                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.8,
                                pos.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0.02);
                    }
                }
                if (blockEntity.lavaTicks <= 0) {
                    Services.PLATFORM.playFireExtinguish(level, pos);
                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.1);
                        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 5, 0.2, 0.2, 0.2, 0.05);
                    }

                    if (!blockEntity.glassCoverNeg.isAir()) {
                        net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                                new ItemStack(blockEntity.glassCoverNeg.getBlock()));
                    }
                    if (!blockEntity.glassCoverPos.isAir()) {
                        net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                                new ItemStack(blockEntity.glassCoverPos.getBlock()));
                    }
                    blockEntity.glassCoverNeg = Blocks.AIR.defaultBlockState();
                    blockEntity.glassCoverPos = Blocks.AIR.defaultBlockState();

                    level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
                }
            }
        }
    }

    @Override
    public void writeData(IBlockEntityWriteData data) {
        if (!decorationState.isAir()) {
            data.putBlockState("DecorationState", decorationState);
        }
        if (!decorationItem.isEmpty()) {
            data.putItem("DecorationItem", decorationItem);
        }
        if (armorStandData.isPresent()) {
            IBlockEntityWriteData standChild = data.createChild();
            armorStandData.writeData(standChild);
            data.putSubData("ArmorStandData", standChild);
        }
        if (!displayItem.isEmpty()) {
            data.putItem("DisplayItem", displayItem);
        }
        if (!renderConfig.isDefault()) {
            IBlockEntityWriteData cfgChild = data.createChild();
            renderConfig.writeData(cfgChild);
            data.putSubData("RenderConfig", cfgChild);
        }
        if (!glassCoverNeg.isAir()) {
            data.putBlockState("GlassCoverNeg", glassCoverNeg);
        }
        if (!glassCoverPos.isAir()) {
            data.putBlockState("GlassCoverPos", glassCoverPos);
        }
        if (isGlassFlipped()) {
            data.putBoolean("GlassFlipped", true);
        }
        data.putString("FluidType", fluidType);
        data.putInt("LavaTicks", lavaTicks);
        if (lavaPlacedByPlayer != null) {
            data.putUUID("LavaPlacedByPlayer", lavaPlacedByPlayer);
        }
        if (glassPlacedByPlayer != null) {
            data.putUUID("GlassPlacedByPlayer", glassPlacedByPlayer);
        }
        if (pipeFlowState != null && !pipeFlowState.isEmpty()) {
            IBlockEntityWriteData child = data.createChild();
            pipeFlowState.writeData(child);
            data.putSubData("PipeFlowState", child);
        }
    }

    @Override
    public void readData(IBlockEntityReadData data) {
        PipeFlowState previousFlow = pipeFlowState;
        decorationState = data.getBlockStateOrAir("DecorationState");
        decorationItem = data.getItemOrEmpty("DecorationItem");
        data.getSubData("ArmorStandData").ifPresentOrElse(armorStandData::readData, armorStandData::clear);
        displayItem = data.getItemOrEmpty("DisplayItem");
        data.getSubData("RenderConfig").ifPresentOrElse(renderConfig::readData, renderConfig::reset);
        glassCoverNeg = data.getBlockStateOrAir("GlassCoverNeg");
        glassCoverPos = data.getBlockStateOrAir("GlassCoverPos");
        alignGlassCoversWithState(data.getBooleanOr("GlassFlipped", false));
        fluidType = data.getStringOr("FluidType", "");
        lavaTicks = data.getIntOr("LavaTicks", 0);
        lavaPlacedByPlayer = data.getUUIDOrNull("LavaPlacedByPlayer");
        glassPlacedByPlayer = data.getUUIDOrNull("GlassPlacedByPlayer");
        if (getBlockState().getBlock() instanceof HollowPipeBlock) {
            pipeFlowState = data.getSubData("PipeFlowState")
                    .map(PipeFlowState::readData)
                    .orElseGet(PipeFlowState::new);
        } else {
            pipeFlowState = new PipeFlowState();
        }
        if (level != null && level.isClientSide()
                && (getBlockState().getBlock() instanceof HollowPipeBlock
                || getBlockState().getBlock() instanceof HollowLogBlock)
                && !previousFlow.equals(pipeFlowState)) {
            for (Direction direction : Direction.values()) {
                if (direction == Direction.UP) continue;
                BlockPos neighbor = worldPosition.relative(direction);
                BlockState neighborState = level.getBlockState(neighbor);
                level.sendBlockUpdated(neighbor, neighborState, neighborState, Block.UPDATE_CLIENTS);
            }
        }
    }

    private boolean isGlassFlipped() {
        BlockState state = getBlockState();
        return state.hasProperty(HollowLogBlock.GLASS_FLIPPED) && state.getValue(HollowLogBlock.GLASS_FLIPPED);
    }

    /** A live rotation changes the state without reloading this entity, so the covers are moved and synced here. */
    public void followStateTransform(boolean wasFlipped) {
        if (alignGlassCoversWithState(wasFlipped)) syncDecorationChange();
    }

    /**
     * Rotation and mirroring change only the block state, so the covers follow it here (otherwise both ends would
     * report glass and it could be taken twice).
     */
    private boolean alignGlassCoversWithState(boolean previousFlipped) {
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof HollowLogBlock)) return false;
        boolean swap = HollowLogGlassCovers.needsSwap(!glassCoverNeg.isAir(), !glassCoverPos.isAir(),
                state.getValue(HollowLogBlock.HAS_GLASS_NEG), state.getValue(HollowLogBlock.HAS_GLASS_POS),
                isGlassFlipped() != previousFlipped);
        if (swap) {
            BlockState swapped = glassCoverNeg;
            glassCoverNeg = glassCoverPos;
            glassCoverPos = swapped;
        }
        return swap;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
