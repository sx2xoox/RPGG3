package kr.rift.client.ride;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.client.fx.Halo;
import kr.rift.client.mob.Rig;
import kr.rift.ride.Ride;
import kr.rift.ride.Vehicle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 바이크와 차. 바퀴가 굴러간 만큼 돌고, 도는 쪽으로 기울고, 달리면 배기구에서 푸른 불꽃이 나온다. */
public final class VehicleRenderer extends EntityRenderer<Vehicle, VehicleRenderer.State> {
	private static final Map<Ride, Rig> RIGS = new EnumMap<>(Ride.class);
	private static final Identifier FLAME = Rift.id("textures/fx/beam.png");
	private static final RenderType BOX = RenderTypes.entityCutout(Rift.id("textures/mob/topcase.png")), BOX_GLOW = RenderTypes.eyes(Rift.id("textures/mob/topcase_glow.png"));
	private static Rig box;
	private static final int CYAN = 0x6FF0F2;

	public static final class State extends EntityRenderState {
		float yaw, lean, steer, pitch, rolled, power, age;
		boolean boost, load;
	}

	private final Ride ride;
	private final Rig rig;
	private final RenderType solid, glow;

	public VehicleRenderer(EntityRendererProvider.Context ctx, Ride ride) {
		super(ctx);
		this.ride = ride;
		rig = RIGS.computeIfAbsent(ride, r -> new Rig(r.id()));
		solid = RenderTypes.entityCutout(Rift.id("textures/mob/" + ride.id() + ".png"));
		glow = RenderTypes.eyes(Rift.id("textures/mob/" + ride.id() + "_glow.png"));
		shadowRadius = ride.boat() ? 0 : ride == Ride.BIKE ? 0.7F : 1.6F;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Vehicle v, float partial) {
		return v.getBoundingBox().inflate(ride.reach + 0.6);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(Vehicle v, State s, float partial) {
		super.extractRenderState(v, s, partial);
		s.yaw = Mth.rotLerp(partial, v.yRotO, v.getYRot());
		s.lean = Mth.lerp(partial, v.leanO, v.lean);
		s.steer = Mth.lerp(partial, v.steerO, v.steer);
		s.pitch = Mth.lerp(partial, v.pitchO, v.pitch);
		s.rolled = Mth.lerp(partial, v.rolledO, v.rolled);
		s.boost = v.boosting();
		s.load = ride == Ride.BIKE && (v.load() > 0 || kr.rift.client.hud.DeliveryScreen.shows(v));
		s.power = v.isVehicle() ? s.boost ? 1.6F : Math.clamp(Math.abs(v.speed) / ride.top, 0.12F, 1) : 0;
		s.age = v.tickCount + partial;
	}

	@Override
	public void submit(State s, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera) {
		stack.pushPose();
		stack.rotate(Axis.YP.rotationDegrees(180 - s.yaw));
		stack.rotate(Axis.XP.rotationDegrees(s.pitch));
		stack.rotate(Axis.ZP.rotationDegrees(ride.open() ? -s.lean : 0));
		stack.scale(ride.scale, ride.scale, ride.scale);
		Rig.Pose pose = rig.pose();
		float r = ride == Ride.SUV ? 6.8F / 16 : 5.5F / 16, spin = -s.rolled / ride.scale / r * Mth.RAD_TO_DEG % 360;
		if (ride == Ride.BIKE) {
			pose.turn("fork", 0, -s.steer * 0.6F, 0).turn("front", spin, 0, 0).turn("back", spin, 0, 0);
		} else if (!ride.boat()) {
			// 차체만 기울고 바퀴는 땅에 붙어 있다
			pose.turn("body", 0, 0, -s.lean * 0.16F);
			for (String w : new String[] {"fl", "fr", "bl", "br"}) {
				pose.turn(w, spin, w.startsWith("f") ? -s.steer : 0, s.lean * 0.16F);
			}
		}
		rig.draw(stack, pose, s.lightCoords, OverlayTexture.NO_OVERLAY, -1, (at, body, lit) -> {
			out.submitCustomGeometry(at, solid, body::accept);
			out.submitCustomGeometry(at, glow, lit::accept);
		});
		if (s.load) {
			if (box == null) {
				box = new Rig("topcase");
			}
			box.draw(stack, box.pose(), s.lightCoords, OverlayTexture.NO_OVERLAY, -1, (at, body, lit) -> {
				out.submitCustomGeometry(at, BOX, body::accept);
				out.submitCustomGeometry(at, BOX_GLOW, lit::accept);
			});
		}
		if (s.power > 0) {
			flame(s, stack, out);
		}
		stack.popPose();
		super.submit(s, stack, out, camera);
	}

	/** 배기구에서 뒤로 뻗는 불꽃: 십자로 겹친 띠 두 장과 둥근 빛. */
	private void flame(State s, PoseStack stack, SubmitNodeCollector out) {
		Vec3[] pipes = switch (ride) {
			case BIKE -> new Vec3[] {new Vec3(3.05 / 16, 15 / 16.0, 15.4 / 16), new Vec3(-3.05 / 16, 15 / 16.0, 15.4 / 16)};
			case SEDAN -> new Vec3[] {new Vec3(14.2 / 16, 16.2 / 16, 27.2 / 16), new Vec3(-14.2 / 16, 16.2 / 16, 27.2 / 16)};
			case SUV -> new Vec3[] {new Vec3(4 / 16.0, 17 / 16.0, 39 / 16.0), new Vec3(-4 / 16.0, 17 / 16.0, 39 / 16.0)};
			case JETSKI -> new Vec3[] {new Vec3(0, 17.1 / 16, 30.3 / 16)};
		};
		float len = (0.25F + s.power * 1.15F) * (0.9F + 0.12F * Mth.sin(s.age * 2.7F)), wide = ride == Ride.BIKE ? 0.09F : ride.boat() ? 0.16F : 0.11F;
		if (ride == Ride.SUV && !s.boost) {
			len = 0;
		}
		float flick = len;
		if (len > 0) {
			out.submitCustomGeometry(stack, RenderTypes.eyes(FLAME), (p, b) -> {
				for (Vec3 at : pipes) {
					for (int layer = 0; layer < 2; layer++) {
						float w = layer == 0 ? wide : wide * 0.45F, l = layer == 0 ? flick : flick * 0.6F;
						for (int k = 0; k < 2; k++) {
							float ux = k == 0 ? w : 0, uy = k == 0 ? 0 : w, up = ride == Ride.BIKE ? 0.35F * l : 0;
							Vec3 end = at.add(0, up, l);
							ribbon(p, b, at, end, ux, uy, layer == 0 ? CYAN : 0xF2FFFF);
						}
					}
				}
			});
		}
		out.submitCustomGeometry(stack, Halo.TYPE, (p, b) -> {
			for (Vec3 at : pipes) {
				float g = 0.14F + 0.16F * s.power;
				Halo.draw(p, b, at.add(0, 0, 0.04), new Vec3(g, 0, 0), new Vec3(0, g, 0), CYAN, Math.min(0.9F, 0.35F + s.power * 0.5F));
			}
		});
	}

	private static void ribbon(PoseStack.Pose p, com.mojang.blaze3d.vertex.VertexConsumer out, Vec3 a, Vec3 b, float ux, float uy, int color) {
		float[][] q = {{(float) a.x - ux, (float) a.y - uy, (float) a.z, 0}, {(float) a.x + ux, (float) a.y + uy, (float) a.z, 1}, {(float) b.x + ux * 0.2F, (float) b.y + uy * 0.2F, (float) b.z, 1}, {(float) b.x - ux * 0.2F, (float) b.y - uy * 0.2F, (float) b.z, 0}};
		for (int side = 0; side < 2; side++) {
			for (int k = 0; k < 4; k++) {
				int i = side == 0 ? k : 3 - k;
				// 끝으로 갈수록 사라진다
				int c = i < 2 ? 0xF0000000 | color : color;
				out.addVertex(p, q[i][0], q[i][1], q[i][2]).setColor(c).setUv(0.5F, q[i][3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
			}
		}
	}
}
