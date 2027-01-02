package kr.rift.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import kr.rift.client.ClientState;
import kr.rift.mob.Titan;
import kr.rift.net.Packets;
import kr.rift.world.Alarm;
import kr.rift.world.Roads;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/** 경보 때의 하늘: 도심 위로 길게 찢어진 틈, 거기서 내리치는 번개, 낮게 깔린 안개. */
public final class Tear {
	/** 안개 계산이 없어 멀리 있어도 묻히지 않는다. */
	private static final RenderType FLAT = RenderTypes.debugQuads();
	private static final int HALF = 44, TALL = 9;
	private static final double CELL = 2.3, HIGH = 84, DEEP = 78;
	private static final Random RNG = new Random();

	/** 틈을 이루는 칸: 가로, 세로, 가운데에서의 거리 비율, 색. */
	private record Cell(float x, float y, float edge, int color) {
	}

	private record Bolt(List<Vec3> path, double width, int life, int[] age) {
	}

	private static final List<Cell> CELLS = cells();
	private static final List<Bolt> BOLTS = new ArrayList<>();
	/** 하늘이 물든 정도와 틈이 벌어진 정도. */
	private static float level, levelO, gap, gapO;
	/** 하늘 교차로 위에 올라와 있는가. 경보와 상관없이 틈이 벌어져 있다. */
	private static boolean aloft;
	/** 무지개동산 안인가. 틈은 없고, 먹구름 속에서 번개가 친다. */
	private static boolean storm;
	/** 방금 친 번개가 구름을 비추는 정도와 그 방향. */
	private static float flash;
	private static double flashAt;

	public static boolean aloft() {
		return aloft;
	}
	private static Packets.Alarm last = Packets.Alarm.NONE;

	static void clear() {
		level = levelO = gap = gapO = 0;
		BOLTS.clear();
	}

	private static int mix(int a, int b, int c) {
		int h = a * 0x1f1f1f1f ^ b * 0x27d4eb2d ^ c * 0x165667b1;
		h = (h ^ h >>> 15) * 0x2c1b3c6d;
		return (h ^ h >>> 12) & 0x7fffffff;
	}

	/** 결정 절벽을 들여다보는 듯한 틈. 비스듬한 면을 네댓 칸씩 묶어 칠하고, 위쪽 가장자리만 보랏빛이다. */
	private static List<Cell> cells() {
		List<Cell> out = new ArrayList<>();
		int[] ice = {0x2FA3B8, 0x58D3DF, 0x8FEFF2};
		for (int a = -HALF; a <= HALF; a++) {
			double f = Math.abs(a) / (double) HALF, mid = Math.sin(a * 0.11) * 1.6 + (mix(Math.floorDiv(a, 6), 0, 1) % 5 - 2) * 0.7;
			double base = TALL * Math.pow(1 - f, 1.05) * 0.5 + 0.5;
			// 위아래가 따로 들쭉날쭉하다. 군데군데 길게 째진 가지가 나온다
			double up = base + rag(a, 2) * (1 - f), down = base + rag(a, 5) * (1 - f) * 1.25;
			for (int b = -TALL - 12; b <= TALL + 12; b++) {
				double half = b > mid ? up : down, d = (b - mid) / half;
				if (Math.abs(d) > 1) {
					continue;
				}
				double in = 1 - Math.abs(d);
				int facet = mix(Math.floorDiv(a * 2 + b * 3, 9), Math.floorDiv(b, 5), 3) % 3;
				int c = in * half < 1.05 ? d > 0 ? 0x8B62E8 : 0x1C6C82 : in > 0.7 && f < 0.5 ? 0xDDFDFC : ice[Math.min(2, facet + (in > 0.45 && f < 0.7 ? 1 : 0))];
				out.add(new Cell(a, b, (float) Math.abs(d), c));
			}
		}
		return List.copyOf(out);
	}

	private static double rag(int a, int salt) {
		int tooth = mix(Math.floorDiv(a + salt, 5), 1, salt) % 10, at = Math.floorMod(a + salt, 5);
		double spike = tooth > 6 ? (tooth - 4) * 1.9 * (1 - Math.abs(at - 2) / 2.2) : 0;
		return Math.max(spike, mix(Math.floorDiv(a, 2), 2, salt) % 4 * 0.7);
	}

