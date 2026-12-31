package kr.rift.client.ride;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.client.fx.Sounds;
import kr.rift.client.mob.Rig;
import kr.rift.ride.MetroSeat;
import kr.rift.world.Metro;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 전동차와 스크린도어, 열차 안내 화면을 시간표대로 그린다. */
public final class Trains {
	private static final int SEE = 170, DOOR_SEE = 60;
	private static final Map<String, Rig> RIGS = new HashMap<>();
	private static final FontDescription FONT = new FontDescription.Resource(Rift.id("hud_16"));
	private static double before;
	private static Hum hum;

	public static void register() {
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.level != null && !mc.isPaused()) {
				tick(mc);
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(Trains::draw);
	}

	private static Rig rig(String name) {
		return RIGS.computeIfAbsent(name, Rig::new);
	}

	private static void tick(Minecraft mc) {
		double real = mc.level.getGameTime(), old = MetroSeat.clock, next = old + 1;
		// 서버 시각이 조금 어긋나도 열차가 튀지 않게 천천히 맞춘다
		MetroSeat.clock = Math.abs(real - next) > 40 ? real : next + (real - next) * 0.05;
		before = Math.abs(MetroSeat.clock - old) > 3 ? MetroSeat.clock - 1 : old;
		if (mc.player == null) {
			return;
		}
		Vec3 p = mc.player.position();
		for (Metro.Line l : Metro.LINES) {
			double a = l.along(p.x, p.z);
			if (Math.abs(l.across(p.x, p.z)) > 20 || Math.abs(p.y - l.floor - 3) > 9) {
				continue;
			}
			int k = l.nearest(a);
			if (Math.abs(l.stops.get(k).at() - a) > 45) {
				continue;
			}
			for (int dir = -1; dir <= 1; dir += 2) {
				double u0 = Metro.since(l, dir, k, before), u1 = Metro.since(l, dir, k, MetroSeat.clock);
				Vec3 at = new Vec3(l.x(l.stops.get(k).at(), l.side(dir) * 5), l.floor + 2.5, l.z(l.stops.get(k).at(), l.side(dir) * 5));
				cue(u0, u1, Metro.HEADWAY - 70, at, "train_in");
				cue(u0, u1, 12, at, "train_open");
				cue(u0, u1, Metro.DWELL - 52, at, "train_chime");
				cue(u0, u1, Metro.DWELL - 28, at, "train_open");
				cue(u0, u1, Metro.DWELL + 4, at, "train_out");
			}
		}
		if (mc.player.getVehicle() instanceof MetroSeat m && (hum == null || hum.isStopped())) {
			hum = new Hum(m);
			mc.getSoundManager().play(hum);
		}
	}

	private static void cue(double u0, double u1, double at, Vec3 pos, String name) {
		if (u0 < at && u1 >= at && u1 - u0 < 5) {
			Sounds.play(pos, name);
		}
	}

	private static double now(float partial) {
		return Mth.lerp(partial, before, MetroSeat.clock);
	}

	private static void draw(LevelSubmitContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.level.dimension() != Level.OVERWORLD) {
			return;
		}
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		double time = now(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
		for (Metro.Line l : Metro.LINES) {
			double a = l.along(cam.x, cam.z);
			if (Math.abs(l.across(cam.x, cam.z)) > 24 || cam.y < l.floor - 6 || cam.y > l.floor + 14) {
				continue;
			}
			for (int dir = -1; dir <= 1; dir += 2) {
				long[] r = Metro.range(l, dir, time);
				for (long n = r[0]; n <= r[1]; n++) {
					Metro.Train t = Metro.train(l, dir, n, time);
					if (t != null && Math.abs(t.at() - a) < SEE) {
						train(ctx, mc.level, cam, l, dir, t);
					}
				}
			}
			int k = l.nearest(a);
			if (Math.abs(l.stops.get(k).at() - a) < DOOR_SEE) {
				doors(ctx, mc.level, cam, l, k, time);
				for (int at : Metro.SCREENS) {
					if (at < 0 || l.floor > 45) {
						screen(ctx, mc, cam, l, k, at, time);
					}
				}
			}
		}
	}

	/** 진행 방향을 -z 로 놓는다. */
	private static float turn(Metro.Line l, int dir) {
		return l.ew ? dir > 0 ? -90 : 90 : dir > 0 ? 180 : 0;
	}

	private static void train(LevelSubmitContext ctx, Level level, Vec3 cam, Metro.Line l, int dir, Metro.Train t) {
		double s = l.side(dir) * Metro.TRACK;
		float open = t.since() < 0 ? 0 : (float) Metro.doors(t.since()) * 14.6F;
		for (int i = 0; i < Metro.CARS; i++) {
			double a = t.at() + (i - (Metro.CARS - 1) / 2.0) * Metro.CAR;
			boolean front = i == (dir > 0 ? Metro.CARS - 1 : 0), back = i == (dir > 0 ? 0 : Metro.CARS - 1);
			String name = (front || back ? "metro_head_" : "metro_mid_") + (l.index + 1);
			int face = back ? -dir : dir;
			Vec3 at = new Vec3(l.x(a, s), l.floor, l.z(a, s));
			PoseStack stack = ctx.poseStack();
			stack.pushPose();
			stack.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
			stack.rotate(Axis.YP.rotationDegrees(turn(l, face)));
			// 문은 승강장 쪽(안쪽)만 연다. 모형의 +x 가 노선의 어느 쪽인지 따진다
			boolean plus = platformOnPlusX(l, dir, face);
			Rig rig = rig(name);
			Rig.Pose pose = rig.pose();
			String b = plus ? "r" : "l";
			pose.move(b + "p", 0, 0, open).move(b + "m", 0, 0, -open);
			double dim = s * 0.72;
			int light = LightCoordsUtil.getLightCoords(level, BlockPos.containing(l.x(a, dim), l.floor + 3, l.z(a, dim)));
			rig.draw(stack, pose, Math.max(light, 0x30), OverlayTexture.NO_OVERLAY, -1, sink(ctx, name));
			stack.popPose();
		}
	}

