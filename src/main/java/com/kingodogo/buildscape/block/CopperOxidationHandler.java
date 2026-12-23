package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.WeightedPressurePlateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
public final class CopperOxidationHandler {

    /**
     * Stage 0 of the rod family where buildscape:copper_rod is retired (1.20.x/1.21.x). Table keys are BuildScape
     * paths; a vanilla block in a chain is keyed by its full id.
     */
    static final String LIGHTNING_ROD = "minecraft:lightning_rod";

    private static final Map<String, String> NEXT_STAGE = new HashMap<>();
    private static final Map<String, String> PREV_STAGE = new HashMap<>();
    private static final Map<String, String> WAXED_MAP = new HashMap<>();
    private static final Map<String, String> UNWAXED_MAP = new HashMap<>();
    /** Stage 0-3 of each block that weathers by itself; mist- and axe-only chains are left out. */
    private static final Map<String, Integer> NATURAL_AGE = new HashMap<>();
    private static boolean initialized = false;

    private CopperOxidationHandler() {}
    public static synchronized void init() {
        if (initialized) return;
        boolean restored = Services.isVersionCluster("minecraft1211");
        String scope = restored
                ? com.kingodogo.buildscape.registry.ContentRemovalPolicy.removalScope("minecraft1211") : null;
        initTables(restored, "minecraft1201".equals(scope) || "minecraft1204".equals(scope));
        CopperWeathering.addAgeSource(block -> {
            String key = key(Services.PLATFORM.getBlockId(block));
            return key != null ? naturalAge(key) : -1;
        });
        initialized = true;
    }

    /** Fills the stage tables; restoredFamilies adds the 1.21.1 copper families with no vanilla twin. */
    static synchronized void initTables(boolean restoredFamilies) {
        initTables(restoredFamilies, false);
    }