	// ---------------------------------------------------------------- 시간

	static void tick(Minecraft mc) {
		Packets.Alarm a = ClientState.alarm;
		if (a.state() != Alarm.NONE) {
			last = a;
		}
		levelO = level;
		gapO = gap;
		boolean under = mc.player != null && kr.rift.world.Tunnel.INSIDE.contains(mc.player.position());
		cave = Math.clamp(cave + (under ? 0.06F : -0.06F), 0, 1);
		aloft = mc.player != null && kr.rift.world.Sky.aloft(mc.player.position());
		storm = mc.player != null && ClientState.raid.in() && kr.rift.world.Park.INSIDE.contains(mc.player.position());
		float want = aloft || storm ? 1 : switch (a.state()) {
			case Alarm.WARN -> 0.55F;
			case Alarm.FIGHT, Alarm.GIANT -> 1;
			default -> 0;
		};
		level += Math.clamp(want - level, -0.008F, want == 1 ? 0.05F : 0.006F);
		float open = aloft ? 1 : storm ? 0 : a.state() == Alarm.WARN ? 0.1F : want;
		gap += Math.clamp(open - gap, -0.02F, open == 1 ? 0.045F : 0.004F);
		BOLTS.removeIf(b -> ++b.age[0] >= b.life);
		flash *= 0.82F;
		if (storm) {
			thunder(mc);
			return;
		}
		if (mc.player == null || gap < 0.03F) {
			return;
		}
		double far = mc.player.position().subtract(site()).horizontalDistance();
		int tick = mc.player.tickCount;
		if (!aloft && a.state() == Alarm.WARN && tick % 84 == 0 && far < 500) {
			Sounds.play(mc.player.position().add(site().subtract(mc.player.position()).normalize().scale(Math.min(far, 14))).add(0, 6, 0), "siren");
		}
		if (RNG.nextFloat() < 0.05F + 0.12F * gap) {
			boolean down = RNG.nextInt(3) > 0;
			double x = (RNG.nextDouble() - 0.5) * 50 * gap;
			Vec3 from = on(x, 0);
			Vec3 to = down ? from.add(RNG.nextGaussian() * 14, -34 - RNG.nextDouble() * 22, RNG.nextGaussian() * 14) : on(x + (RNG.nextBoolean() ? 1 : -1) * (28 + RNG.nextDouble() * 30), (RNG.nextDouble() - 0.6) * 26);
			strike(from, to, down ? 0.62 : 0.5, 8, 2);
			if (gap > 0.5F && RNG.nextInt(7) == 0 && far < 260) {
				Sounds.play(mc.player.position().add(from.subtract(mc.player.position()).normalize().scale(12)), "thunder");
			}
		}
		if (gap > 0.5F && tick % 4 == 0) {
			// 한가운데에서는 번개가 끊이지 않는다
			Vec3 from = on(RNG.nextGaussian() * 3, 0);
			strike(from, from.add(RNG.nextGaussian() * 7, -46, RNG.nextGaussian() * 7), 0.8, 5, 1);
		}
		if (aloft) {
			embers(mc);
		}
		if (!aloft && gap > 0.5F && far < 70 && RNG.nextInt(26) == 0) {
			var heads = Roads.heads(last.i(), last.j()).stream().filter(h -> !h.walk()).toList();
			if (!heads.isEmpty()) {
				Roads.Head h = heads.get(RNG.nextInt(Math.min(2, heads.size())));
				Vec3 at = new Vec3(h.x() + 0.5, h.y() + 0.9, h.z() + 0.5);
				Effects.sparks(at, new Vec3(0, 0.6, 0), 12, 1.1, 0xFFA23C);
			}
		}
	}

