package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.worldgen.WorldGenTypeHelper;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProviderType;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

public final class WorldGenFactory {
    private static BlockStateProviderType<RandomStateProvider> randomStateType;
    private static PlacementModifierType<MossBlockCeilingPlacement> mossCeilingType;
    private static TreeDecoratorType<CreakingHeartTreeDecorator> creakingHeartType;
    private static TreeDecoratorType<MangroveLeaveVineDecorator> mangroveLeaveVineType;
    private static TreeDecoratorType<MangroveMossCarpetDecorator> mangroveMossCarpetType;
    private static TreeDecoratorType<MangrovePropaguleDecorator> mangrovePropaguleType;
    private static TreeDecoratorType<MangroveRootDecorator> mangroveRootType;
    private static FoliagePlacerType<MangroveRandomSpreadFoliagePlacer> mangroveRandomSpreadFoliageType;
    private static TrunkPlacerType<MangroveUpwardsBranchingTrunkPlacer> mangroveUpwardsBranchingTrunkType;

    private WorldGenFactory() {}

    public static void register() {
        if (randomStateType != null) return;
        randomStateType = registerType(Registry.BLOCKSTATE_PROVIDER_TYPES,
                new ResourceLocation(BuildscapeCommon.MOD_ID, "random_state"),
                WorldGenTypeHelper.createBlockStateProviderType(BlockStateProviderType.class, RandomStateProvider.CODEC));
        PlacementModifierType<MossBlockCeilingPlacement> mossCeiling = () -> MossBlockCeilingPlacement.CODEC;
        mossCeilingType = registerType(Registry.PLACEMENT_MODIFIERS,
                new ResourceLocation(BuildscapeCommon.MOD_ID, "moss_block_ceiling_placement"),
                mossCeiling);
        creakingHeartType = registerType(Registry.TREE_DECORATOR_TYPES,
                new ResourceLocation(BuildscapeCommon.MOD_ID, "creaking_heart"),
                WorldGenTypeHelper.createTreeDecoratorType(CreakingHeartTreeDecorator.CODEC));
        mangroveLeaveVineType = registerType(Registry.TREE_DECORATOR_TYPES,
                new ResourceLocation(BuildscapeCommon.MOD_ID, "mangrove_leave_vine"),
                WorldGenTypeHelper.createTreeDecoratorType(MangroveLeaveVineDecorator.CODEC));
        mangroveMossCarpetType = registerType(Registry.TREE_DECORATOR_TYPES,
                new ResourceLocation(BuildscapeCommon.MOD_ID, "mangrove_moss_carpet"),
                WorldGenTypeHelper.createTreeDecoratorType(MangroveMossCarpetDecorator.CODEC));
        mangrovePropaguleType = registerType(Registry.TREE_DECORATOR_TYPES,
                new ResourceLocation(BuildscapeCommon.MOD_ID, "mangrove_propagule"),
                WorldGenTypeHelper.createTreeDecoratorType(MangrovePropaguleDecorator.CODEC));
        mangroveRootType = registerType(Registry.TREE_DECORATOR_TYPES,
                new ResourceLocation(BuildscapeCommon.MOD_ID, "mangrove_root"),
                WorldGenTypeHelper.createTreeDecoratorType(MangroveRootDecorator.CODEC));
        mangroveRandomSpreadFoliageType = registerType(Registry.FOLIAGE_PLACER_TYPES,
                new ResourceLocation(BuildscapeCommon.MOD_ID, "mangrove_random_spread"),
                WorldGenTypeHelper.createFoliagePlacerType(MangroveRandomSpreadFoliagePlacer.CODEC));
        mangroveUpwardsBranchingTrunkType = registerType(Registry.TRUNK_PLACER_TYPES,
                new ResourceLocation(BuildscapeCommon.MOD_ID, "mangrove_upwards_branching"),
                WorldGenTypeHelper.createTrunkPlacerType(MangroveUpwardsBranchingTrunkPlacer.CODEC));
    }