    /**
     * Fills the stage tables. vanilla121Twins adds the 1.21 copper families that 1.20.x keeps as Buildscape blocks
     * because vanilla has no equivalent there (minecraft1201 and minecraft1204 removal scopes).
     */
    static synchronized void initTables(boolean restoredFamilies, boolean vanilla121Twins) {
        if (!NEXT_STAGE.isEmpty()) return;

        registerChain("copper_mesh", "exposed_copper_mesh", "weathered_copper_mesh", "oxidized_copper_mesh");
        registerWaxPair("copper_mesh", "waxed_copper_mesh");
        registerWaxPair("exposed_copper_mesh", "waxed_exposed_copper_mesh");
        registerWaxPair("weathered_copper_mesh", "waxed_weathered_copper_mesh");
        registerWaxPair("oxidized_copper_mesh", "waxed_oxidized_copper_mesh");

        registerChain("copper_bolts", "exposed_copper_bolts", "weathered_copper_bolts", "oxidized_copper_bolts");
        registerWaxPair("copper_bolts", "waxed_copper_bolts");
        registerWaxPair("exposed_copper_bolts", "waxed_exposed_copper_bolts");
        registerWaxPair("weathered_copper_bolts", "waxed_weathered_copper_bolts");
        registerWaxPair("oxidized_copper_bolts", "waxed_oxidized_copper_bolts");

        // These vertical slabs never weather by themselves, so they must not hold nearby copper back.
        registerManualChain("cut_copper_vertical_slab", "exposed_cut_copper_vertical_slab", "weathered_cut_copper_vertical_slab", "oxidized_cut_copper_vertical_slab");
        registerWaxPair("cut_copper_vertical_slab", "waxed_cut_copper_vertical_slab");
        registerWaxPair("exposed_cut_copper_vertical_slab", "waxed_exposed_cut_copper_vertical_slab");
        registerWaxPair("weathered_cut_copper_vertical_slab", "waxed_weathered_cut_copper_vertical_slab");
        registerWaxPair("oxidized_cut_copper_vertical_slab", "waxed_oxidized_cut_copper_vertical_slab");

        registerChain("cut_copper_vertical_stairs", "exposed_cut_copper_vertical_stairs", "weathered_cut_copper_vertical_stairs", "oxidized_cut_copper_vertical_stairs");
        registerWaxPair("cut_copper_vertical_stairs", "waxed_cut_copper_vertical_stairs");
        registerWaxPair("exposed_cut_copper_vertical_stairs", "waxed_exposed_cut_copper_vertical_stairs");
        registerWaxPair("weathered_cut_copper_vertical_stairs", "waxed_weathered_cut_copper_vertical_stairs");
        registerWaxPair("oxidized_cut_copper_vertical_stairs", "waxed_oxidized_cut_copper_vertical_stairs");

        registerChain("copper_button", "exposed_copper_button", "weathered_copper_button", "oxidized_copper_button");
        registerWaxPair("copper_button", "waxed_copper_button");
        registerWaxPair("exposed_copper_button", "waxed_exposed_copper_button");
        registerWaxPair("weathered_copper_button", "waxed_weathered_copper_button");
        registerWaxPair("oxidized_copper_button", "waxed_oxidized_copper_button");

        registerChain("copper_pressure_plate", "exposed_copper_pressure_plate", "weathered_copper_pressure_plate", "oxidized_copper_pressure_plate");
        registerWaxPair("copper_pressure_plate", "waxed_copper_pressure_plate");
        registerWaxPair("exposed_copper_pressure_plate", "waxed_exposed_copper_pressure_plate");
        registerWaxPair("weathered_copper_pressure_plate", "waxed_weathered_copper_pressure_plate");
        registerWaxPair("oxidized_copper_pressure_plate", "waxed_oxidized_copper_pressure_plate");

        registerChain("large_copper_chain", "large_exposed_copper_chain", "large_weathered_copper_chain", "large_oxidized_copper_chain");

        registerChain("slit_copper", "exposed_slit_copper", "weathered_slit_copper", "oxidized_slit_copper");
        registerWaxPair("slit_copper", "waxed_slit_copper");
        registerWaxPair("exposed_slit_copper", "waxed_exposed_slit_copper");
        registerWaxPair("weathered_slit_copper", "waxed_weathered_slit_copper");
        registerWaxPair("oxidized_slit_copper", "waxed_oxidized_slit_copper");

        registerChain("slit_copper_stairs", "exposed_slit_copper_stairs", "weathered_slit_copper_stairs", "oxidized_slit_copper_stairs");
        registerWaxPair("slit_copper_stairs", "waxed_slit_copper_stairs");
        registerWaxPair("exposed_slit_copper_stairs", "waxed_exposed_slit_copper_stairs");
        registerWaxPair("weathered_slit_copper_stairs", "waxed_weathered_slit_copper_stairs");
        registerWaxPair("oxidized_slit_copper_stairs", "waxed_oxidized_slit_copper_stairs");

        registerChain("slit_copper_slab", "exposed_slit_copper_slab", "weathered_slit_copper_slab", "oxidized_slit_copper_slab");
        registerWaxPair("slit_copper_slab", "waxed_slit_copper_slab");
        registerWaxPair("exposed_slit_copper_slab", "waxed_exposed_slit_copper_slab");
        registerWaxPair("weathered_slit_copper_slab", "waxed_weathered_slit_copper_slab");
        registerWaxPair("oxidized_slit_copper_slab", "waxed_oxidized_slit_copper_slab");

        registerChain("slit_copper_vertical_slab", "exposed_slit_copper_vertical_slab", "weathered_slit_copper_vertical_slab", "oxidized_slit_copper_vertical_slab");
        registerWaxPair("slit_copper_vertical_slab", "waxed_slit_copper_vertical_slab");
        registerWaxPair("exposed_slit_copper_vertical_slab", "waxed_exposed_slit_copper_vertical_slab");
        registerWaxPair("weathered_slit_copper_vertical_slab", "waxed_weathered_slit_copper_vertical_slab");
        registerWaxPair("oxidized_slit_copper_vertical_slab", "waxed_oxidized_slit_copper_vertical_slab");

        registerChain("slit_copper_vertical_stairs", "exposed_slit_copper_vertical_stairs", "weathered_slit_copper_vertical_stairs", "oxidized_slit_copper_vertical_stairs");
        registerWaxPair("slit_copper_vertical_stairs", "waxed_slit_copper_vertical_stairs");
        registerWaxPair("exposed_slit_copper_vertical_stairs", "waxed_exposed_slit_copper_vertical_stairs");
        registerWaxPair("weathered_slit_copper_vertical_stairs", "waxed_weathered_slit_copper_vertical_stairs");
        registerWaxPair("oxidized_slit_copper_vertical_stairs", "waxed_oxidized_slit_copper_vertical_stairs");

        if (restoredFamilies) {
            for (String family : java.util.List.of("copper_bars", "copper_chain", "copper_lantern", "copper_chest", "copper_rod")) {
                // The base copper rod is retired on 1.20.x/1.21.x: the vanilla lightning rod is stage 0 of the rod family.
                String stage0 = family.equals("copper_rod") ? LIGHTNING_ROD : family;
                registerChain(stage0, "exposed_" + family, "weathered_" + family, "oxidized_" + family);
                registerWaxPair(stage0, "waxed_" + family);
                for (String prefix : java.util.List.of("exposed_", "weathered_", "oxidized_")) {
                    registerWaxPair(prefix + family, "waxed_" + prefix + family);
                }
            }
            // The vanilla rod takes no weathering ticks here; an age would freeze nearby BuildScape copper.
            NATURAL_AGE.remove(LIGHTNING_ROD);
        }

        if (vanilla121Twins) {
            for (String family : java.util.List.of("chiseled_copper", "copper_grate", "copper_bulb", "copper_door", "copper_trapdoor")) {
                registerChain(family, "exposed_" + family, "weathered_" + family, "oxidized_" + family);
                for (String prefix : java.util.List.of("", "exposed_", "weathered_", "oxidized_")) {
                    registerWaxPair(prefix + family, "waxed_" + prefix + family);
                }
            }
        }

        // Bit copper is a plain block: Bottle of Mist and axes step it, but it never weathers by itself.
        for (String family : java.util.List.of("chiseled_copper", "copper_block", "copper_block_stairs",
                "copper_block_slab", "copper_block_wall", "copper_block_vertical_slab", "cut_copper",
                "cut_copper_stairs", "cut_copper_slab", "cut_copper_wall", "cut_copper_vertical_slab",
                "copper_bulb", "copper_grate", "copper_block_vertical_stairs", "cut_copper_vertical_stairs")) {
            registerManualChain("bit_" + family, "bit_exposed_" + family, "bit_weathered_" + family,
                    "bit_oxidized_" + family);
        }
    }