	/** 공원 북쪽 하늘에서 갈래진 번개가 내리친다. */
	private static void thunder(Minecraft mc) {
		if (RNG.nextInt(34) != 0) {
			return;
		}
		double a = Math.toRadians(-90 + (RNG.nextDouble() - 0.5) * (RNG.nextInt(3) == 0 ? 300 : 120)), r = 150 + RNG.nextDouble() * 60;
		Vec3 from = mc.player.position().add(Math.cos(a) * r, 92 + RNG.nextDouble() * 24, Math.sin(a) * r);
		strike(from, from.add(RNG.nextGaussian() * 16, -72 - RNG.nextDouble() * 20, RNG.nextGaussian() * 16), 1.15, 11, 3);
		// 구름을 타고 옆으로 번지는 가지
		for (int s = -1; s <= 1; s += 2) {
			strike(from, from.add(-Math.sin(a) * s * (34 + RNG.nextDouble() * 30), -6 - RNG.nextDouble() * 14, Math.cos(a) * s * (34 + RNG.nextDouble() * 30)), 0.7, 9, 2);
		}
		flash = 1;
		flashAt = Math.atan2(from.z - mc.player.getZ(), from.x - mc.player.getX());
		if (RNG.nextInt(3) == 0) {
			Sounds.play(mc.player.position().add(from.subtract(mc.player.position()).normalize().scale(13)), "thunder");
		}
	}