	private static boolean platformOnPlusX(Metro.Line l, int dir, int face) {
		// 앞을 -z 로 볼 때 +x 는 오른쪽. 오른쪽이 s+ 인가
		boolean rightIsPlus = l.ew ? face > 0 : face < 0;
		return rightIsPlus == l.side(dir) < 0;
	}

	private static Rig.Sink sink(LevelSubmitContext ctx, String name) {
		RenderType solid = RenderTypes.entityCutout(Rift.id("textures/mob/" + name + ".png"));
		RenderType glow = name.startsWith("psd") ? null : RenderTypes.eyes(Rift.id("textures/mob/" + name + "_glow.png"));
		return (at, body, lit) -> {
			ctx.submitNodeCollector().submitCustomGeometry(at, solid, body::accept);
			if (glow != null) {
				ctx.submitNodeCollector().submitCustomGeometry(at, glow, lit::accept);
			}
		};
	}

	private static void doors(LevelSubmitContext ctx, Level level, Vec3 cam, Metro.Line l, int k, double time) {
		Rig leaf = rig("psd_leaf");
		Rig.Sink sink = sink(ctx, "psd_leaf");
		for (int dir = -1; dir <= 1; dir += 2) {
			double open = Metro.doors(Metro.since(l, dir, k, time)) * 0.94, s = l.side(dir) * 4.78;
			for (int d : Metro.DOORS) {
				double a = l.stops.get(k).at() + d;
				int light = LightCoordsUtil.getLightCoords(level, BlockPos.containing(l.x(a, l.side(dir) * 3.5), l.floor + 3, l.z(a, l.side(dir) * 3.5)));
				for (int h = -1; h <= 1; h += 2) {
					PoseStack stack = ctx.poseStack();
					stack.pushPose();
					double at = a + h * open;
					stack.translate(l.x(at, s) - cam.x, l.floor + 1 - cam.y, l.z(at, s) - cam.z);
					// 문짝 모형은 x 로 0..1 칸. 노선 방향으로 눕힌다
					stack.rotate(Axis.YP.rotationDegrees((l.ew ? 0 : -90) + (h > 0 ? 0 : 180)));
					leaf.draw(stack, leaf.pose(), light, OverlayTexture.NO_OVERLAY, -1, sink);
					stack.popPose();
				}
			}
		}
	}

	/** 승강장 천장에 매단 화면: 두 방향의 다음 열차. 양면. */
	private static void screen(LevelSubmitContext ctx, Minecraft mc, Vec3 cam, Metro.Line l, int k, int at, double time) {
		double a = l.stops.get(k).at() + at + 0.5;
		for (int face = -1; face <= 1; face += 2) {
			PoseStack stack = ctx.poseStack();
			stack.pushPose();
			double f = a + face * 0.15;
			stack.translate(l.x(f, -0.5) - cam.x, l.floor + 5.375 - cam.y, l.z(f, -0.5) - cam.z);
			stack.rotate(Axis.YP.rotationDegrees(l.ew ? face * 90 : face > 0 ? 0 : 180));
			float px = 1 / 76F;
			stack.scale(px, -px, px);
			for (int row = 0; row < 2; row++) {
				int dir = row == 0 ? -1 : 1;
				boolean end = l.end(dir).equals(l.stops.get(k).name());
				double wait = Metro.wait(l, dir, k, time);
				String when = end ? "종점" : wait == 0 ? "타는 중" : wait < 100 ? "곧 도착" : Mth.ceil(wait / 20) + "초";
				text(ctx, stack, mc.font, l.end(dir) + " 방면", -73, -18 + row * 19, 0xFFDDE4E8, false);
				text(ctx, stack, mc.font, when, 73, -18 + row * 19, wait < 100 && !end ? 0xFFF0A848 : 0xFF6FE0DC, true);
			}
			stack.popPose();
		}
	}

	private static void text(LevelSubmitContext ctx, PoseStack stack, Font font, String s, float x, float y, int color, boolean right) {
		var line = Component.literal(s).withStyle(st -> st.withFont(FONT)).getVisualOrderText();
		ctx.submitNodeCollector().submitText(stack, right ? x - font.width(line) : x, y, line, false, Font.DisplayMode.POLYGON_OFFSET, 0xF000F0, color, 0, 0);
	}

	/** 타고 있을 때 나는 달리는 소리. */
	private static final class Hum extends AbstractTickableSoundInstance {
		private final MetroSeat seat;

		Hum(MetroSeat seat) {
			super(SoundEvent.createVariableRangeEvent(Rift.id("train_run")), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
			this.seat = seat;
			looping = true;
			volume = 0.01F;
			tick();
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}

		@Override
		public void tick() {
			Metro.Train t = seat.isRemoved() || !seat.isVehicle() ? null : seat.train();
			if (t == null) {
				stop();
				return;
			}
			x = seat.getX();
			y = seat.getY();
			z = seat.getZ();
			volume = 0.08F + (float) t.speed() * 0.5F;
			pitch = 0.55F + (float) t.speed() * 0.35F;
		}
	}

	private Trains() {
	}
}