    private static <T, V extends T> V registerType(Registry<T> registry, ResourceLocation id, V value) {
        com.kingodogo.buildscape.platform.Services.PLATFORM.wrapRegistryAction(() ->
                com.kingodogo.buildscape.platform.Services.PLATFORM.register(registry,
                        new com.kingodogo.buildscape.util.CommonId(id.getNamespace(), id.getPath()), value));
        return value;
    }
    public static final class CreakingHeartTreeDecorator extends TreeDecorator {
        public static final CreakingHeartTreeDecorator INSTANCE = new CreakingHeartTreeDecorator();
        public static final Codec<CreakingHeartTreeDecorator> CODEC = WorldGenTypeHelper.unitCodec(INSTANCE);
        private CreakingHeartTreeDecorator() {}
        @Override protected TreeDecoratorType<?> type() { return creakingHeartType; }
        @Override public void place(net.minecraft.world.level.LevelSimulatedReader level,
                                    java.util.function.BiConsumer<BlockPos, BlockState> setter, Random random,
                                    List<BlockPos> logs, List<BlockPos> leaves) {
            if (!logs.isEmpty()) setter.accept(logs.get(logs.size() / 2),
                    com.kingodogo.buildscape.block.ModBlocks.CREAKING_HEART.get().defaultBlockState());
        }
    }

