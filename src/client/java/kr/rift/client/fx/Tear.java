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
		float want = switch (a.state()) {
			case Alarm.WARN -> 0.55F;
			case Alarm.FIGHT, Alarm.GIANT -> 1;
			default -> 0;
		};
		level += Math.clamp(want - level, -0.008F, want == 1 ? 0.05F : 0.006F);
		float open = a.state() == Alarm.WARN ? 0.1F : want;
		gap += Math.clamp(open - gap, -0.02F, open == 1 ? 0.045F : 0.004F);
		BOLTS.removeIf(b -> ++b.age[0] >= b.life);
		if (mc.player == null || gap < 0.03F) {
			return;
		}
		double far = mc.player.position().subtract(site()).horizontalDistance();
		int tick = mc.player.tickCount;
		if (a.state() == Alarm.WARN && tick % 84 == 0 && far < 500) {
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
		if (gap > 0.5F && far < 70 && RNG.nextInt(26) == 0) {
			var heads = Roads.heads(last.i(), last.j()).stream().filter(h -> !h.walk()).toList();
			if (!heads.isEmpty()) {
				Roads.Head h = heads.get(RNG.nextInt(Math.min(2, heads.size())));
				Vec3 at = new Vec3(h.x() + 0.5, h.y() + 0.9, h.z() + 0.5);
				Effects.sparks(at, new Vec3(0, 0.6, 0), 12, 1.1, 0xFFA23C);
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
		return new Vec3(Roads.x(last.i()), Roads.Y, Roads.z(last.j()));
	}

	/** 틈 위의 점. 거인이 선 길 위쪽 하늘에 비스듬히 걸려 있다. */
	private static Vec3 on(double x, double y) {
		Vec3 f = new Vec3(Roads.DX[last.arm()], 0, Roads.DZ[last.arm()]), r = new Vec3(-f.z, 0, f.x);
		return site().add(f.scale(DEEP)).add(0, HIGH, 0).add(r.scale(x * 0.95 - 44 - y * 0.25)).add(f.scale(-y * 0.35)).add(0, y * 0.9 + x * 0.27, 0);
	}

	// ---------------------------------------------------------------- 그리기

	static void draw(LevelSubmitContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), g = Mth.lerp(partial, gapO, gap);
		if (g < 0.01F || mc.player == null || ClientState.raid.in()) {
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
		});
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
		return mc.player == null || ClientState.raid.in() || mc.player.getY() < Roads.Y - 9 ? 0 : Mth.lerp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), levelO, level);
	}

	private static Vector3fc blend(Vector3fc was, float r, float g, float b) {
		float k = now();
		return k <= 0 ? was : new Vector3f(Mth.lerp(k, was.x(), r), Mth.lerp(k, was.y(), g), Mth.lerp(k, was.z(), b));
	}

	public static void air(EnvironmentAttributeSystem.Builder b) {
		b.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (v, t) -> blend(v, 0.035F, 0.07F, 0.115F));
		b.addTimeBasedLayer(EnvironmentAttributes.FOG_COLOR, (v, t) -> blend(v, 0.07F, 0.15F, 0.2F));
		b.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_COLOR, (v, t) -> blend(v, 0.5F, 0.76F, 0.9F));
		b.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR, (v, t) -> Mth.lerp(now(), v, Math.min(v, 0.34F)));
		b.addTimeBasedLayer(EnvironmentAttributes.STAR_BRIGHTNESS, (v, t) -> v * (1 - now()));
		b.addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (v, t) -> now() <= 0 ? v : new Vector4f(v.x(), v.y(), v.z(), v.w() * (1 - now())));
		b.addTimeBasedLayer(EnvironmentAttributes.CLOUD_COLOR, (v, t) -> now() <= 0 ? v : new Vector4f(Mth.lerp(now(), v.x(), 0.13F), Mth.lerp(now(), v.y(), 0.2F), Mth.lerp(now(), v.z(), 0.26F), v.w()));
		// 해와 달은 지평선 아래로 숨긴다
		b.addTimeBasedLayer(EnvironmentAttributes.SUN_ANGLE, (v, t) -> now() > 0.5F ? 180F : v);
		b.addTimeBasedLayer(EnvironmentAttributes.MOON_ANGLE, (v, t) -> now() > 0.5F ? 180F : v);
	}

	private Tear() {
	}
}
