package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.block.ShelfBlock;
import com.kingodogo.buildscape.item.ModItems;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;

public class RotateBlockPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "rotate_block");

    public enum ArrowDirection {
        UP, DOWN, LEFT, RIGHT;

        public static ArrowDirection fromOrdinal(int ord) {
            ArrowDirection[] values = values();
            if (ord >= 0 && ord < values.length) {
                return values[ord];
            }
            return UP;
        }
    }

    private final BlockPos pos;
    private final ArrowDirection direction;
    private final Direction playerFacing;

    public RotateBlockPacket(BlockPos pos, ArrowDirection direction, Direction playerFacing) {
        this.pos = pos;
        this.direction = direction;
        this.playerFacing = playerFacing;
    }

    public static RotateBlockPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        ArrowDirection dir = ArrowDirection.fromOrdinal(buf.readByte());
        Direction playerFacing = Direction.from3DDataValue(buf.readByte());
        return new RotateBlockPacket(pos, dir, playerFacing);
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
        buf.writeByte(direction.ordinal());
        buf.writeByte(playerFacing.get3DDataValue());
    }

    @Override
    public void handle(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !serverPlayer.mayBuild()) return;

        ItemStack mainHand = serverPlayer.getMainHandItem();
        ItemStack offHand = serverPlayer.getOffhandItem();
        net.minecraft.world.item.Item wrenchItem = com.kingodogo.buildscape.platform.Services.PLATFORM.getItem(new CommonId("buildscape", "wrench"));
        boolean hasWrench = (!mainHand.isEmpty() && mainHand.getItem() == wrenchItem) ||
                            (!offHand.isEmpty() && offHand.getItem() == wrenchItem);
        if (!hasWrench) return;

        ServerLevel level = (ServerLevel) com.kingodogo.buildscape.platform.Services.PLATFORM.getEntityLevel(serverPlayer);
        if (level == null || !level.isLoaded(pos)) return;
        if (serverPlayer.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) return;
        if (serverPlayer.blockActionRestricted(level, pos, serverPlayer.gameMode.getGameModeForPlayer())) return;
        if (!level.mayInteract(serverPlayer, pos)) return;

        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        if (HammerReplacePacket.isGameMasterBlock(state.getBlock())) {
            if (!serverPlayer.canUseGameMasterBlocks()) return;
        } else if (state.getDestroySpeed(level, pos) < 0.0F) {
            return;
        }

        if (state.getBlock() instanceof com.kingodogo.buildscape.block.HollowLogBlock
                && (direction == ArrowDirection.UP || direction == ArrowDirection.DOWN)
                && level.getBlockEntity(pos) instanceof com.kingodogo.buildscape.block.HollowLogBlockEntity hollowBe
                && hollowBe.hasAnyDecoration()
                && !com.kingodogo.buildscape.block.HollowLogBlock.isValidFullBlockDecoration(hollowBe.getDecorationState().getBlock())) {
            // The scale change edits the block entity, so claim protection applies like any rotation.
            if (!com.kingodogo.buildscape.platform.Services.PLATFORM.canRotateBlock(serverPlayer, pos)) return;
            if (hollowBe.getArmorStandData().isPresent()) {
                if (direction == ArrowDirection.UP) {
                    hollowBe.getRenderConfig().stepScaleUp();
                } else {
                    hollowBe.getRenderConfig().stepScaleDown();
                }
            } else {
                if (direction == ArrowDirection.UP) {
                    hollowBe.getRenderConfig().stepBlockScaleUp();
                } else {
                    hollowBe.getRenderConfig().stepBlockScaleDown();
                }
            }
            hollowBe.syncDecorationChange();
            com.kingodogo.buildscape.platform.Services.PLATFORM.playStonePlace(level, pos);
            return;
        }

        if (!serverPlayer.isCrouching()) return;

        BlockState newState = calculateRotatedState(state, direction, serverPlayer.getDirection());

        if (!newState.equals(state)) {
            if (!newState.canSurvive(level, pos)) return;
            if (!com.kingodogo.buildscape.platform.Services.PLATFORM.canRotateBlock(serverPlayer, pos)) return;
            if (state.getBlock() instanceof com.kingodogo.buildscape.block.HollowPipeBlock pipe
                    && newState.hasProperty(BlockStateProperties.AXIS)) {
                pipe.setAxisAndRefresh(level, pos, state, newState.getValue(BlockStateProperties.AXIS));
            } else {
                if (!level.setBlock(pos, newState, 3)) return;
                if (state.getBlock() instanceof com.kingodogo.buildscape.block.HollowLogBlock
                        && level.getBlockEntity(pos) instanceof com.kingodogo.buildscape.block.HollowLogBlockEntity log) {
                    log.followStateTransform(state.getValue(com.kingodogo.buildscape.block.HollowLogBlock.GLASS_FLIPPED));
                }
                level.updateNeighborsAt(pos, state.getBlock());
                level.updateNeighborsAt(pos, newState.getBlock());
                level.updateNeighbourForOutputSignal(pos, newState.getBlock());
            }

            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0f, 1.2f);
            level.sendParticles(
                    ParticleTypes.WAX_OFF,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    6, 0.25, 0.25, 0.25, 0.05
            );
        }
    }

    @SuppressWarnings("unchecked")
    private static BlockState calculateRotatedState(BlockState state, ArrowDirection arrowDir, Direction playerFacing) {
        if (state.hasProperty(BlockStateProperties.BED_PART)
                || state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                || state.getBlock() instanceof net.minecraft.world.level.block.piston.PistonHeadBlock
                || (state.hasProperty(BlockStateProperties.EXTENDED) && state.getValue(BlockStateProperties.EXTENDED))
                // Turning one part of a powered shelf chain would leave its neighbours pointing at it.
                || (state.getBlock() instanceof ShelfBlock && state.getValue(ShelfBlock.POWERED)
                && state.getValue(ShelfBlock.SIDE_CHAIN_PART).isConnected())
                || com.kingodogo.buildscape.platform.Services.PLATFORM.isConnectedPoweredShelf(state)
                || (state.hasProperty(BlockStateProperties.CHEST_TYPE)
                && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE)) {
            return state;
        }
        BlockState newState = state;

        if (arrowDir == ArrowDirection.UP || arrowDir == ArrowDirection.DOWN) {
            if (state.hasProperty(BlockStateProperties.HALF)) {
                Half targetHalf = arrowDir == ArrowDirection.UP ? Half.TOP : Half.BOTTOM;
                if (state.getValue(BlockStateProperties.HALF) != targetHalf) {
                    return state.setValue(BlockStateProperties.HALF, targetHalf);
                }
            }
            if (state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
                SlabType current = state.getValue(BlockStateProperties.SLAB_TYPE);
                if (current != SlabType.DOUBLE) {
                    SlabType targetSlab = arrowDir == ArrowDirection.UP ? SlabType.TOP : SlabType.BOTTOM;
                    if (current != targetSlab) {
                        return state.setValue(BlockStateProperties.SLAB_TYPE, targetSlab);
                    }
                }
            }
        }

        Property<?> rawFacing = state.getBlock().getStateDefinition().getProperty("facing");
        if (rawFacing instanceof Property<?> && rawFacing.getValueClass() == Direction.class) {
            Property<Direction> facingProp = (Property<Direction>) rawFacing;
            Direction targetDirection = null;

            switch (arrowDir) {
                case UP -> targetDirection = Direction.UP;
                case DOWN -> targetDirection = Direction.DOWN;
                case LEFT -> targetDirection = playerFacing.getCounterClockWise();
                case RIGHT -> targetDirection = playerFacing.getClockWise();
            }

            if (targetDirection != null && facingProp.getPossibleValues().contains(targetDirection)) {
                return state.setValue(facingProp, targetDirection);
            }
        }

        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction targetDirection = switch (arrowDir) {
                case UP -> playerFacing;
                case DOWN -> playerFacing.getOpposite();
                case LEFT -> playerFacing.getCounterClockWise();
                case RIGHT -> playerFacing.getClockWise();
            };
            if (state.getValue(BlockStateProperties.HORIZONTAL_FACING) != targetDirection) {
                return state.setValue(BlockStateProperties.HORIZONTAL_FACING, targetDirection);
            }
        }

        if (state.hasProperty(BlockStateProperties.AXIS)) {
            Direction.Axis currentAxis = state.getValue(BlockStateProperties.AXIS);
            Direction.Axis targetAxis = switch (arrowDir) {
                case UP, DOWN -> Direction.Axis.Y;
                case LEFT -> playerFacing.getCounterClockWise().getAxis();
                case RIGHT -> playerFacing.getClockWise().getAxis();
            };
            if (currentAxis != targetAxis) {
                return state.setValue(BlockStateProperties.AXIS, targetAxis);
            }
        }
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
            Direction.Axis targetAxis = switch (arrowDir) {
                case LEFT -> playerFacing.getCounterClockWise().getAxis();
                case RIGHT -> playerFacing.getClockWise().getAxis();
                case UP, DOWN -> playerFacing.getAxis();
            };
            if (state.getValue(BlockStateProperties.HORIZONTAL_AXIS) != targetAxis) {
                return state.setValue(BlockStateProperties.HORIZONTAL_AXIS, targetAxis);
            }
        }

        if (state.hasProperty(BlockStateProperties.ROTATION_16)) {
            int currentRot = state.getValue(BlockStateProperties.ROTATION_16);
            int newRot = switch (arrowDir) {
                case RIGHT, UP -> (currentRot + 1) % 16;
                case LEFT, DOWN -> (currentRot - 1 + 16) % 16;
            };
            return state.setValue(BlockStateProperties.ROTATION_16, newRot);
        }

        Rotation rot = switch (arrowDir) {
            case RIGHT -> Rotation.CLOCKWISE_90;
            case LEFT -> Rotation.COUNTERCLOCKWISE_90;
            case UP, DOWN -> Rotation.CLOCKWISE_180;
        };

        return state.rotate(rot);
    }
}
