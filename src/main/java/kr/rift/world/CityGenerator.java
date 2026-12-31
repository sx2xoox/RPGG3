package kr.rift.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** 바닐라 노이즈 지형을 쓰지 않는다. 모든 블록은 {@link CityPlan} 의 설계에서 나온다. */
public final class CityGenerator extends ChunkGenerator {
	public static final MapCodec<CityGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Biome.CODEC.fieldOf("biome").forGetter(g -> g.biome)).apply(i, CityGenerator::new));
	private final Holder<Biome> biome;

	public CityGenerator(Holder<Biome> biome) {
		super(new FixedBiomeSource(biome));
		this.biome = biome;
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState random, StructureManager structures, WorldGenRegion region, Set<Holder<Biome>> biomes) {
		CityPlan.build(new Canvas(chunk));
		return CompletableFuture.completedFuture(chunk);
	}

	@Override
	public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
	}

	@Override
	public void spawnOriginalMobs(WorldGenRegion region) {
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState random) {
		NoiseColumn c = new NoiseColumn(h.getMinY(), CityPlan.GROUND - h.getMinY() + 1);
		for (int y = h.getMinY(); y <= CityPlan.GROUND; y++) {
			c.setSolid(y);
		}
		return c;
	}

	@Override
	public void addDebugScreenInfo(BiConsumer<String, String> add, RandomState random, BlockPos feet, SamplerContext sampler) {
	}

	@Override
	public int getSpawnHeight(LevelHeightAccessor h) {
		return CityPlan.GROUND + 1;
	}

	@Override
	public int getMinY() {
		return -64;
	}

	@Override
	public int getGenDepth() {
		return 384;
	}

	@Override
	public int getSeaLevel() {
		return -63;
	}
}
