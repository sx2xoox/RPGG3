package kr.rift.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import kr.rift.block.FramedBlock;
import kr.rift.client.ClientState;
import kr.rift.street.Car;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** 비 오는 거리: 젖어 어두워진 바닥과 물웅덩이, 거기 세로로 번지는 불빛, 낮게 깔린 구름. */
public final class Rain {
	private static final RenderType FLAT = RenderTypes.debugQuads();
	private static final int REACH = 44, TILE = 8, FINE = 4, WET = 28;
	private static final Random RNG = new Random();

	/** 바닥에 비칠 빛 하나. wide 는 가로 폭(칸). */
	private static final class Glow {
		final BlockPos pos;
		int color;
		float seen;
		/** 가로등처럼 둘레가 뿌옇게 번지는 것. */
		boolean lamp;

		Glow(BlockPos pos, int color) {
			this.pos = pos;
			this.color = color;
		}
	}

	/** 8×8칸 바닥 한 장. 넷씩: x0, x1, z, 높이 / 물웅덩이인지. */
	private record Tile(float[] runs, long when) {
	}

	private static final Map<Long, List<Glow>> LIGHTS = new HashMap<>();
	private static final Map<Long, Tile> TILES = new HashMap<>();
	private static int turn;

	static void clear() {
		LIGHTS.clear();
		TILES.clear();
	}

	public static float now() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null || ClientState.raid.in() ? 0 : mc.level.getRainLevel(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
	}

	/** 비를 맞는 자리인가. */
	public static boolean wet(ClientLevel level, double x, double y, double z) {
		float h = now() > 0.2F ? ground(level, x, z) : Float.NaN;
		return !Float.isNaN(h) && h <= y + 0.6;
	}

	private static float noise(double x, double z) {
		int a = Mth.floor(x), b = Mth.floor(z);
		float u = (float) (x - a), v = (float) (z - b);
		u = u * u * (3 - 2 * u);
		v = v * v * (3 - 2 * v);
		return Mth.lerp(v, Mth.lerp(u, hash(a, b), hash(a + 1, b)), Mth.lerp(u, hash(a, b + 1), hash(a + 1, b + 1)));
	}

	private static float hash(int a, int b) {
		int h = a * 0x1f1f1f1f ^ b * 0x27d4eb2d;
		h = (h ^ h >>> 15) * 0x2c1b3c6d;
		return ((h ^ h >>> 12) & 0xFFFF) / 65535F;
	}

	/** 물이 고인 정도. 0.5 를 넘으면 웅덩이다. */
	private static float pool(double x, double z) {
		return noise(x / 3.4, z / 3.4) * 0.72F + noise(x / 1.1 + 40, z / 1.1) * 0.28F - 0.1F;
	}

	/** 불이 켜진 블록의 색. 비칠 만한 것이 아니면 0. */
	private static int color(BlockState s) {
		if (s.getLightEmission() < 4) {
			return 0;
		}
		String n = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		if (n.startsWith("signal_")) {
			return n.endsWith("go") || n.endsWith("green") ? 0x38F0A0 : n.endsWith("amber") ? 0xFFB23C : 0xFF3524;
		}
		if (n.startsWith("crystal") || n.startsWith("rift")) {
			return 0x46D2E4;
		}
		if (n.startsWith("sign_")) {
			return switch (n.substring(n.lastIndexOf('_') + 1)) {
				case "pharm", "clinic" -> 0x58E0A0;
				case "pc", "laundry", "print", "academy" -> 0x66AEFF;
				case "karaoke", "hair" -> 0xF070B8;
				default -> 0xFF9448;
			};
		}
		if (n.startsWith("window") || n.startsWith("lamp") || n.startsWith("park") || n.startsWith("bulbs") || n.startsWith("fish") || n.startsWith("home") || n.startsWith("ws_")) {
			return 0xFFC486;
		}
		return n.startsWith("old") || n.startsWith("mall") || n.startsWith("debris") ? 0 : 0xDCEFF2;
	}

	/** 붙어 있는 같은 빛은 하나로 본다. 등 하나가 여러 칸에 걸쳐 있어도 줄은 하나다. */
	private static boolean crowded(List<Glow> out, int rgb, int x, int y, int z) {
		for (Glow g : out) {
			if (g.color == rgb && Math.abs(g.pos.getX() - x) + Math.abs(g.pos.getZ() - z) < 2 && Math.abs(g.pos.getY() - y) < 3) {
				return true;
			}
		}
		return false;
	}

