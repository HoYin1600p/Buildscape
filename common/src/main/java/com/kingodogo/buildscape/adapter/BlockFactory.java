package com.kingodogo.buildscape.adapter;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.SlabBlock;

import java.util.List;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.kingodogo.buildscape.block.AshenKingPillarBlock;
import com.kingodogo.buildscape.block.BigBookBlock;
import com.kingodogo.buildscape.block.BigCandleBlock;
import com.kingodogo.buildscape.block.StackedCakeBlock;
import com.kingodogo.buildscape.block.StackedCandleCakeBlock;
import com.kingodogo.buildscape.block.BigOrnamentBlock;
import com.kingodogo.buildscape.block.BlockDefinition;
import com.kingodogo.buildscape.block.BoneDiceBlock;
import com.kingodogo.buildscape.block.BuildersWorkbenchBlock;
import com.kingodogo.buildscape.block.CloverBlock;
import com.kingodogo.buildscape.block.ColoredMossBlock;
import com.kingodogo.buildscape.block.ColoredSporeBlossomBlock;
import com.kingodogo.buildscape.block.CascadeBlock;
import com.kingodogo.buildscape.block.CascadeBlockNoMist;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.properties.WoodType;
import com.kingodogo.buildscape.block.CommonBlockProperties;
import com.kingodogo.buildscape.block.CopperBulbBlock;
import com.kingodogo.buildscape.block.CopperOxidationHandler;
import com.kingodogo.buildscape.block.CreakingHeartBlock;
import com.kingodogo.buildscape.block.ExperienceFluidBlock;
import com.kingodogo.buildscape.block.ICommonRemoval;
import com.kingodogo.buildscape.block.ModBlockEntities;
import com.kingodogo.buildscape.block.CushionBlock;
import com.kingodogo.buildscape.block.DecoratedPotBlock;
import com.kingodogo.buildscape.block.FallingSandBlock;
import com.kingodogo.buildscape.block.FestiveLampBlock;
import com.kingodogo.buildscape.block.FestiveStockingBlock;
import com.kingodogo.buildscape.block.FroglightBlock;
import com.kingodogo.buildscape.block.FrostRoseBlock;
import com.kingodogo.buildscape.block.GlassJarBlock;
import com.kingodogo.buildscape.block.ClassicCreeperJarBlock;
import com.kingodogo.buildscape.block.LightBulbBlock;
import com.kingodogo.buildscape.block.GlazedGlassBlock;
import com.kingodogo.buildscape.block.GlowLightsBlock;
import com.kingodogo.buildscape.block.GrassSlabBlock;
import com.kingodogo.buildscape.block.HangingMossBlock;
import com.kingodogo.buildscape.block.HayBaleSlabBlock;
import com.kingodogo.buildscape.block.HollowLogBlock;
import com.kingodogo.buildscape.block.HollowPipeBlock;
import com.kingodogo.buildscape.block.IBlockFactory;
import com.kingodogo.buildscape.block.IcicleBlock;
import com.kingodogo.buildscape.block.IcicleCauldronBlock;
import com.kingodogo.buildscape.block.LeafHedgeBlock;
import com.kingodogo.buildscape.block.LeafLayersBlock;
import com.kingodogo.buildscape.block.LeafLitterBlock;
import com.kingodogo.buildscape.block.MangroveLeavesBlock;
import com.kingodogo.buildscape.block.MangrovePropaguleBlock;
import com.kingodogo.buildscape.block.MangroveRootsBlock;
import com.kingodogo.buildscape.block.PackedIcicleBlock;
import com.kingodogo.buildscape.block.PetalBlock;
import com.kingodogo.buildscape.block.PointedIcicleBlock;
import com.kingodogo.buildscape.block.ResinClumpBlock;
import com.kingodogo.buildscape.block.SilkTouchOnlyGlassBlock;
import com.kingodogo.buildscape.block.SilkTouchOnlyPaneBlock;
import com.kingodogo.buildscape.block.ModBlock;
import com.kingodogo.buildscape.block.ModBushBlock;
import com.kingodogo.buildscape.block.ModIronBarsBlock;
import com.kingodogo.buildscape.block.ModLadderBlock;
import com.kingodogo.buildscape.block.ModLayerBlock;
import com.kingodogo.buildscape.block.MossLayersBlock;
import com.kingodogo.buildscape.block.ColoredMossLayersBlock;
import com.kingodogo.buildscape.block.LogSlabBlock;
import com.kingodogo.buildscape.block.ModSlabBlock;
import com.kingodogo.buildscape.block.ModStairBlock;
import com.kingodogo.buildscape.block.ModWallBlock;
import com.kingodogo.buildscape.block.MonetFlowerBlock;
import com.kingodogo.buildscape.block.MossOverlayBlock;
import com.kingodogo.buildscape.block.ShapedOverlayBlock;
import com.kingodogo.buildscape.block.MudBlock;
import com.kingodogo.buildscape.block.MudSlabBlock;
import com.kingodogo.buildscape.block.MuffBlock;
import com.kingodogo.buildscape.block.MushroomShelvesBlock;
import com.kingodogo.buildscape.block.MulticolorGlowLightsBlock;
import com.kingodogo.buildscape.block.OrnamentBlock;
import com.kingodogo.buildscape.block.PillarBlock;
import com.kingodogo.buildscape.block.PillarBlockEntity;
import com.kingodogo.buildscape.block.PipeBlock;
import com.kingodogo.buildscape.block.RoseVinesBlock;
import com.kingodogo.buildscape.block.ShelfBlock;
import com.kingodogo.buildscape.block.SmokeVentBlock;
import com.kingodogo.buildscape.block.SnowOverlayBlock;
import com.kingodogo.buildscape.block.SnowyBushBlock;
import com.kingodogo.buildscape.block.SnowyFernBlock;
import com.kingodogo.buildscape.block.SnowyGrassBlock;
import com.kingodogo.buildscape.block.SnowyLargeFernBlock;
import com.kingodogo.buildscape.block.SnowyLeavesBlock;
import com.kingodogo.buildscape.block.SnowyShortGrassBlock;
import com.kingodogo.buildscape.block.SnowyTallGrassBlock;
import com.kingodogo.buildscape.block.SoftFabricBlock;
import com.kingodogo.buildscape.block.SpoolBlock;
import com.kingodogo.buildscape.block.AuroriteCrystalBlock;
import com.kingodogo.buildscape.block.StarBlock;
import com.kingodogo.buildscape.block.SteelBoltBlock;
import com.kingodogo.buildscape.block.StrawBedBlock;
import com.kingodogo.buildscape.block.StringLightBlock;
import com.kingodogo.buildscape.block.TrappedDecoratedPotBlock;
import com.kingodogo.buildscape.block.VerticalSlabBlock;
import com.kingodogo.buildscape.block.WallpaperFlatBlock;
import com.kingodogo.buildscape.block.WaterloggableGrateBlock;
import com.kingodogo.buildscape.block.WeatheringBarsBlock;
import com.kingodogo.buildscape.block.WeatheringBoltBlock;
import com.kingodogo.buildscape.block.WeatheringLargeChainBlock;
import com.kingodogo.buildscape.block.WeatheringBlockLogic;
import com.kingodogo.buildscape.block.WildflowersBlock;
import com.kingodogo.buildscape.block.WoolLayersBlock;
import com.kingodogo.buildscape.particle.ModParticles;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import java.util.function.Supplier;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SporeBlossomBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
public class BlockFactory implements IBlockFactory {
    @Override public String versionCluster() { return "minecraft262"; }
    private static final java.util.Set<String> CONSTRUCTING_BASES = new java.util.HashSet<>();