    private static void registerChain(String b0, String b1, String b2, String b3) {
        registerManualChain(b0, b1, b2, b3);
        NATURAL_AGE.put(b0, 0);
        NATURAL_AGE.put(b1, 1);
        NATURAL_AGE.put(b2, 2);
        NATURAL_AGE.put(b3, 3);
    }

    private static void registerManualChain(String b0, String b1, String b2, String b3) {
        NEXT_STAGE.put(b0, b1);
        NEXT_STAGE.put(b1, b2);
        NEXT_STAGE.put(b2, b3);

        PREV_STAGE.put(b3, b2);
        PREV_STAGE.put(b2, b1);
        PREV_STAGE.put(b1, b0);
    }

    private static void registerWaxPair(String unwaxed, String waxed) {
        WAXED_MAP.put(unwaxed, waxed);
        UNWAXED_MAP.put(waxed, unwaxed);
    }

    /** Empties the stage tables so a test can fill them for another version. */
    static synchronized void resetTables() {
        NEXT_STAGE.clear();
        PREV_STAGE.clear();
        WAXED_MAP.clear();
        UNWAXED_MAP.clear();
        NATURAL_AGE.clear();
    }

    /** The next weathering stage of a BuildScape copper id, or null. */
    static String nextStage(String path) {
        return NEXT_STAGE.get(path);
    }

    static String previousStage(String path) {
        return PREV_STAGE.get(path);
    }

    static String waxed(String path) {
        return WAXED_MAP.get(path);
    }

    static String unwaxed(String path) {
        return UNWAXED_MAP.get(path);
    }

