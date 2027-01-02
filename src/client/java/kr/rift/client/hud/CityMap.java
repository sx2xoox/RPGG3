package kr.rift.client.hud;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import kr.rift.Rift;
import kr.rift.world.Canvas;
import kr.rift.world.CityPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 도시 지도. 월드를 짓는 코드로 가 보지 않은 곳까지 그려 두고, 128칸짜리 조각으로 나눠 쓴다. */
public final class CityMap {
	static final int TILE = 128;
	private static final int ROAD = 0xFF33454F, WALK = 0xFF2A3943, GREEN = 0xFF1E3831, WATER = 0xFF153246, ROOF = 0xFF16212A, EDGE = 0xFF4C626C, SAND = 0xFF3A3E3A;
	private static final byte VOID = 0, ROAD_ = 1, WALK_ = 2, GREEN_ = 3, WATER_ = 4, ROOF_ = 5, SAND_ = 6;
	private static final int[] COLORS = {WALK, ROAD, WALK, GREEN, WATER, ROOF, SAND};
	private static final Map<Long, Identifier> DONE = new HashMap<>();
	private static final ExecutorService WORK = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "RIFT 지도");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});

	/** 짓는 대신 칸마다 무엇이 보이는지만 적는다. */
	private static final class Sketch extends Canvas {
		final byte[] top = new byte[256];
		private final Map<BlockPos, BlockState> set = new HashMap<>();

		Sketch(int cx, int cz) {
			super(cx, cz);
		}

		@Override
		public void set(int x, int y, int z, BlockState s) {
			if (x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16 || y < 58 || y > 170) {
				return;
			}
			set.put(new BlockPos(x, y, z), s);
			int i = x - x0 + (z - z0) * 16;
			if (y == CityPlan.GROUND || y > 58 && top[i] == VOID) {
				byte g = ground(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath());
				if (g != VOID && top[i] != ROOF_) {
					top[i] = g;
				}
			}
		}

		@Override
		public BlockState at(int x, int y, int z) {
			return x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16 ? null : set.getOrDefault(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
		}

		/** 사람 키보다 높은 곳을 꽉 찬 블록이 덮은 칸은 건물이다. 맨 위가 찻길이면 다리 상판이고, 나뭇잎은 치지 않는다. */
		void roofs() {
			int[] high = new int[256];
			set.forEach((p, s) -> {
				if (p.getY() > CityPlan.GROUND + 3 && s.isSolidRender()) {
					String n = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
					int i = p.getX() - x0 + (p.getZ() - z0) * 16;
					if (p.getY() > high[i] && !n.startsWith("leaves") && !n.startsWith("trunk")) {
						byte g = ground(n);
						high[i] = p.getY();
						top[i] = g == VOID || g == WALK_ ? ROOF_ : g;
					}
				}
			});
		}

		private static byte ground(String n) {
			if (n.startsWith("asphalt") || n.startsWith("mark_center")) {
				return ROAD_;
			}
			if (n.equals("water")) {
				return WATER_;
			}
			if (n.startsWith("turf") || n.startsWith("woodland") || n.startsWith("soil") || n.equals("hedge")) {
				return GREEN_;
			}
			if (n.startsWith("sand") || n.startsWith("trail") || n.startsWith("path")) {
				return SAND_;
			}
			return n.startsWith("paving") || n.startsWith("tactile") || n.startsWith("curb") || n.startsWith("granite") || n.startsWith("quay") || n.startsWith("concrete") ? WALK_ : VOID;
		}
	}

	/** 조각 (tx, tz) 의 그림. 아직 그리는 중이면 null. */
	static Identifier tile(int tx, int tz) {
		long key = (long) tx << 32 | tz & 0xffffffffL;
		if (!DONE.containsKey(key)) {
			DONE.put(key, null);
			WORK.execute(() -> {
				NativeImage im = paint(tx, tz);
				Minecraft.getInstance().execute(() -> {
					Identifier id = Rift.id("map/" + (tx < 0 ? "m" : "p") + Math.abs(tx) + (tz < 0 ? "m" : "p") + Math.abs(tz));
					try (im) {
						Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(TextureResources.from2dImage(id::toString, im)));
					}
					DONE.put(key, id);
				});
			});
		}
		return DONE.get(key);
	}

	/** 청크 하나를 위에서 본 모습. 칸마다 바닥의 종류(0~6). 전체 지도를 굽는 데도 쓴다. */
	public static byte[] survey(int cx, int cz) {
		Sketch s = new Sketch(cx, cz);
		CityPlan.build(s);
		s.roofs();
		return s.top;
	}

	/** 산지의 땅 높이. */
	public static int height(int x, int z) {
		return CityPlan.height(x, z);
	}

	private static NativeImage paint(int tx, int tz) {
		int n = TILE + 2;
		byte[] all = new byte[n * n];
		int x0 = tx * TILE - 1, z0 = tz * TILE - 1;
		for (int cx = Math.floorDiv(x0, 16); cx * 16 < x0 + n; cx++) {
			for (int cz = Math.floorDiv(z0, 16); cz * 16 < z0 + n; cz++) {
				byte[] top = survey(cx, cz);
				for (int i = 0; i < 256; i++) {
					int x = cx * 16 + i % 16 - x0, z = cz * 16 + i / 16 - z0;
					if (x >= 0 && x < n && z >= 0 && z < n) {
						all[x + z * n] = top[i];
					}
				}
			}
		}
		NativeImage im = new NativeImage(TILE, TILE, false);
		for (int x = 1; x <= TILE; x++) {
			for (int z = 1; z <= TILE; z++) {
				int i = x + z * n;
				// 건물은 가장자리만 밝게 그어 윤곽이 보이게 한다
				boolean edge = all[i] == ROOF_ && (all[i - 1] != ROOF_ || all[i + 1] != ROOF_ || all[i - n] != ROOF_ || all[i + n] != ROOF_);
				im.setPixel(x - 1, z - 1, edge ? EDGE : COLORS[all[i]]);
			}
		}
		return im;
	}

	private CityMap() {
	}
}
