package kr.rift.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.hud.Alerts;
import kr.rift.client.ride.Riding;
import kr.rift.client.hud.Finds;
import kr.rift.client.mob.Rig;
import kr.rift.net.Packets;
import kr.rift.quest.Journal;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** 빛줄기·섬광·고리 세 가지 조각만으로 전투 효과를 만든다. 모두 짧게 터지고 빨리 사라진다. */
public final class Effects {
	private static final Identifier BEAM = Rift.id("textures/fx/beam.png"), RING = Rift.id("textures/fx/ring.png");
	private static final int CYAN = 0x6FF0F2, WHITE = 0xF2FFFF, ORANGE = 0xFF9A4A, VIOLET = 0xB9A6FF;
	private static final List<Piece> LIVE = new ArrayList<>();
	private static final Random RNG = new Random();

	private enum Shape { BEAM, GLOW, RING, FLOOR, WAVE, SPIKE, MARK, ROCK }
	private static Rig debris;

	/** a→b 띠이거나 a 에 놓인 판. size 는 굵기/반지름, 시간에 따라 size0→size1. */
	private static final class Piece {
		final Shape shape;
		final Vec3 a, b;
		final float size0, size1;
		final int color, life;
		int age;

		Piece(Shape shape, Vec3 a, Vec3 b, float size0, float size1, int color, int life) {
			this.shape = shape;
			this.a = a;
			this.b = b;
			this.size0 = size0;
			this.size1 = size1;
			this.color = color;
			this.life = life;
		}
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Packets.State.TYPE, (p, ctx) -> ClientState.now = p);
		boolean[] first = {true};
		ClientPlayConnectionEvents.JOIN.register((h, sender, mc) -> {
			first[0] = true;
			Finds.clear();
			Alerts.clear();
			ClientState.mail = new Journal();
			ClientState.outcome = null;
			ClientState.raid = new Packets.Raid(false, 0, 0, false, 0, 0, 0, 0, "");
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Kit.TYPE, (p, ctx) -> {
			ClientState.kit(p.loadout(), first[0]);
			first[0] = false;
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Got.TYPE, (p, ctx) -> {
			Finds.got(p);
			Sounds.own("pickup");
		});
		boolean[] fresh = {true};
		ClientPlayConnectionEvents.JOIN.register((h, sender, mc) -> {
			fresh[0] = true;
			Riding.clear(mc);
			Line.clear();
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Wallet.TYPE, (p, ctx) -> {
			ClientState.purse(p.purse(), fresh[0]);
			fresh[0] = false;
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Tip.TYPE, (p, ctx) -> ClientState.tip(p.text()));
		ClientPlayNetworking.registerGlobalReceiver(Packets.Raid.TYPE, (p, ctx) -> {
			Packets.Raid old = ClientState.raid;
			ClientState.raid = p;
			if (p.in() && old.in() && p.exits() != old.exits()) {
				Sounds.own("exit");
			} else if (p.in() && p.left() != old.left() && p.left() <= 10) {
				Sounds.own("tick");
			} else if (p.in() && !old.in()) {
				Sounds.own("shutter");
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Found.TYPE, (p, ctx) -> {
			Finds.found(p);
			Sounds.own("pickup");
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Outcome.TYPE, (p, ctx) -> {
			ClientState.outcome = p;
			Finds.clear();
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Mail.TYPE, (p, ctx) -> Alerts.mail(p.journal()));
		ClientPlayNetworking.registerGlobalReceiver(Packets.Ping.TYPE, (p, ctx) -> {
			Alerts.ping(p);
			Sounds.own("message");
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Fx.TYPE, (p, ctx) -> {
			play(ctx.client(), p);
			Sounds.fx(p, ctx.player() != null && p.owner() == ctx.player().getId());
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null) {
				LIVE.clear();
				Line.clear();
				Sounds.clear();
			} else if (!mc.isPaused()) {
				LIVE.removeIf(p -> ++p.age >= p.life);
				Sounds.tick(mc);
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(Effects::draw);
		LevelRenderEvents.COLLECT_SUBMITS.register(Points::draw);
		LevelRenderEvents.COLLECT_SUBMITS.register(Line::draw);
	}

	private static void add(Shape s, Vec3 a, Vec3 b, double s0, double s1, int color, int life) {
		LIVE.add(new Piece(s, a, b, (float) s0, (float) s1, color, life));
	}

	private static void play(Minecraft mc, Packets.Fx fx) {
		boolean mine = mc.player != null && fx.owner() == mc.player.getId();
		Vec3 from = fx.from(), to = fx.to();
		Vec3 dir = to.subtract(from);
		dir = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
		Vec3 right = dir.cross(new Vec3(0, 1, 0)).normalize();
		if (fx.kind() == Packets.FX_DRONE && fx.hits() < 0 && mc.level != null && mc.player != null && mc.level.getEntity(fx.owner()) instanceof net.minecraft.world.entity.Entity e && e.distanceTo(mc.player) < 5) {
			ClientState.hitMark = 6;
			ClientState.hitKind = -1;
		}
		if (mine && fx.hits() != 0) {
			ClientState.hitMark = 6;
			ClientState.hitKind = Integer.signum(fx.hits()) < 0 ? -1 : fx.kind() == Packets.FX_SHOT || fx.kind() == Packets.FX_SHOCK ? fx.hits() : 1;
		}
		switch (fx.kind()) {
			case Packets.FX_SHOT -> {
				Vec3 muzzle = from.add(dir.scale(1.15)).add(right.scale(0.3)).add(right.cross(dir).scale(-0.32));
				boolean hot = mine && ClientState.now.overload() >= 80;
				int c = hot ? ORANGE : CYAN;
				add(Shape.BEAM, muzzle, to, 0.034, 0.012, c, 3);
				add(Shape.BEAM, muzzle, to, 0.012, 0.004, WHITE, 2);
				add(Shape.GLOW, muzzle, muzzle, 0.2, 0.08, c, 2);
				Vec3 at = to.subtract(dir.scale(0.08));
				add(Shape.GLOW, at, at, fx.hits() != 0 ? 0.6 : 0.32, 0.1, c, 4);
				sparks(at, dir, fx.hits() != 0 ? 6 : 3, 0.6, c);
				if (fx.hits() != 0) {
					add(Shape.RING, at, at, 0.12, 0.7, WHITE, 4);
				}
				if (mine) {
					ClientState.spread = Math.min(14, ClientState.spread + 4.5F);
					ClientState.recoil += 0.26F;
					mc.player.setXRot(mc.player.getXRot() - 0.26F);
				}
			}
			case Packets.FX_BLADE -> {
				// 부채꼴 궤적: 짧은 띠를 이어 호를 만든다
				Vec3 up = right.cross(dir), c = from.add(0, -0.25, 0);
				Vec3 last = null;
				for (int i = 0; i <= 12; i++) {
					double a = Math.toRadians(-62 + i * 124 / 12.0), tilt = 0.42 * Math.sin(a);
					Vec3 q = c.add(dir.scale(Math.cos(a) * 2.5)).add(right.scale(Math.sin(a) * 2.5)).add(up.scale(tilt));
					if (last != null) {
						double w = 0.2 * Math.sin(Math.PI * i / 13.0) + 0.02;
						add(Shape.BEAM, last, q, w, w * 0.3, CYAN, 3 + i / 4);
						add(Shape.BEAM, last, q, w * 0.45, 0.01, WHITE, 3 + i / 4);
					}
					last = q;
				}
				if (fx.hits() != 0) {
					sparks(to.subtract(dir.scale(1.2)), dir, 9, 1.1, CYAN);
				}
			}
			case Packets.FX_SHOCK -> {
				Vec3 start = from.add(dir.scale(1.2)).add(right.scale(0.31)).add(right.cross(dir).scale(-0.33));
				bolt(start, to, 0.055, VIOLET);
				bolt(start, to, 0.05, VIOLET);
				bolt(start, to, 0.022, WHITE);
				add(Shape.GLOW, to, to, 1.5, 0.4, VIOLET, 6);
				add(Shape.RING, to, to, 0.2, 1.6, WHITE, 6);
				sparks(to, dir, 8, 1.2, VIOLET);
			}
			case Packets.FX_BURST -> {
				Vec3 g = from.add(0, 0.12, 0);
				add(Shape.FLOOR, g, g, 0.6, 7, ORANGE, 11);
				add(Shape.FLOOR, g, g, 0.3, 5.2, WHITE, 7);
				for (int i = 0; i < 20; i++) {
					double a = Math.PI * 2 * i / 20 + RNG.nextDouble() * 0.2, r = 2.2 + RNG.nextDouble() * 3.4;
					Vec3 q = g.add(Math.cos(a) * r, 0, Math.sin(a) * r);
					add(Shape.BEAM, q, q.add(0, 0.8 + RNG.nextDouble() * 1.8, 0), 0.12, 0.02, i % 3 == 0 ? WHITE : ORANGE, 6 + RNG.nextInt(6));
				}
			}
			case Packets.FX_WARD -> {
				Vec3 g = from.add(0, 0.1, 0);
				add(Shape.FLOOR, g, g, 0.4, 1.7, CYAN, 14);
				for (int i = 0; i < 6; i++) {
					double a = Math.PI * 2 * i / 6, b = Math.PI * 2 * (i + 1) / 6;
					for (double y : new double[] {0.1, 0.55, 2.3}) {
						add(Shape.BEAM, g.add(Math.cos(a) * 1.3, y, Math.sin(a) * 1.3), g.add(Math.cos(b) * 1.3, y, Math.sin(b) * 1.3), 0.03, 0.012, CYAN, 12);
						add(Shape.BEAM, g.add(Math.cos(a) * 1.3, y, Math.sin(a) * 1.3), g.add(Math.cos(b) * 1.3, y, Math.sin(b) * 1.3), 0.01, 0.004, WHITE, 9);
					}
				}
			}
			case Packets.FX_PARRY -> {
				// 눈앞에서 튕겨 나가는 방패 고리
				add(Shape.RING, to, to, 0.25, 1.5, WHITE, 6);
				add(Shape.RING, to.add(dir.scale(0.12)), to, 0.15, 1.05, CYAN, 9);
				add(Shape.GLOW, to, to, 0.9, 0.2, CYAN, 5);
				sparks(to, dir.scale(-1), 16, 1.3, CYAN);
				shake(mc, from, 3, 1);
			}
			case Packets.FX_DASH -> {
				for (int i = 0; i < 7; i++) {
					Vec3 o = right.scale((i - 3) * 0.16).add(0, (RNG.nextDouble() - 0.5) * 1.3, 0);
					add(Shape.BEAM, from.add(o), from.add(o).add(dir.scale(1.5 + RNG.nextDouble() * 1.8)), 0.05, 0.01, i % 3 == 0 ? WHITE : CYAN, 5 + i % 3);
				}
			}
			case Packets.FX_AIM -> {
				int c = fx.hits() == 2 ? 0xFF5A3C : ORANGE;
				add(Shape.BEAM, from, to, fx.hits() == 2 ? 0.05 : 0.02, 0.01, c, 3);
				add(Shape.GLOW, from, from, 0.3, 0.7, CYAN, 3);
			}
			case Packets.FX_RAY -> {
				add(Shape.BEAM, from, to, 0.5, 0.05, CYAN, 7);
				add(Shape.BEAM, from, to, 0.18, 0.02, WHITE, 5);
				add(Shape.GLOW, from, from, 2, 0.4, CYAN, 5);
				add(Shape.GLOW, to, to, 1.6, 0.3, CYAN, 7);
				add(Shape.RING, to, to, 0.3, 2, WHITE, 6);
				sparks(to, dir, 14, 1.8, CYAN);
			}
			case Packets.FX_SLAM -> {
				// 고리 속도는 서버의 충격파(틱당 0.8칸)와 같다
				double r = fx.hits();
				Vec3 g = from.add(0, 0.12, 0);
				int life = (int) Math.ceil(r / 0.8);
				LIVE.add(new Piece(Shape.WAVE, g, g, 1.5F, (float) r + 1.2F, ORANGE, life));
				LIVE.add(new Piece(Shape.WAVE, g, g, 1.2F, (float) r + 0.6F, WHITE, Math.max(3, life * 2 / 3)));
				for (int i = 0; i < 12 + r * 2; i++) {
					double a = RNG.nextDouble() * Math.PI * 2, d = 0.6 + RNG.nextDouble() * Math.min(3, r * 0.6);
					Vec3 q = g.add(Math.cos(a) * d, 0, Math.sin(a) * d);
					add(Shape.BEAM, q, q.add(Math.cos(a) * 0.8, 0.8 + RNG.nextDouble() * 1.6, Math.sin(a) * 0.8), 0.07, 0.01, ORANGE, 5 + RNG.nextInt(5));
				}
				shake(mc, from, r * 2.2, 1.6F);
			}
			case Packets.FX_SPIKE -> {
				for (int i = 0; i < 4; i++) {
					double a = fx.hits() * 1.3 + i * 1.6, h = 1.2 + RNG.nextDouble() * 1.4;
					Vec3 q = from.add(Math.cos(a) * 0.5, 0, Math.sin(a) * 0.5);
					LIVE.add(new Piece(Shape.SPIKE, q, q.add(Math.cos(a) * 0.5, h, Math.sin(a) * 0.5), 0.24F, 0.24F, CYAN, 16));
				}
				add(Shape.FLOOR, from.add(0, 0.1, 0), from, 0.3, 1.6, CYAN, 7);
				shake(mc, from, 6, 0.4F);
			}
			case Packets.FX_HIT -> {
				add(Shape.RING, from, from, 0.2, 1.1, ORANGE, 5);
				sparks(from, dir, 8, 1, ORANGE);
			}
			case Packets.FX_SHATTER -> {
				double s = fx.hits();
				add(Shape.GLOW, from, from, s * 0.9, s * 0.2, CYAN, 9);
				add(Shape.RING, from, from, 0.3, s * 0.8, CYAN, 5);
				for (int i = 0; i < 14 + s * 4; i++) {
					Vec3 d = new Vec3(RNG.nextGaussian(), RNG.nextGaussian(), RNG.nextGaussian()).normalize();
					Vec3 q = from.add(d.scale(s * 0.25));
					add(Shape.BEAM, q, q.add(d.scale(s * (0.2 + RNG.nextDouble() * 0.4))), 0.05, 0.01, i % 3 == 0 ? ORANGE : CYAN, 5 + RNG.nextInt(8));
				}
				shake(mc, from, s * 3, 1.2F);
			}
			case Packets.FX_BOLT -> {
				bolt(from, to, 0.16, 0xFF5A3C);
				bolt(from, to, 0.06, WHITE);
				add(Shape.FLOOR, to.add(0, 0.1, 0), to, 0.3, 2.2, 0xFF5A3C, 7);
			}
			case Packets.FX_MARK -> {
				// 떨어질 자리: 바깥 고리는 그대로 있고 안쪽 고리가 차올라 닿는 순간에 맞는다
				double r = to.distanceTo(from);
				Vec3 g = from.add(0, 0.08, 0);
				LIVE.add(new Piece(Shape.MARK, g, g, (float) r, (float) r, ORANGE, fx.hits()));
				LIVE.add(new Piece(Shape.MARK, g, g, 0.2F, (float) r, WHITE, fx.hits()));
			}
			case Packets.FX_ROCK -> LIVE.add(new Piece(Shape.ROCK, from, to, 1, 1, WHITE, fx.hits()));
			case Packets.FX_LANE -> {
				Vec3 side = right.scale(2.2), g = new Vec3(0, 0.15, 0);
				for (int k = -1; k <= 1; k += 2) {
					Vec3 o = side.scale(k).add(g);
					for (int i = 0; i < 9; i++) {
						Vec3 a = from.lerp(to, i / 9.0).add(o);
						add(Shape.BEAM, a, a.add(to.subtract(from).scale(1 / 13.0)), 0.09, 0.05, ORANGE, fx.hits() + 4 + i);
					}
				}
			}
			case Packets.FX_FLAME -> {
				for (int i = 0; i < 9; i++) {
					Vec3 d = to.subtract(from).add(right.scale(RNG.nextGaussian() * 2.4)).add(0, RNG.nextGaussian() * 0.5, 0);
					double a = 0.05 + RNG.nextDouble() * 0.35, b = Math.min(1, a + 0.35 + RNG.nextDouble() * 0.3);
					add(Shape.BEAM, from.add(d.scale(a)), from.add(d.scale(b)), 0.34, 0.05, i % 3 == 0 ? 0xFFD98A : i % 3 == 1 ? ORANGE : 0xE2602A, 5 + RNG.nextInt(4));
					if (i % 3 == 0) {
						add(Shape.GLOW, from.add(d.scale(b)), from, 0.8, 1.9, ORANGE, 7);
					}
				}
			}
			case Packets.FX_NOVA -> {
				double r = fx.hits();
				Vec3 g = from.add(0, 0.14, 0);
				add(Shape.FLOOR, g, g, 0.5, r, CYAN, 9);
				add(Shape.FLOOR, g, g, 0.3, r * 0.8, WHITE, 6);
				for (int i = 0; i < 9; i++) {
					double a = Math.PI * 2 * i / 9 + RNG.nextDouble() * 0.3;
					bolt(g.add(0, 1.4, 0), g.add(Math.cos(a) * r, 0.1, Math.sin(a) * r), 0.09, CYAN);
				}
				shake(mc, from, r * 2, 1.1F);
			}
			case Packets.FX_WIRE -> {
				Line.start(fx.owner(), to, fx.hits() != 0);
				if (fx.hits() != 0) {
					add(Shape.GLOW, to, to, 1.3, 0.4, CYAN, 8);
					add(Shape.RING, to, to, 0.15, 1.1, WHITE, 5);
					sparks(to, dir, 18, 1.9, CYAN);
				}
			}
			case Packets.FX_WIRE_END -> Line.stop(fx.owner());
			case Packets.FX_RAM -> {
				add(Shape.RING, from, from, 0.4, 2, WHITE, 6);
				sparks(from, dir.scale(-1), 16, 1.6, ORANGE);
				shake(mc, from, 8, 1.2F);
			}
			case Packets.FX_DRONE -> {
				add(Shape.BEAM, from, to, 0.03, 0.008, CYAN, 3);
				add(Shape.GLOW, from, from, 0.16, 0.05, CYAN, 2);
				add(Shape.GLOW, to, to, 0.3, 0.08, CYAN, 3);
				sparks(to, dir, 3, 0.4, CYAN);
			}
			case Packets.FX_PULL -> {
				// 바깥에서 안으로 모이는 고리와 줄기
				add(Shape.RING, to, to, 5.2, 0.4, VIOLET, 8);
				add(Shape.RING, to.subtract(dir.scale(0.12)), to, 3.4, 0.2, WHITE, 6);
				add(Shape.GLOW, to, to, 0.5, 1.9, VIOLET, 9);
				for (int i = 0; i < 22; i++) {
					Vec3 o = new Vec3(RNG.nextGaussian(), RNG.nextGaussian() * 0.7, RNG.nextGaussian()).normalize();
					double r = 2.4 + RNG.nextDouble() * 2.6;
					add(Shape.BEAM, to.add(o.scale(r)), to.add(o.scale(r * 0.35)), 0.05, 0.008, i % 3 == 0 ? WHITE : VIOLET, 5 + RNG.nextInt(4));
				}
				bolt(from.add(dir.scale(1.1)).add(0, -0.3, 0), to, 0.03, VIOLET);
			}
			default -> { }
		}
	}

	/** 가까운 충격은 총구가 튀듯 화면을 한 번 흔든다. 손을 떼면 제자리로 돌아온다. */
	private static void shake(Minecraft mc, Vec3 at, double range, float power) {
		if (mc.player != null) {
			float k = (float) Math.max(0, 1 - mc.player.position().distanceTo(at) / range) * power;
			ClientState.recoil += k;
			mc.player.setXRot(mc.player.getXRot() - k);
		}
	}

	static void sparks(Vec3 at, Vec3 dir, int n, double len, int color) {
		for (int i = 0; i < n; i++) {
			Vec3 d = new Vec3(RNG.nextGaussian(), RNG.nextGaussian() + 0.3, RNG.nextGaussian()).normalize().subtract(dir.scale(0.7)).normalize();
			add(Shape.BEAM, at.add(d.scale(0.08)), at.add(d.scale(len * (0.4 + RNG.nextDouble() * 0.6))), 0.035, 0.006, i % 3 == 0 ? WHITE : color, 3 + RNG.nextInt(3));
		}
	}

	private static void bolt(Vec3 a, Vec3 b, double w, int color) {
		int n = Math.max(3, (int) (a.distanceTo(b) / 0.8));
		Vec3 last = a;
		for (int i = 1; i <= n; i++) {
			Vec3 q = a.lerp(b, i / (double) n);
			if (i < n) {
				double j = Math.min(0.15, 0.02 * a.distanceTo(q));      // 눈앞에서는 덜 꺾는다
				q = q.add(RNG.nextGaussian() * j, RNG.nextGaussian() * j, RNG.nextGaussian() * j);
			}
			add(Shape.BEAM, last, q, w, w * 0.2, color, 5);
			last = q;
		}
	}

	private static void draw(LevelSubmitContext ctx) {
		if (LIVE.isEmpty()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		List<Piece> pieces = List.copyOf(LIVE);
		for (Identifier tex : new Identifier[] {BEAM, RING}) {
			RenderType type = RenderTypes.eyes(tex);
			ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), type, (pose, out) -> {
				for (Piece p : pieces) {
					if (p.shape != Shape.GLOW && p.shape != Shape.ROCK && tex == (p.shape == Shape.BEAM || p.shape == Shape.SPIKE ? BEAM : RING)) {
						piece(pose, out, p, cam, partial);
					}
				}
			});
		}
		for (Piece p : pieces) {
			if (p.shape == Shape.ROCK) {
				rock(ctx, mc, p, cam, partial);
			}
		}
		ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), Halo.TYPE, (pose, out) -> {
			for (Piece p : pieces) {
				if (p.shape == Shape.GLOW) {
					float t = Math.min(1, (p.age + partial) / p.life);
					Vec3 a = p.a.subtract(cam), n = a.normalize();
					Vec3 u = n.cross(new Vec3(0, 1, 0)).normalize().scale(p.size0 + (p.size1 - p.size0) * t);
					Halo.draw(pose, out, a, u, u.cross(n), p.color, 1 - t * t);
				}
			}
		});
	}

	/** 포물선을 그리며 구르는 콘크리트 덩어리. */
	private static void rock(LevelSubmitContext ctx, Minecraft mc, Piece p, Vec3 cam, float partial) {
		if (debris == null) {
			debris = new Rig("debris");
		}
		float t = Math.min(1, (p.age + partial) / p.life);
		Vec3 at = p.a.lerp(p.b, t).add(0, Math.sin(t * Math.PI) * 3.5, 0);
		PoseStack stack = ctx.poseStack();
		stack.pushPose();
		stack.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
		int light = LightCoordsUtil.getLightCoords(mc.level, BlockPos.containing(at));
		debris.draw(stack, debris.pose().turn("root", t * 420, t * 160, 0), light, OverlayTexture.NO_OVERLAY, -1, (pose, body, shine) ->
			ctx.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityCutout(Rift.id("textures/mob/debris.png")), body::accept));
		stack.popPose();
	}

	private static void piece(PoseStack.Pose pose, VertexConsumer out, Piece p, Vec3 cam, float partial) {
		float t = Math.min(1, (p.age + partial) / p.life), ease = p.shape == Shape.WAVE || p.shape == Shape.MARK ? t : 1 - (1 - t) * (1 - t) * (1 - t);
		double size = p.size0 + (p.size1 - p.size0) * ease;
		float fade = p.shape == Shape.MARK ? 0.85F : 1 - t * t;
		int c = (int) (255 * fade) << 24 | p.color;
		Vec3 a = p.a.subtract(cam), u, v;
		if (p.shape == Shape.SPIKE) {
			// 땅에서 솟는 결정: 끝이 모이는 네모뿔
			double grow = Math.min(1, (p.age + partial) / 2.5);
			Vec3 tip = a.add(p.b.subtract(p.a).scale(grow));
			for (int i = 0; i < 4; i++) {
				double r0 = Math.PI / 2 * i, r1 = r0 + Math.PI / 2;
				float shade = 0.55F + 0.15F * i;
				int sc = c & 0xFF000000 | (int) ((c >> 16 & 255) * shade) << 16 | (int) ((c >> 8 & 255) * shade) << 8 | (int) ((c & 255) * shade);
				quad(pose, out, sc, tip, a.add(Math.cos(r0) * size, 0, Math.sin(r0) * size), a.add(Math.cos(r1) * size, 0, Math.sin(r1) * size), tip);
			}
			return;
		}
		if (p.shape == Shape.BEAM) {
			Vec3 b = p.b.subtract(cam);
			Vec3 side = b.subtract(a).cross(a.add(b)).normalize().scale(size);
			quad(pose, out, c, a.subtract(side), a.add(side), b.add(side), b.subtract(side));
			return;
		}
		if (p.shape == Shape.FLOOR || p.shape == Shape.WAVE || p.shape == Shape.MARK) {
			u = new Vec3(size, 0, 0);
			v = new Vec3(0, 0, size);
		} else {
			Vec3 n = a.normalize();
			u = n.cross(new Vec3(0, 1, 0)).normalize().scale(size);
			v = u.cross(n);
		}
		quad(pose, out, c, a.subtract(u).subtract(v), a.subtract(u).add(v), a.add(u).add(v), a.add(u).subtract(v));
	}

	static void quad(PoseStack.Pose pose, VertexConsumer out, int c, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3) {
		Vec3[] q = {p0, p1, p2, p3};
		for (int side = 0; side < 2; side++) {      // 앞뒤 모두 보이게
			for (int k = 0; k < 4; k++) {
				int i = side == 0 ? k : 3 - k;
				out.addVertex(pose, (float) q[i].x, (float) q[i].y, (float) q[i].z).setColor(c).setUv(i < 2 ? 0 : 1, i == 1 || i == 2 ? 1 : 0)
					.setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0);
			}
		}
	}

	private Effects() {
	}
}