	private static double noise(double x, double y, int salt) {
		int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
		double fx = x - ix, fy = y - iy;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		double a = mix(ix, iy, salt) % 1000, b = mix(ix + 1, iy, salt) % 1000, c = mix(ix, iy + 1, salt) % 1000, d = mix(ix + 1, iy + 1, salt) % 1000;
		return ((a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy) / 1000;
	}

	private static final int AROUND = 80, UP = 16;

	/** 머리 위를 덮은 먹구름 한 자리의 색. 낮은 쪽은 안개에 잠긴다. */
	private static int cloud(int i, int j, float time) {
		double az = Math.TAU * (i % AROUND) / AROUND, el = Math.toRadians(-4 + 94.0 * j / UP), t = 1.5 / (Math.sin(Math.max(0.05, el)) + 0.32), x = Math.cos(az) * t, y = Math.sin(az) * t;
		double n = noise(x * 2.1 + time, y * 2.1, 41) * 0.62 + noise(x * 5.3 + time * 1.7, y * 5.3, 42) * 0.38, k = Math.clamp((n - 0.3) * 2.2, 0, 1);
		double low = Math.clamp(1 - (el - 0.06) / 0.5, 0, 1), turn = Math.cos(az - flashAt), lit = flash * Math.pow(Math.max(0, turn), 6) * Math.max(0, 1 - Math.abs(el - 0.45) * 1.6) * (0.35 + k);
		double r = 15 + 30 * k, g = 24 + 44 * k, b = 33 + 52 * k;
		r += (20 - r) * low * 0.7 + 60 * lit;
		g += (42 - g) * low * 0.7 + 150 * lit;
		b += (55 - b) * low * 0.7 + 160 * lit;
		return (int) Math.min(255, r) << 16 | (int) Math.min(255, g) << 8 | (int) Math.min(255, b);
	}

	private static void clouds(LevelSubmitContext ctx, Minecraft mc, float partial) {
		float k = Mth.lerp(partial, levelO, level), time = (mc.player.tickCount + partial) * 0.0011F;
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		List<Bolt> bolts = List.copyOf(BOLTS);
		ctx.submitNodeCollector().order(-1).submitCustomGeometry(ctx.poseStack(), FLAT, (pose, out) -> {
			int alpha = Math.round(255 * k) << 24;
			for (int j = 0; j < UP; j++) {
				for (int i = 0; i < AROUND; i++) {
					for (int q = 0; q < 4; q++) {
						int a = i + (q == 1 || q == 2 ? 1 : 0), b = j + (q >= 2 ? 1 : 0);
						double az = Math.TAU * a / AROUND, el = Math.toRadians(-4 + 94.0 * b / UP);
						corner(pose, out, new Vec3(Math.cos(az) * Math.cos(el), Math.sin(el), Math.sin(az) * Math.cos(el)).scale(300), alpha | cloud(a, b, time));
					}
				}
			}
			bolts(pose, out, bolts, cam, 1);
		});
	}

	/** 갈라진 금에서 튀는 불티. 달아오른 블록이 보이는 자리에서만 튄다. */
	private static void embers(Minecraft mc) {
		for (int i = 0; i < 5; i++) {
			net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(mc.player.getX() + RNG.nextGaussian() * 11, kr.rift.world.Sky.TOP - 1, mc.player.getZ() + RNG.nextGaussian() * 11);
			if (mc.level.getBlockState(at).is(kr.rift.block.RiftBlocks.get("rift_ember")) && mc.level.getBlockState(at.above()).isAir()) {
				Effects.sparks(Vec3.atCenterOf(at).add(0, 0.7, 0), new Vec3(0, -1, 0), 3, 1.1, 0xFF9A3C);
			}
		}
	}

	private static void strike(Vec3 from, Vec3 to, double width, int life, int forks) {
		List<Vec3> path = new ArrayList<>();
		int n = Math.max(5, (int) (from.distanceTo(to) / 4));
		double j = from.distanceTo(to) / n * 0.42;
		for (int i = 0; i <= n; i++) {
			Vec3 p = from.lerp(to, i / (double) n);
			path.add(i == 0 ? p : p.add(RNG.nextGaussian() * j, RNG.nextGaussian() * j * 0.6, RNG.nextGaussian() * j));
		}
		BOLTS.add(new Bolt(path, width, life, new int[1]));
		for (int k = 0; k < forks; k++) {
			Vec3 at = path.get(1 + RNG.nextInt(n - 2));
			strike(at, at.add(to.subtract(from).scale(0.25 + RNG.nextDouble() * 0.2)).add(RNG.nextGaussian() * 11, 0, RNG.nextGaussian() * 11), width * 0.5, life - 1, 0);
		}
	}

	// ---------------------------------------------------------------- 자리

	private static Vec3 site() {
		if (aloft) {
			return kr.rift.world.Sky.ARENA;
		}
		return new Vec3(Roads.x(last.i()), Roads.Y, Roads.z(last.j()));
	}

	/** 틈 위의 점. 거인이 선 길 위쪽 하늘에 비스듬히 걸려 있다. */
	private static Vec3 on(double x, double y) {
		int arm = aloft ? 0 : last.arm();
		Vec3 f = new Vec3(Roads.DX[arm], 0, Roads.DZ[arm]), r = new Vec3(-f.z, 0, f.x);
		return site().add(f.scale(DEEP)).add(0, HIGH, 0).add(r.scale(x * 0.95 - 44 - y * 0.25)).add(f.scale(-y * 0.35)).add(0, y * 0.9 + x * 0.27, 0);
	}

	// ---------------------------------------------------------------- 그리기

	/** 시야 밖이라 아직 그려지지 않은 터널 끝이 하얗게 뚫려 보이지 않게 어둠으로 막는다. */
	private static void shut(LevelSubmitContext ctx, Minecraft mc) {
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		double x = cam.x + mc.options.getEffectiveRenderDistance() * 16 * 0.8, z = kr.rift.world.Tunnel.Z + 0.5;
		if (cam.x < 1900 || Math.abs(cam.z - z) > 220 || x < 2236 || x > 2392) {
			return;
		}
		ctx.submitNodeCollector().order(-1).submitCustomGeometry(ctx.poseStack(), FLAT, (pose, out) -> {
			Vec3 a = new Vec3(x, 50, z - 24).subtract(cam), b = new Vec3(x, 77, z - 24).subtract(cam), c = new Vec3(x, 77, z + 33).subtract(cam), d = new Vec3(x, 50, z + 33).subtract(cam);
			quad(pose, out, 0xFF0B151A, a, b, c, d);
		});
	}

	static void draw(LevelSubmitContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			shut(ctx, mc);
		}
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), g = Mth.lerp(partial, gapO, gap);
		if (storm && mc.player != null) {
			clouds(ctx, mc, partial);
			return;
		}
		if (g < 0.01F || mc.player == null || ClientState.raid.in() && !aloft) {
			return;
		}
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		// 아주 멀면 시야 끝 안쪽으로 당겨 그린다. 보이는 크기는 그대로다
		double k = Math.min(1, 300 / on(0, 0).distanceTo(cam));
		float beat = 0.9F + 0.1F * Mth.sin((mc.player.tickCount + partial) * 0.13F);
		List<Bolt> bolts = List.copyOf(BOLTS);
		// 가까운 빛무리가 깊이를 남기므로 하늘을 가장 먼저 그린다
		ctx.submitNodeCollector().order(-1).submitCustomGeometry(ctx.poseStack(), FLAT, (pose, out) -> {
			Vec3 c = on(0, 0).subtract(cam).scale(k), u = on(1, 0).subtract(on(0, 0)).scale(k), v = on(0, 1).subtract(on(0, 0)).scale(k);
			Halo.draw(pose, out, c.add(c.normalize().scale(4)), u.scale(150), v.scale(95), 0x1F8AA0, 0.42F * g * beat);
			Halo.draw(pose, out, c.add(c.normalize().scale(3)), u.scale(70), v.scale(46), 0x6FE6EE, 0.5F * g * beat);
			for (Cell e : CELLS) {
				if (e.edge > g && Math.abs(e.y) > 0.5F || Math.abs(e.x) > HALF * (0.25F + 0.75F * g)) {
					continue;
				}
				double x = e.x * CELL, y = e.y * CELL;
				Vec3 p = c.add(u.scale(x)).add(v.scale(y)), a = u.scale(CELL / 2 + 0.02), b = v.scale(CELL / 2 + 0.02);
				quad(pose, out, 0xFF000000 | dim(e.color, beat), p.subtract(a).add(b), p.subtract(a).subtract(b), p.add(a).subtract(b), p.add(a).add(b));
			}
			for (Titan m : mc.level.getEntitiesOfClass(Titan.class, mc.player.getBoundingBox().inflate(160))) {
				// 거인의 뒤쪽 안개가 밝아 몸이 그림자로 드러난다
				Vec3 at = m.getPosition(partial).add(0, 15, 0).subtract(cam), n = at.normalize(), side = n.cross(new Vec3(0, 1, 0)).normalize();
				Halo.draw(pose, out, at.add(n.scale(13)), side.scale(34), side.cross(n).scale(30), 0x3FA9BC, 0.62F * g);
			}
			Halo.draw(pose, out, c.subtract(c.normalize().scale(2)), u.scale(34), v.scale(26), 0xE8FFFF, 0.75F * g * beat);
			bolts(pose, out, bolts, cam, k);
		});
		suns(ctx, mc, cam, partial);
		if (aloft) {
			fires(ctx, mc, cam, partial);
			return;
		}
		double far = cam.subtract(site()).horizontalDistance();
		if (g > 0.3F && far < 90) {
			float t = (mc.player.tickCount + partial) * 0.01F;
			ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), Halo.TYPE, (pose, out) -> {
				for (int i = 0; i < 26; i++) {
					// 길을 따라 낮게 흐르는 안개
					double along = ((i * 37 % 30) + 17) * (i % 4 < 2 ? 1 : -1) + Math.sin(t + i) * 4, off = (i * 13 % 9) - 4, y = 0.3 + i % 4 * 0.26;      // 눈높이보다 낮게
					Vec3 p = site().add(i % 2 == 0 ? along : off, y, i % 2 == 0 ? off : along).subtract(cam);
					Halo.draw(pose, out, p, new Vec3(9 + i % 3 * 2, 0, 0), new Vec3(0, 0, 9 + i % 3 * 2), 0x1D7E8E, 0.17F * g);
				}
			});
		}
	}

	private static void bolts(PoseStack.Pose pose, VertexConsumer out, List<Bolt> bolts, Vec3 cam, double k) {
		for (Bolt b : bolts) {
			float fade = 1 - b.age[0] / (float) b.life;
			for (int pass = 0; pass < 2; pass++) {
				double w = b.width * (pass == 0 ? 2.6 : 0.8) * (0.4 + 0.6 * fade);
				int col = (int) (255 * fade * (pass == 0 ? 0.38F : 1)) << 24 | (pass == 0 ? 0x4FD5E6 : 0xF2FFFF);
				for (int i = 0; i + 1 < b.path.size(); i++) {
					Vec3 p = b.path.get(i).subtract(cam).scale(k), q = b.path.get(i + 1).subtract(cam).scale(k);
					Vec3 side = q.subtract(p).cross(p).normalize().scale(w * k * (1 - 0.55 * i / b.path.size()));
					quad(pose, out, col, p.add(side), p.subtract(side), q.subtract(side), q.add(side));
				}
			}
		}
	}

	/** 군주의 가슴에 박힌 태양. 둘레가 번지고, 발밑으로 빛살이 떨어진다. */
	private static void suns(LevelSubmitContext ctx, Minecraft mc, Vec3 cam, float partial) {
		for (kr.rift.mob.Archon m : mc.level.getEntitiesOfClass(kr.rift.mob.Archon.class, mc.player.getBoundingBox().inflate(120))) {
			if (!m.isAlive() || m.action() == kr.rift.mob.Archon.RISE && m.actionTime < kr.rift.mob.Archon.RISE_HIT) {
				continue;
			}
			float yaw = Mth.rotLerp(partial, m.yBodyRotO, m.yBodyRot), hot = m.open() ? 1.7F : m.action() == kr.rift.mob.Archon.STAGGER ? 1.3F : 1, beat = 0.92F + 0.08F * Mth.sin((m.tickCount + partial) * 0.5F);
			Vec3 f = Vec3.directionFromRotation(0, yaw), r = new Vec3(-f.z, 0, f.x), at = m.getPosition(partial).add(f.scale(2)).add(0, 8.9, 0).subtract(cam), n = at.normalize(), side = n.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(n);
			if (n.dot(f) > 0.25) {
				continue;      // 등 뒤에서는 몸에 가린다
			}
			ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), Halo.TYPE, (pose, out) -> {
				Vec3 c = at.subtract(n.scale(0.8));
				Halo.draw(pose, out, c, side.scale(4.2 * hot), up.scale(4.2 * hot), 0xFF7A1E, 0.5F * beat);
				Halo.draw(pose, out, c, side.scale(1.9 * hot), up.scale(1.9 * hot), 0xFFD27A, 0.8F * beat);
				for (int i = 0; i < 5; i++) {
					// 끝으로 갈수록 넓고 옅은 빛살
					Vec3 way = r.scale((i - 2) * 0.42).add(f.scale(0.35 + (i % 2) * 0.25)).add(0, -1, 0).normalize(), tip = at.add(way.scale(9.5)), w = way.cross(tip).normalize();
					int c0 = Math.round(70 * beat * hot) << 24 | 0xFFB25A, c1 = 0xFF7A1E;
					corner(pose, out, at.add(w.scale(0.35)), c0);
					corner(pose, out, at.subtract(w.scale(0.35)), c0);
					corner(pose, out, tip.subtract(w.scale(1.1)), c1);
					corner(pose, out, tip.add(w.scale(1.1)), c1);
				}
			});
		}
	}

	/** 금에서 오르는 불길. 바닥이 번지고, 혀 모양의 불꽃 몇 장이 따로 흔들린다. */
	private static void fires(LevelSubmitContext ctx, Minecraft mc, Vec3 cam, float partial) {
		float t = mc.player.tickCount + partial;
		ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), Halo.TYPE, (pose, out) -> {
			int i = 0;
			for (Vec3 f : kr.rift.world.Sky.FIRES) {
				Vec3 at = f.subtract(cam);
				i++;
				float beat = 0.85F + 0.15F * Mth.sin(t * 0.21F + i * 2.1F), big = 0.7F + i % 3 * 0.35F;
				Halo.draw(pose, out, at.add(0, 1.06, 0), new Vec3(4.2 * big, 0, 0), new Vec3(0, 0, 4.2 * big), 0xFF7A1E, 0.42F * beat);
				Vec3 side = at.cross(new Vec3(0, 1, 0)).normalize();
				Halo.draw(pose, out, at.add(0, 1, 0), side.scale(2.4 * big), new Vec3(0, 1.8 * big, 0), 0xFF8A2A, 0.34F * beat);
				if (i % 3 == 0) {
					continue;      // 몇 군데는 달아오르기만 한다
				}
				for (int k = 0; k < 5; k++) {
					double off = (k - 2) * 0.42 * big, tall = (1.9 - Math.abs(k - 2) * 0.5) * big * (0.75 + 0.35 * Mth.sin(t * 0.33F + k * 1.9F + i)), lean = Mth.sin(t * 0.17F + k + i) * 0.2;
					Vec3 a = at.add(side.scale(off)), w = side.scale(0.3 * big), mid = a.add(side.scale(lean)).add(0, tall * 0.45, 0), tip = a.add(side.scale(lean * 2)).add(0, tall, 0);
					int c0 = 0xB0FFB04A, c1 = 0x90FF7A1E, c2 = 0x00FF4A10;
					corner(pose, out, a.subtract(w), c0);
					corner(pose, out, a.add(w), c0);
					corner(pose, out, mid.add(w.scale(0.8)), c1);
					corner(pose, out, mid.subtract(w.scale(0.8)), c1);
					corner(pose, out, mid.subtract(w.scale(0.8)), c1);
					corner(pose, out, mid.add(w.scale(0.8)), c1);
					corner(pose, out, tip.add(w.scale(0.1)), c2);
					corner(pose, out, tip.subtract(w.scale(0.1)), c2);
				}
			}
		});
	}

	private static void corner(PoseStack.Pose pose, VertexConsumer out, Vec3 v, int c) {
		out.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(c);
	}

	private static int dim(int c, float k) {
		return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer out, int c, Vec3... p) {
		for (Vec3 v : p) {
			out.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(c);
		}
	}

	// ---------------------------------------------------------------- 공기

	private static float now() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null || ClientState.raid.in() && !aloft && !storm || mc.player.getY() < Roads.Y - 9 ? 0 : Mth.lerp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), levelO, level);
	}

	private static Vector3fc blend(Vector3fc was, float r, float g, float b) {
		float k = now();
		return k <= 0 ? was : new Vector3f(Mth.lerp(k, was.x(), r), Mth.lerp(k, was.y(), g), Mth.lerp(k, was.z(), b));
	}

	/** 갈마재터널 안에 있는 정도. 결정 빛이 벽에 번져 아주 어둡지는 않다. */
	private static float cave;

	private static Vector3fc mix(Vector3fc was, float k, float r, float g, float b) {
		return k <= 0 ? was : new Vector3f(Mth.lerp(k, was.x(), r), Mth.lerp(k, was.y(), g), Mth.lerp(k, was.z(), b));
	}

	public static void air(EnvironmentAttributeSystem.Builder b) {
		b.addTimeBasedLayer(EnvironmentAttributes.FOG_COLOR, (v, t) -> mix(v, cave, 0.03F, 0.075F, 0.09F));
		b.addTimeBasedLayer(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, (v, t) -> mix(v, cave, 0.2F, 0.29F, 0.32F));
		b.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (v, t) -> blend(v, 0.035F, 0.07F, 0.115F));
		b.addTimeBasedLayer(EnvironmentAttributes.FOG_COLOR, (v, t) -> blend(v, 0.07F, 0.15F, 0.2F));
		b.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_COLOR, (v, t) -> blend(v, 0.5F, 0.76F, 0.9F));
		b.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR, (v, t) -> Mth.lerp(now(), v, Math.min(v, 0.34F)));
		// 교차로 위에서는 먼 건물이 안개에 잠기고 땅은 보이지 않는다
		b.addTimeBasedLayer(EnvironmentAttributes.FOG_START_DISTANCE, (v, t) -> aloft || storm ? Mth.lerp(now(), v, aloft ? 34F : 46F) : v);
		b.addTimeBasedLayer(EnvironmentAttributes.FOG_END_DISTANCE, (v, t) -> aloft || storm ? Mth.lerp(now(), v, aloft ? 175F : 250F) : v);
		b.addTimeBasedLayer(EnvironmentAttributes.STAR_BRIGHTNESS, (v, t) -> v * (1 - now()));
		b.addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (v, t) -> now() <= 0 ? v : new Vector4f(v.x(), v.y(), v.z(), v.w() * (1 - now())));
		b.addTimeBasedLayer(EnvironmentAttributes.CLOUD_COLOR, (v, t) -> now() <= 0 ? v : new Vector4f(Mth.lerp(now(), v.x(), 0.13F), Mth.lerp(now(), v.y(), 0.2F), Mth.lerp(now(), v.z(), 0.26F), storm ? 0 : v.w()));
		// 해와 달은 지평선 아래로 숨긴다
		b.addTimeBasedLayer(EnvironmentAttributes.SUN_ANGLE, (v, t) -> now() > 0.5F ? 180F : v);
		b.addTimeBasedLayer(EnvironmentAttributes.MOON_ANGLE, (v, t) -> now() > 0.5F ? 180F : v);
	}

	private Tear() {
	}
}
