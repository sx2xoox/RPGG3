package kr.rift.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.hud.CrewScreen;
import kr.rift.client.hud.Alerts;
import kr.rift.client.ride.Riding;
import kr.rift.client.hud.Finds;
import kr.rift.client.hud.FishHud;
import kr.rift.client.mob.Rig;
import kr.rift.gear.Grade;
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
	private static final Identifier WHITE_TEX = Rift.id("textures/fx/white.png");
	private static final int CYAN = 0x6FF0F2, WHITE = 0xF2FFFF, ORANGE = 0xFF9A4A, VIOLET = 0xB9A6FF;
	private static final List<Piece> LIVE = new ArrayList<>();
	private static final Random RNG = new Random();

	private enum Shape { BEAM, GLOW, RING, FLOOR, WAVE, SPIKE, MARK, ROCK, DROP }
	/** 떨어지는 것: 콘크리트, 크레인 집게, 컨테이너. */
	private static final java.util.Map<String, Rig> HEAVY = new java.util.HashMap<>();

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
			ClientState.clearSocial();
			Alerts.clear();
			ClientState.alarm = Packets.Alarm.NONE;
			ClientState.hunt = Packets.Hunt.NONE;
			Tear.clear();
			Rain.clear();
			ClientState.mail = new Journal();
			ClientState.outcome = null;
			ClientState.raid = new Packets.Raid(false, 0, 0, 0, 0, false, 0, 0, 0, 0, "");
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Kit.TYPE, (p, ctx) -> {
			ClientState.kit(p.loadout(), first[0]);
			first[0] = false;
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Lodge.TYPE, (p, ctx) -> ClientState.den = p.den());
		ClientPlayNetworking.registerGlobalReceiver(Packets.Doors.TYPE, (p, ctx) -> ctx.client().gui.setScreen(new kr.rift.client.hud.DoorScreen(p.list())));
		ClientPlayNetworking.registerGlobalReceiver(Packets.Known.TYPE, (p, ctx) -> ClientState.stations = java.util.Set.copyOf(p.stations()));
		ClientPlayNetworking.registerGlobalReceiver(Packets.Notes.TYPE, (p, ctx) -> ClientState.notes = p.book());
		ClientPlayNetworking.registerGlobalReceiver(Packets.WeekInfo.TYPE, (p, ctx) -> {
			ClientState.week = p.sheet();
			ClientState.weekAt = System.currentTimeMillis();
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Grown.TYPE, (p, ctx) -> ClientState.grown(p.growth()));
		ClientPlayNetworking.registerGlobalReceiver(Packets.Got.TYPE, (p, ctx) -> {
			Finds.got(p);
			Sounds.own("pickup");
		});
		boolean[] fresh = {true};
		ClientPlayConnectionEvents.JOIN.register((h, sender, mc) -> {
			fresh[0] = true;
			Riding.clear(mc);
			Line.clear();
			Rods.clear();
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Angle.TYPE, (p, ctx) -> Rods.accept(p));
		ClientPlayNetworking.registerGlobalReceiver(Packets.Parcels.TYPE, (p, ctx) -> ClientState.route = p.route());
		ClientPlayNetworking.registerGlobalReceiver(Packets.Caught.TYPE, (p, ctx) -> {
			FishHud.caught(p);
			Sounds.own(p.best() ? "escaped" : "pickup");
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Wallet.TYPE, (p, ctx) -> {
			ClientState.purse(p.purse(), fresh[0]);
			fresh[0] = false;
		});
		boolean[] empty = {true};
		ClientPlayConnectionEvents.JOIN.register((h, sender, mc) -> empty[0] = true);
		ClientPlayNetworking.registerGlobalReceiver(Packets.Store.TYPE, (p, ctx) -> {
			ClientState.bench(p.bench(), empty[0]);
			empty[0] = false;
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Crew.TYPE, (p, ctx) -> ClientState.crew = p.mates());
		ClientPlayNetworking.registerGlobalReceiver(Packets.Stalls.TYPE, (p, ctx) -> ClientState.stalls = p.list());
		ClientPlayNetworking.registerGlobalReceiver(Packets.Asked.TYPE, (p, ctx) -> {
			ClientState.asked = p;
			if (p.kind() >= 0) {
				Sounds.own("message");
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Table.TYPE, (p, ctx) -> {
			boolean start = p.open() && !ClientState.table.open();
			ClientState.table = p;
			if (start) {
				ctx.client().gui.setScreen(new CrewScreen(CrewScreen.Tab.TRADE));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Tip.TYPE, (p, ctx) -> ClientState.tip(p.text(), p.news()));
		ClientPlayNetworking.registerGlobalReceiver(Packets.Say.TYPE, (p, ctx) -> {
			ClientState.said = p;
			ClientState.saidLeft = 60 + p.text().length() * 2;
			if (p.chat() >= 0) {
				kr.rift.client.hud.MessengerScreen.pick(kr.rift.quest.Contact.values()[p.chat()]);
			}
			Sounds.own("tick");
		});
		ClientPlayNetworking.registerGlobalReceiver(Packets.Alarm.TYPE, (p, ctx) -> ClientState.alarm = p);
		ClientPlayNetworking.registerGlobalReceiver(Packets.Hunt.TYPE, (p, ctx) -> ClientState.hunt = p);
		LevelRenderEvents.COLLECT_SUBMITS.register(Tear::draw);
		LevelRenderEvents.COLLECT_SUBMITS.register(Rain::draw);
		ClientPlayNetworking.registerGlobalReceiver(Packets.Raid.TYPE, (p, ctx) -> {
			Packets.Raid old = ClientState.raid;
			ClientState.raid = p;
			ClientState.place = p.in() ? p.site() : ClientState.place;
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
				Rods.clear();
				Sounds.clear();
			} else if (!mc.isPaused()) {
				LIVE.removeIf(p -> ++p.age >= p.life);
				Rods.tick(mc);
				Sounds.tick(mc);
				Tear.tick(mc);
				Rain.tick(mc);
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(Effects::draw);
		LevelRenderEvents.COLLECT_SUBMITS.register(Points::draw);
		LevelRenderEvents.COLLECT_SUBMITS.register(Line::draw);
		LevelRenderEvents.COLLECT_SUBMITS.register(Rods::draw);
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
		if (mine && fx.hits() != 0 && fx.kind() != Packets.FX_SHELL) {
			ClientState.hitMark = 6;
			ClientState.hitKind = Integer.signum(fx.hits()) < 0 ? -1 : fx.kind() == Packets.FX_SHOT || fx.kind() == Packets.FX_RAIL || fx.kind() == Packets.FX_SHOCK ? fx.hits() : 1;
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
			case Packets.FX_RAIL -> {
				// 곧은 한 줄과 그 둘레를 감고 지나간 전류. 조준경을 보고 쏘면 총구가 화면 가운데 아래에 있다
				boolean aimed = mine && ClientState.scope > 0.5F;
				Vec3 up = right.cross(dir), muzzle = from.add(dir.scale(1.5)).add(right.scale(aimed ? 0 : 0.3)).add(up.scale(aimed ? -0.22 : -0.3));
				int c = mine && ClientState.now.overload() >= 80 ? ORANGE : CYAN;
				add(Shape.BEAM, muzzle, to, 0.15, 0.01, c, 11);
				add(Shape.BEAM, muzzle, to, 0.05, 0.004, WHITE, 8);
				double far = Math.min(muzzle.distanceTo(to), 40);
				Vec3 way = to.subtract(muzzle).normalize(), last = null;
				for (int i = 0; i < far * 2.2; i++) {
					double a = i * 1.15, r = 0.16 + 0.07 * (i % 3);
					Vec3 q = muzzle.add(way.scale(0.6 + i / 2.2)).add(right.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
					if (last != null) {
						add(Shape.BEAM, last, q, 0.022, 0.004, i % 4 == 0 ? WHITE : c, 7 + i % 5);
					}
					last = q;
				}
				for (int i = 1; i < 4; i++) {
					add(Shape.RING, muzzle.add(way.scale(i * 0.8)), to, 0.1, 0.75 - i * 0.14, c, 5 + i);
				}
				add(Shape.GLOW, muzzle, muzzle, 0.55, 0.1, c, 4);
				Vec3 at = to.subtract(dir.scale(0.08));
				add(Shape.GLOW, at, at, 1.4, 0.2, c, 7);
				add(Shape.RING, at, at, 0.2, 1.5, WHITE, 6);
				sparks(at, dir, 16, 1.6, c);
				if (mine) {
					ClientState.spread = 14;
					ClientState.recoil += 2.6F;
					mc.player.setXRot(mc.player.getXRot() - 2.6F);
				}
			}
			case Packets.FX_SHELL -> {
				Vec3 up = right.cross(dir);
				if (fx.hits() == 1) {
					Vec3 muzzle = from.add(dir.scale(1.15)).add(right.scale(0.3)).add(up.scale(-0.32));
					add(Shape.GLOW, muzzle, muzzle, 0.6, 0.1, CYAN, 4);
					add(Shape.RING, muzzle, to, 0.1, 0.7, WHITE, 5);
					sparks(muzzle, dir.scale(-1), 7, 0.7, CYAN);
					if (mine) {
						ClientState.spread = Math.min(14, ClientState.spread + 8);
						ClientState.recoil += 1.5F;
						mc.player.setXRot(mc.player.getXRot() - 1.5F);
					}
				} else {
					add(Shape.BEAM, from, to, 0.11, 0.01, CYAN, 7);
					add(Shape.BEAM, from, to, 0.045, 0.004, WHITE, 5);
					add(Shape.GLOW, to, to, 0.42, 0.3, CYAN, 2);
				}
			}
			case Packets.FX_BLAST -> {
				double r = to.y - from.y;
				add(Shape.GLOW, from, from, r * 1.1, 0.3, WHITE, 4);
				add(Shape.GLOW, from, from, r * 0.7, r * 0.3, CYAN, 11);
				add(Shape.FLOOR, from.add(0, 0.06, 0), from, 0.3, r, CYAN, 10);
				add(Shape.RING, from, from.add(dir), 0.3, r * 0.8, WHITE, 6);
				sparks(from, new Vec3(0, -1, 0), (int) (r * 8), r * 0.8, CYAN);
				for (int i = 0; i < r * 2; i++) {
					Vec3 o = new Vec3(RNG.nextGaussian(), Math.abs(RNG.nextGaussian()) * 0.8, RNG.nextGaussian()).normalize();
					bolt(from, from.add(o.scale(r * (0.5 + RNG.nextDouble() * 0.5))), 0.03, i % 3 == 0 ? WHITE : CYAN);
				}
				shake(mc, from, 12, 1.6F);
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
			case Packets.FX_HEAVE -> {
				// 분사구가 불을 뿜으며 머리가 치켜 올라간다
				Vec3 up = right.cross(dir), head = from.add(dir.scale(0.9)).add(right.scale(0.5)).add(up.scale(0.5));
				add(Shape.GLOW, head, head, 0.7, 0.2, CYAN, 7);
				for (int i = 0; i < 5; i++) {
					Vec3 o = head.add(right.scale((RNG.nextDouble() - 0.5) * 0.3));
					add(Shape.BEAM, o, o.subtract(up.scale(0.7 + RNG.nextDouble() * 0.6)).add(dir.scale(0.3)), 0.06, 0.01, i % 2 == 0 ? WHITE : CYAN, 5 + i % 3);
				}
			}
			case Packets.FX_SMASH -> {
				double r = to.y - from.y;
				Vec3 g = from.add(0, 0.08, 0);
				add(Shape.FLOOR, g, g, 0.5, r * 1.15, CYAN, 9);
				add(Shape.FLOOR, g, g, 0.3, r * 0.75, WHITE, 6);
				add(Shape.GLOW, g.add(0, 0.5, 0), g, r * 0.7, 0.3, CYAN, 6);
				// 바닥을 따라 꺾이며 갈라지는 금
				for (int i = 0; i < 7; i++) {
					double a = Math.PI * 2 * i / 7 + RNG.nextDouble() * 0.5;
					Vec3 last = g;
					for (int k = 1; k <= 4; k++) {
						a += (RNG.nextDouble() - 0.5) * 0.9;
						Vec3 q = last.add(Math.cos(a) * r / 4, 0, Math.sin(a) * r / 4);
						add(Shape.BEAM, last, q, 0.1 - k * 0.018, 0.01, k == 1 ? WHITE : CYAN, 20 - k * 2);
						last = q;
					}
				}
				// 떠오르는 조각
				for (int i = 0; i < r * 5; i++) {
					double a = RNG.nextDouble() * Math.PI * 2, d = r * (0.3 + RNG.nextDouble() * 0.7);
					Vec3 q = g.add(Math.cos(a) * d, 0, Math.sin(a) * d);
					add(Shape.BEAM, q, q.add(0, 0.5 + RNG.nextDouble() * 1.5, 0), 0.07, 0.01, i % 3 == 0 ? WHITE : CYAN, 5 + RNG.nextInt(6));
				}
				if (fx.hits() != 0) {
					add(Shape.RING, g.add(0, 0.9, 0), g.add(0, 2, 0), 0.3, r * 0.8, WHITE, 6);
				}
				shake(mc, from, 12, r > 3 ? 2.8F : 1.3F);
			}
			case Packets.FX_REAP -> {
				// 블레이드보다 멀고 넓은 호. 날 끝에서 불꽃이 튄다
				Vec3 up = right.cross(dir), c = from.add(0, -0.35, 0), last = null;
				for (int i = 0; i <= 16; i++) {
					double a = Math.toRadians(-70 + i * 140 / 16.0), tilt = 0.5 * Math.sin(a);
					Vec3 q = c.add(dir.scale(Math.cos(a) * 3.9)).add(right.scale(Math.sin(a) * 3.9)).add(up.scale(tilt)), in = c.add(dir.scale(Math.cos(a) * 3.1)).add(right.scale(Math.sin(a) * 3.1)).add(up.scale(tilt * 0.8));
					if (last != null) {
						double w = 0.26 * Math.sin(Math.PI * i / 17.0) + 0.02;
						add(Shape.BEAM, last, q, w, w * 0.25, CYAN, 4 + i / 4);
						add(Shape.BEAM, last, q, w * 0.4, 0.01, WHITE, 3 + i / 4);
						if (i % 4 == 0) {
							bolt(in, q.add(dir.scale(0.5)), 0.03, WHITE);
						}
					}
					last = q;
				}
				if (fx.hits() != 0) {
					sparks(to.subtract(dir.scale(1.6)), dir, 10, 1.2, CYAN);
				}
			}
			case Packets.FX_THRUST -> {
				Vec3 up = right.cross(dir), tip = from.add(dir.scale(1.4)).add(right.scale(0.28)).add(up.scale(-0.3));
				// 전극 두 갈래에서 나간 전격이 끝에서 만난다
				for (int s = -1; s <= 1; s += 2) {
					bolt(tip.add(up.scale(s * 0.16)), to, 0.07, CYAN);
					bolt(tip.add(up.scale(s * 0.16)), to, 0.028, WHITE);
				}
				add(Shape.BEAM, tip, to, 0.1, 0.01, CYAN, 6);
				for (int i = 1; i <= 3; i++) {
					add(Shape.RING, tip.add(dir.scale(i * 1.5)), to, 0.1, 0.65 - i * 0.1, i == 1 ? WHITE : CYAN, 4 + i);
				}
				add(Shape.GLOW, to, to, fx.hits() != 0 ? 1.5 : 0.7, 0.2, CYAN, 6);
				if (fx.hits() != 0) {
					add(Shape.RING, to, to.add(dir), 0.2, 1.5, WHITE, 6);
					sparks(to, dir, 14, 1.5, CYAN);
				}
				shake(mc, from, 3, 0.9F);
			}
			case Packets.FX_ARC -> {
				bolt(from, to, 0.08, CYAN);
				bolt(from, to, 0.03, WHITE);
				add(Shape.GLOW, to, to, 1, 0.2, CYAN, 6);
				sparks(to, dir, 6, 0.9, CYAN);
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
			case Packets.FX_DROP -> {
				bolt(from, to, 0.2, CYAN);
				bolt(from, to, 0.08, WHITE);
				bolt(from, to.add(0.5, 0, -0.4), 0.05, CYAN);
				add(Shape.FLOOR, to.add(0, 0.1, 0), to, 0.4, 3, CYAN, 9);
				add(Shape.FLOOR, to.add(0, 0.12, 0), to, 0.2, 2, WHITE, 6);
				add(Shape.GLOW, to.add(0, 0.6, 0), to, 2.6, 0.8, CYAN, 7);
				sparks(to.add(0, 0.2, 0), new Vec3(0, -1, 0), 14, 1.6, CYAN);
				shake(mc, to, 7, 1.2F);
			}
			case Packets.FX_TEAR -> {
				for (int i = 0; i < 4; i++) {
					double a = i * 1.57 + 0.5;
					Vec3 g = from.add(Math.cos(a) * 3, 0, Math.sin(a) * 3);
					bolt(to.add(Math.cos(a) * 6, 0, Math.sin(a) * 6), g, 0.7, CYAN);
					bolt(to, g, 0.25, WHITE);
				}
				for (int i = 0; i < 26; i++) {
					double a = i * 2.4, r = 2 + i * 0.5;
					Vec3 g = from.add(Math.cos(a) * r, 0, Math.sin(a) * r);
					add(Shape.SPIKE, g, g.add(Math.cos(a) * 0.8, 2.4 - i * 0.05, Math.sin(a) * 0.8), 0.45, 0.1, CYAN, 16 + i);
				}
				for (int i = 0; i < 3; i++) {
					add(Shape.WAVE, from.add(0, 0.15 + i * 0.05, 0), from, 1.5, 20 + i * 5, i == 1 ? WHITE : CYAN, 26 + i * 6);
				}
				add(Shape.GLOW, from.add(0, 2, 0), from, 16, 5, CYAN, 22);
				shake(mc, from, 90, 4);
			}
			case Packets.FX_MARK -> {
				// 떨어질 자리: 바깥 고리는 그대로 있고 안쪽 고리가 차올라 닿는 순간에 맞는다
				double r = to.distanceTo(from);
				Vec3 g = from.add(0, 0.08, 0);
				LIVE.add(new Piece(Shape.MARK, g, g, (float) r, (float) r, ORANGE, fx.hits()));
				LIVE.add(new Piece(Shape.MARK, g, g, 0.2F, (float) r, WHITE, fx.hits()));
			}
			case Packets.FX_ROCK -> LIVE.add(new Piece(Shape.ROCK, from, to, 1, 1, WHITE, fx.hits()));
			case Packets.FX_CLAW -> LIVE.add(new Piece(Shape.ROCK, from, to, 2, 1, WHITE, fx.hits()));
			case Packets.FX_CRATE -> LIVE.add(new Piece(Shape.ROCK, from, to, 3, 1, WHITE, fx.hits()));
			case Packets.FX_HORSE -> LIVE.add(new Piece(Shape.ROCK, from, to, 6, fx.hits(), WHITE, fx.hits() + 22));
			case Packets.FX_CABIN -> LIVE.add(new Piece(Shape.ROCK, from, to, 7, 1, WHITE, fx.hits()));
			case Packets.FX_FEATHER -> LIVE.add(new Piece(Shape.ROCK, from, to, 5, 1, WHITE, fx.hits()));
			case Packets.FX_STORM -> {
				bolt(from, to, 0.55, CYAN);
				bolt(from, to, 0.2, WHITE);
				add(Shape.FLOOR, to.add(0, 0.12, 0), to, 0.4, 3.2, CYAN, 9);
				add(Shape.GLOW, to.add(0, 0.8, 0), to, 4, 1, CYAN, 8);
				sparks(to.add(0, 0.3, 0), new Vec3(0, -1, 0), 16, 2, CYAN);
				shake(mc, to, 16, 1.6F);
			}
			case Packets.FX_SUN -> {
				// 태양에서 바닥까지 이어진 빛. 닿은 자리는 잠시 달아올라 있다
				Vec3 near = from.lerp(to, 0.02);
				add(Shape.BEAM, near, to, 1.5, 0.9, 0xE8641C, 4);
				add(Shape.BEAM, near, to, 0.8, 0.5, 0xFFC25A, 4);
				add(Shape.BEAM, near, to, 0.3, 0.2, 0xFFF6D8, 3);
				Vec3 foot = new Vec3(from.x, to.y, from.z), way = to.subtract(foot).normalize();
				for (int i = 0; i < 5; i++) {
					Vec3 g = foot.add(way.scale(5 + i * 4.6 + RNG.nextDouble() * 2)).add(0, 0.13, 0);
					add(Shape.FLOOR, g, g, 1.9, 1.2, i % 2 == 0 ? ORANGE : 0xFFC25A, 12);
				}
				add(Shape.BEAM, foot.add(way.scale(4)).add(0, 0.5, 0), to.add(0, 0.5, 0), 0.9, 0.3, ORANGE, 5);
				sparks(foot.add(way.scale(6 + RNG.nextDouble() * 16)).add(0, 0.3, 0), new Vec3(0, -1, 0), 5, 1.3, ORANGE);
				shake(mc, to, 20, 0.35F);
			}
			case Packets.FX_LAMP -> LIVE.add(new Piece(Shape.ROCK, from, to, 4, 1, WHITE, fx.hits()));
			case Packets.FX_RAKE -> {
				// 손톱 네 줄이 지나간 호. 안쪽은 달아오르고 바깥은 결정 가루가 날린다
				Vec3 bulge = (fx.hits() == 0 ? new Vec3(from.x - to.x, 0, from.z - to.z).normalize() : mc.player.position().subtract(from).multiply(1, 0, 1).normalize()).scale(2.2);
				Vec3 last = null;
				for (int i = 0; i <= 14; i++) {
					double k = i / 14.0;
					Vec3 q = from.lerp(to, k).add(bulge.scale(4 * k * (1 - k)));
					if (last != null) {
						double w = 0.5 * Math.sin(Math.PI * k * 0.9) + 0.05;
						add(Shape.BEAM, last, q, w, w * 0.2, ORANGE, 4 + i / 3);
						add(Shape.BEAM, last, q, w * 0.4, 0.02, 0xFFE0A8, 3 + i / 4);
						add(Shape.BEAM, last.add(0, 0.5, 0), q.add(0, 0.5, 0), w * 0.24, 0.01, CYAN, 4 + i / 3);
					}
					last = q;
				}
				sparks(to, to.subtract(from).normalize(), 16, 1.8, ORANGE);
				sparks(to, new Vec3(0, 1, 0), 8, 1.4, CYAN);
				shake(mc, to, 9, 0.9F);
			}
			case Packets.FX_CHAIN -> {
				add(Shape.BEAM, from, to, 0.3, 0.04, CYAN, 7);
				add(Shape.BEAM, from, to, 0.1, 0.03, WHITE, 5);
				add(Shape.FLOOR, to.add(0, -0.3, 0), to, 0.3, 1.8, CYAN, 7);
				sparks(to, new Vec3(0, -1, 0), 5, 1.4, CYAN);
			}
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
			case Packets.FX_FORGE -> {
				int c = Grade.values()[fx.hits()].color;
				add(Shape.GLOW, from, from, 0.9, 0.2, WHITE, 5);
				add(Shape.FLOOR, from, from, 0.1, 1.1 + fx.hits() * 0.2, c, 9);
				sparks(from, new Vec3(0, 1, 0), 14 + fx.hits() * 6, 1.3, CYAN);
				sparks(from, new Vec3(0, 1, 0), 10, 1, ORANGE);
				if (fx.hits() >= 3) {
					add(Shape.BEAM, from, from.add(0, 2.4, 0), 0.16, 0.02, c, 14);
				}
				shake(mc, from, 5, 0.35F);
			}
			case Packets.FX_LEVEL -> {
				add(Shape.FLOOR, from.add(0, 0.08, 0), from, 0.5, 4.5, CYAN, 18);
				add(Shape.FLOOR, from.add(0, 0.1, 0), from, 0.3, 3, CYAN, 26);
				sparks(from.add(0, 0.4, 0), new Vec3(0, 1, 0), 26, 1.6, CYAN);
				var me = net.minecraft.client.Minecraft.getInstance().player;
				if (me != null && me.getId() == fx.owner()) {
					ClientState.levelled = 110;
					Sounds.own("level");
				}
			}
			case Packets.FX_PARCEL -> {
				add(Shape.FLOOR, from.add(0, 0.08, 0), from, 0.4, 3, fx.hits() == 0 ? ORANGE : CYAN, 12);
				sparks(from.add(0, 0.6, 0), new Vec3(0, -1, 0), 12, 1.2, CYAN);
			}
			case Packets.FX_SPLASH -> splash(from, fx.hits());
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
			float k = (float) Math.max(0, 1 - mc.player.position().distanceTo(at) / range) * power * kr.rift.client.Prefs.get().shake;
			ClientState.recoil += k;
			mc.player.setXRot(mc.player.getXRot() - k);
		}
	}

	/** 웅덩이에 떨어진 빗방울. */
	static void ring(Vec3 at) {
		add(Shape.FLOOR, at.add(0, 0.04, 0), at, 0.03, 0.22, 0x6F8C9A, 8);
	}

	/** 물 위에 번지는 동그라미. */
	static void ripple(Vec3 at, boolean big) {
		add(Shape.FLOOR, at.add(0, 0.03, 0), at, 0.1, big ? 1.5 : 0.8, 0x7FB8C4, big ? 14 : 18);
		if (big) {
			drops(at, 4, 0.5);
		}
	}

	/** 네모난 물방울이 왕관처럼 튀었다가 떨어진다. */
	private static void drops(Vec3 at, int n, double power) {
		for (int i = 0; i < n; i++) {
			double a = Math.PI * 2 * i / n + RNG.nextDouble() * 0.5, out = (0.25 + RNG.nextDouble() * 0.9) * power, up = (0.7 + RNG.nextDouble() * 1.1) * power;
			double s = 0.035 + RNG.nextDouble() * 0.05 * Math.min(1.4, power);
			add(Shape.DROP, at.add(Math.cos(a) * 0.12, 0, Math.sin(a) * 0.12), new Vec3(Math.cos(a) * out, up, Math.sin(a) * out), s, s * 0.6, i % 3 == 0 ? WHITE : i % 3 == 1 ? 0xA9E4EE : 0x6CC6DA, 10 + RNG.nextInt(6));
		}
	}

	/** kind: 0 찌가 떨어짐, 1 입질, 2 챔질과 건짐, 3 줄이 끊어짐. */
	private static void splash(Vec3 at, int kind) {
		double p = new double[] {0.7, 0.55, 1.5, 1.1}[Math.clamp(kind, 0, 3)];
		drops(at, (int) (14 + 30 * p), p);
		for (int i = 0; i < (kind == 2 ? 3 : 2); i++) {
			add(Shape.FLOOR, at.add(0, 0.03, 0), at, 0.1, (0.9 + i * 0.7) * p + 0.3, i == 0 ? 0xCFF2F7 : 0x7FB8C4, 10 + i * 5);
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
					if (p.shape != Shape.DROP && p.shape != Shape.GLOW && p.shape != Shape.ROCK && tex == (p.shape == Shape.BEAM || p.shape == Shape.SPIKE ? BEAM : RING)) {
						piece(pose, out, p, cam, partial);
					}
				}
			});
		}
		ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(WHITE_TEX), (pose, out) -> {
			for (Piece p : pieces) {
				if (p.shape == Shape.DROP) {
					drop(pose, out, p, cam, partial);
				}
			}
		});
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
		String name = p.size0 == 2 ? "claw" : p.size0 == 3 ? "box_blue" : p.size0 == 4 ? "chandelier" : p.size0 == 5 ? "feather" : p.size0 == 6 ? "merry_horse" : p.size0 == 7 ? "merry_cabin" : "debris";
		Rig rig = HEAVY.computeIfAbsent(name, Rig::new);
		if (p.size0 == 6) {
			horse(ctx, mc, p, cam, partial, rig);
			return;
		}
		float t = Math.min(1, (p.age + partial) / p.life);
		boolean claw = name.equals("claw");      // 집게는 곧장, 점점 빠르게 떨어진다
		boolean lamp = name.equals("chandelier");      // 줄이 끊겨 잠깐 흔들리다가 떨어진다
		float gone = Math.max(0, t - 0.45F) / 0.55F;
		boolean feather = name.equals("feather");      // 솟았다가 곤두박질친다
		Vec3 at = feather ? p.a.lerp(p.b, t * t).add(0, Math.sin(Math.min(1, t * 1.6) * Math.PI) * 5, 0) : lamp ? p.a.lerp(p.b, gone * gone) : claw ? p.a.lerp(p.b, t * t) : p.a.lerp(p.b, t).add(0, Math.sin(t * Math.PI) * 3.5, 0);
		PoseStack stack = ctx.poseStack();
		stack.pushPose();
		stack.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
		if (feather) {
			Vec3 way = p.b.subtract(p.a);
			stack.rotate(new org.joml.Quaternionf().rotationTo(0, -1, 0, (float) way.x, (float) way.y, (float) way.z));
		}
		int light = LightCoordsUtil.getLightCoords(mc.level, BlockPos.containing(at));
		Rig.Pose turn = feather ? rig.pose() : lamp ? rig.pose().turn("root", net.minecraft.util.Mth.sin(t * 24) * 9 * (1 - gone), 0, 0) : claw ? rig.pose().turn("root", 0, t * 90, 0) : rig.pose().turn("root", t * (name.equals("debris") ? 420 : 190), t * 160, 0);
		rig.draw(stack, turn, light, OverlayTexture.NO_OVERLAY, -1, (pose, body, shine) -> {
			ctx.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityCutout(Rift.id("textures/mob/" + name + ".png")), body::accept);
			if (lamp || feather) {
				ctx.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.eyes(Rift.id("textures/mob/" + name + "_glow.png")), shine::accept);
			}
		});
		stack.popPose();
	}

	/** 어깨에서 뛰어내린 회전목마의 말. 땅을 박차며 곧장 달리고, 끝에서 땅속으로 꺼진다. */
	private static void horse(LevelSubmitContext ctx, Minecraft mc, Piece p, Vec3 cam, float partial, Rig rig) {
		float now = p.age + partial - p.size1, t = Math.clamp(now / (p.life - p.size1), 0, 1), step = now * 0.9F, up = now < 0 ? Math.clamp(-now / p.size1, 0, 1) : 0, sink = Math.max(0, t - 0.88F) / 0.12F;
		Vec3 way = p.b.subtract(p.a), at = p.a.lerp(p.b, t).add(0, up * 7 + (now > 0 ? Math.abs(net.minecraft.util.Mth.sin(step)) * 0.45 : 0) - sink * 1.6, 0);
		PoseStack stack = ctx.poseStack();
		stack.pushPose();
		stack.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
		stack.rotate(new org.joml.Quaternionf().rotationY((float) Math.atan2(-way.x, -way.z)));
		Rig.Pose pose = rig.pose().turn("root", net.minecraft.util.Mth.sin(step) * 13 - up * 20, 0, 0);
		for (String n : new String[] {"r", "l"}) {
			float k = n.equals("r") ? 0 : 0.5F;
			pose.turn("f_" + n, net.minecraft.util.Mth.sin(step + k) * 48, 0, 0).turn("h_" + n, net.minecraft.util.Mth.sin(step + 2.4F + k) * 44, 0, 0);
		}
		rig.draw(stack, pose, LightCoordsUtil.getLightCoords(mc.level, BlockPos.containing(at.add(0, 1, 0))), OverlayTexture.NO_OVERLAY, -1, (q, body, shine) -> {
			ctx.submitNodeCollector().submitCustomGeometry(q, RenderTypes.entityCutout(Rift.id("textures/mob/merry_horse.png")), body::accept);
			ctx.submitNodeCollector().submitCustomGeometry(q, RenderTypes.eyes(Rift.id("textures/mob/merry_horse_glow.png")), shine::accept);
		});
		stack.popPose();
	}

	private static void drop(PoseStack.Pose pose, VertexConsumer out, Piece p, Vec3 cam, float partial) {
		float t = Math.min(1, (p.age + partial) / p.life);
		double s = p.size0 + (p.size1 - p.size0) * t, y = p.b.y * 4 * t * (1 - t) - 0.1 * t;
		Vec3 c = p.a.add(p.b.x * t, y, p.b.z * t).subtract(cam);
		for (int f = 0; f < 3; f++) {
			// 눈에 보이는 세 면만. 윗면이 가장 밝다
			Vec3 n = f == 0 ? new Vec3(0, c.y < 0 ? s : -s, 0) : f == 1 ? new Vec3(c.x < 0 ? s : -s, 0, 0) : new Vec3(0, 0, c.z < 0 ? s : -s);
			Vec3 u = f == 1 ? new Vec3(0, s, 0) : new Vec3(s, 0, 0), v = f == 2 ? new Vec3(0, s, 0) : new Vec3(0, 0, s), m = c.add(n);
			float k = f == 0 ? 1 : f == 1 ? 0.86F : 0.74F;
			int col = 0xFF000000 | (int) ((p.color >> 16 & 255) * k) << 16 | (int) ((p.color >> 8 & 255) * k) << 8 | (int) ((p.color & 255) * k);
			quad(pose, out, col, m.subtract(u).subtract(v), m.subtract(u).add(v), m.add(u).add(v), m.add(u).subtract(v));
		}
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