	private static void scan(ClientLevel level, ChunkPos at, int base) {
		List<Glow> old = LIGHTS.getOrDefault(at.pack(), List.of()), out = new ArrayList<>();
		if (!(level.getChunk(at.x(), at.z()) instanceof LevelChunk c)) {
			return;
		}
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int y0 = base - 2 >> 4 << 4; y0 < base + 30; y0 += 16) {
			int i = c.getSectionIndex(y0);
			if (i < 0 || i >= c.getSections().length || c.getSections()[i].hasOnlyAir() || !c.getSections()[i].maybeHas(s -> s.getLightEmission() > 3)) {
				continue;
			}
			for (int k = 0; k < 4096; k++) {
				BlockState s = c.getSections()[i].getBlockState(k & 15, k >> 8, k >> 4 & 15);
				int rgb = color(s);
				if (rgb != 0 && !(crowded(out, rgb, at.getMinBlockX() + (k & 15), y0 + (k >> 8), at.getMinBlockZ() + (k >> 4 & 15)))) {
					p.set(at.getMinBlockX() + (k & 15), y0 + (k >> 8), at.getMinBlockZ() + (k >> 4 & 15));
					if (p.getY() < base) {
						continue;
					}
					Glow was = null;
					for (Glow g : old) {
						if (g.pos.equals(p)) {
							was = g;
						}
					}
					Glow g = was == null ? new Glow(p.immutable(), rgb) : was;
					g.color = rgb;
					g.lamp = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().startsWith("lamp");
					out.add(g);
				}
			}
		}
		LIGHTS.put(at.pack(), out);
	}

	private static Tile tile(ClientLevel level, int tx, int tz) {
		List<float[]> out = new ArrayList<>();
		int n = TILE * FINE;
		for (int b = 0; b < n; b++) {
			int from = 0, kind = -1;
			float top = 0;
			for (int a = 0; a <= n; a++) {
				double x = tx * TILE + (a + 0.5) / FINE, z = tz * TILE + (b + 0.5) / FINE;
				int k = -1;
				float h = 0;
				if (a < n) {
					h = ground(level, x, z);
					k = Float.isNaN(h) ? -1 : pool(x, z) > 0.5F ? 1 : 0;
				}
				if (k != kind || k >= 0 && h != top) {
					if (kind >= 0) {
						out.add(new float[] {tx * TILE + from / (float) FINE, tx * TILE + a / (float) FINE, tz * TILE + b / (float) FINE, top, kind});
					}
					from = a;
					kind = k;
					top = h;
				}
			}
		}
		float[] f = new float[out.size() * 5];
		for (int i = 0; i < out.size(); i++) {
			System.arraycopy(out.get(i), 0, f, i * 5, 5);
		}
		return new Tile(f, level.getGameTime());
	}

	/** 비를 맞는 평평한 바닥의 높이. 지붕 아래나 물건 위면 NaN. */
	private static float ground(ClientLevel level, double x, double z) {
		int a = Mth.floor(x), b = Mth.floor(z), y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, a, b) + 1;
		BlockPos p = new BlockPos(a, y, b);
		BlockState s = level.getBlockState(p);
		if (!s.getFluidState().isEmpty()) {
			return Float.NaN;
		}
		// 가로등 팔이나 전선처럼 가는 것 아래는 그대로 젖는다. 차도는 한 칸보다 조금 낮다
		for (int k = 0; k < 16; k++) {
			float top = top(level, p);
			if (top > 0) {
				return top;
			}
			p = p.below();
		}
		return Float.NaN;
	}

	/** 한 칸을 거의 덮는 바닥이면 그 윗면의 높이, 아니면 0. */
	private static float top(ClientLevel level, BlockPos p) {
		var shape = level.getBlockState(p).getCollisionShape(level, p, CollisionContext.empty());
		// 나뭇잎 사이로는 비가 샌다
		if (shape.isEmpty() || BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()).getPath().startsWith("leaves")) {
			return 0;
		}
		var box = shape.bounds();
		return box.getXsize() * box.getZsize() > 0.8 ? (float) (p.getY() + box.maxY) : 0;
	}

	/** 보는 사람 아래의 길바닥 높이. 지붕 위나 실내면 발 높이 그대로. */
	private static float floor;

	private static float under(Minecraft mc) {
		int y = Mth.floor(mc.player.getY() + 0.01);
		for (int k = 0; k < 12; k++) {
			float h = top(mc.level, BlockPos.containing(mc.player.getX(), y - k, mc.player.getZ()));
			if (h > 0) {
				return h;
			}
		}
		return y;
	}

	static void tick(Minecraft mc) {
		if (now() <= 0.01F || mc.player == null) {
			if (!LIGHTS.isEmpty()) {
				clear();
			}
			return;
		}
		ClientLevel level = mc.level;
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		int cx = Mth.floor(eye.x) >> 4, cz = Mth.floor(eye.z) >> 4, base;
		floor = under(mc);
		base = Mth.floor(floor);
		turn++;
		int side = REACH / 16 * 2 + 1;
		for (int k = 0; k < (LIGHTS.size() < side * side ? 8 : 2); k++) {
			int i = (turn * 2 + k) % (side * side);
			if (LIGHTS.size() < side * side) {
				i = (turn * 8 + k) % (side * side);
			}
			scan(level, new ChunkPos(cx + i % side - side / 2, cz + i / side - side / 2), base);
		}
		LIGHTS.keySet().removeIf(k -> Math.max(Math.abs(ChunkPos.getX(k) - cx), Math.abs(ChunkPos.getZ(k) - cz)) > side / 2);
		// 바닥: 한 틱에 몇 장씩만 새로 본다
		int tx = Math.floorDiv(Mth.floor(eye.x), TILE), tz = Math.floorDiv(Mth.floor(eye.z), TILE), r = WET / TILE + 1, made = 0;
		TILES.keySet().removeIf(k -> Math.max(Math.abs((int) (k >> 32) - tx), Math.abs(k.intValue() - tz)) > r + 1);
		for (int d = 0; d <= r && made < 3; d++) {
			for (int a = -d; a <= d && made < 3; a++) {
				for (int b = -d; b <= d && made < 3; b++) {
					if (Math.max(Math.abs(a), Math.abs(b)) != d) {
						continue;
					}
					long key = (long) (tx + a) << 32 | tz + b & 0xFFFFFFFFL;
					Tile t = TILES.get(key);
					if (t == null || level.getGameTime() - t.when > 200) {
						TILES.put(key, tile(level, tx + a, tz + b));
						made++;
					}
				}
			}
		}
		// 빛이 그 바닥에 닿는지는 넷에 하나씩 번갈아 본다
		int i = 0;
		for (List<Glow> l : LIGHTS.values()) {
			for (Glow g : l) {
				if ((i++ + turn & 3) == 0) {
					Vec3 at = Vec3.atCenterOf(g.pos);
					double far = at.subtract(eye).horizontalDistance();
					boolean ok = far < REACH && far > 1.5;
					if (ok) {
						Vec3 p = mirror(eye, at, floor);
						float h = ground(level, p.x, p.z);
						ok = !Float.isNaN(h) && Math.abs(h - floor) < 1.1 && open(mc, new Vec3(p.x, h + 0.1, p.z), at);
					}
					g.seen += ((ok ? 1 : 0) - g.seen) * 0.5F;
				}
			}
		}
		// 빗방울이 웅덩이에 떨어진다
		for (int k = 0; k < 3; k++) {
			double x = eye.x + RNG.nextGaussian() * 7, z = eye.z + RNG.nextGaussian() * 7;
			float h = ground(level, x, z);
			if (!Float.isNaN(h) && pool(x, z) > 0.52F) {
				Effects.ring(new Vec3(x, h, z));
			}
		}
	}

	/** 눈에서 바닥을 거쳐 빛에 닿는 길이 꺾이는 자리. */
	private static Vec3 mirror(Vec3 eye, Vec3 light, double ground) {
		double a = eye.y - ground, b = light.y - ground, t = a / (a + b);
		return new Vec3(Mth.lerp(t, eye.x, light.x), ground, Mth.lerp(t, eye.z, light.z));
	}

	/** 유리는 지나치고, 벽에 막히면 아니다. */
	private static boolean open(Minecraft mc, Vec3 from, Vec3 to) {
		Vec3 way = to.subtract(from).normalize();
		for (int i = 0; i < 4; i++) {
			BlockHitResult h = mc.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
			if (h.getType() == HitResult.Type.MISS || h.getLocation().distanceToSqr(to) < 1.8) {
				return true;
			}
			if (!(mc.level.getBlockState(h.getBlockPos()).getBlock() instanceof FramedBlock)) {
				return false;
			}
			from = h.getLocation().add(way.scale(1.05));
		}
		return false;
	}

	static void draw(LevelSubmitContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		float rain = now();
		if (rain <= 0.01F || mc.player == null) {
			return;
		}
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), time = (mc.player.tickCount + partial) * 0.05F;
		Vector3fc sky = ctx.levelState().cameraRenderState.pos == null ? new Vector3f() : mc.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.SKY_COLOR, partial);
		ctx.submitNodeCollector().order(-1).submitCustomGeometry(ctx.poseStack(), FLAT, (pose, out) -> deck(pose, out, sky, cam, time, rain));
		List<float[]> tiles = new ArrayList<>();
		TILES.values().forEach(t -> tiles.add(t.runs));
		ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), FLAT, (pose, out) -> {
			for (float[] f : tiles) {
				for (int i = 0; i < f.length; i += 5) {
					soak(pose, out, f, i, cam, rain, sky);
				}
			}
		});
		List<Smear> smears = new ArrayList<>();
		double g0 = floor;
		List<Vec3> lamps = new ArrayList<>();
		for (List<Glow> l : LIGHTS.values()) {
			for (Glow g : l) {
				if (g.lamp) {
					lamps.add(Vec3.atCenterOf(g.pos).subtract(cam).scale(0.985));
				}
				if (g.seen > 0.02F) {
					smears.add(new Smear(Vec3.atCenterOf(g.pos), g.color, 0.8F, g.seen));
				}
			}
		}
		for (Car c : mc.level.getEntitiesOfClass(Car.class, mc.player.getBoundingBox().inflate(REACH, 6, REACH))) {
			Vec3 at = c.getPosition(partial), f = Vec3.directionFromRotation(0, c.getYRot(partial)), s = new Vec3(-f.z, 0, f.x);
			boolean front = cam.subtract(at).dot(f) > 0;
			for (int k = -1; k <= 1; k += 2) {
				smears.add(new Smear(at.add(f.scale(front ? 2.1 : -2.1)).add(s.scale(k * 0.65)).add(0, 0.75, 0), front ? 0xFFF1D2 : 0xFF3020, 0.3F, 0.8F));
			}
		}
		ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), Halo.TYPE, (pose, out) -> {
			for (Smear s : smears) {
				smear(mc.level, pose, out, s, cam, g0, time, rain);
			}
			Vec3 u = new Vec3(mc.gameRenderer.mainCamera().leftVector()), v = new Vec3(mc.gameRenderer.mainCamera().upVector());
			for (Vec3 at : lamps) {
				Halo.draw(pose, out, at, u.scale(1.7), v.scale(1.7), 0xFFB468, 0.34F * rain);
			}
		});
	}

	private record Smear(Vec3 at, int color, float wide, float power) {
	}

	/** 젖은 바닥 한 줄. 웅덩이는 밤하늘을 비춰 더 어둡고 푸르다. */
	private static void soak(PoseStack.Pose pose, VertexConsumer out, float[] f, int i, Vec3 cam, float rain, Vector3fc sky) {
		float x0 = (float) (f[i] - cam.x), x1 = (float) (f[i + 1] - cam.x), z0 = (float) (f[i + 2] - cam.z), z1 = z0 + 1F / FINE, y = (float) (f[i + 3] + 0.012 - cam.y);
		if (y > 0) {
			return;
		}
		boolean pool = f[i + 4] > 0;
		int a = wash(x0, y, z0, pool, rain, sky), b = wash(x1, y, z0, pool, rain, sky);
		out.addVertex(pose, x0, y, z0).setColor(a);
		out.addVertex(pose, x0, y, z1).setColor(a);
		out.addVertex(pose, x1, y, z1).setColor(b);
		out.addVertex(pose, x1, y, z0).setColor(b);
	}

	/** 비스듬히 볼수록 하늘을 많이 비춘다. */
	private static int wash(float x, float y, float z, boolean pool, float rain, Vector3fc sky) {
		float d = Mth.sqrt(x * x + z * z), k = Math.clamp((WET - d) / 8, 0, 1) * rain, low = 1 + y / Mth.sqrt(d * d + y * y), glance = low * low * low;
		if (!pool) {
			return (int) (255 * k * 0.42F) << 24 | 0x07090D;
		}
		float m = 0.35F + 1.25F * glance;
		return (int) (255 * k * (0.6F + 0.22F * glance)) << 24 | channel(sky.x() * m) << 16 | channel(sky.y() * m) << 8 | channel(sky.z() * m);
	}

	/** 빛 하나가 바닥에 남기는 세로 줄. 물결에 끊겨 토막토막 일렁인다. */
	private static void smear(ClientLevel level, PoseStack.Pose pose, VertexConsumer out, Smear s, Vec3 cam, double ground, float time, float rain) {
		double hc = cam.y - ground, hl = s.at.y - ground, dx = s.at.x - cam.x, dz = s.at.z - cam.z, far = Math.sqrt(dx * dx + dz * dz);
		if (hc < 0.3 || far < 1.5) {
			return;
		}
		double ux = dx / far, uz = dz / far, t0 = hc / (hc + hl), near = hc / (hc + hl * 2.1), end = hc / (hc + hl * 0.42);
		int rows = Math.clamp((int) ((end - near) * far / 0.28), 8, 40);
		double y = ground + 0.03 - cam.y;
		float lastA = 0;
		double lastT = near, lastY = y, lastX = dx * near, lastZ = dz * near;
		// 바로 위의 등은 길게 번지지 않는다
		float close = (float) Math.clamp((far - 2) / 9, 0, 1);
		for (int i = 1; i <= rows; i++) {
			double t = Mth.lerp(i / (double) rows, near, end);
			float k = (float) (t < t0 ? (t - near) / (t0 - near) : (end - t) / (end - t0)), a = k * k * (3 - 2 * k);
			double wx = cam.x + dx * t, wz = cam.z + dz * t;
			float h = ground(level, wx, wz);
			if (Float.isNaN(h) || Math.abs(h - ground) > 0.6) {
				a = 0;
			} else {
				y = h + 0.03 - cam.y;
			}
			float pool = pool(wx, wz), cut = noise(t * far * 3.1 + s.at.x, time * 1.6 + s.at.z);
			a *= (pool > 0.5F ? 1.5F : 0.75F) * (0.3F + 1.3F * cut * cut) * s.power * close * rain * (float) Math.clamp(1.4 - far / REACH, 0, 1);
			double sway = (noise(t * far * 2, time * 2.2 + 9) - 0.5) * 0.16, w0 = s.wide * 0.5 * lastT + 0.03, w1 = s.wide * 0.5 * t + 0.03;
			double px = dx * t + uz * sway, pz = dz * t - ux * sway;
			strip(pose, out, lastX, lastZ, px, pz, lastY, y, -uz, ux, w0 * 1.7, w1 * 1.7, s.color, lastA, a);
			lastA = a;
			lastT = t;
			lastX = px;
			lastZ = pz;
			lastY = y;
		}
	}

	/** 가운데가 밝고 양옆으로 사라지는 띠 한 토막. */
	private static void strip(PoseStack.Pose pose, VertexConsumer out, double x0, double z0, double x1, double z1, double y0, double y1, double rx, double rz, double w0, double w1, int rgb, float a0, float a1) {
		if (a0 + a1 < 0.01F) {
			return;
		}
		int c0 = Math.round(255 * Math.min(1, a0)) << 24 | rgb, c1 = Math.round(255 * Math.min(1, a1)) << 24 | rgb;
		for (int s = -1; s <= 1; s += 2) {
			for (int flip = 0; flip < 2; flip++) {
				float[][] v = {{(float) x0, (float) z0}, {(float) (x0 + rx * w0 * s), (float) (z0 + rz * w0 * s)}, {(float) (x1 + rx * w1 * s), (float) (z1 + rz * w1 * s)}, {(float) x1, (float) z1}};
				int[] c = {c0, rgb, rgb, c1};
				for (int k = 0; k < 4; k++) {
					int q = flip == 0 ? k : 3 - k;
					out.addVertex(pose, v[q][0], (float) (q == 0 || q == 1 ? y0 : y1), v[q][1]).setColor(c[q]);
				}
			}
		}
	}

	private static final int CELLS = 26;

	/** 머리 위를 덮은 구름. 꼭짓점마다 명암을 주어 덩어리가 부드럽게 이어진다. */
	private static void deck(PoseStack.Pose pose, VertexConsumer out, Vector3fc sky, Vec3 cam, float time, float rain) {
		double size = 24, sx = cam.x + time * 9, sz = cam.z + time * 3;
		int ox = Mth.floor(sx / size), oz = Mth.floor(sz / size);
		for (int a = -CELLS / 2; a < CELLS / 2; a++) {
			for (int b = -CELLS / 2; b < CELLS / 2; b++) {
				for (int k = 0; k < 4; k++) {
					int p = ox + a + (k >> 1), q = oz + b + (k == 1 || k == 2 ? 1 : 0);
					double x = p * size - sx, z = q * size - sz, d = Math.sqrt(x * x + z * z) / (size * CELLS / 2);
					float n = noise(p / 2.9, q / 2.9) * 0.6F + noise(p / 1.3 + 7, q / 1.3) * 0.4F, tone = 0.62F + 1.15F * n;
					int alpha = (int) (255 * rain * Math.clamp((0.97 - d) * 2.2, 0, 0.92));
					out.addVertex(pose, (float) x, (float) (74 - 46 * d * d + 12 * n), (float) z).setColor(alpha << 24 | channel(sky.x() * tone) << 16 | channel(sky.y() * tone) << 8 | channel(sky.z() * tone));
				}
			}
		}
	}

	private static int channel(float v) {
		return Math.clamp(Math.round(v * 255), 0, 255);
	}

	/** 비가 오면 하늘이 짙은 청회색으로 가라앉는다. 밤에도 구름이 보일 만큼은 밝다. */
	public static void air(EnvironmentAttributeSystem.Builder b) {
		b.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (v, t) -> blend(v, 0.72F, 0.125F, 0.155F, 0.19F));
		b.addTimeBasedLayer(EnvironmentAttributes.FOG_COLOR, (v, t) -> blend(v, 0.78F, 0.105F, 0.13F, 0.16F));
		b.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_COLOR, (v, t) -> grey(v));
		b.addTimeBasedLayer(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, (v, t) -> grey(v));
		b.addTimeBasedLayer(EnvironmentAttributes.STAR_BRIGHTNESS, (v, t) -> v * (1 - now()));
	}

	/** 구름을 거친 빛은 색이 빠진다. 밤의 보랏빛도 청회색이 된다. */
	private static Vector3fc grey(Vector3fc v) {
		float k = now() * 0.8F, l = v.x() * 0.3F + v.y() * 0.5F + v.z() * 0.2F;
		return new Vector3f(Mth.lerp(k, v.x(), l * 0.95F), Mth.lerp(k, v.y(), l), Mth.lerp(k, v.z(), l * 1.08F));
	}

	private static Vector3fc blend(Vector3fc v, float keep, float r, float g, float b) {
		float k = now();
		if (k <= 0) {
			return v;
		}
		return new Vector3f(Mth.lerp(k, v.x(), Math.max(v.x() * keep, r)), Mth.lerp(k, v.y(), Math.max(v.y() * keep, g)), Mth.lerp(k, v.z(), Math.max(v.z() * keep, b)));
	}

	/** 지금 바닥에 비치는 불빛의 수. */
	public static int glints() {
		return (int) LIGHTS.values().stream().flatMap(List::stream).filter(g -> g.seen > 0.1F).count();
	}

	/** 시험에서 보는 상태. */
	public static String state() {
		int n = 0, seen = 0, pools = 0;
		for (List<Glow> l : LIGHTS.values()) {
			for (Glow g : l) {
				n++;
				seen += g.seen > 0.1F ? 1 : 0;
			}
		}
		for (Tile t : TILES.values()) {
			for (int i = 4; i < t.runs.length; i += 5) {
				pools += t.runs[i] > 0 ? 1 : 0;
			}
		}
		return "빛 " + n + " 비침 " + seen + " 바닥 " + TILES.size() + " 웅덩이 줄 " + pools + " 높이 " + floor;
	}

	private Rain() {
	}
}
