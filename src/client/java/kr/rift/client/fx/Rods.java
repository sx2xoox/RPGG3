package kr.rift.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.fish.Angler;
import kr.rift.net.Packets;
import kr.rift.world.Canvas;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 낚싯줄과 찌. 누가 낚시하든 가까이 있으면 보인다. */
public final class Rods {
	private static final int CYAN = 0x4FE3EC, WHITE = 0xF2FFFF;
	/** 모델에서 낚싯대 끝의 자리(1/16 칸). tools/assets/fishing.py 가 알려 주는 값이다. */
	private static final Vector3f STRAIGHT = new Vector3f(6.112F, 32.973F, 8), BENT = new Vector3f(-0.511F, 31.428F, 8);

	private static final class Seat {
		Packets.Angle now, old;
		int since;
		/** 찌가 잠긴 깊이와 물고기가 끌고 간 자리. */
		double sink;
		Vec3 drag = Vec3.ZERO;
	}

	private static final Map<Integer, Seat> SEATS = new HashMap<>();

	static void accept(Packets.Angle a) {
		if (a.state() < 0) {
			SEATS.remove(a.owner());
			return;
		}
		Seat s = SEATS.computeIfAbsent(a.owner(), k -> new Seat());
		if (s.now == null || s.now.state() != a.state()) {
			s.since = 0;
		}
		s.old = s.now;
		s.now = a;
	}

	/** 내 낚시. 하고 있지 않으면 null. */
	public static Packets.Angle mine() {
		Minecraft mc = Minecraft.getInstance();
		Seat s = mc.player == null ? null : SEATS.get(mc.player.getId());
		return s == null ? null : s.now;
	}

	static void clear() {
		SEATS.clear();
	}

	static void tick(Minecraft mc) {
		SEATS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
		for (Map.Entry<Integer, Seat> e : SEATS.entrySet()) {
			Seat s = e.getValue();
			s.since++;
			boolean fight = s.now.state() == Angler.State.FIGHT.ordinal(), bite = s.now.state() == Angler.State.BITE.ordinal();
			s.sink += ((fight ? 0.32 : bite ? 0.2 + 0.1 * Math.sin(s.since * 1.3) : 0) - s.sink) * 0.4;
			Entity owner = mc.level.getEntity(e.getKey());
			if (fight) {
				// 감을수록 가까워지고, 내달릴 때 좌우로 크게 끈다
				double w = s.now.runs() ? 2.2 : 1.1, t = s.since * (s.now.runs() ? 0.16 : 0.07);
				Vec3 in = new Vec3(owner.getX() - s.now.at().x, 0, owner.getZ() - s.now.at().z), side = new Vec3(-in.z, 0, in.x).normalize();
				Vec3 to = in.scale((1 - s.now.far() / 100) * 0.62).add(side.scale(Math.sin(t) * w));
				s.drag = s.drag.add(to.subtract(s.drag).scale(0.18));
				if (s.since % (s.now.runs() ? 3 : 7) == 0) {
					Effects.ripple(s.now.at().add(s.drag), s.now.runs());
				}
			} else {
				s.drag = Vec3.ZERO;
				if (s.now.state() == Angler.State.WAIT.ordinal() && s.since % 34 == 20 || bite && s.since % 6 == 0) {
					Effects.ripple(s.now.at(), false);
				}
			}
		}
	}

