package kr.rift.fish;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.block.RiftBlocks;
import kr.rift.combat.Combat;
import kr.rift.craft.Workshop;
import kr.rift.item.RiftItems;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
import kr.rift.ride.Garage;
import kr.rift.shop.Shop;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 한강 낚시의 서버 쪽. 도구함을 눌러 시작하고, 낚싯대는 무기 네 칸 다음 칸에 든다. */
public final class Fishing {
	public static final int SLOT = 4;
	/** 클라이언트가 보내는 일. 도구 셋은 BAIT 부터 차례대로다. */
	public static final int OPEN = 0, PRESS = 1, FREE = 2, BAIT = 3, NET = 4, RIG = 5, QUIT = 6;
	private static final double REACH = 5, LEAVE = 14;
	private static final AttachmentType<Creel> CREEL = AttachmentRegistry.create(Rift.id("creel"), b -> b.persistent(Creel.CODEC).copyOnDeath().initializer(Creel::new));

	private static final class Seat {
		final Angler a = new Angler(new Random());
		final BlockPos box;
		Vec3 at = Vec3.ZERO;
		boolean dirty = true, bent;

		Seat(BlockPos box) {
			this.box = box;
		}
	}

	private static final Map<UUID, Seat> SEATS = new HashMap<>();

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Reel.TYPE, (p, ctx) -> act(ctx.player(), p.op()));
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			for (ServerPlayer p : s.getPlayerList().getPlayers()) {
				Seat seat = SEATS.get(p.getUUID());
				if (seat != null) {
					tick(p, seat);
				}
			}
		});
		// 낚시하다 꺼졌으면 낚싯대가 남아 있을 수 있다
		ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> {
			if (h.player.getInventory().getItem(SLOT).is(RiftItems.get("mana_rod"))) {
				h.player.getInventory().setItem(SLOT, ItemStack.EMPTY);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
			if (SEATS.containsKey(h.player.getUUID())) {
				stop(h.player);
			}
		});
	}

	public static Creel of(ServerPlayer p) {
		return p.getAttachedOrCreate(CREEL);
	}

	public static boolean sitting(ServerPlayer p) {
		return SEATS.containsKey(p.getUUID());
	}

	/** 시험에서 진행을 들여다보고 앞당길 때 쓴다. */
	public static Angler angler(ServerPlayer p) {
		Seat s = SEATS.get(p.getUUID());
		return s == null ? null : s.a;
	}

	public static BlockPos box(Level level, Vec3 at) {
		BlockPos c = BlockPos.containing(at);
		for (BlockPos q : BlockPos.betweenClosed(c.offset(-5, -2, -5), c.offset(5, 2, 5))) {
			if (level.getBlockState(q).is(RiftBlocks.get("fish_box")) && Vec3.atCenterOf(q).distanceTo(at) < REACH) {
				return q.immutable();
			}
		}
		return null;
	}

	private static void act(ServerPlayer p, int op) {
		Seat s = SEATS.get(p.getUUID());
		if (op == OPEN) {
			if (s != null) {
				stop(p);
			} else {
				start(p);
			}
			return;
		}
		if (s == null) {
			return;
		}
		Creel c = of(p);
		switch (op) {
			case PRESS -> press(p, s);
			case FREE -> s.a.pull = false;
			case BAIT -> {
				if (c.bait > 0 && s.a.bait == 0) {
					c.bait--;
					s.a.bait = 3;
					Garage.tip(p, "떡밥을 달았습니다 · 세 번 동안 입질이 빨라집니다");
				}
			}
			case NET -> {
				if (c.net > 0 && s.a.net()) {
					c.net--;
					land(p, s);
				} else if (s.a.state == Angler.State.FIGHT) {
					Garage.tip(p, "아직 뜰채가 닿지 않습니다");
				}
			}
			case RIG -> {
				if (c.rig > 0 && !s.a.heavy && s.a.state != Angler.State.FIGHT) {
					c.rig--;
					s.a.heavy = true;
					Garage.tip(p, "굵은 채비로 바꿨습니다 · 다음 한 마리는 큰 것을 노립니다");
				}
			}
			case QUIT -> {
				stop(p);
				return;
			}
			default -> { }
		}
		s.dirty = true;
	}

	private static void start(ServerPlayer p) {
		BlockPos box = box(p.level(), p.position());
		if (box == null || p.isPassenger() || !p.isAlive()) {
			return;
		}
		SEATS.put(p.getUUID(), new Seat(box));
		boolean full = of(p).fill(System.currentTimeMillis());
		save(p);
		rod(p, false);
		p.getInventory().setSelectedSlot(SLOT);
		p.connection.send(new ClientboundSetHeldSlotPacket(SLOT));
		Garage.tip(p, full ? "도구함을 새로 채웠습니다 · 물을 보고 던지세요" : "물을 보고 던지세요");
	}

	public static void stop(ServerPlayer p) {
		if (SEATS.remove(p.getUUID()) == null) {
			return;
		}
		save(p);
		p.getInventory().setItem(SLOT, ItemStack.EMPTY);
		p.getInventory().setSelectedSlot(0);
		if (!p.hasDisconnected()) {
			p.connection.send(new ClientboundSetHeldSlotPacket(0));
		}
		send(p, new Packets.Angle(p.getId(), -1, Vec3.ZERO, 0, 0, 0, false, 0, 0, 0, 0, false));
	}

	/** 손에 든 낚싯대. 고기가 물면 휜 모양으로 바뀐다. */
	private static void rod(ServerPlayer p, boolean bent) {
		ItemStack s = new ItemStack(RiftItems.get("mana_rod"));
		if (bent) {
			s.set(DataComponents.ITEM_MODEL, Rift.id("mana_rod_bent"));
		}
		p.getInventory().setItem(SLOT, s);
	}

	private static void press(ServerPlayer p, Seat s) {
		if (s.a.state == Angler.State.IDLE) {
			Vec3 at = water(p);
			if (at == null) {
				Garage.tip(p, "물이 있는 쪽을 보고 던지세요");
				return;
			}
			s.at = at;
			s.a.cast();
			Combat.fx(p, Packets.FX_CAST, p.getEyePosition(), at, 0);
			return;
		}
		boolean night = p.level().getOverworldClockTime() % 24000 > 12500;
		after(p, s, s.a.press(night));
	}

	/** 바라보는 쪽 물 위의 자리. 먼 곳을 보면 가장 멀리 던진다. */
	static Vec3 water(ServerPlayer p) {
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		double flat = Math.hypot(look.x, look.z);
		if (flat < 0.1) {
			return null;
		}
		for (double d = 16; d >= 4; d -= 1) {
			double far = look.y < -0.1 ? Math.min(d, (eye.y - 61) / -look.y * flat) : d;
			double x = eye.x + look.x / flat * far, z = eye.z + look.z / flat * far;
			BlockPos top = BlockPos.containing(x, 60.5, z);
			if (p.level().getFluidState(top).is(FluidTags.WATER) && p.level().getBlockState(top.above()).isAir()) {
				return new Vec3(x, top.getY() + p.level().getFluidState(top).getHeight(p.level(), top), z);
			}
		}
		return null;
	}

	private static void tick(ServerPlayer p, Seat s) {
		if (!p.isAlive() || p.isPassenger() || p.hurtTime > 0 || p.distanceToSqr(Vec3.atCenterOf(s.box)) > LEAVE * LEAVE) {
			stop(p);
			return;
		}
		Creel c = of(p);
		after(p, s, s.a.tick(c.rig));
		if (!sitting(p)) {
			return;
		}
		boolean bent = s.a.state == Angler.State.FIGHT || s.a.state == Angler.State.BITE;
		if (bent != s.bent) {
			s.bent = bent;
			rod(p, bent);
		}
		if (s.dirty || s.a.state == Angler.State.FIGHT || p.tickCount % 10 == 0) {
			s.dirty = false;
			Angler a = s.a;
			send(p, new Packets.Angle(p.getId(), a.state.ordinal(), s.at, a.tension, a.far, a.timer, a.surge > 0, c.bait, c.net, c.rig, a.bait, a.heavy));
		}
	}

	private static void after(ServerPlayer p, Seat s, Angler.Event e) {
		if (e == Angler.Event.NONE) {
			return;
		}
		s.dirty = true;
		switch (e) {
			case SPLASH -> Combat.fx(p, Packets.FX_SPLASH, s.at, s.at, 0);
			case NIBBLE -> Combat.fx(p, Packets.FX_SPLASH, s.at, s.at, 1);
			case HOOKED -> Combat.fx(p, Packets.FX_SPLASH, s.at, s.at, 2);
			case MISSED -> Garage.tip(p, "미끼만 떼였습니다 · 다시 기다립니다");
			case SAVED -> {
				of(p).rig--;
				Garage.tip(p, "줄이 끊어져 여벌 채비로 이었습니다");
			}
			case SNAPPED -> {
				s.a.heavy = false;
				Combat.fx(p, Packets.FX_SPLASH, s.at, s.at, 3);
				Garage.tip(p, "줄이 끊어졌습니다 · 내달릴 때는 늦춰 주세요");
			}
			case ESCAPED -> {
				s.a.heavy = false;
				Garage.tip(p, "줄이 느슨해져 놓쳤습니다");
			}
			case LANDED -> land(p, s);
			default -> { }
		}
	}

	private static void land(ServerPlayer p, Seat s) {
		Fish f = s.a.fish;
		float cm = s.a.cm;
		int won = f.price(cm);
		boolean best = of(p).note(f, cm);
		save(p);
		kr.rift.codex.Codex.of(p).keep("size." + f.name(), Math.round(cm * 10));
		kr.rift.codex.Codex.note(p, "fish." + f.name());
		s.a.reset();
		s.a.heavy = false;
		s.dirty = true;
		Combat.fx(p, Packets.FX_SPLASH, s.at, s.at, 2);
		if (ServerPlayNetworking.canSend(p, Packets.Caught.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Caught(f.ordinal(), cm, won, best && !f.junk()));
		}
		Shop.pay(p, won);
		kr.rift.grow.Training.gain(p, won / 600);
		if (f.mat() != null) {
			Workshop.give(p, f.mat(), f == Fish.GIANT ? 3 : 1);
		}
		if (!f.junk()) {
			Contracts.caught(p);
		}
	}

	private static void save(ServerPlayer p) {
		p.setAttached(CREEL, of(p));
	}

	private static void send(ServerPlayer p, Packets.Angle a) {
		for (ServerPlayer o : PlayerLookup.around(p.level(), p.position(), 64)) {
			if (ServerPlayNetworking.canSend(o, Packets.Angle.TYPE)) {
				ServerPlayNetworking.send(o, a);
			}
		}
	}

	private Fishing() {
	}
}