    public static final class MangroveLeaveVineDecorator extends TreeDecorator {
        public static final Codec<MangroveLeaveVineDecorator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.floatRange(0, 1).fieldOf("probability").forGetter(value -> value.probability)
        ).apply(instance, MangroveLeaveVineDecorator::new));
        private final float probability;
        public MangroveLeaveVineDecorator(float probability) { this.probability = probability; }
        @Override protected TreeDecoratorType<?> type() { return mangroveLeaveVineType; }
        @Override public void place(net.minecraft.world.level.LevelSimulatedReader level,
                                    java.util.function.BiConsumer<BlockPos, BlockState> setter, Random random,
                                    List<BlockPos> logs, List<BlockPos> leaves) {
            for (BlockPos pos : leaves) if (random.nextFloat() < probability) {
                BlockPos below = pos.below();
                BlockState vine = Blocks.VINE.defaultBlockState().setValue(net.minecraft.world.level.block.VineBlock.UP, true);
                if (level.isStateAtPosition(below, BlockState::isAir)
                        && level instanceof net.minecraft.world.level.LevelReader reader && vine.canSurvive(reader, below)) {
                    setter.accept(below, vine);
                }
            }
        }
    }

    public static final class MangroveMossCarpetDecorator extends TreeDecorator {
        public static final Codec<MangroveMossCarpetDecorator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.floatRange(0, 1).fieldOf("probability").forGetter(value -> value.probability)
        ).apply(instance, MangroveMossCarpetDecorator::new));
        private final float probability;
        public MangroveMossCarpetDecorator(float probability) { this.probability = probability; }
        @Override protected TreeDecoratorType<?> type() { return mangroveMossCarpetType; }
        @Override public void place(net.minecraft.world.level.LevelSimulatedReader level,
                                    java.util.function.BiConsumer<BlockPos, BlockState> setter, Random random,
                                    List<BlockPos> logs, List<BlockPos> leaves) {
            placeMoss(level, setter, random, logs, probability);
        }
    }

    private static void placeMoss(net.minecraft.world.level.LevelSimulatedReader level,
                                  java.util.function.BiConsumer<BlockPos, BlockState> setter, Random random,
                                  List<BlockPos> logs, float probability) {
        if (logs.isEmpty()) return;
        BlockPos base = logs.stream().min(java.util.Comparator.comparingInt(BlockPos::getY)).orElse(logs.get(0));
        java.util.Set<BlockPos> checked = new java.util.HashSet<>();
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = -5; y <= 5; y++) {
            BlockPos pos = base.offset(x, y, z);
            if (!checked.add(pos)) continue;
            boolean root = level.isStateAtPosition(pos, state -> state.is(com.kingodogo.buildscape.block.ModBlocks.MANGROVE_ROOTS.get().getBlock())
                    || state.is(com.kingodogo.buildscape.block.ModBlocks.MUDDY_MANGROVE_ROOTS.get().getBlock()));
            BlockPos above = pos.above();
            if (root && random.nextFloat() < probability && level.isStateAtPosition(above, BlockState::isAir))
                setter.accept(above, com.kingodogo.buildscape.block.ModBlocks.MOSS_OVERLAY.get().defaultBlockState());
        }
    }

    public static final class MangrovePropaguleDecorator extends TreeDecorator {
        public static final Codec<MangrovePropaguleDecorator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.floatRange(0, 1).fieldOf("probability").forGetter(value -> value.probability),
                IntProvider.codec(0, 16).fieldOf("exclusion_radius_xz").forGetter(value -> value.exclusionRadiusXZ),
                IntProvider.codec(0, 16).fieldOf("exclusion_radius_y").forGetter(value -> value.exclusionRadiusY),
                Codec.intRange(0, 16).fieldOf("required_empty_blocks").forGetter(value -> value.requiredEmptyBlocks)
        ).apply(instance, MangrovePropaguleDecorator::new));
        private final float probability;
        private final IntProvider exclusionRadiusXZ, exclusionRadiusY;
        private final int requiredEmptyBlocks;
        public MangrovePropaguleDecorator(float probability, IntProvider exclusionRadiusXZ,
                                          IntProvider exclusionRadiusY, int requiredEmptyBlocks) {
            this.probability = probability;
            this.exclusionRadiusXZ = exclusionRadiusXZ;
            this.exclusionRadiusY = exclusionRadiusY;
            this.requiredEmptyBlocks = requiredEmptyBlocks;
        }
        @Override protected TreeDecoratorType<?> type() { return mangrovePropaguleType; }
        @Override public void place(net.minecraft.world.level.LevelSimulatedReader level,
                                    java.util.function.BiConsumer<BlockPos, BlockState> setter, Random random,
                                    List<BlockPos> logs, List<BlockPos> leaves) {
            placePropagules(level, setter, random, logs, leaves, requiredEmptyBlocks,
                    probability, exclusionRadiusXZ, exclusionRadiusY);
        }
    }

    private static void placePropagules(net.minecraft.world.level.LevelSimulatedReader level,
                                        java.util.function.BiConsumer<BlockPos, BlockState> setter, Random random,
                                        List<BlockPos> logs, List<BlockPos> leaves, int requiredEmptyBlocks,
                                        float probability, IntProvider radiusXZ, IntProvider radiusY) {
        com.kingodogo.buildscape.worldgen.MangrovePropaguleLogic.place(logs, leaves, requiredEmptyBlocks,
                pos -> level.isStateAtPosition(pos, state -> state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock),
                pos -> level.isStateAtPosition(pos, state -> state.isAir() || state.is(Blocks.WATER)),
                pos -> level.isStateAtPosition(pos, state -> state.getFluidState().isSourceOfType(net.minecraft.world.level.material.Fluids.WATER)), setter,
                Blocks.AIR.defaultBlockState(), random::nextInt,
                age -> com.kingodogo.buildscape.block.BlockDefinition.vanilla("buildscape:mangrove_propagule").defaultBlockState()
                        .setValue(com.kingodogo.buildscape.block.MangrovePropaguleBlock.AGE, age)
                        .setValue(com.kingodogo.buildscape.block.MangrovePropaguleBlock.HANGING, true),
                probability, random::nextFloat, () -> radiusXZ.sample(random), () -> radiusY.sample(random));
    }

    public static final class MangroveRootDecorator extends TreeDecorator {
        public static final Codec<MangroveRootDecorator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                IntProvider.codec(1, 16).fieldOf("max_root_width").forGetter(value -> value.maxRootWidth),
                IntProvider.codec(1, 16).fieldOf("max_root_length").forGetter(value -> value.maxRootLength),
                Codec.floatRange(0, 1).fieldOf("random_skew_chance").forGetter(value -> value.randomSkewChance),
                IntProvider.codec(0, 16).optionalFieldOf("trunk_offset_y", net.minecraft.util.valueproviders.UniformInt.of(2, 4)).forGetter(value -> value.trunkOffsetY)
        ).apply(instance, MangroveRootDecorator::new));
        private final IntProvider maxRootWidth, maxRootLength, trunkOffsetY;
        private final float randomSkewChance;
        public MangroveRootDecorator(IntProvider maxRootWidth, IntProvider maxRootLength, float randomSkewChance) {
            this(maxRootWidth, maxRootLength, randomSkewChance, net.minecraft.util.valueproviders.UniformInt.of(2, 4));
        }
        public MangroveRootDecorator(IntProvider maxRootWidth, IntProvider maxRootLength,
                                     float randomSkewChance, IntProvider trunkOffsetY) {
            this.maxRootWidth = maxRootWidth; this.maxRootLength = maxRootLength;
            this.randomSkewChance = randomSkewChance; this.trunkOffsetY = trunkOffsetY;
        }
        @Override protected TreeDecoratorType<?> type() { return mangroveRootType; }
        int sampleTrunkOffset(Random random) { return trunkOffsetY.sample(random); }
        @Override public void place(net.minecraft.world.level.LevelSimulatedReader level,
                                    java.util.function.BiConsumer<BlockPos, BlockState> setter, Random random,
                                    List<BlockPos> logs, List<BlockPos> leaves) {
            com.kingodogo.buildscape.worldgen.MangroveRootLogic.place(logs, randomSkewChance,
                    maxRootWidth.sample(random), maxRootLength.sample(random),
                    pos -> level.isStateAtPosition(pos, state -> {
                        boolean terrain = state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.STONE)
                                || state.is(Blocks.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY);
                        boolean tree = state.is(net.minecraft.tags.BlockTags.LOGS)
                                || state.is(com.kingodogo.buildscape.block.ModBlocks.MANGROVE_ROOTS.get().getBlock())
                                || state.is(com.kingodogo.buildscape.block.ModBlocks.MUDDY_MANGROVE_ROOTS.get().getBlock());
                        return terrain && !tree && state.getMaterial().isSolid() && !state.getMaterial().isReplaceable();
                    }),
                    pos -> level.isStateAtPosition(pos, state -> !state.is(net.minecraft.tags.BlockTags.LOGS)
                            && (state.is(com.kingodogo.buildscape.block.ModBlocks.MANGROVE_ROOTS.get().getBlock())
                            || state.isAir() || state.is(Blocks.WATER))), keepWaterSource(level, setter),
                    () -> com.kingodogo.buildscape.block.ModBlocks.MANGROVE_ROOTS.get().defaultBlockState()
                            .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Y),
                    random::nextInt, random::nextFloat);
        }
    }

    private static java.util.function.BiConsumer<BlockPos, BlockState> keepWaterSource(
            net.minecraft.world.level.LevelSimulatedReader level, java.util.function.BiConsumer<BlockPos, BlockState> setter) {
        var waterlogged = net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;
        return (pos, state) -> setter.accept(pos, state.hasProperty(waterlogged)
                && level.isStateAtPosition(pos, old -> old.getFluidState().isSourceOfType(net.minecraft.world.level.material.Fluids.WATER))
                ? state.setValue(waterlogged, true) : state);
    }

    public static final class RandomStateProvider extends BlockStateProvider {
        public static final Codec<RandomStateProvider> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockState.CODEC.listOf().fieldOf("states").forGetter(provider -> provider.states)
        ).apply(instance, RandomStateProvider::new));
        private final List<BlockState> states;

        public RandomStateProvider(List<BlockState> states) { this.states = states; }

        @Override protected BlockStateProviderType<?> type() { return randomStateType; }

        @Override public BlockState getState(Random random, BlockPos pos) {
            return states.isEmpty() ? Blocks.AIR.defaultBlockState() : states.get(random.nextInt(states.size()));
        }
    }

    public static final class MossBlockCeilingPlacement extends PlacementModifier {
        public static final MossBlockCeilingPlacement INSTANCE = new MossBlockCeilingPlacement();
        public static final Codec<MossBlockCeilingPlacement> CODEC = WorldGenTypeHelper.unitCodec(INSTANCE);

        private MossBlockCeilingPlacement() {}

        @Override public Stream<BlockPos> getPositions(PlacementContext context, Random random, BlockPos pos) {
            WorldGenLevel level = context.getLevel();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int y = pos.getY(); y < pos.getY() + 64; y++) {
                cursor.set(pos.getX(), y, pos.getZ());
                if (level.getBlockState(cursor).is(Blocks.MOSS_BLOCK)) {
                    BlockPos placePos = cursor.below();
                    if (level.getBlockState(placePos).isAir()
                            && level.getBlockState(cursor).isFaceSturdy(level, cursor, Direction.DOWN)) {
                        return Stream.of(placePos);
                    }
                }
            }
            return Stream.empty();
        }

        @Override public PlacementModifierType<?> type() { return mossCeilingType; }
    }

    public static final class MangroveRandomSpreadFoliagePlacer extends FoliagePlacer {
        public static final Codec<MangroveRandomSpreadFoliagePlacer> CODEC =
                RecordCodecBuilder.create(instance ->
                        foliagePlacerParts(instance)
                                .and(IntProvider.codec(0, 16).fieldOf("foliage_height").forGetter(p -> p.foliageHeight))
                                .and(Codec.intRange(0, 512).fieldOf("leaf_placement_attempts").forGetter(p -> p.leafPlacementAttempts))
                                .apply(instance, MangroveRandomSpreadFoliagePlacer::new));

        private final IntProvider foliageHeight;
        private final int leafPlacementAttempts;

        public MangroveRandomSpreadFoliagePlacer(IntProvider radius, IntProvider offset, IntProvider foliageHeight, int leafPlacementAttempts) {
            super(radius, offset);
            this.foliageHeight = foliageHeight;
            this.leafPlacementAttempts = leafPlacementAttempts;
        }

        @Override protected FoliagePlacerType<?> type() { return mangroveRandomSpreadFoliageType; }

        @Override
        protected void createFoliage(
                net.minecraft.world.level.LevelSimulatedReader level,
                java.util.function.BiConsumer<BlockPos, BlockState> blockSetter,
                Random random,
                net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration config,
                int maxFreeTreeHeight,
                FoliageAttachment attachment,
                int foliageHeight,
                int foliageRadius,
                int offset
        ) {
            int actualFoliageHeight = this.foliageHeight.sample(random);
            com.kingodogo.buildscape.worldgen.MangrovePlacerLogic.createFoliage(
                    level, blockSetter, attachment.pos(), foliageRadius, actualFoliageHeight, leafPlacementAttempts,
                    pos -> config.foliageProvider.getState(random, pos),
                    pos -> config.trunkProvider.getState(random, pos),
                    random::nextDouble, random::nextFloat, list -> Collections.shuffle(list, random));
        }

        @Override
        protected boolean shouldSkipLocation(Random random, int baseHeight, int x, int y, int z, boolean large) {
            return x == 0 && z == 0 && y == 0;
        }

        @Override
        public int foliageHeight(Random random, int height, net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration config) {
            return this.foliageHeight.sample(random);
        }
    }

    public static final class MangroveUpwardsBranchingTrunkPlacer extends TrunkPlacer {
        public static final Codec<MangroveUpwardsBranchingTrunkPlacer> CODEC =
                RecordCodecBuilder.create(instance ->
                        trunkPlacerParts(instance)
                                .and(IntProvider.codec(0, 24).fieldOf("extra_branch_steps").forGetter(p -> p.extraBranchSteps))
                                .and(Codec.floatRange(0.0F, 1.0F).fieldOf("place_branch_per_log_probability").forGetter(p -> p.placeBranchPerLogProbability))
                                .and(IntProvider.codec(0, 24).fieldOf("extra_branch_length").forGetter(p -> p.extraBranchLength))
                                .apply(instance, MangroveUpwardsBranchingTrunkPlacer::new));

        private final IntProvider extraBranchSteps;
        private final IntProvider extraBranchLength;
        private final float placeBranchPerLogProbability;

        public MangroveUpwardsBranchingTrunkPlacer(int baseHeight, int heightRandA, int heightRandB,
                                                  IntProvider extraBranchSteps, float placeBranchPerLogProbability, IntProvider extraBranchLength) {
            super(baseHeight, heightRandA, heightRandB);
            this.extraBranchSteps = extraBranchSteps;
            this.placeBranchPerLogProbability = placeBranchPerLogProbability;
            this.extraBranchLength = extraBranchLength;
        }

        @Override protected TrunkPlacerType<?> type() { return mangroveUpwardsBranchingTrunkType; }

        @Override
        public List<FoliagePlacer.FoliageAttachment> placeTrunk(
                net.minecraft.world.level.LevelSimulatedReader level,
                java.util.function.BiConsumer<BlockPos, BlockState> blockSetter,
                Random random,
                int freeTreeHeight,
                BlockPos pos,
                net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration config
        ) {
            List<FoliagePlacer.FoliageAttachment> attachments = new ArrayList<>();
            int elevationShift = -1;
            for (TreeDecorator decorator : config.decorators) {
                if (decorator instanceof MangroveRootDecorator roots) {
                    elevationShift = roots.sampleTrunkOffset(random);
                    break;
                }
            }
            if (elevationShift < 0) elevationShift = 2 + random.nextInt(3);
            int extraHeight = random.nextInt(4);
            int branchSteps = this.extraBranchSteps.sample(random);
            int branchLength = this.extraBranchLength.sample(random);
            int branchDir = random.nextInt(4);

            com.kingodogo.buildscape.worldgen.MangrovePlacerLogic.placeTrunk(
                    level, pos, freeTreeHeight, elevationShift, extraHeight,
                    placeBranchPerLogProbability, branchSteps, branchLength, branchDir,
                    random::nextFloat,
                    (lvl, logPos) -> (lvl.isStateAtPosition(logPos, state -> state.isAir() || state.is(Blocks.WATER))
                            && placeLog(lvl, blockSetter, random, logPos, config)),
                    foliagePos -> attachments.add(new FoliagePlacer.FoliageAttachment(foliagePos, 0, false))
            );
            return attachments;
        }
    }

    public static BlockStateProvider createRandomStateProvider(List<BlockState> states) {
        return new RandomStateProvider(states);
    }
    public static TreeDecorator getCreakingHeartTreeDecorator() {
        return CreakingHeartTreeDecorator.INSTANCE;
    }
    public static TreeDecorator createMangroveLeaveVineDecorator(float probability) {
        return new MangroveLeaveVineDecorator(probability);
    }
    public static TreeDecorator createMangroveMossCarpetDecorator(float probability) {
        return new MangroveMossCarpetDecorator(probability);
    }
    public static TreeDecorator createMangrovePropaguleDecorator(float probability, IntProvider p1, IntProvider p2, int requiredEmptyBlocks) {
        return new MangrovePropaguleDecorator(probability, p1, p2, requiredEmptyBlocks);
    }
    public static TreeDecorator createMangroveRootDecorator(IntProvider p1, IntProvider p2, float probability, IntProvider p3) {
        return new MangroveRootDecorator(p1, p2, probability, p3);
    }
    public static TrunkPlacer createMangroveUpwardsBranchingTrunkPlacer(int baseHeight, int heightRandA, int heightRandB, IntProvider extraBranchSteps, float placeBranchPerLogProbability, IntProvider extraBranchLength) {
        return new MangroveUpwardsBranchingTrunkPlacer(baseHeight, heightRandA, heightRandB, extraBranchSteps, placeBranchPerLogProbability, extraBranchLength);
    }
    public static FoliagePlacer createMangroveRandomSpreadFoliagePlacer(IntProvider radius, IntProvider offset, IntProvider foliageHeight, int leafPlacementAttempts) {
        return new MangroveRandomSpreadFoliagePlacer(radius, offset, foliageHeight, leafPlacementAttempts);
    }
    /**
     * The mangrove trees 26.2 takes from vanilla but 1.18.2 still generates itself
     * ("mangrove" and "tall_mangrove"); values mirror the 1.18.2 reference configuration.
     */
    public static ConfiguredFeature<?, ?> createMangroveTreeFeature(boolean tall) {
        net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration config =
                new net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration.TreeConfigurationBuilder(
                        BlockStateProvider.simple(com.kingodogo.buildscape.block.ModBlocks.MANGROVE_LOG.get().defaultBlockState()),
                        createMangroveUpwardsBranchingTrunkPlacer(tall ? 4 : 2, 1, tall ? 9 : 4,
                                net.minecraft.util.valueproviders.UniformInt.of(1, tall ? 6 : 4), 0.5F,
                                net.minecraft.util.valueproviders.UniformInt.of(0, 1)),
                        BlockStateProvider.simple(com.kingodogo.buildscape.block.ModBlocks.MANGROVE_LEAVES.get().defaultBlockState()),
                        createMangroveRandomSpreadFoliagePlacer(ConstantInt.of(3), ConstantInt.of(0), ConstantInt.of(2), 70),
                        new net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize(tall ? 3 : 2, 0, 2))
                        .decorators(List.of(
                                createMangroveRootDecorator(ConstantInt.of(8), ConstantInt.of(15), 0.2F,
                                        net.minecraft.util.valueproviders.UniformInt.of(tall ? 3 : 1, tall ? 7 : 3)),
                                createMangroveMossCarpetDecorator(0.5F),
                                createMangroveLeaveVineDecorator(0.125F),
                                createMangrovePropaguleDecorator(0.14F, ConstantInt.of(1), ConstantInt.of(0), 2),
                                new net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator(0.01F)))
                        .ignoreVines()
                        .build();
        return new ConfiguredFeature<>(Feature.TREE, config);
    }
    /** Typed view of a shared ModConfiguredFeatures handle; in this cluster it is always a ConfiguredFeature. */
    public static ConfiguredFeature<?, ?> configuredFeature(Object handle) {
        return (ConfiguredFeature<?, ?>) handle;
    }

    public static ConfiguredFeature<?, ?> createTreeFeature(Object configuration) {
        return new ConfiguredFeature<>(Feature.TREE,
                (net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration) configuration);
    }

    public static SimpleBlockConfiguration createSimpleBlockConfiguration(BlockStateProvider stateProvider) {
        return new SimpleBlockConfiguration(stateProvider);
    }

    public static ConfiguredFeature<?, ?> createSimpleBlockFeature(Object configuration) {
        return new ConfiguredFeature<>(Feature.SIMPLE_BLOCK, (SimpleBlockConfiguration) configuration);
    }

    public static ConfiguredFeature<?, ?> createPatchFeature(
            BlockStateProvider stateProvider,
            int tries,
            int xzSpread,
            int ySpread
    ) {
        ConfiguredFeature<?, ?> simpleBlockFeature = new ConfiguredFeature<>(
                Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(stateProvider)
        );
        PlacedFeature placedFeature = new PlacedFeature(
                Holder.direct(simpleBlockFeature),
                List.of(
                        BlockPredicateFilter.forPredicate(
                                BlockPredicate.matchesBlocks(
                                        List.of(Blocks.AIR)
                                )
                        )
                )
        );
        return new ConfiguredFeature<>(
                Feature.RANDOM_PATCH,
                new RandomPatchConfiguration(tries, xzSpread, ySpread, Holder.direct(placedFeature))
        );
    }
}