	/** 낚싯대 끝. 내 눈에는 손에 든 모델과 같은 변환을 따라가고, 남의 눈에는 손 위로 뻗은 자리. */
	private static Vec3 tip(Minecraft mc, Entity e, boolean bent, float partial) {
		if (e != mc.player || !mc.options.getCameraType().isFirstPerson()) {
			Vec3 look = Vec3.directionFromRotation(0, e.getYRot()), right = look.cross(new Vec3(0, 1, 0));
			return e.getPosition(partial).add(look.scale(bent ? 1.3 : 1.7)).add(right.scale(0.35)).add(0, bent ? 2.1 : 2.7, 0);
		}
		// 휜 모양은 손에 든 물건이 바뀌어야 보인다. 상태가 아니라 물건을 따른다
		bent = Rift.id("mana_rod_bent").equals(mc.player.getMainHandItem().get(net.minecraft.core.component.DataComponents.ITEM_MODEL));
		Vector3f v = new Vector3f(bent ? BENT : STRAIGHT).div(16).sub(0.5F, 0.5F, 0.5F).mul(0.5F);
		v.rotate(new Quaternionf().rotationXYZ((float) Math.toRadians(8.75), (float) Math.toRadians(-35.16), (float) Math.toRadians(17.45)));
		v.add(6.74F / 16 + 0.56F, 6.26F / 16 - 0.52F, -11.84F / 16 - 0.72F);
		// 손은 시야각 70도로 그려진다. 화면에서 같은 자리에 오도록 맞춘다
		float k = (float) (Math.tan(Math.toRadians(mc.options.fov().get() / 2.0)) / Math.tan(Math.toRadians(35)));
		var cam = mc.gameRenderer.mainCamera();
		Vector3f out = new Vector3f(v.x * k, v.y * k, v.z).rotate(cam.rotation());
		return cam.position().add(out.x, out.y, out.z);
	}

	static void draw(LevelSubmitContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		if (SEATS.isEmpty() || mc.level == null) {
			return;
		}
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Map.Entry<Integer, Seat> en : SEATS.entrySet()) {
			Seat s = en.getValue();
			Entity e = mc.level.getEntity(en.getKey());
			if (e == null || s.now.state() == Angler.State.IDLE.ordinal()) {
				continue;
			}
			boolean fight = s.now.state() == Angler.State.FIGHT.ordinal(), bent = fight || s.now.state() == Angler.State.BITE.ordinal();
			Vec3 from = tip(mc, e, bent, partial), at = s.now.at().add(s.drag);
			float fly = s.now.state() == Angler.State.FLY.ordinal() ? Math.min(1, (s.since + partial) / Angler.FLY) : 1;
			Vec3 end = from.lerp(at, fly).add(0, fly < 1 ? Math.sin(Math.PI * fly) * 2.4 : Math.sin((mc.level.getGameTime() % 1000 + partial) * 0.09) * 0.03 - s.sink, 0);
			// 팽팽할수록 덜 처진다
			double sag = fight ? 0.1 * (1 - s.now.tension() / 100) : fly < 1 ? 0.5 * fly : 1.1;
			Vec3 a = from.subtract(cam), b = end.add(0, 0.3, 0).subtract(cam);
			ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.eyes(Rift.id("textures/fx/beam.png")), (pose, buf) -> {
				thread(pose, buf, a, b, sag, fight ? 0.05 : 0.036, CYAN);
				thread(pose, buf, a, b, sag, 0.018, WHITE);
			});
			BlockPos pos = BlockPos.containing(end.add(0, 0.6, 0));
			MovingBlockRenderState m = new MovingBlockRenderState();
			m.randomSeedPos = m.blockPos = pos;
			m.blockState = Canvas.block("fish_float");
			m.biome = mc.level.getBiome(pos);
			m.cardinalLighting = mc.level.cardinalLighting();
			m.lightEngine = mc.level.getLightEngine();
			PoseStack pose = ctx.poseStack();
			pose.pushPose();
			pose.translate(end.x - cam.x, end.y - cam.y, end.z - cam.z);
			if (bent) {
				pose.rotate(Axis.ZP.rotationDegrees((float) Math.sin(s.since * 0.9) * 16));
			}
			pose.scale(0.62F, 0.62F, 0.62F);
			pose.translate(-0.5, -0.1, -0.5);
			ctx.submitNodeCollector().submitMovingBlock(pose, m, 0);
			pose.popPose();
		}
	}

	private static void thread(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer out, Vec3 a, Vec3 b, double sag, double w, int color) {
		Vec3 last = a;
		for (int i = 1; i <= 18; i++) {
			double t = i / 18.0;
			Vec3 q = a.lerp(b, t).add(0, -sag * 4 * t * (1 - t), 0);
			double k0 = w * (0.25 + last.length() * 0.05), k1 = w * (0.25 + q.length() * 0.05);
			Vec3 side = q.subtract(last).cross(last.add(q)).normalize();
			Effects.quad(pose, out, 0xFF000000 | color, last.subtract(side.scale(k0)), last.add(side.scale(k0)), q.add(side.scale(k1)), q.subtract(side.scale(k1)));
			last = q;
		}
	}

	private Rods() {
	}
}