    /** Stage 0-3 of a BuildScape copper id that weathers on its own, or -1. */
    public static int naturalAge(String path) {
        Integer age = NATURAL_AGE.get(path);
        return age == null ? -1 : age;
    }

    /** The stage-table key of a block id: the path of a BuildScape id, the full id of any other. */
    static String key(CommonId id) {
        if (id == null) return null;
        return "buildscape".equals(id.getNamespace()) ? id.getPath() : id.toString();
    }

    private static Block getModBlock(String key) {
        return Services.PLATFORM.getBlock(key.indexOf(':') < 0 ? new CommonId("buildscape", key) : CommonId.parse(key));
    }
    public static InteractionResult handleRightClick(Level level, BlockPos pos, BlockState state, ItemStack held, Player player, InteractionHand hand) {
        init();
        Block block = state.getBlock();
        String blockKey = key(Services.PLATFORM.getBlockId(block));

        CommonId bottleOfMistId = new CommonId("buildscape", "bottle_of_mist");
        CommonId heldItemId = Services.PLATFORM.getItemId(held.getItem());

        if (heldItemId != null && heldItemId.equals(bottleOfMistId)) {
            BlockState nextState = getNextOxidationState(state);
            if (nextState != null && nextState.getBlock() != block) {
                if (!level.isClientSide()) {
                    setBlockStateOrDoor(level, pos, state, nextState.getBlock(), player);
                    // The mist is only used up when the block really changed stage.
                    if (level.getBlockState(pos).getBlock() != nextState.getBlock()) {
                        return InteractionResult.CONSUME;
                    }

                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(
                                ParticleTypes.SMOKE,
                                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                                8, 0.25D, 0.25D, 0.25D, 0.05D
                        );
                    }

                    if (player != null && !player.getAbilities().instabuild) {
                        held.shrink(1);
                        ItemStack emptyBottle = new ItemStack(Items.GLASS_BOTTLE);
                        if (held.isEmpty()) {
                            player.setItemInHand(hand, emptyBottle);
                        } else if (!player.getInventory().add(emptyBottle)) {
                            Services.PLATFORM.dropPlayerItem(player, emptyBottle, false);
                        }
                    }
                }

                Services.PLATFORM.playFireExtinguish(level, pos);
                return InteractionResult.SUCCESS;
            }
        }

        if (held.is(Items.HONEYCOMB)) {

            if (blockKey != null) {
                String waxedPath = WAXED_MAP.get(blockKey);
                if (waxedPath != null) {
                    Block targetBlock = getModBlock(waxedPath);
                    if (targetBlock != null && targetBlock != Blocks.AIR) {
                        if (!level.isClientSide()) {
                            if (!setBlockStateOrDoor(level, pos, state, targetBlock, player)) return InteractionResult.CONSUME;
                            level.levelEvent(3003, pos, 0);
                            if (player != null && !player.getAbilities().instabuild) {
                                held.shrink(1);
                            }
                        }
                        Services.PLATFORM.playWaxOn(level, pos, player);
                        return InteractionResult.SUCCESS;
                    }
                }
            }
        }

        if (Services.PLATFORM.isAxeItem(held)) {

            if (blockKey != null) {
                String unwaxedPath = UNWAXED_MAP.get(blockKey);
                if (unwaxedPath != null) {
                    Block targetBlock = getModBlock(unwaxedPath);
                    if (targetBlock != null && targetBlock != Blocks.AIR) {
                        if (!level.isClientSide()) {
                            if (!setBlockStateOrDoor(level, pos, state, targetBlock, player)) return InteractionResult.CONSUME;
                            level.levelEvent(3004, pos, 0);
                            if (player != null && !player.getAbilities().instabuild) {
                                Services.PLATFORM.hurtAndBreak(held, 1, player, hand);
                            }
                        }
                        Services.PLATFORM.playWaxOff(level, pos, player);
                        return InteractionResult.SUCCESS;
                    }
                }

                String prevPath = PREV_STAGE.get(blockKey);
                if (prevPath != null) {
                    Block targetBlock = getModBlock(prevPath);
                    if (targetBlock != null && targetBlock != Blocks.AIR) {
                        if (!level.isClientSide()) {
                            if (!setBlockStateOrDoor(level, pos, state, targetBlock, player)) return InteractionResult.CONSUME;
                            level.levelEvent(3005, pos, 0);
                            if (player != null && !player.getAbilities().instabuild) {
                                Services.PLATFORM.hurtAndBreak(held, 1, player, hand);
                            }
                        }
                        Services.PLATFORM.playAxeScrape(level, pos, player);
                        return InteractionResult.SUCCESS;
                    }
                }
            }
        }