    @Override
    public Block createBlock(BlockDefinition def) {
        BlockBehaviour.Properties props = buildProperties(def);

        if ("CarpetBlock".equals(def.getBlockType())) {
            return new net.minecraft.world.level.block.CarpetBlock(props) {
                @Override
                public MapCodec<net.minecraft.world.level.block.CarpetBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.CarpetBlock.class);
                }
            };
        }

        Block vanillaPotPlant = switch (def.getId()) {
            case "potted_bush" -> Blocks.BUSH;
            case "potted_dry_grass" -> Blocks.SHORT_DRY_GRASS;
            case "potted_tall_dry_grass" -> Blocks.TALL_DRY_GRASS;
            case "potted_firefly_bush" -> Blocks.FIREFLY_BUSH;
            case "potted_wildflowers" -> Blocks.WILDFLOWERS;
            case "potted_leaf_litter" -> Blocks.LEAF_LITTER;
            case "potted_cactus_flower" -> Blocks.CACTUS_FLOWER;
            default -> null;
        };
        if (vanillaPotPlant != null) {
            props = BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_POPPY).setId(
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,
                            Identifier.fromNamespaceAndPath(com.kingodogo.buildscape.BuildscapeCommon.MOD_ID, def.getId())));
            if (def.getProperties().getLightLevel() > 0) {
                props.lightLevel(state -> def.getProperties().getLightLevel());
            }
            return new net.minecraft.world.level.block.FlowerPotBlock(vanillaPotPlant, props) {
                @Override public MapCodec<net.minecraft.world.level.block.FlowerPotBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.FlowerPotBlock.class);
                }
            };
        }
        if ("FlowerPotBlock".equals(def.getBlockType()) && def.getId().startsWith("potted_")) {
            Block pottedPlant = registeredReferenceBlock(def.getId().substring(7));
            props = BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_POPPY).setId(
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,
                            Identifier.fromNamespaceAndPath(com.kingodogo.buildscape.BuildscapeCommon.MOD_ID, def.getId())));
            if (def.getProperties().getLightLevel() > 0) {
                final int light = def.getProperties().getLightLevel();
                props.lightLevel(state -> light);
            }
            return new net.minecraft.world.level.block.FlowerPotBlock(pottedPlant, props) {
                @Override public MapCodec<net.minecraft.world.level.block.FlowerPotBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.FlowerPotBlock.class);
                }
            };
        }

        if ("HazeBushBlock".equals(def.getBlockType())) {
            var color = net.minecraft.world.item.DyeColor.byName(def.getId().replace("_haze_bush", ""), null);
            return new com.kingodogo.buildscape.block.HazeBushBlock(color, props.noCollision().instabreak().sound(SoundType.GRASS)) {
                @Override public net.minecraft.world.item.BlockItem createHazeItem(net.minecraft.world.item.Item.Properties properties) {
                    return new HazeBushItem(this, properties);
                }
                @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    var result = onInteract(state, level, pos, player, hand);
                    return result != InteractionResult.PASS ? result : super.useItemOn(stack, state, level, pos, player, hand, hit);
                }
                @Override protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
                    return cloneStack(state);
                }
                @Override protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    var drops = super.getDrops(state, builder);
                    if (!state.getValue(HAS_HAZE)) for (var drop : drops) {
                        if (drop.is(asItem())) com.kingodogo.buildscape.item.HazeBushItem.markDrained(drop);
                    }
                    return drops;
                }
                @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.animate(state, level, pos);
                }
                @Override public MapCodec<BushBlock> codec() { return codecForDefinition(def, BushBlock.class); }
            };
        }
        if ("PottedHazeBushBlock".equals(def.getBlockType())) {
            var color = net.minecraft.world.item.DyeColor.byName(def.getId().replace("potted_", "").replace("_haze_bush", ""), null);
            var plant = com.kingodogo.buildscape.block.ModBlocks.get(com.kingodogo.buildscape.block.ModBlocks.COLORED_HAZE_BUSHES.get(color));
            return new com.kingodogo.buildscape.block.PottedHazeBushBlock(color, plant, props) {
                @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(state, level, pos, player, hand);
                }
                @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                        Player player, BlockHitResult hit) { return onInteract(state, level, pos, player, InteractionHand.MAIN_HAND); }
                @Override protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
                    return plantStack(state);
                }
                @Override protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    var drops = super.getDrops(state, builder);
                    if (!state.getValue(HAS_HAZE)) for (var drop : drops) {
                        if (drop.is(getPlant().asItem())) com.kingodogo.buildscape.item.HazeBushItem.markDrained(drop);
                    }
                    return drops;
                }
                @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.animate(state, level, pos);
                }
                @Override public MapCodec<net.minecraft.world.level.block.FlowerPotBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.FlowerPotBlock.class);
                }
            };
        }
        if ("AuroriteCrystalBlock".equals(def.getBlockType())) {
            return new AuroriteCrystalBlock(props) {
                @Override
                public MapCodec<Block> codec() {
                    return codecForDefinition(def, Block.class);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    return AuroriteCrystalBlock.handleUpdateShape(state, direction, level, pos);
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, net.minecraft.world.level.redstone.Orientation orientation, boolean movedByPiston) {
                    AuroriteCrystalBlock.handleNeighborChanged(state, level, pos);
                }
                @Override
                public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
                    super.onPlace(state, level, pos, oldState, isMoving);
                    AuroriteCrystalBlock.notifyClientChanged(level, pos, AuroriteCrystalBlock.isAuroraEmitting(state));
                }
                @Override
                public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
                    AuroriteCrystalBlock.notifyClientChanged(level, pos, false);
                    return super.playerWillDestroy(level, pos, state, player);
                }
                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    if (AuroriteCrystalBlock.isAuroraEmitting(state)) {
                        AuroriteCrystalBlock.notifyClientChanged(level, pos, true);
                    }
                    if (random.nextInt(180) == 0) {
                        AuroriteCrystalBlock.playAmbientChime(state, level, pos, random.nextFloat());
                    }
                }
            };
        }
        if ("IceCrystalBlock".equals(def.getBlockType())) {
            return new com.kingodogo.buildscape.block.IceCrystalBlock(props.sound(SoundType.AMETHYST_CLUSTER)) {
                @Override public MapCodec<net.minecraft.world.level.block.AmethystClusterBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.AmethystClusterBlock.class);
                }
            };
        }

        if ("SaplingBlock".equals(def.getBlockType())) {
            return new net.minecraft.world.level.block.SaplingBlock(WorldGenFactory.saplingGrower(def.getId()),
                    props.noCollision().instabreak().sound(SoundType.GRASS).randomTicks()) {};
        }

        if (def.isLargeChain()) {
            return new com.kingodogo.buildscape.block.LargeChainBlock(props) {
                @Override protected int getLightDampening(BlockState state) { return 0; }
                @Override protected boolean propagatesSkylightDown(BlockState state) { return true; }
                @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) { if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level)); return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random); }
                @Override protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) { return true; }
            };
        } else if (def.isClimbableChain()) {
            return new com.kingodogo.buildscape.block.ClimbableChainBlock(props) {
                @Override protected int getLightDampening(BlockState state) { return 0; }
                @Override protected boolean propagatesSkylightDown(BlockState state) { return true; }
                @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) { if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level)); return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random); }
                @Override protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) { return true; }
            };
        } else if (def.isCopperBulb()) {
            return new CopperBulbBlock(props, def.copperBulbLightLevel()) {
                @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { onRandomTick(state, level, pos); }
                @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) { onNeighborUpdate(level, pos, state, block, pos, isMoving); }
                @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) { return getAnalogOutput(state, level, pos); }
            };
        } else if (def.isWaterloggableGrate()) {
            return new WaterloggableGrateBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, neighborPos, neighborState, random);
                }
            };
        } else if (def.isWeatheringBars()) {
            return new WeatheringBarsBlock(props) {
                @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) { onRandomTick(state, level, pos); }
            };
        } else if (def.isWeatheringBolt()) {
            return new WeatheringBoltBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    if (direction.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos)) {
                        return Blocks.AIR.defaultBlockState();
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) { onRandomTick(state, level, pos); }
            };
        } else if (def.isWeatheringLargeChain()) {
            return new WeatheringLargeChainBlock(props) {
                @Override protected int getLightDampening(BlockState state) { return state.getValue(WeatheringLargeChainBlock.WATERLOGGED) ? 1 : 0; }
                @Override protected boolean propagatesSkylightDown(BlockState state) { return !state.getValue(WeatheringLargeChainBlock.WATERLOGGED); }
                @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) { if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level)); return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random); }
                @Override protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) { return true; }
                @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) { onRandomTick(state, level, pos); }
            };
        } else if (def.isWeatheringBlock()) {
            return new Block(props.randomTicks()) {
                @Override public boolean isRandomlyTicking(BlockState state) { return true; }
                @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { WeatheringBlockLogic.randomTick(state, level, pos); }
            };
        } else if (def.isWeatheringButton()) {
            return new ButtonBlock(BlockSetType.STONE, 20, props.randomTicks()) {
                @Override protected SoundType getSoundType(BlockState state) { return SoundType.COPPER; }
                @Override public boolean isRandomlyTicking(BlockState state) { return true; }
                @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { WeatheringBlockLogic.randomTick(state, level, pos); }
            };
        } else if (def.isWeatheringPressurePlate()) {
            return new net.minecraft.world.level.block.WeightedPressurePlateBlock(WeatheringBlockLogic.PRESSURE_PLATE_MAX_WEIGHT, BlockSetType.OAK, props.randomTicks()) {
                @Override protected SoundType getSoundType(BlockState state) { return SoundType.COPPER; }
                @Override public boolean isRandomlyTicking(BlockState state) { return true; }
                @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    WeatheringBlockLogic.randomTick(state, level, pos);
                    // Reference oxidation schedules the powered replacement's release tick; the shared handler does not.
                    BlockState replaced = level.getBlockState(pos);
                    if (replaced.getBlock() != state.getBlock() && replaced.getBlock() instanceof net.minecraft.world.level.block.WeightedPressurePlateBlock
                            && replaced.getValue(net.minecraft.world.level.block.WeightedPressurePlateBlock.POWER) > 0) {
                        level.scheduleTick(pos, replaced.getBlock(), 10);
                    }
                }
            };
        } else if (def.isWeatheringSlab()) {
            return new net.minecraft.world.level.block.SlabBlock(props.randomTicks()) {
                @Override public boolean isRandomlyTicking(BlockState state) { return true; }
                @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { WeatheringBlockLogic.randomTick(state, level, pos); }
            };
        } else if (def.isWeatheringStair()) {
            return new ModStairBlock(getBaseState(def), props.randomTicks()) {
                @Override public boolean isRandomlyTicking(BlockState state) { return true; }
                @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { WeatheringBlockLogic.randomTick(state, level, pos); }
            };
        } else if (def.isWeatheringVerticalSlab()) {
            return new VerticalSlabBlock(getBaseBlock(def), props.randomTicks()) {
                @Override public boolean isRandomlyTicking(BlockState state) { return true; }
                @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { WeatheringBlockLogic.randomTick(state, level, pos); }
            };
        } else if (def.isStair()) {
            Block base = getBaseBlock(def);
            if (isTintedGlassBase(def, base)) {
                return new ModStairBlock(base.defaultBlockState(), props) {
                    @Override protected int getLightDampening(BlockState state) { return 15; }
                    @Override protected boolean propagatesSkylightDown(BlockState state) { return false; }
                };
            }
            return new ModStairBlock(base.defaultBlockState(), props);
        } else if (def.isVerticalSlab()) {
            Block base = getBaseBlock(def);
            if (isTintedGlassBase(def, base)) {
                return new VerticalSlabBlock(base, props) {
                    @Override protected int getLightDampening(BlockState state) { return 15; }
                    @Override protected boolean propagatesSkylightDown(BlockState state) { return false; }
                };
            }
            return new VerticalSlabBlock(base, props);
        } else if (def.isWeatheringVerticalStair()) {
            return new com.kingodogo.buildscape.block.VerticalStairBlock(getBaseBlock(def), props.randomTicks()) {
                @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) { if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level)); return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random); }
                @Override public boolean isRandomlyTicking(BlockState state) { return true; }
                @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { WeatheringBlockLogic.randomTick(state, level, pos); }
            };
        } else if (def.isVerticalStair()) {
            Block base = getBaseBlock(def);
            BlockBehaviour.Properties stairProps = def.getId().contains("glass") ? props.noOcclusion() : props;
            if (isTintedGlassBase(def, base)) {
                return new com.kingodogo.buildscape.block.VerticalStairBlock(base, stairProps) {
                    @Override protected int getLightDampening(BlockState state) { return 15; }
                    @Override protected boolean propagatesSkylightDown(BlockState state) { return false; }
                    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) { if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level)); return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random); }
                };
            }
            return new com.kingodogo.buildscape.block.VerticalStairBlock(base, stairProps) {
                @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) { if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level)); return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random); }
            };
        } else if (def.isGrassSlab()) {
            props.randomTicks();
            Supplier<Block> dirtSlabSupplier = resolveBlockSupplier("dirt_slab");
            class NativeGrassSlabBlock extends GrassSlabBlock implements BonemealableBlock {
                public NativeGrassSlabBlock(BlockBehaviour.Properties properties) {
                    super(properties);
                }

                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess scheduledTicks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    if (direction == Direction.UP) {
                        state = state.setValue(SNOWY, isSnowySetting(level, pos));
                    }
                    return super.updateShape(state, level, scheduledTicks, pos, direction, neighborPos, neighborState, random);
                }

                @Override
                protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    if (!canBeGrass(state, level, pos)) {
                        Block dirtSlab = dirtSlabSupplier.get();
                        if (dirtSlab != null) {
                            level.setBlockAndUpdate(pos, dirtSlab.defaultBlockState()
                                    .setValue(TYPE, state.getValue(TYPE))
                                    .setValue(WATERLOGGED, state.getValue(WATERLOGGED)));
                        }
                        return;
                    }
                    if (level.getMaxLocalRawBrightness(pos.above()) >= 9) {
                        for (int i = 0; i < 4; ++i) {
                            BlockPos targetPos = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
                            BlockState targetState = level.getBlockState(targetPos);
                            Block dirtSlab = dirtSlabSupplier.get();
                            if (dirtSlab != null && targetState.is(dirtSlab) && canPropagate(state, level, targetPos)) {
                                level.setBlockAndUpdate(targetPos, this.defaultBlockState()
                                        .setValue(TYPE, targetState.getValue(TYPE))
                                        .setValue(WATERLOGGED, targetState.getValue(WATERLOGGED))
                                        .setValue(SNOWY, isSnowySetting(level, targetPos)));
                            } else if (targetState.is(Blocks.DIRT) && canPropagate(Blocks.GRASS_BLOCK.defaultBlockState(), level, targetPos)) {
                                level.setBlockAndUpdate(targetPos, Blocks.GRASS_BLOCK.defaultBlockState());
                            }
                        }
                    }
                }

                private boolean canBeGrass(BlockState state, LevelReader level, BlockPos pos) {
                    BlockPos abovePos = pos.above();
                    BlockState aboveState = level.getBlockState(abovePos);
                    if (aboveState.is(Blocks.SNOW) && aboveState.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) == 1) {
                        return true;
                    }
                    if (aboveState.getFluidState().isFull()) {
                        return false;
                    }
                    int dampening = net.minecraft.world.level.lighting.LightEngine.getLightDampeningInto(
                            state,
                            aboveState,
                            Direction.UP,
                            aboveState.getLightDampening()
                    );
                    return dampening < 15;
                }

                private boolean canPropagate(BlockState state, LevelReader level, BlockPos pos) {
                    BlockPos abovePos = pos.above();
                    return canBeGrass(state, level, pos) && !level.getFluidState(abovePos).is(net.minecraft.tags.FluidTags.WATER);
                }

                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    if (stack.getItem() instanceof net.minecraft.world.item.BoneMealItem && player.mayBuild()) {
                        if (isValidBonemealTarget(level, pos, state)) {
                            if (level instanceof ServerLevel serverLevel) {
                                if (isBonemealSuccess(level, serverLevel.getRandom(), pos, state)) {
                                    performBonemeal(serverLevel, serverLevel.getRandom(), pos, state);
                                    if (!player.getAbilities().instabuild) {
                                        stack.shrink(1);
                                    }
                                    level.levelEvent(2005, pos, 0);
                                }
                            }
                            level.playSound(player, pos, net.minecraft.sounds.SoundEvents.BONE_MEAL_USE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
                            return InteractionResult.SUCCESS;
                        }
                    }
                    return super.useItemOn(stack, state, level, pos, player, hand, hit);
                }

                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return level.getBlockState(pos.above()).isAir();
                }

                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    BlockPos abovePos = pos.above();
                    Supplier<Block> snowyShortGrassSupplier = resolveBlockSupplier("snowy_short_grass");
                    BlockState foliage = Blocks.SHORT_GRASS.defaultBlockState();
                    if (random.nextInt(8) == 0 && snowyShortGrassSupplier != null && snowyShortGrassSupplier.get() != null) {
                        foliage = snowyShortGrassSupplier.get().defaultBlockState();
                    }
                    if (foliage.canSurvive(level, abovePos)) {
                        level.setBlock(abovePos, foliage, 3);
                    }
                }
            }
            return new NativeGrassSlabBlock(props);
        } else if (def.isHayBaleSlab()) {
            return new HayBaleSlabBlock(props) {
                @Override
                public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
                    entity.causeFallDamage(fallDistance, 0.2F, level.damageSources().fall());
                }
            };
        } else if (def.isLogSlab()) {
            return new LogSlabBlock(getBaseBlock(def), props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    InteractionResult res = onInteract(level, pos, state, player, hand, hit);
                    return res != InteractionResult.PASS ? res : super.useItemOn(stack, state, level, pos, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
            };
        } else if (def.isSlab()) {
            // 26.x caches useShapeForLightOcclusion in the BlockState constructor, before ModSlabBlock's baseBlock field is set,
            // so the shared glass check cannot see it there; decide from the definition instead.
            boolean glassSlab = com.kingodogo.buildscape.platform.Services.PLATFORM.isGlassBlock(getBaseBlock(def))
                    && getBaseBlock(def) != net.minecraft.world.level.block.Blocks.TINTED_GLASS;
            return new ModSlabBlock(getBaseBlock(def), props) {
                @Override public boolean useShapeForLightOcclusion(BlockState state) { return !glassSlab && super.useShapeForLightOcclusion(state); }
                @Override protected int getLightDampening(BlockState state) { return isTintedBase() ? 15 : super.getLightDampening(state); }
                @Override protected boolean propagatesSkylightDown(BlockState state) { return !isTintedBase() && (isRegularGlassLike() || super.propagatesSkylightDown(state)); }
            };
        } else if (def.isMudSlab()) {
            return new MudSlabBlock(props);
        } else if (def.isMud()) {
            return new MudBlock(props);
        } else if (def.isShapedOverlay()) {
            String id = def.getId(); String parentId = id.endsWith("_shaped") ? id.substring(0, id.length() - "_shaped".length()) : id;
            return new ShapedOverlayBlock(props, parentId) {
                @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    return onUpdateShape(state, direction, neighborState, level, pos, neighborPos);
                }
                @Override protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) { return type == net.minecraft.world.level.pathfinder.PathComputationType.LAND; }
            };
        } else if (def.isMossOverlay()) {
            return new MossOverlayBlock(props) {
                @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    return onUpdateShape(state, direction, neighborState, level, pos, neighborPos);
                }
                @Override protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) { return type == net.minecraft.world.level.pathfinder.PathComputationType.LAND; }
            };
        } else if (def.isSnowOverlay()) {
            return new SnowOverlayBlock(props) {
                @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    return onUpdateShape(state, direction, neighborState, level, pos, neighborPos);
                }
                @Override protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) { return type == net.minecraft.world.level.pathfinder.PathComputationType.LAND; }
            };
        } else if (def.isWall()) {
            return new ModWallBlock(props);
        } else if (def.isFalling()) {
            return new FallingSandBlock(props) {
                @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) { onNeighborUpdate(level, pos, state, block, pos, isMoving); }
                @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { onScheduledTick(state, level, pos); }
            };
        } else if (def.isCopperDoor()) {
            return new DoorBlock(BlockSetType.COPPER, props) {
                @Override protected SoundType getSoundType(BlockState state) { return def.getId().startsWith("flaming_steel") ? SoundType.NETHERITE_BLOCK : SoundType.COPPER; }
            };
        } else if (def.isDoor()) {
            return new DoorBlock(BlockSetType.OAK, props) {};
        } else if (def.isCopperTrapdoor()) {
            return new TrapDoorBlock(BlockSetType.COPPER, props) {
                @Override protected SoundType getSoundType(BlockState state) { return def.getId().startsWith("flaming_steel") ? SoundType.NETHERITE_BLOCK : SoundType.COPPER; }
            };
        } else if (def.isTrapdoor()) {
            return new TrapDoorBlock(BlockSetType.OAK, props) {};
        } else if (def.isButton()) {
            // Reference ModButtonBlock extends StoneButtonBlock: stone set (arrows cannot press) and 20 ticks pressed.
            if (def.getBlockType().equals("ModButtonBlock")) {
                return new ButtonBlock(BlockSetType.STONE, 20, props) {
                    @Override protected SoundType getSoundType(BlockState state) { return referenceControlSound(def); }
                };
            }
            return new ButtonBlock(BlockSetType.OAK, 30, props) {
                @Override protected SoundType getSoundType(BlockState state) { return referenceControlSound(def); }
            };
        } else if (def.isWeightedPressurePlate()) {
            // 1.18.2 ModPressurePlateBlock: a weighted plate (max weight 150) with the 'power' property.
            return new net.minecraft.world.level.block.WeightedPressurePlateBlock(150, BlockSetType.OAK, props) {
                @Override protected SoundType getSoundType(BlockState state) { return def.getId().contains("flaming_steel") ? SoundType.NETHERITE_BLOCK : SoundType.COPPER; }
            };
        } else if (def.isRedstoneLamp()) {
            return new net.minecraft.world.level.block.RedstoneLampBlock(props.lightLevel(
                    state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 15 : 0));
        } else if (def.isLightningRod()) {
            return new net.minecraft.world.level.block.LightningRodBlock(props);
        } else if (def.isPressurePlate()) {
            return new PressurePlateBlock(BlockSetType.OAK, props) {
                @Override protected SoundType getSoundType(BlockState state) { return referenceControlSound(def); }
            };
        } else if (def.isMushroomShelves()) {
            return new MushroomShelvesBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(MushroomShelvesBlock.WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override protected boolean propagatesSkylightDown(BlockState state) { return true; }
                @Override protected int getLightDampening(BlockState state) { return 0; }
            };
        } else if (def.isShelf()) {
            return new ShelfBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(ShelfBlock.WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) {
                    onNeighborUpdate(level, pos, state, block, pos, isMoving);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    onBlockRemoved(level, pos, state);
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                    updateNeighborsAfterPoweringDown(level, pos, state);
                }
                @Override
                protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
                    return getAnalogOutput(state, level, pos);
                }
                @Override
                protected MapCodec<? extends BaseEntityBlock> codec() {
                    return codecForDefinition(def, BaseEntityBlock.class);
                }
            };
        } else if (def.isWorkbench()) {
            return new BuildersWorkbenchBlock(props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    onBlockRemoved(level, pos, state);
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
                @Override
                protected MapCodec<? extends BaseEntityBlock> codec() {
                    return codecForDefinition(def, BaseEntityBlock.class);
                }
            };
        } else if (def.isClassicCreeperJar()) {
            return new ClassicCreeperJarBlock(props) {
                @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { onScheduledTick(level, pos); }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected MapCodec<? extends BaseEntityBlock> codec() {
                    return codecForDefinition(def, BaseEntityBlock.class);
                }
            };
        } else if (def.isLightBulb()) {
            return new LightBulbBlock(props, def.isInvertedLightBulb()) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) {
                    onNeighborUpdate(level, pos, state, block, pos, isMoving);
                }
            };
        } else if (def.isGlassJar()) {
            return new GlassJarBlock(props) {
                @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { onScheduledTick(level, pos); }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected MapCodec<? extends BaseEntityBlock> codec() {
                    return codecForDefinition(def, BaseEntityBlock.class);
                }
            };
        } else if (def.isSmokeVent()) {
            return new SmokeVentBlock(props) {
                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    onAnimateTick(state, level, pos);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    return onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) {
                    onNeighborUpdate(level, pos, state, block, pos, isMoving);
                }
                @Override
                public boolean hasAnalogOutputSignal(BlockState state) {
                    return true;
                }
                @Override
                protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
                    return getAnalogOutput(state, level, pos);
                }
                @Override
                protected MapCodec<? extends BaseEntityBlock> codec() {
                    return codecForDefinition(def, BaseEntityBlock.class);
                }
            };
        } else if (def.isMuff()) {
            return new MuffBlock(props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) {
                    onNeighborUpdate(level, pos, state, block, pos, isMoving);
                }
                @Override
                protected MapCodec<? extends BaseEntityBlock> codec() {
                    return codecForDefinition(def, BaseEntityBlock.class);
                }
            };
        } else if (def.isFenceGate()) {
            return new FenceGateBlock(WoodType.OAK, props) {
                @Override protected SoundType getSoundType(BlockState state) { return referenceControlSound(def); }
            };
        } else if (def.isFence()) {
            return new FenceBlock(props);
        } else if (def.isIronBars()) {
            return new ModIronBarsBlock(props);
        } else if (def.isLadder()) {
            return new ModLadderBlock(props);
        } else if (def.isLantern()) {
            return new LanternBlock(props);
        } else if (def.isLeafHedge()) {
            return new LeafHedgeBlock(props) {
                @Override
                protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean isMoving) {
                    onEntityInside(state, level, pos, entity);
                    super.entityInside(state, level, pos, entity, applier, isMoving);
                }
            };
        } else if (def.isMangroveLeaves()) {
            class NativeMangroveLeavesBlock extends LeavesBlock implements BonemealableBlock {
                public NativeMangroveLeavesBlock(BlockBehaviour.Properties properties) {
                    super(0.01f, properties);
                }
                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return MangroveLeavesBlock.canGrowPropagule(level, pos);
                }
                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }
                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    MangroveLeavesBlock.growPropagule(level, pos);
                }
                @Override
                public MapCodec<? extends LeavesBlock> codec() {
                    return codecForDefinition(def, LeavesBlock.class);
                }
                @Override
                protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
                    // The 1.18.2 reference leaves do not emit falling-leaf particles.
                }
            }
            return new NativeMangroveLeavesBlock(props);
        } else if (def.isMangrovePropagule()) {
            class NativeMangrovePropaguleBlock extends MangrovePropaguleBlock implements BonemealableBlock {
                public NativeMangrovePropaguleBlock(BlockBehaviour.Properties properties) {
                    super(properties.noCollision().instabreak().sound(SoundType.GRASS).randomTicks());
                }
                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return canBonemeal(level, pos, state);
                }
                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }
                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    if (state.getValue(HANGING)) performBonemealEffect(level, pos, state);
                    else WorldGenFactory.advanceMangrove(level, pos, state, random, true);
                }
                @Override
                protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    if (!state.getValue(HANGING)
                            && !level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(pos).inflate(32)).isEmpty()
                            && random.nextInt(7) == 0) {
                        WorldGenFactory.advanceMangrove(level, pos, state, random, false);
                    }
                }
                @Override
                @SuppressWarnings("unchecked")
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            }
            return new NativeMangrovePropaguleBlock(props);
        } else if (def.isMangroveRoots()) {
            return new MangroveRootsBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected boolean propagatesSkylightDown(BlockState state) {
                    return true;
                }
            };
        } else if (def.isLeaves()) {
            return new LeavesBlock(0.01f, props) {
                @Override
                public MapCodec<? extends LeavesBlock> codec() {
                    return codecForDefinition(def, LeavesBlock.class);
                }
                @Override
                protected void spawnFallingLeavesParticle(Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
                    // The 1.18.2 reference leaves do not emit falling-leaf particles.
                }
            };
        } else if (def.isSnowyLeaves()) {
            return new LeavesBlock(0.01f, props) {
                @Override
                public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
                    return net.minecraft.world.phys.shapes.Shapes.empty();
                }
                @Override
                public boolean useShapeForLightOcclusion(BlockState state) {
                    return false;
                }
                @Override
                public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
                    return 1.0F;
                }
                @Override
                protected boolean propagatesSkylightDown(BlockState state) {
                    return true;
                }
                @Override
                public MapCodec<? extends LeavesBlock> codec() {
                    return codecForDefinition(def, LeavesBlock.class);
                }
                @Override
                protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
                    // The 1.18.2 reference leaves do not emit falling-leaf particles.
                }
            };
        } else if (def.isColoredMossLayers()) {
            Supplier<Block> fullBlock = resolveBlockSupplier(def.getId().replace("_layers", "_block"));
            class NativeColoredMossLayersBlock extends ColoredMossLayersBlock {
                public NativeColoredMossLayersBlock(BlockBehaviour.Properties properties) {
                    super(properties, fullBlock);
                }

                @Override
                protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    onRandomTick(state, level, pos);
                    super.randomTick(state, level, pos, random);
                }

                @Override
                public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
                    onPlayerWillDestroy(level, pos, state, player);
                    return super.playerWillDestroy(level, pos, state, player);
                }

                @Override
                protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
                    return isCommonPathfindable(state, type);
                }
            }
            return new NativeColoredMossLayersBlock(props);
        } else if (def.isMossLayers()) {
            class NativeMossLayersBlock extends MossLayersBlock {
                public NativeMossLayersBlock(BlockBehaviour.Properties properties) {
                    super(properties);
                }

                @Override
                protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    onRandomTick(state, level, pos);
                    super.randomTick(state, level, pos, random);
                }

                @Override
                public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
                    onPlayerWillDestroy(level, pos, state, player);
                    return super.playerWillDestroy(level, pos, state, player);
                }

                @Override
                protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
                    return isCommonPathfindable(state, type);
                }
            }
            return new NativeMossLayersBlock(props);
        } else if (def.isWoolLayers()) {
            String color = def.getId().replace("_carpet_layers", "").replace("_layered_wool_layers", "");
            Supplier<Item> carpetSupplier = def.getId().contains("layered_wool")
                    ? resolveItemSupplier(color + "_layered_wool_carpet")
                    : resolveItemSupplier("minecraft:" + color + "_carpet");
            return new WoolLayersBlock(props, color, carpetSupplier) {
                @Override
                protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
                    return isCommonPathfindable(state, type);
                }
                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    return getReferenceDrops(state);
                }
                @Override
                public MapCodec<net.minecraft.world.level.block.SnowLayerBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.SnowLayerBlock.class);
                }
            };
        } else if (def.isLeafLayers()) {
            return new LeafLayersBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
                    return isCommonPathfindable(state, type);
                }
                @Override
                protected boolean propagatesSkylightDown(BlockState state) {
                    return true;
                }
            };
        } else if (def.isLeafLitter()) {
            class NativeLeafLitterBlock extends LeafLitterBlock implements BonemealableBlock {
                public NativeLeafLitterBlock(BlockBehaviour.Properties properties) {
                    super(properties);
                }

                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    InteractionResult res = onInteract(level, pos, state, player, hand, hit);
                    return res != InteractionResult.PASS ? res : super.useItemOn(stack, state, level, pos, player, hand, hit);
                }

                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }

                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    performBonemealEffect(level, pos, state);
                }

                @Override
                @SuppressWarnings("unchecked")
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            }
            return new NativeLeafLitterBlock(props);
        } else if (def.isLayer()) {
            return new ModLayerBlock(props);
        } else if (def.isAshenKingPillar()) {
            return new AshenKingPillarBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(PillarBlock.WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
                    }
                    // The setblock command calls updateShape on the candidate state before it is placed; only reconcile a placed pillar.
                    if ((direction == Direction.UP || direction == Direction.DOWN) && level instanceof Level realLevel && !realLevel.isClientSide() && level.getBlockState(pos).is(state.getBlock())) {
                        reconcileStackDisplays(realLevel, pos);
                    }
                    return onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    onBlockRemoved(level, pos, state);
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
                @Override
                public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
                    ItemStack stack = super.getCloneItemStack(level, pos, state, includeData);
                    if (includeData && level.getBlockEntity(pos) instanceof PillarBlockEntity pillarBE) {
                        Services.PLATFORM.updateCustomData(stack, tag -> {
                            if (pillarBE.hasDisplayItem()) {
                                CommonId id = Services.PLATFORM.getItemId(pillarBE.getDisplayedItem().getItem());
                                if (id != null) {
                                    tag.putString("ITEM", id.toString());
                                }
                            }
                            String pattern = pillarBE.getParticlePattern();
                            if (pattern != null && !pattern.isEmpty()) {
                                tag.putString("PATTERN", pattern);
                            }
                        });
                    }
                    return stack;
                }
            };
        } else if (def.isPillar()) {
            return new PillarBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(PillarBlock.WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
                    }
                    // The setblock command calls updateShape on the candidate state before it is placed; only reconcile a placed pillar.
                    if ((direction == Direction.UP || direction == Direction.DOWN) && level instanceof Level realLevel && !realLevel.isClientSide() && level.getBlockState(pos).is(state.getBlock())) {
                        reconcileStackDisplays(realLevel, pos);
                    }
                    return onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean isMoving) {
                    // 26.2 passes no neighbour position here (the orientation is null outside the redstone
                    // experiment), so the vertical-only reconcile of the reference runs from updateShape above.
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    // LevelChunkMixin runs cleanup before the old block entity is detached.
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
                @Override
                protected int getLightDampening(BlockState state) {
                    return 0;
                }
                @Override
                protected boolean propagatesSkylightDown(BlockState state) {
                    return true;
                }
                @Override
                public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
                    ItemStack stack = super.getCloneItemStack(level, pos, state, includeData);
                    if (includeData && level.getBlockEntity(pos) instanceof PillarBlockEntity pillarBE) {
                        Services.PLATFORM.updateCustomData(stack, tag -> {
                            if (pillarBE.hasDisplayItem()) {
                                CommonId id = Services.PLATFORM.getItemId(pillarBE.getDisplayedItem().getItem());
                                if (id != null) {
                                    tag.putString("ITEM", id.toString());
                                }
                            }
                            String pattern = pillarBE.getParticlePattern();
                            if (pattern != null && !pattern.isEmpty()) {
                                tag.putString("PATTERN", pattern);
                            }
                        });
                    }
                    return stack;
                }
            };
        } else if (def.isHollowLog()) {
            return new HollowLogBlock(props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (!level.isClientSide() && level instanceof Level lvl) {
                        com.kingodogo.buildscape.pipe.transport.HollowPipeTransportManager.onNeighborChanged(lvl, pos, state, adjacentPos);
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) {
                    super.neighborChanged(state, level, pos, block, orientation, isMoving);
                    // 26.x passes an orientation instead of the changed position, so check every side (main passes the real fromPos).
                    for (Direction side : Direction.values()) {
                        onNeighborUpdate(level, pos, state, block, pos.relative(side), isMoving);
                    }
                }
                @Override
                public boolean canPlaceLiquid(@Nullable LivingEntity entity, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
                    return canPlaceLiquid(level, pos, state, fluid);
                }
                @Override
                public ItemStack pickupBlock(@Nullable LivingEntity entity, LevelAccessor level, BlockPos pos, BlockState state) {
                    return pickupBlock(level, pos, state);
                }
            };
        } else if (def.isHollowPipe()) {
            return new HollowPipeBlock(props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
                    }
                    if (state.getValue(LAVA_LOGGED)) {
                        tickAccess.scheduleTick(pos, Fluids.LAVA, Fluids.LAVA.getTickDelay(level));
                    }
                    if (state.getValue(WATER_LEVEL) > 0) {
                        tickAccess.scheduleTick(pos, this, Fluids.WATER.getTickDelay(level));
                    }
                    BlockState updated = super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                    if (state.getValue(WATER_LEVEL) > 0 && updated.getValue(WATER_LEVEL) == 0) {
                        updated = updated.setValue(WATER_LEVEL, state.getValue(WATER_LEVEL));
                    }
                    updated = updateConnections(level, pos, updated);
                    if (!level.isClientSide() && level instanceof Level lvl) {
                        com.kingodogo.buildscape.pipe.transport.HollowPipeTransportManager.onNeighborChanged(lvl, pos, updated, adjacentPos);
                    }
                    return updated;
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) {
                    // 26.x passes an orientation instead of the changed position, so check every side (main passes the real fromPos).
                    for (Direction side : Direction.values()) {
                        onNeighborUpdate(level, pos, state, block, pos.relative(side), isMoving);
                    }
                }
                @Override
                protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    super.tick(state, level, pos, random);
                    onBlockTick(level, pos, state);
                }
                @Override
                public boolean canPlaceLiquid(@Nullable LivingEntity entity, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
                    return canPlaceLiquid(level, pos, state, fluid);
                }
                @Override
                public ItemStack pickupBlock(@Nullable LivingEntity entity, LevelAccessor level, BlockPos pos, BlockState state) {
                    return pickupBlock(level, pos, state);
                }
                @Override
                protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean isMoving) {
                    onEntityInside(level, pos, state, entity);
                }
                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    onAnimateTick(level, pos, state);
                }
            };
        } else if (def.isPipe()) {
            return new PipeBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    return onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) {
                    onNeighborUpdate(level, pos, state, block, pos, isMoving);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    onBlockRemoved(level, pos, state);
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
            };
        } else if (def.isRoseVines()) {
            return new RoseVinesBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    return state;
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    onRandomTick(state, level, pos);
                }
                public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, net.minecraft.world.entity.LivingEntity entity) {
                    return canClimb(level, pos);
                }
            };
        } else if (def.isFroglight()) {
            return new FroglightBlock(props);
        } else if (def.isRotatedPillar() || def.isLog() || def.isWood() || def.isCautionBlock() || def.isBambooBlock()) {
            return new RotatedPillarBlock(props);
        } else if (def.isTrappedDecoratedPot()) {
            props.strength(0.0F).sound(com.kingodogo.buildscape.sound.ModSounds.DECORATED_POT_SOUNDS()).noOcclusion();
            return new TrappedDecoratedPotBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
                    return getAnalogOutput(state, level, pos);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    dropStoredContents(level, pos);
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
                @Override
                public java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    net.minecraft.world.item.ItemInstance tool = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL);
                    return getReferenceDrops(tool instanceof ItemStack stack && !stack.isEmpty() && stack.is(net.minecraft.tags.ItemTags.BREAKS_DECORATED_POTS));
                }
            };
        } else if (def.isDecoratedPot()) {
            props.strength(0.0F).sound(com.kingodogo.buildscape.sound.ModSounds.DECORATED_POT_SOUNDS()).noOcclusion();
            return new DecoratedPotBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
                    return getAnalogOutput(state, level, pos);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    dropStoredContents(level, pos);
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
                @Override
                public java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    net.minecraft.world.item.ItemInstance tool = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL);
                    return getReferenceDrops(tool instanceof ItemStack stack && !stack.isEmpty() && stack.is(net.minecraft.tags.ItemTags.BREAKS_DECORATED_POTS));
                }
            };
        } else if (def.isFestiveStocking()) {
            return new FestiveStockingBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, net.minecraft.world.level.ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    BlockState lost = stockingStateWithoutSupport(state, direction, level, pos);
                    return lost != null ? lost : super.updateShape(state, level, tickAccess, pos, direction, neighborPos, neighborState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
                    return getAnalogOutput(state, level, pos);
                }
            };
        } else if (def.isCascadeNoMist()) {
            return new CascadeBlockNoMist(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    InteractionResult result = onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                    return result != InteractionResult.PASS ? result : super.useWithoutItem(state, level, pos, player, hit);
                }
            };
        } else if (def.isCascade()) {
            return new CascadeBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
            };
        } else if (def.isGlazedGlass()) {
            return new GlazedGlassBlock(props) {
                @Override
                protected boolean propagatesSkylightDown(BlockState state) {
                    return true;
                }
                @Override
                protected boolean useShapeForLightOcclusion(BlockState state) {
                    return false;
                }
                @Override
                public MapCodec<? extends HalfTransparentBlock> codec() {
                    return codecForDefinition(def, HalfTransparentBlock.class);
                }
            };
        } else if (def.isIcicleCauldron()) {
            return new IcicleCauldronBlock(props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    onBlockRemoved(level, pos, state);
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
                @Override
                protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
                    return getAnalogOutput(state, level, pos);
                }
                @Override
                public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
                    return new ItemStack(Items.CAULDRON);
                }
            };
        } else if (def.isIcicleBlock()) {
            props.friction(0.989F);
            return new IcicleBlock(props) {
                @Override
                protected boolean propagatesSkylightDown(BlockState state) {
                    return true;
                }
            };
        } else if (def.isPackedIcicleBlock()) {
            props.friction(0.989F);
            return new PackedIcicleBlock(props) {
                @Override
                protected boolean propagatesSkylightDown(BlockState state) {
                    return true;
                }
            };
        } else if (def.isBoneDice()) {
            return new BoneDiceBlock(props) {
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
                    return getAnalogOutput(state, level, pos);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    onBlockRemoved(level, pos, state);
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
            };
        } else if (def.isStar()) {
            props.lightLevel(state -> state.getValue(StarBlock.LIT) ? 15 : 0);
            return new StarBlock(props) {
                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    if (direction == Direction.DOWN) {
                        state = state.setValue(ON_FARMLAND, state.getValue(VERTICAL_DIRECTION) == Direction.UP && shouldSink(level, pos));
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean isMoving) {
                    onEntityInside(level, pos, state, entity);
                    super.entityInside(state, level, pos, entity, applier, isMoving);
                }
                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    return getReferenceDrops(state);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    InteractionResult res = onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                    if (res != InteractionResult.PASS) {
                        return res;
                    }
                    return super.useWithoutItem(state, level, pos, player, hit);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
            };
        } else if (def.isCushion()) {
            return new CushionBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
                    if (entity.isSuppressingBounce()) {
                        super.fallOn(level, state, pos, entity, (float) fallDistance);
                    } else {
                        entity.causeFallDamage((float) fallDistance, 0.0F, level.damageSources().fall());
                    }
                }
                @Override
                public float getBounceRestitution() {
                    return 0.6F;
                }
            };
        } else if (def.isBigBook()) {
            return new BigBookBlock(props) {
                @Override
                protected net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(BlockState state) {
                    return net.minecraft.world.phys.shapes.Shapes.empty();
                }

                @Override
                public MapCodec<? extends HorizontalDirectionalBlock> codec() {
                    return codecForDefinition(def, HorizontalDirectionalBlock.class);
                }
            };
        } else if (def.isStackedCake()) {
            return new StackedCakeBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    return onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                }
                @Override
                protected int getLightDampening(BlockState state) { return 0; }
                @Override
                protected boolean propagatesSkylightDown(BlockState state) { return true; }
                @Override
                public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1.0F; }
                @Override
                public boolean useShapeForLightOcclusion(BlockState state) { return false; }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
                    return new ItemStack(Items.CAKE);
                }
                @Override
                public boolean hasAnalogOutputSignal(BlockState state) { return true; }
                @Override
                protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
                    return getAnalogOutput(state, level, pos);
                }
                @Override
                protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
                    return false;
                }
                @Override
                public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
                    onPlayerDestroy(level, pos, state, player);
                    return super.playerWillDestroy(level, pos, state, player);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
                    if (!level.getBlockState(pos).is(this)) {
                        onBlockRemoved(level, pos, state);
                    }
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
            };
        } else if (def.isStackedCandleCake()) {
            props.lightLevel(state -> state.getValue(StackedCandleCakeBlock.LIT) ? StackedCandleCakeBlock.LIGHT_LEVEL : 0);
            return new StackedCandleCakeBlock(StackedCandleCakeBlock.candleIdFromBlockId(def.getId()), props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    return onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                }
                @Override
                protected int getLightDampening(BlockState state) { return 0; }
                @Override
                protected boolean propagatesSkylightDown(BlockState state) { return true; }
                @Override
                public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1.0F; }
                @Override
                public boolean useShapeForLightOcclusion(BlockState state) { return false; }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
                    return new ItemStack(Items.CAKE);
                }
                @Override
                public boolean hasAnalogOutputSignal(BlockState state) { return true; }
                @Override
                protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
                    return getAnalogOutput(state, level, pos);
                }
                @Override
                protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
                    return false;
                }
                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    onAnimateTick(state, level, pos, random::nextFloat);
                }
                @Override
                public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, net.minecraft.world.entity.projectile.Projectile projectile) {
                    onProjectileLighting(level, state, hit, projectile);
                    super.onProjectileHit(level, state, hit, projectile);
                }
            };
        } else if (def.isBigCandle()) {
            props.lightLevel(state -> state.getValue(BigCandleBlock.LIT) ? BigCandleBlock.LIGHT_LEVEL : 0);
            return new BigCandleBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected int getLightDampening(BlockState state) {
                    return 0;
                }
                @Override
                protected boolean propagatesSkylightDown(BlockState state) {
                    return true;
                }
                @Override
                protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
                    return 1.0F;
                }
                @Override
                protected boolean useShapeForLightOcclusion(BlockState state) {
                    return false;
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                protected boolean isRandomlyTicking(BlockState state) {
                    return state.getValue(LIT);
                }
                @Override
                protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    onRandomTick(state, level, pos, random::nextInt, random::nextFloat);
                }
                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    onAnimateTick(state, level, pos, random::nextDouble, random::nextFloat, random::nextInt);
                }
            };
        } else if (def.isSoftFabric()) {
            return new SoftFabricBlock(props);
        } else if (def.isSpool()) {
            return new SpoolBlock(props);
        } else if (def.isSteelBolt()) {
            return new SteelBoltBlock(props) {
                @Override
                public MapCodec<? extends Block> codec() {
                    return codecForDefinition(def, Block.class);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    if (direction.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos)) {
                        return Blocks.AIR.defaultBlockState();
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    return getReferenceDrops(state);
                }
            };
        } else if (def.isFestiveLamp()) {
            props.lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 15 : 0);
            return new FestiveLampBlock(props);
        } else if (def.isBigOrnament()) {
            boolean tinted = def.isBigTintedOrnament();
            props.lightLevel(state -> state.getValue(BigOrnamentBlock.LIT) ? (tinted ? 4 : 15) : 0);
            if (tinted) props.dynamicShape();
            return new BigOrnamentBlock(props, tinted) {
                @Override protected int getLightDampening(BlockState state) { return isTinted() ? 0 : super.getLightDampening(state); }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
            };
        } else if (def.isOrnament()) {
            boolean tinted = def.isTintedOrnament();
            props.lightLevel(state -> state.getValue(OrnamentBlock.LIT) ? (tinted ? 4 : 15) : 0);
            if (tinted) props.dynamicShape();
            return new OrnamentBlock(props, tinted) {
                @Override protected int getLightDampening(BlockState state) { return isTinted() ? 0 : super.getLightDampening(state); }
                @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) { if (state.getValue(WATERLOGGED)) tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level)); if (!canSurvive(state, level, pos)) tickAccess.scheduleTick(pos, this, 1); return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random); }
                @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { if (!state.canSurvive(level, pos)) level.destroyBlock(pos, true); }
                @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) { return onInteract(level, pos, state, player, hand, hit); }
                @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) { return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit); }
            };
        } else if (def.isStringLight()) {
            props.lightLevel(state -> state.getValue(StringLightBlock.LIT) ? 15 : def.getProperties().getLightLevel());
            return new StringLightBlock(props) {
                @Override
                public java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    java.util.List<ItemStack> drops = super.getDrops(state, builder);
                    if (state.getValue(SHAPE) != com.kingodogo.buildscape.block.StringLightShape.DEFAULT && !drops.isEmpty()) {
                        java.util.List<ItemStack> updated = new java.util.ArrayList<>(drops.size());
                        for (ItemStack drop : drops) {
                            if (drop.is(this.asItem())) {
                                ItemStack shaped = Services.PLATFORM.createStringLightDropStack(state);
                                shaped.setCount(drop.getCount());
                                updated.add(shaped);
                            } else {
                                updated.add(drop);
                            }
                        }
                        return updated;
                    }
                    return drops;
                }
                @Override
                public MapCodec<? extends Block> codec() {
                    return codecForDefinition(def, Block.class);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
            };
        } else if (def.isExperienceCauldron()) {
            return new LayeredCauldronBlock(Biome.Precipitation.NONE, CauldronInteractions.EMPTY, props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                        Player player, InteractionHand hand, BlockHitResult hit) {
                    return com.kingodogo.buildscape.adapter.fluid.ExperienceCauldronInteractions.use(
                            stack, state, level, pos, player, hand);
                }
                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    int levelVal = state.getValue(LEVEL);
                    if (levelVal > 0 && random.nextInt(25 - levelVal * 5) == 0) {
                        double fillHeight = 0.4375D + (double) levelVal * 0.1875D;
                        double x = (double) pos.getX() + 0.2D + random.nextDouble() * 0.6D;
                        double y = (double) pos.getY() + fillHeight;
                        double z = (double) pos.getZ() + 0.2D + random.nextDouble() * 0.6D;
                        if (ModParticles.XP_PARTICLE.isPresent()) {
                            level.addParticle(ModParticles.XP_PARTICLE.get(), x, y, z, 0.0D, 0.0D, 0.0D);
                        } else {
                            level.addParticle(ParticleTypes.HAPPY_VILLAGER, x, y, z, 0.0D, 0.0D, 0.0D);
                        }
                    }
                }
                @Override
                public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
                    return new ItemStack(Items.CAULDRON);
                }
            };
        } else if (def.isMulticolorGlowLights()) {
            props.lightLevel(state -> 15);
            props.instabreak();
            return new MulticolorGlowLightsBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess scheduledTicks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        scheduledTicks.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    return MulticolorGlowLightsBlock.updateMulticolorShape(state, direction, neighborState, level, neighborPos);
                }
            };
        } else if (def.isGlowLights()) {
            props.lightLevel(state -> 15);
            props.instabreak();
            return new GlowLightsBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess scheduledTicks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        scheduledTicks.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
                    }
                    return GlowLightsBlock.updateGlowLightShape(state, direction, neighborState, level, neighborPos);
                }
            };
        } else if (def.isFrostRose()) {
            return new FrostRoseBlock(props) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    BlockState adjusted = onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                    if (!canSurvive(adjusted, level, pos)) tickAccess.scheduleTick(pos, this, 1);
                    return super.updateShape(adjusted, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean isMoving) {
                    onEntityInside(level, pos, state, entity);
                }
                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return false;
                }
                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return false;
                }
                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                }
                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    onAnimateTick(state, level, pos, random::nextDouble, random::nextInt);
                }
                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            };
        } else if (def.isStrawBed()) {
            return new StrawBedBlock(props) {
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    InteractionResult res = onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                    if (res != InteractionResult.PASS) {
                        return res;
                    }
                    try {
                        return super.useWithoutItem(state, level, pos, player, hit);
                    } catch (Exception e) {
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn(
                                "Straw bed interaction failed at {}", pos, e);
                        return InteractionResult.PASS;
                    }
                }
            };
        } else if (def.isHangingMoss()) {
            props.randomTicks();
            class NativeHangingMossBlock extends HangingMossBlock implements BonemealableBlock {
                public NativeHangingMossBlock(BlockBehaviour.Properties properties) {
                    super(properties);
                }

                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess scheduledTicks, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (direction == Direction.UP && !state.canSurvive(level, pos)) {
                        return Blocks.AIR.defaultBlockState();
                    }
                    if (direction == Direction.DOWN) {
                        return state.setValue(TIP, !adjacentState.is(this));
                    }
                    return super.updateShape(state, level, scheduledTicks, pos, direction, adjacentPos, adjacentState, random);
                }

                @Override
                public boolean isRandomlyTicking(BlockState state) {
                    return state.getValue(TIP) && !state.getValue(SHEARED);
                }

                @Override
                protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    if (state.getValue(TIP) && !state.getValue(SHEARED)) {
                        if (random.nextInt(10) == 0) {
                            BlockPos growPos = pos.below();
                            BlockState growState = level.getBlockState(growPos);
                            if (growState.isAir() || growState.canBeReplaced()) {
                                level.setBlock(growPos, this.defaultBlockState().setValue(TIP, true).setValue(SHEARED, false), 3);
                                level.setBlock(pos, state.setValue(TIP, false), 3);
                            }
                        }
                    }
                }

                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    if (stack.getItem() instanceof net.minecraft.world.item.ShearsItem && player.mayBuild()) {
                        BlockPos tipPos = findTip(level, pos, this);
                        BlockState tipState = level.getBlockState(tipPos);
                        if (tipState.hasProperty(SHEARED) && !tipState.getValue(SHEARED)) {
                            if (!level.isClientSide()) {
                                level.setBlockAndUpdate(tipPos, tipState.setValue(SHEARED, true));
                                level.playSound(null, tipPos, net.minecraft.sounds.SoundEvents.GROWING_PLANT_CROP, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
                                net.minecraft.world.entity.EquipmentSlot slot = hand == InteractionHand.MAIN_HAND
                                        ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                                        : net.minecraft.world.entity.EquipmentSlot.OFFHAND;
                                stack.hurtAndBreak(1, player, slot);
                            }
                            return InteractionResult.SUCCESS;
                        }
                    }
                    return super.useItemOn(stack, state, level, pos, player, hand, hit);
                }

                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    BlockPos tipPos = findTip(level, pos, this);
                    BlockState tipState = level.getBlockState(tipPos);
                    if (tipState.hasProperty(SHEARED) && tipState.getValue(SHEARED)) {
                        return false;
                    }
                    BlockPos growPos = tipPos.below();
                    BlockState growState = level.getBlockState(growPos);
                    return growState.isAir() || growState.canBeReplaced();
                }

                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    BlockPos tipPos = findTip(level, pos, this);
                    BlockState tipState = level.getBlockState(tipPos);
                    return !(tipState.hasProperty(SHEARED) && tipState.getValue(SHEARED));
                }

                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    BlockPos tipPos = findTip(level, pos, this);
                    BlockState tipState = level.getBlockState(tipPos);
                    if (tipState.hasProperty(SHEARED) && tipState.getValue(SHEARED)) {
                        return;
                    }
                    BlockPos growPos = tipPos.below();
                    BlockState growState = level.getBlockState(growPos);
                    if (growState.isAir() || growState.canBeReplaced()) {
                        level.setBlock(growPos, this.defaultBlockState().setValue(TIP, true).setValue(SHEARED, false), 3);
                        level.setBlock(tipPos, tipState.setValue(TIP, false), 3);
                    }
                }
            }
            return new NativeHangingMossBlock(props);
        } else if (def.isClover()) {
            props.instabreak().sound(com.kingodogo.buildscape.sound.ModSounds.FLOWER_BED_SOUNDS());
            class NativeCloverBlock extends CloverBlock implements BonemealableBlock {
                public NativeCloverBlock(BlockBehaviour.Properties properties) {
                    super(properties);
                }

                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    InteractionResult result = onInteract(state, level, pos, player, hand);
                    return result != InteractionResult.PASS ? result : super.useItemOn(stack, state, level, pos, player, hand, hit);
                }

                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    BlockState adjusted = onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                    return super.updateShape(adjusted, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }

                @Override
                protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean isMoving) {
                    onEntityInside(level, pos, state, entity);
                }

                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    growClover(level, pos, state);
                }

                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            }
            return new NativeCloverBlock(props);
        } else if (def.isPetal()) {
            props.instabreak().sound(com.kingodogo.buildscape.sound.ModSounds.FLOWER_BED_SOUNDS());
            class NativePetalBlock extends PetalBlock implements BonemealableBlock {
                public NativePetalBlock(BlockBehaviour.Properties properties) {
                    super(properties);
                }

                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    InteractionResult result = onInteract(state, level, pos, player, hand);
                    return result != InteractionResult.PASS ? result : super.useItemOn(stack, state, level, pos, player, hand, hit);
                }

                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    BlockState adjusted = onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                    return super.updateShape(adjusted, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }

                @Override
                protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean isMoving) {
                    onEntityInside(level, pos, state, entity);
                }

                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    growPetal(level, pos, state);
                }

                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            }
            return new NativePetalBlock(props);
        } else if (def.isWildflowers()) {
            props.sound(SoundType.GRASS).noCollision();
            class NativeWildflowersBlock extends WildflowersBlock implements BonemealableBlock {
                public NativeWildflowersBlock(BlockBehaviour.Properties properties) {
                    super(properties);
                }

                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }

                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }

                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    growFlowers(level, pos, state);
                }

                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    return getReferenceDrops(state);
                }

                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            }
            return new NativeWildflowersBlock(props);
        } else if (def.isColoredMoss()) {
            Supplier<Block> carpet = resolveBlockSupplier(def.getId().replace("_block", "_carpet"));
            Supplier<Block> overlay = resolveBlockSupplier(def.getId().replace("_block", "_overlay"));
            Supplier<Block> layers = resolveBlockSupplier(def.getId().replace("_block", "_layers"));
            Supplier<Block> sapling = resolveBlockSupplier(def.getParentBlockId());
            class NativeColoredMossBlock extends ColoredMossBlock implements BonemealableBlock {
                public NativeColoredMossBlock(BlockBehaviour.Properties properties) {
                    super(properties, carpet, overlay, layers, sapling, null);
                }

                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    InteractionResult result = onInteract(state, level, pos, player, hand);
                    return result != InteractionResult.PASS ? result : super.useItemOn(stack, state, level, pos, player, hand, hit);
                }

                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    growMoss(level, pos, state, random::nextInt);
                }

                @Override
                public MapCodec<Block> codec() {
                    return codecForDefinition(def, Block.class);
                }
            }
            return new NativeColoredMossBlock(props);
        } else if (def.isColoredSporeBlossom()) {
            int colorRGB = getSporeBlossomColor(def.getId());
            class NativeColoredSporeBlossomBlock extends ColoredSporeBlossomBlock {
                public NativeColoredSporeBlossomBlock(BlockBehaviour.Properties properties) {
                    super(properties, colorRGB);
                }

                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    onAnimateTick(state, level, pos, random::nextDouble, random::nextInt);
                }

                @Override
                public MapCodec<SporeBlossomBlock> codec() {
                    return codecForDefinition(def, SporeBlossomBlock.class);
                }
            }
            return new NativeColoredSporeBlossomBlock(props);
        } else if (def.isCreakingHeart()) {
            Supplier<Block> resinClumpSupplier = resolveBlockSupplier("resin_clump");
            class NativeCreakingHeartBlock extends CreakingHeartBlock {
                public NativeCreakingHeartBlock(BlockBehaviour.Properties properties) {
                    super(properties, resinClumpSupplier);
                }

                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    InteractionResult result = onInteract(state, level, pos, player, InteractionHand.MAIN_HAND);
                    return result != InteractionResult.PASS ? result : super.useWithoutItem(state, level, pos, player, hit);
                }

                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    InteractionResult result = onInteract(state, level, pos, player, hand);
                    return result != InteractionResult.PASS ? result : super.useItemOn(stack, state, level, pos, player, hand, hit);
                }

                @Override
                protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    onScheduledTick(state, level, pos);
                }

                @Override
                public MapCodec<RotatedPillarBlock> codec() {
                    return codecForDefinition(def, RotatedPillarBlock.class);
                }
            }
            return new NativeCreakingHeartBlock(props);
        } else if (def.isMonetFlower()) {
            class NativeMonetFlowerBlock extends MonetFlowerBlock implements BonemealableBlock {
                public NativeMonetFlowerBlock(BlockBehaviour.Properties properties) {
                    super(properties);
                }
                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return true;
                }
                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }
                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    performBonemealAction(level, pos, this);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    BlockState adjusted = onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                    return super.updateShape(adjusted, level, tickAccess, pos, direction, adjacentPos, adjacentState, random);
                }
                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            }
            return new NativeMonetFlowerBlock(props);
        } else if (def.isSnowyBush()) {
            Supplier<Block> snowBricks = resolveBlockSupplier("snow_bricks");
            return new SnowyBushBlock(props, snowBricks) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    if (!state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
                    return onUpdateShape(state, direction, neighborState, level, pos, neighborPos);
                }
                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    net.minecraft.world.item.ItemInstance tool = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL);
                    return getReferenceDrops(tool instanceof ItemStack is ? is : ItemStack.EMPTY);
                }
                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            };
        } else if (def.isSnowyFern()) {
            Supplier<Block> snowBricks = resolveBlockSupplier("snow_bricks");
            Supplier<Block> snowyLargeFern = resolveBlockSupplier("snowy_large_fern");
            class NativeSnowyFernBlock extends SnowyFernBlock implements BonemealableBlock {
                public NativeSnowyFernBlock(BlockBehaviour.Properties properties) {
                    super(properties, snowBricks, snowyLargeFern);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    if (!state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
                    return onUpdateShape(state, direction, neighborState, level, pos, neighborPos);
                }
                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return isValidBonemeal(level, pos);
                }
                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }
                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    performBonemealGrowth(level, pos);
                }
                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    net.minecraft.world.item.ItemInstance tool = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL);
                    return getReferenceDrops(tool instanceof ItemStack is ? is : ItemStack.EMPTY);
                }
                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            }
            return new NativeSnowyFernBlock(props);
        } else if (def.isSnowyShortGrass()) {
            Supplier<Block> snowBricks = resolveBlockSupplier("snow_bricks");
            Supplier<Block> snowyTallGrass = resolveBlockSupplier("snowy_tall_grass");
            class NativeSnowyShortGrassBlock extends SnowyShortGrassBlock implements BonemealableBlock {
                public NativeSnowyShortGrassBlock(BlockBehaviour.Properties properties) {
                    super(properties, snowBricks, snowyTallGrass);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    if (direction == Direction.DOWN) {
                        return onUpdateShape(state, direction, neighborState, level, pos, neighborPos);
                    }
                    return super.updateShape(state, level, tickAccess, pos, direction, neighborPos, neighborState, random);
                }
                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return isValidBonemeal(level, pos);
                }
                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }
                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    performBonemealGrowth(level, pos);
                }
                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    net.minecraft.world.item.ItemInstance tool = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL);
                    return getReferenceDrops(tool instanceof ItemStack is ? is : ItemStack.EMPTY);
                }
                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            }
            return new NativeSnowyShortGrassBlock(props);
        } else if (def.isSnowyLargeFern()) {
            Supplier<Block> snowBricks = resolveBlockSupplier("snow_bricks");
            return new SnowyLargeFernBlock(props, snowBricks) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    BlockState updated = super.updateShape(state, level, tickAccess, pos, direction, neighborPos, neighborState, random);
                    if (updated.isAir()) return updated;
                    return onUpdateShape(updated, direction, neighborState, level, pos, neighborPos);
                }
                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    net.minecraft.world.item.ItemInstance tool = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL);
                    return getReferenceDrops(state, tool instanceof ItemStack is ? is : ItemStack.EMPTY);
                }
                @Override
                public MapCodec<? extends net.minecraft.world.level.block.DoublePlantBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.DoublePlantBlock.class);
                }
            };
        } else if (def.isSnowyTallGrass()) {
            Supplier<Block> snowBricks = resolveBlockSupplier("snow_bricks");
            return new SnowyTallGrassBlock(props, snowBricks) {
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
                    BlockState updated = super.updateShape(state, level, tickAccess, pos, direction, neighborPos, neighborState, random);
                    if (updated.isAir()) return updated;
                    return onUpdateShape(updated, direction, neighborState, level, pos, neighborPos);
                }
                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    net.minecraft.world.item.ItemInstance tool = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL);
                    return getReferenceDrops(state, tool instanceof ItemStack is ? is : ItemStack.EMPTY);
                }
                @Override
                public MapCodec<? extends net.minecraft.world.level.block.DoublePlantBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.DoublePlantBlock.class);
                }
            };
        } else if (def.isSnowyGrass()) {
            Supplier<Block> dirtSlab = resolveBlockSupplier("dirt_slab");
            Supplier<Block> snowyGrassSlab = resolveBlockSupplier("snowy_grass_block_slab");
            Supplier<Block> snowyShortGrass = resolveBlockSupplier("snowy_short_grass");
            Supplier<Block> snowyBush = resolveBlockSupplier("snowy_bush");
            Supplier<Block> snowyFern = resolveBlockSupplier("snowy_fern");
            Supplier<Block> snowyTallGrass = resolveBlockSupplier("snowy_tall_grass");
            Supplier<Block> snowyLargeFern = resolveBlockSupplier("snowy_large_fern");
            class NativeSnowyGrassBlock extends SnowyGrassBlock implements BonemealableBlock {
                public NativeSnowyGrassBlock(BlockBehaviour.Properties properties) {
                    super(properties, snowyShortGrass, snowyBush, snowyFern, snowyTallGrass, snowyLargeFern);
                }

                @Override
                protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    if (!canBeGrass(state, level, pos)) {
                        level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
                        return;
                    }
                    if (level.getMaxLocalRawBrightness(pos.above()) >= 9) {
                        BlockState snowyGrassState = this.defaultBlockState();
                        for (int i = 0; i < 4; ++i) {
                            BlockPos targetPos = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
                            BlockState targetState = level.getBlockState(targetPos);
                            Block dirtSlabBlock = dirtSlab != null ? dirtSlab.get() : null;
                            Block snowyGrassSlabBlock = snowyGrassSlab != null ? snowyGrassSlab.get() : null;
                            if (dirtSlabBlock != null && snowyGrassSlabBlock != null && targetState.is(dirtSlabBlock) && canPropagate(snowyGrassState, level, targetPos)) {
                                BlockState grassSlabState = snowyGrassSlabBlock.defaultBlockState()
                                        .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, targetState.getValue(net.minecraft.world.level.block.SlabBlock.TYPE))
                                        .setValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED, targetState.getValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED));
                                level.setBlockAndUpdate(targetPos, grassSlabState);
                            } else if (targetState.is(Blocks.DIRT) && canPropagate(snowyGrassState, level, targetPos)) {
                                level.setBlockAndUpdate(targetPos, snowyGrassState);
                            }
                        }
                    }
                }

                private boolean canBeGrass(BlockState state, LevelReader level, BlockPos pos) {
                    BlockPos abovePos = pos.above();
                    BlockState aboveState = level.getBlockState(abovePos);
                    if (aboveState.is(Blocks.SNOW) && aboveState.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) == 1) {
                        return true;
                    }
                    if (aboveState.getFluidState().isFull()) {
                        return false;
                    }
                    int dampening = net.minecraft.world.level.lighting.LightEngine.getLightDampeningInto(
                            state,
                            aboveState,
                            Direction.UP,
                            aboveState.getLightDampening()
                    );
                    return dampening < 15;
                }

                private boolean canPropagate(BlockState state, LevelReader level, BlockPos pos) {
                    BlockPos abovePos = pos.above();
                    return canBeGrass(state, level, pos) && !level.getFluidState(abovePos).is(net.minecraft.tags.FluidTags.WATER);
                }

                @Override
                public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
                    return isValidBonemeal(level, pos);
                }

                @Override
                public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
                    return true;
                }

                @Override
                public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
                    performBonemealFoliage(level, pos);
                }

                @Override
                public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
                    net.minecraft.world.item.ItemInstance tool = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL);
                    return getReferenceDrops(tool instanceof ItemStack is ? is : ItemStack.EMPTY);
                }

                @Override
                public MapCodec<? extends Block> codec() {
                    return codecForDefinition(def, Block.class);
                }
            }
            return new NativeSnowyGrassBlock(props.randomTicks());
        } else if (def.isExperienceFluid()) {
            return new ExperienceFluidBlock(com.kingodogo.buildscape.adapter.fluid.ExperienceFluids::still,
                    props.noLootTable().replaceable().noOcclusion()) {
                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    super.animateTick(state, level, pos, random);
                    if (random.nextInt(30) == 0) {
                        spawnXpParticle(level, pos, random.nextDouble(), random.nextDouble());
                    }
                }
            };
        } else if (def.isSilkTouchOnlyGlass()) {
            return new SilkTouchOnlyGlassBlock(props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
            };
        } else if (def.isSilkTouchOnlyPane()) {
            return new SilkTouchOnlyPaneBlock(props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, hand, hit);
                }
                @Override
                protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                    return onInteract(level, pos, state, player, InteractionHand.MAIN_HAND, hit);
                }
            };
        } else if (def.isResinClump()) {
            props.lightLevel(state -> 7);
            return new ResinClumpBlock(props) {
                @Override
                protected MapCodec<? extends net.minecraft.world.level.block.MultifaceBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.MultifaceBlock.class);
                }
            };
        } else if (def.isWallpaperFlat()) {
            return new WallpaperFlatBlock(props) {
                @Override
                protected MapCodec<? extends net.minecraft.world.level.block.MultifaceBlock> codec() {
                    return codecForDefinition(def, net.minecraft.world.level.block.MultifaceBlock.class);
                }
            };
        } else if (def.isPointedIcicle()) {
            return new PointedIcicleBlock(props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                        Player player, InteractionHand hand, BlockHitResult hit) {
                    InteractionResult result = onInteract(state, level, pos, player, hand,
                            stack.is(net.minecraft.tags.ItemTags.PICKAXES));
                    return result != InteractionResult.PASS ? result
                            : super.useItemOn(stack, state, level, pos, player, hand, hit);
                }
                @Override
                protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
                        boolean isMoving) {
                    onIcicleRemove(state, level, pos, level.getBlockState(pos), isMoving);
                    super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
                }
                @Override
                protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    onIcicleTick(state, level, pos);
                }
                @Override
                protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos adjacentPos, BlockState adjacentState, RandomSource random) {
                    if (state.getValue(WATERLOGGED)) {
                        tickAccess.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
                    }
                    return onUpdateShape(state, direction, adjacentState, level, pos, adjacentPos);
                }
                @Override
                protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable net.minecraft.world.level.redstone.Orientation orientation, boolean isMoving) {
                    onNeighborUpdate(state, level, pos, neighborBlock, pos, isMoving);
                }
                @Override
                protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
                    onRandomTick(state, level, pos);
                }
                @Override
                public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
                    onAnimateTick(state, level, pos);
                }
                @Override
                protected MapCodec<? extends Block> codec() {
                    return codecForDefinition(def, Block.class);
                }
            };
        } else if (def.isPlant()) {
            return new ModBushBlock(props) {
                @Override
                protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
                    InteractionResult result = onInteract(state, level, pos, player, hand);
                    return result != InteractionResult.PASS ? result : super.useItemOn(stack, state, level, pos, player, hand, hit);
                }
                @Override
                public MapCodec<BushBlock> codec() {
                    return codecForDefinition(def, BushBlock.class);
                }
            };
        } else {
            return new ModBlock(props);
        }
    }

    private static int getSporeBlossomColor(String id) {
        if (id.contains("red")) return 0xFE4A4E;
        if (id.contains("cyan")) return 0x1FDEE2;
        if (id.contains("blue")) return 0x4A7DF4;
        if (id.contains("purple")) return 0xA146F2;
        if (id.contains("orange")) return 0xF76E32;
        return 0xFFFFFF;
    }
    private Block getBaseBlock(BlockDefinition def) {
        Block reference = ReferenceBlockBases.find(def.getId(), this::registeredReferenceBlock);
        if (reference != null) return reference;
        String parentId = def.getParentBlockId();
        if (parentId != null) {
            String cleanId = parentId.toLowerCase(java.util.Locale.ROOT).replace("blocks.", "").replace("modblocks.", "").replace(".get(", "");
            cleanId = cleanId.replace(")", "").trim();
            String path = cleanId.contains(":") ? cleanId.substring(cleanId.indexOf(":") + 1) : cleanId;
            if (!cleanId.contains(":") || cleanId.startsWith("buildscape:")) {
                for (var entry : Services.REGISTRY.getRegisteredBlocks()) {
                    if (entry.getPath().equals(path)) {
                        return registeredReferenceBlock(path);
                    }
                }
                Block modBlock = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(com.kingodogo.buildscape.BuildscapeCommon.MOD_ID, path));
                if (modBlock != null && modBlock != Blocks.AIR) {
                    return modBlock;
                }
            }
            Identifier rl = Identifier.parse("minecraft:" + path);
            Block b = BuiltInRegistries.BLOCK.getValue(rl);
            if (b != null && b != Blocks.AIR) {
                return b;
            }
        }
        return Blocks.OAK_PLANKS;
    }

    private Block registeredReferenceBlock(String id) {
        for (var entry : Services.REGISTRY.getRegisteredBlocks()) {
            if (!entry.getPath().equals(id)) continue;
            Object value = entry.get();
            if (value instanceof Block block) return block;
            if (value instanceof BlockDefinition definition) {
                if (definition.getBlock() == null) {
                    if (!CONSTRUCTING_BASES.add(id)) throw new IllegalStateException("Circular block dependency: " + id);
                    try {
                        Services.PLATFORM.wrapRegistryAction(() -> definition.setBlock(createBlock(definition)));
                    } finally {
                        CONSTRUCTING_BASES.remove(id);
                    }
                }
                return definition.getBlock();
            }
        }
        // Bases replaced by vanilla in this cluster are no longer in the shared catalog.
        Block block = resolveBlockSupplier(id).get();
        if (block == null && id.contains("bricks_")) {
            block = resolveBlockSupplier(id.replace("bricks_", "brick_")).get();
        }
        if (block == null && id.endsWith("_slab")) {
            block = resolveBlockSupplier(id.substring(0, id.length() - 5)).get();
        }
        if (block == null) throw new IllegalStateException("Missing block dependency: " + id);
        return block;
    }

    private Supplier<Block> resolveBlockSupplier(String id) {
        if (id == null) return () -> null;
        String cleanId = id.toLowerCase(java.util.Locale.ROOT).replace("blocks.", "").replace("modblocks.", "").replace(".get(", "").replace(")", "").trim();
        String namespace = cleanId.contains(":") ? cleanId.substring(0, cleanId.indexOf(":")) : "buildscape";
        String path = cleanId.contains(":") ? cleanId.substring(cleanId.indexOf(":") + 1) : cleanId;
        return () -> {
            Identifier rl = Identifier.fromNamespaceAndPath(namespace, path);
            Block b = BuiltInRegistries.BLOCK.getValue(rl);
            if (b != null && b != Blocks.AIR) return b;
            Identifier mcRl = Identifier.fromNamespaceAndPath("minecraft", path);
            b = BuiltInRegistries.BLOCK.getValue(mcRl);
            if (b != null && b != Blocks.AIR) return b;
            return null;
        };
    }

    private Supplier<Item> resolveItemSupplier(String id) {
        if (id == null) return () -> null;
        String cleanId = id.toLowerCase(java.util.Locale.ROOT).replace("items.", "").replace("moditems.", "").replace(".get(", "").replace(")", "").trim();
        String namespace = cleanId.contains(":") ? cleanId.substring(0, cleanId.indexOf(":")) : "buildscape";
        String path = cleanId.contains(":") ? cleanId.substring(cleanId.indexOf(":") + 1) : cleanId;
        return () -> {
            Identifier rl = Identifier.fromNamespaceAndPath(namespace, path);
            Item it = BuiltInRegistries.ITEM.getValue(rl);
            if (it != null && it != Items.AIR) return it;
            Identifier mcRl = Identifier.fromNamespaceAndPath("minecraft", path);
            it = BuiltInRegistries.ITEM.getValue(mcRl);
            if (it != null && it != Items.AIR) return it;
            return null;
        };
    }

    private FlowingFluid resolveFlowingFluid(String id) {
        if (id == null) return (FlowingFluid) Fluids.WATER;
        String cleanId = id.toLowerCase(java.util.Locale.ROOT).replace("fluids.", "").replace("modfluids.", "").replace(".get(", "").replace(")", "").trim();
        String namespace = cleanId.contains(":") ? cleanId.substring(0, cleanId.indexOf(":")) : "buildscape";
        String path = cleanId.contains(":") ? cleanId.substring(cleanId.indexOf(":") + 1) : cleanId;
        Identifier rl = Identifier.fromNamespaceAndPath(namespace, path);
        Fluid f = BuiltInRegistries.FLUID.getValue(rl);
        if (f instanceof FlowingFluid flowing && f != Fluids.EMPTY) {
            return flowing;
        }
        return (FlowingFluid) Fluids.WATER;
    }
    private static boolean isTintedGlassBase(BlockDefinition def, Block baseBlock) {
        return baseBlock == Blocks.TINTED_GLASS || def.getId().contains("tinted_glass");
    }

    private BlockState getBaseState(BlockDefinition def) {
        return getBaseBlock(def).defaultBlockState();
    }
    /**
     * Vanilla 26.2 properties codecs carry no settings (Properties.CODEC is a unit codec).
     * Rebuild from the definition so the registered ID, constructor settings and custom
     * overrides survive decoding instead of producing a plain vanilla superclass.
     */
    private static <B extends Block> MapCodec<B> codecForDefinition(BlockDefinition definition, Class<B> type) {
        return Block.simpleCodec(ignoredProperties -> {
            Block[] decoded = new Block[1];
            Services.PLATFORM.wrapRegistryAction(() -> decoded[0] = new BlockFactory().createBlock(definition));
            return type.cast(decoded[0]);
        });
    }
    private BlockBehaviour.Properties applyTransparentOcclusion(BlockDefinition def, BlockBehaviour.Properties props) {
        String id = def.getId();
        if (def.getProperties().isNoOcclusion()
                || id.contains("glass")
                || id.contains("grate")
                || id.contains("mesh")
                || id.contains("bars")
                || id.contains("pane")
                || def.isLeaves()
                || def.isTrapdoor()
                || id.contains("ladder")) {
            props.noOcclusion();
            props.isSuffocating((state, reader, pos) -> false);
            props.isViewBlocking((state, reader, pos) -> false);
        }
        if (id.contains("glass") || id.contains("grate") || id.contains("bulb") || id.equals("icicle_block") || id.equals("packed_icicle_block")) {
            props.isRedstoneConductor((state, reader, pos) -> false);
        }
        if ((id.contains("glass") && (id.contains("slab") || id.contains("stairs") || id.contains("vertical_slab")))
                || def.isTrapdoor()) {
            props.isValidSpawn((state, reader, pos, entityType) -> false);
        }
        return props;
    }

    private BlockBehaviour.Properties buildProperties(BlockDefinition def) {
        net.minecraft.resources.ResourceKey<Block> blockKey =
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,
                        Identifier.fromNamespaceAndPath(com.kingodogo.buildscape.BuildscapeCommon.MOD_ID, def.getId()));
        BlockBehaviour.Properties reference = ReferenceBlockProperties.create(def.getId(), this::registeredReferenceBlock);
        if (reference != null) {
            return applyTransparentOcclusion(def, reference.setId(blockKey));
        }
        CommonBlockProperties cp = def.getProperties();
        if (cp.getCopyFrom() != null && !cp.getCopyFrom().isBlank()) {
            Block copied = resolveBlockSupplier(cp.getCopyFrom()).get();
            if (copied != null && copied != Blocks.AIR) {
                BlockBehaviour.Properties copiedProps = BlockBehaviour.Properties.ofFullCopy(copied).mapColor(copied.defaultMapColor()).setId(blockKey);
                if (cp.requiresCorrectTool()) copiedProps.requiresCorrectToolForDrops();
                if (cp.isNoCollision()) copiedProps.noCollision();
                if (cp.getLightLevel() > 0) {
                    final int light = cp.getLightLevel();
                    copiedProps.lightLevel(state -> light);
                }
                if (cp.getFriction() != 0.6f) copiedProps.friction(cp.getFriction());
                return applyTransparentOcclusion(def, copiedProps);
            }
        }
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of().setId(blockKey);
        props.strength(cp.getHardness(), cp.getResistance());
        if (cp.requiresCorrectTool()) {
            props.requiresCorrectToolForDrops();
        }
        if (cp.isNoCollision()) {
            props.noCollision();
        }
        applyTransparentOcclusion(def, props);
        if (cp.getLightLevel() > 0) {
            final int light = cp.getLightLevel();
            props.lightLevel(state -> light);
        }
        props.sound(referenceControlSound(def));
        if (cp.getFriction() != 0.6f) {
            props.friction(cp.getFriction());
        }
        if (cp.getMapColor() != null) {
            props.mapColor(resolveMapColor(cp.getMapColor()));
        }
        return props;
    }
    private SoundType referenceControlSound(BlockDefinition def) {
        String id = def.getId();
        if (id.startsWith("flaming_steel")) return SoundType.NETHERITE_BLOCK;
        if (id.startsWith("steel_")) return SoundType.COPPER;
        if (id.contains("glass")) return SoundType.GLASS;
        if (id.contains("leaves")) return SoundType.GRASS;
        if (id.contains("ladder")) return SoundType.LADDER;
        if (id.startsWith("pale_oak_") || id.startsWith("poplar_")) return SoundType.WOOD;
        return resolveSoundType(def.getProperties().getSound());
    }
    private SoundType resolveSoundType(String sound) {
        if (sound == null) return SoundType.STONE;
        return switch (sound.toUpperCase(java.util.Locale.ROOT)) {
            case "WOOD" -> SoundType.WOOD;
            case "GRAVEL" -> SoundType.GRAVEL;
            case "GRASS" -> SoundType.GRASS;
            case "METAL" -> SoundType.METAL;
            case "GLASS" -> SoundType.GLASS;
            case "WOOL" -> SoundType.WOOL;
            case "SAND" -> SoundType.SAND;
            case "SNOW" -> SoundType.SNOW;
            case "LADDER" -> SoundType.LADDER;
            case "ANVIL" -> SoundType.ANVIL;
            case "SLIME", "SLIME_BLOCK" -> SoundType.SLIME_BLOCK;
            case "HONEY" -> SoundType.HONEY_BLOCK;
            case "COPPER" -> SoundType.COPPER;
            case "COPPER_BULB" -> SoundType.COPPER_BULB;
            case "COPPER_GRATE" -> SoundType.COPPER_GRATE;
            case "BAMBOO" -> SoundType.BAMBOO;
            case "BAMBOO_WOOD" -> SoundType.BAMBOO_WOOD;
            case "NETHER_WOOD" -> SoundType.NETHER_WOOD;
            case "NETHER_BRICKS" -> SoundType.NETHER_BRICKS;
            case "NETHERRACK" -> SoundType.NETHERRACK;
            case "DEEPSLATE" -> SoundType.DEEPSLATE;
            case "BONE", "BONE_BLOCK" -> SoundType.BONE_BLOCK;
            case "NETHERITE", "NETHERITE_BLOCK" -> SoundType.NETHERITE_BLOCK;
            case "BASALT" -> SoundType.BASALT;
            case "TUFF" -> SoundType.TUFF;
            case "MOSS" -> SoundType.MOSS;
            case "MUD" -> SoundType.MUD;
            case "MUD_BRICKS" -> SoundType.MUD_BRICKS;
            case "PACKED_MUD" -> SoundType.PACKED_MUD;
            case "DRIPSTONE", "DRIPSTONE_BLOCK" -> SoundType.DRIPSTONE_BLOCK;
            case "STEM" -> SoundType.STEM;
            case "CHAIN" -> SoundType.CHAIN;
            case "CANDLE" -> SoundType.CANDLE;
            case "CALCITE" -> SoundType.CALCITE;
            case "AMETHYST" -> SoundType.AMETHYST;
            case "AMETHYST_CLUSTER" -> SoundType.AMETHYST_CLUSTER;
            case "CORAL_BLOCK" -> SoundType.CORAL_BLOCK;
            case "SCULK_SENSOR" -> SoundType.SCULK_SENSOR;
            case "SPORE_BLOSSOM" -> SoundType.SPORE_BLOSSOM;
            case "AZALEA" -> SoundType.AZALEA;
            case "VINE" -> SoundType.VINE;
            case "DECORATED_POT" -> SoundType.DECORATED_POT;
            case "MANGROVE_ROOTS" -> SoundType.MANGROVE_ROOTS;
            case "MUDDY_MANGROVE_ROOTS" -> SoundType.MUDDY_MANGROVE_ROOTS;
            default -> SoundType.STONE;
        };
    }
    private MapColor resolveMapColor(String color) {
        if (color == null) return MapColor.NONE;
        return switch (color.toUpperCase(java.util.Locale.ROOT)) {
            case "COLOR_BLACK", "BLACK" -> MapColor.COLOR_BLACK;
            case "COLOR_BLUE", "BLUE" -> MapColor.COLOR_BLUE;
            case "COLOR_BROWN", "BROWN" -> MapColor.COLOR_BROWN;
            case "COLOR_CYAN", "CYAN" -> MapColor.COLOR_CYAN;
            case "COLOR_GRAY", "GRAY" -> MapColor.COLOR_GRAY;
            case "COLOR_GREEN", "GREEN" -> MapColor.COLOR_GREEN;
            case "COLOR_LIGHT_BLUE", "LIGHT_BLUE" -> MapColor.COLOR_LIGHT_BLUE;
            case "COLOR_LIGHT_GRAY", "LIGHT_GRAY" -> MapColor.COLOR_LIGHT_GRAY;
            case "COLOR_LIGHT_GREEN", "LIME" -> MapColor.COLOR_LIGHT_GREEN;
            case "COLOR_MAGENTA", "MAGENTA" -> MapColor.COLOR_MAGENTA;
            case "COLOR_ORANGE", "ORANGE" -> MapColor.COLOR_ORANGE;
            case "COLOR_PINK", "PINK" -> MapColor.COLOR_PINK;
            case "COLOR_PURPLE", "PURPLE" -> MapColor.COLOR_PURPLE;
            case "COLOR_RED", "RED" -> MapColor.COLOR_RED;
            case "COLOR_YELLOW", "YELLOW" -> MapColor.COLOR_YELLOW;
            case "WOOD" -> MapColor.WOOD;
            case "DIRT" -> MapColor.DIRT;
            case "STONE" -> MapColor.STONE;
            case "METAL" -> MapColor.METAL;
            case "WATER" -> MapColor.WATER;
            case "SAND" -> MapColor.SAND;
            case "SNOW", "WHITE" -> MapColor.SNOW;
            case "CLAY" -> MapColor.CLAY;
            case "DIAMOND" -> MapColor.DIAMOND;
            case "EMERALD" -> MapColor.EMERALD;
            case "GOLD" -> MapColor.GOLD;
            case "GRASS" -> MapColor.GRASS;
            case "ICE" -> MapColor.ICE;
            case "NETHER" -> MapColor.NETHER;
            case "PLANT" -> MapColor.PLANT;
            case "PODZOL" -> MapColor.PODZOL;
            case "QUARTZ" -> MapColor.QUARTZ;
            case "TERRACOTTA_BROWN" -> MapColor.TERRACOTTA_BROWN;
            case "TERRACOTTA_GRAY" -> MapColor.TERRACOTTA_GRAY;
            case "TERRACOTTA_LIGHT_BLUE" -> MapColor.TERRACOTTA_LIGHT_BLUE;
            case "TERRACOTTA_LIGHT_GRAY" -> MapColor.TERRACOTTA_LIGHT_GRAY;
            case "TERRACOTTA_ORANGE" -> MapColor.TERRACOTTA_ORANGE;
            case "TERRACOTTA_WHITE" -> MapColor.TERRACOTTA_WHITE;
            case "WARPED_NYLIUM" -> MapColor.WARPED_NYLIUM;
            case "WARPED_STEM" -> MapColor.WARPED_STEM;
            case "WARPED_WART_BLOCK" -> MapColor.WARPED_WART_BLOCK;
            default -> MapColor.NONE;
        };
    }

}