        return InteractionResult.PASS;
    }
    public static void tryOxidize(Level level, BlockPos pos, BlockState state) {
        init();
        if (state.hasProperty(DoorBlock.HALF) && state.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) {
            return;
        }

        Block block = state.getBlock();
        String path = key(Services.PLATFORM.getBlockId(block));
        if (path == null) {
            return;
        }

        String nextPath = NEXT_STAGE.get(path);
        if (nextPath != null && CopperWeathering.shouldAdvance(level, pos, naturalAge(path))) {
            Block targetBlock = getModBlock(nextPath);
            if (targetBlock != null && targetBlock != Blocks.AIR) {
                setBlockStateOrDoor(level, pos, state, targetBlock, null);
            }
        }
    }

    /**
     * False when nothing changed: a double chest's other half is unloaded, a door half has no partner, or
     * {@code player} may not modify the other half. A null player means natural weathering.
     */
    private static boolean setBlockStateOrDoor(Level level, BlockPos pos, BlockState state, Block targetBlock,
            @Nullable Player player) {
        if (state.hasProperty(DoorBlock.HALF)) {
            DoubleBlockHalf half = state.getValue(DoorBlock.HALF);
            BlockPos lowerPos = half == DoubleBlockHalf.LOWER ? pos : pos.below();
            BlockPos upperPos = half == DoubleBlockHalf.LOWER ? pos.above() : pos;
            BlockState partnerState = level.getBlockState(half == DoubleBlockHalf.LOWER ? upperPos : lowerPos);
            if (partnerState.getBlock() != state.getBlock() || partnerState.getValue(DoorBlock.HALF) == half) return false;
            if (!canModifyPartner(level, player, half == DoubleBlockHalf.LOWER ? upperPos : lowerPos)) return false;

            BlockState lowerState = copyStateProperties(level.getBlockState(lowerPos), targetBlock.defaultBlockState()).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
            BlockState upperState = copyStateProperties(level.getBlockState(upperPos), targetBlock.defaultBlockState()).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);

            level.setBlock(lowerPos, lowerState, 2 | 16);
            level.setBlock(upperPos, upperState, 3);
        } else {
            BlockState nextState = copyStateProperties(state, targetBlock.defaultBlockState());
            if (state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                BlockPos partner = pos.relative(ChestBlock.getConnectedDirection(state));
                if (!level.isLoaded(partner)) return false;
                BlockState partnerState = level.getBlockState(partner);
                if (partnerState.getBlock() == state.getBlock()
                        && partnerState.getValue(ChestBlock.TYPE) == state.getValue(ChestBlock.TYPE).getOpposite()
                        && partnerState.getValue(ChestBlock.FACING) == state.getValue(ChestBlock.FACING)) {
                    if (!canModifyPartner(level, player, partner)) return false;
                    // Swap both halves before any shape update, or each one reverts to a single chest.
                    level.setBlock(pos, nextState, 2 | 16);
                    level.setBlock(partner, copyStateProperties(partnerState, targetBlock.defaultBlockState()), 2 | 16);
                    level.updateNeighborsAt(pos, targetBlock);
                    level.updateNeighborsAt(partner, targetBlock);
                    level.updateNeighbourForOutputSignal(pos, targetBlock);
                    level.updateNeighbourForOutputSignal(partner, targetBlock);
                    return true;
                }
                nextState = nextState.setValue(ChestBlock.TYPE, ChestType.SINGLE);
            }
            level.setBlock(pos, nextState, 3);
            // A block changed while powered keeps its power state; the new block needs its own release tick.
            int releaseDelay = releaseDelay(targetBlock, nextState);
            if (releaseDelay > 0 && level.isLoaded(pos)) {
                level.scheduleTick(pos, targetBlock, releaseDelay);
            }
        }
        return true;
    }

    private static boolean canModifyPartner(Level level, @Nullable Player player, BlockPos partnerPos) {
        return player == null || level.isLoaded(partnerPos) && level.mayInteract(player, partnerPos)
                && (!(player instanceof ServerPlayer sp) || Services.PLATFORM.canRotateBlock(sp, partnerPos));
    }

    private static int releaseDelay(Block block, BlockState state) {
        if (block instanceof LightningRodBlock) return state.getValue(LightningRodBlock.POWERED) ? 8 : 0;
        if (block instanceof ButtonBlock) return state.getValue(BlockStateProperties.POWERED) ? 20 : 0;
        if (block instanceof WeightedPressurePlateBlock) return state.getValue(BlockStateProperties.POWER) > 0 ? 10 : 0;
        return 0;
    }


    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BlockState copyStateProperties(BlockState from, BlockState to) {
        for (Property prop : from.getProperties()) {
            if (to.hasProperty(prop)) {
                to = to.setValue(prop, from.getValue(prop));
            }
        }
        return to;
    }
    public static BlockState getNextOxidationState(BlockState state) {
        init();
        Block block = state.getBlock();
        String blockKey = key(Services.PLATFORM.getBlockId(block));

        Optional<BlockState> unwaxedOpt = getUnwaxedState(state);
        if (unwaxedOpt.isPresent()) {
            BlockState unwaxedState = unwaxedOpt.get();
            BlockState nextUnwaxedState = getNextOxidationState(unwaxedState);
            if (nextUnwaxedState != null) {
                Optional<BlockState> nextWaxedOpt = getWaxedState(nextUnwaxedState);
                if (nextWaxedOpt.isPresent()) {
                    return nextWaxedOpt.get();
                }
            }
            return null;
        }

        // Only the stage tables name next stages; guessing from id prefixes built ids of other families.
        if (blockKey != null) {
            String nextPath = NEXT_STAGE.get(blockKey);
            if (nextPath != null) {
                Block targetBlock = getModBlock(nextPath);
                if (targetBlock != null && targetBlock != Blocks.AIR) {
                    return copyStateProperties(state, targetBlock.defaultBlockState());
                }
            }
        }

        Optional<Block> vanillaNext = WeatheringCopper.getNext(block);
        if (vanillaNext.isPresent()) {
            return copyStateProperties(state, vanillaNext.get().defaultBlockState());
        }

        return null;
    }

    private static Optional<BlockState> getUnwaxedState(BlockState state) {
        Block block = state.getBlock();
        String blockKey = key(Services.PLATFORM.getBlockId(block));
        if (blockKey != null) {
            String unwaxedPath = UNWAXED_MAP.get(blockKey);
            if (unwaxedPath != null) {
                Block unwaxedBlock = getModBlock(unwaxedPath);
                if (unwaxedBlock != null && unwaxedBlock != Blocks.AIR) {
                    return Optional.of(copyStateProperties(state, unwaxedBlock.defaultBlockState()));
                }
            }
        }
        Block unwaxedVanilla = HoneycombItem.WAX_OFF_BY_BLOCK.get().get(block);
        if (unwaxedVanilla != null) {
            return Optional.of(copyStateProperties(state, unwaxedVanilla.defaultBlockState()));
        }
        return Optional.empty();
    }

    private static Optional<BlockState> getWaxedState(BlockState state) {
        Block block = state.getBlock();
        String blockKey = key(Services.PLATFORM.getBlockId(block));
        if (blockKey != null) {
            String waxedPath = WAXED_MAP.get(blockKey);
            if (waxedPath != null) {
                Block waxedBlock = getModBlock(waxedPath);
                if (waxedBlock != null && waxedBlock != Blocks.AIR) {
                    return Optional.of(copyStateProperties(state, waxedBlock.defaultBlockState()));
                }
            }
        }
        return HoneycombItem.getWaxed(state);
    }
}
