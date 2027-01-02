package kr.rift.home;

import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.block.RiftBlocks;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Slot;
import kr.rift.item.RiftItems;
import kr.rift.net.Packets;
import kr.rift.ride.Garage;
import kr.rift.ride.Travel;
import kr.rift.run.Raid;
import kr.rift.social.Crews;
import kr.rift.world.CityGenerator;
import kr.rift.world.Flats;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 집의 서버 쪽: 집 나눠 주기, 드나들기, 보관함, 진열대에 걸린 장비. */
public final class Home {
	public static final int STORE = 0, TAKE = 1, SHOW = 2, HIDE = 3, GROW = 4, DOOR = 5, WAKE = 6, LEAVE = 7, ENTER = 8, ASK = 9, GO = 10;
	private static final String TAG = "rift_home";
	private static final double REACH = 6;
	private static final AttachmentType<Den> DEN = AttachmentRegistry.create(Rift.id("den"), b -> b.persistent(Den.CODEC).copyOnDeath().initializer(Den::new));
	/** 이미 주인이 있는 집 번호. 접속하지 않은 사람의 집도 비워 두어야 해서 세계에 적는다. */
	private static final AttachmentType<Map<String, Integer>> OWNERS = AttachmentRegistry.create(Rift.id("flats"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).initializer(Map::of));

	private record Trip(Vec3 from, int left) {
	}

	private static final Map<UUID, Trip> TRIPS = new HashMap<>();
	/** 지금 켜 둔 진열대. 사람이 있는 집에만 놓는다. */
	private static final Map<Integer, List<Display.ItemDisplay>> RACKS = new HashMap<>();
	private static final Set<UUID> LIVE = new HashSet<>();
	private static final Map<UUID, Integer> INSIDE = new HashMap<>();

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.HomeAct.TYPE, (p, ctx) -> act(ctx.player(), p.op(), p.id()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> {
			INSIDE.remove(h.player.getUUID());
			sync(h.player);
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
			TRIPS.remove(h.player.getUUID());
			INSIDE.remove(h.player.getUUID());
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> sync(now));
		ServerTickEvents.END_SERVER_TICK.register(Home::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			TRIPS.clear();
			RACKS.clear();
			LIVE.clear();
			INSIDE.clear();
		});
		// 꺼질 때 세계에 남은 진열품은 다시 읽히는 순간 치운다
		ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
			if (e instanceof Display.ItemDisplay && e.entityTags().contains(TAG) && !LIVE.contains(e.getUUID())) {
				e.discard();
			}
		});
	}

	public static Den of(ServerPlayer p) {
		return p.getAttachedOrCreate(DEN);
	}

	private static boolean city(ServerLevel l) {
		return l.getChunkSource().getGenerator() instanceof CityGenerator;
	}

	/** 아직 집이 없으면 빈 집을 하나 준다. 모자라면 -1 로 남는다. */
	private static void settle(ServerPlayer p) {
		ServerLevel w = p.level().getServer().overworld();
		if (of(p).flat >= 0 && of(p).flat < Flats.all().size() || !city(w)) {
			return;
		}
		Map<String, Integer> owners = new HashMap<>(w.getAttachedOrCreate(OWNERS));
		Integer mine = owners.get(p.getStringUUID());
		for (int i = 0; mine == null && i < Flats.all().size(); i++) {
			if (!owners.containsValue(i)) {
				mine = i;
			}
		}
		if (mine != null) {
			owners.put(p.getStringUUID(), mine);
			w.setAttached(OWNERS, Map.copyOf(owners));
			of(p).flat = mine;
		}
	}

	public static void sync(ServerPlayer p) {
		settle(p);
		p.setAttached(DEN, of(p));
		if (ServerPlayNetworking.canSend(p, Packets.Lodge.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Lodge(Packets.still(Den.CODEC, of(p))));
		}
	}

	public static boolean is(BlockState s, String... names) {
		for (String n : names) {
			if (s.is(RiftBlocks.get(n))) {
				return true;
			}
		}
		return false;
	}

	public static void act(ServerPlayer p, int op, int id) {
		if (!p.isAlive() || p.isSpectator() || !city(p.level())) {
			return;
		}
		if (op == ENTER) {
			enter(p, id);
		} else if (op == ASK) {
			doors(p);
		} else if (op == GO) {
			go(p);
		} else if (op == LEAVE) {
			leave(p);
		} else if (Flats.at(p.position()) == of(p).flat && of(p).flat >= 0) {
			arrange(p, op, id);
		}
	}

	/** 자기 집 안에서만 되는 일. */
	private static void arrange(ServerPlayer p, int op, int id) {
		Den d = of(p);
		var l = Armory.of(p);
		boolean ok = switch (op) {
			case STORE -> d.store(l, id);
			case TAKE -> d.take(l, id);
			case SHOW -> d.show(l, id);
			case HIDE -> d.hide(l, id);
			default -> false;
		};
		if (ok) {
			Armory.refresh(p);
			if (op == SHOW || op == HIDE) {
				clear(d.flat);
			}
		} else if (op == STORE && d.chest.size() >= d.size) {
			Garage.tip(p, "보관함이 가득 찼습니다");
		} else if (op == TAKE && l.bag.size() >= kr.rift.gear.Loadout.BAG) {
			Garage.tip(p, "가방이 가득 찼습니다");
		}
		if (op == GROW && d.price() >= 0 && Garage.of(p).money >= d.price()) {
			Garage.of(p).money -= d.price();
			Garage.sync(p);
			d.size += Den.STEP;
		} else if (op == DOOR && id >= Den.NOBODY && id <= Den.ANYONE) {
			d.door = id;
		} else if (op == WAKE) {
			d.wake = !d.wake;
			Flats.Flat f = Flats.all().get(d.flat);
			p.setRespawnPosition(d.wake ? new ServerPlayer.RespawnConfig(new LevelData.RespawnData(GlobalPos.of(p.level().dimension(), BlockPos.containing(f.entry())), f.look(), 0), true) : null, false);
			p.setHealth(p.getMaxHealth());
			Garage.tip(p, d.wake ? "푹 쉬었습니다 · 이제 쓰러지면 집에서 일어납니다" : "푹 쉬었습니다 · 이제 쓰러지면 도심에서 일어납니다");
		}
		sync(p);
	}

	private static ServerPlayer owner(MinecraftServer s, int flat) {
		return s.getPlayerList().getPlayers().stream().filter(o -> of(o).flat == flat).findFirst().orElse(null);
	}

	private static boolean welcome(ServerPlayer guest, ServerPlayer host) {
		int door = of(host).door;
		return guest == host || door == Den.ANYONE || door == Den.CREW && Crews.together(guest, host);
	}

	/** 공동 현관의 인터폰 앞인가. */
	private static boolean outside(ServerPlayer p) {
		return Flats.all().stream().anyMatch(f -> f.street().distanceTo(p.position()) < REACH);
	}

	/** 들어갈 수 있는 집을 알려 준다. */
	private static void doors(ServerPlayer p) {
		List<Packets.Door> out = new ArrayList<>();
		for (ServerPlayer o : p.level().getServer().getPlayerList().getPlayers()) {
			if (of(o).flat >= 0 && welcome(p, o)) {
				out.add(new Packets.Door(of(o).flat, o.getGameProfile().name(), o == p));
			}
		}
		out.sort((a, b) -> Boolean.compare(b.mine(), a.mine()));
		ServerPlayNetworking.send(p, new Packets.Doors(out));
	}

	private static void enter(ServerPlayer p, int flat) {
		ServerPlayer host = owner(p.level().getServer(), flat);
		String no = !outside(p) ? "현관에서 너무 멉니다" : host == null ? "집에 아무도 없습니다" : !welcome(p, host) ? "문이 잠겨 있습니다" : Raid.carrying(p) ? "지금은 들어갈 수 없습니다" : null;
		if (no != null) {
			Garage.tip(p, no);
		} else {
			move(p, flat);
		}
	}

	private static void move(ServerPlayer p, int flat) {
		Flats.Flat f = Flats.all().get(flat);
		Vec3 at = f.entry();
		p.level().getChunk(BlockPos.containing(at));
		p.stopRiding();
		Combat.release(p);
		p.teleportTo(p.level(), at.x, at.y, at.z, Set.of(), f.look(), 8, true);
		p.resetFallDistance();
		if (of(p).flat == flat && !of(p).seen) {
			of(p).seen = true;
			sync(p);
		}
	}

	private static void leave(ServerPlayer p) {
		int i = Flats.at(p.position());
		if (i < 0) {
			return;
		}
		Flats.Flat f = Flats.all().get(i);
		Vec3 at = f.street();
		p.level().getChunk(BlockPos.containing(at));
		Combat.release(p);
		p.teleportTo(p.level(), at.x, at.y, at.z, Set.of(), 180, 0, true);
		p.resetFallDistance();
	}

	/** 지도에서 집으로. 한 번 찾아간 뒤부터 되고 요금은 없다. */
	private static void go(ServerPlayer p) {
		String no = of(p).flat < 0 || !of(p).seen ? "먼저 한 번 찾아가야 합니다" : Flats.at(p.position()) == of(p).flat ? "이미 집입니다" : Travel.barred(p);
		if (no != null) {
			Garage.tip(p, no);
			return;
		}
		TRIPS.put(p.getUUID(), new Trip(p.position(), Travel.WAIT));
		Garage.tip(p, "집으로 갑니다. 잠시 움직이지 마세요");
	}

	private static void tick(MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (!city(level)) {
			return;
		}
		for (ServerPlayer p : List.copyOf(level.players())) {
			Trip t = TRIPS.get(p.getUUID());
			if (t == null) {
				continue;
			}
			String no = !p.isAlive() || p.position().distanceTo(t.from) > 1.2 ? "움직여서 가지 않았습니다" : Travel.barred(p);
			if (no != null || t.left <= 1) {
				TRIPS.remove(p.getUUID());
				if (no != null) {
					Garage.tip(p, no);
				} else {
					move(p, of(p).flat);
				}
			} else {
				TRIPS.put(p.getUUID(), new Trip(t.from, t.left - 1));
			}
		}
		if (server.getTickCount() % 5 != 0) {
			return;
		}
		Set<Integer> used = new HashSet<>();
		for (ServerPlayer p : level.players()) {
			int i = Flats.at(p.position());
			ServerPlayer host = i < 0 ? null : owner(server, i);
			if (host != null) {
				used.add(i);
				if (!RACKS.containsKey(i)) {
					hang(level, i, of(host));
				}
			}
			Integer was = INSIDE.put(p.getUUID(), i);
			if (i >= 0 && (was == null || was != i)) {
				Garage.tip(p, host == null ? Flats.all().get(i).name() : host == p ? Flats.all().get(i).name() + " · 내 집" : host.getGameProfile().name() + "의 집");
				// 걸어 들어오지 않고 집에서 일어난 경우에도 가 본 곳이 된다
				if (host == p && !of(p).seen) {
					of(p).seen = true;
					sync(p);
				}
			}
		}
		for (int i : List.copyOf(RACKS.keySet())) {
			if (!used.contains(i)) {
				clear(i);
			}
		}
	}

	/** 진열대를 비운다. 사람이 있으면 곧 다시 걸린다. */
	private static void clear(int flat) {
		for (Display.ItemDisplay d : RACKS.getOrDefault(flat, Collections.emptyList())) {
			LIVE.remove(d.getUUID());
			d.discard();
		}
		RACKS.remove(flat);
	}

	/** 타공판 위의 자리. 진열대 모델의 좌표(1/16칸)와 크기. */
	/** 걸이 하나. turn 은 좌우, tilt 는 위아래로 돌린 각도. */
	private record Peg(String model, float x, float y, float z, float scale, float turn, float tilt) {
		Peg(String model, float x, float y, float z, float scale, float turn) {
			this(model, x, y, z, scale, turn, 0);
		}
	}

	private static final Map<Slot, Peg> PEGS = Map.of(
		Slot.RIFLE, new Peg("mana_rifle", 15, 18.4F, 12.2F, 0.54F, 90),
		Slot.DRONE, new Peg("tactical_drone", -6, 17.6F, 9.8F, 0.46F, 0),
		Slot.BLADE, new Peg("mana_blade", 15, 11.2F, 12.4F, 0.54F, 90),
		Slot.CORE, new Peg("core_show", 23, 4.2F, 12.6F, 0.42F, 180),
		Slot.GAUNTLET, new Peg("gravity_gauntlet", 9, 3.7F, 11.6F, 0.36F, 180, 90),
		Slot.VEST, new Peg("vest_show", -4, 4.2F, 11.6F, 0.5F, 180));

	private static void hang(ServerLevel level, int flat, Den den) {
		Flats.Flat f = Flats.all().get(flat);
		BlockPos at = f.at(0, 5, 1);
		// 모델의 정면(북쪽)이 방 안쪽을 보게 돌린다
		float yaw = f.a() == Direction.EAST ? -90 : 90;
		Quaternionf face = new Quaternionf().rotateY((float) Math.toRadians(yaw));
		List<Display.ItemDisplay> out = new ArrayList<>();
		for (Gear g : den.shown.values()) {
			Peg p = PEGS.get(g.slot());
			ItemStack s = new ItemStack(RiftItems.get("mana_rifle"));
			s.set(DataComponents.ITEM_MODEL, Rift.id(g.arm() != null ? g.arm().item() : p.model));
			Display.ItemDisplay d = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
			d.addTag(TAG);
			d.setItemStack(s);
			d.setItemTransform(ItemDisplayContext.NONE);
			Vector3f off = face.transform(new Vector3f((p.x - 8) / 16, 0, (p.z - 8) / 16));
			d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(face).rotateY((float) Math.toRadians(p.turn)).rotateX((float) Math.toRadians(p.tilt)), new Vector3f(p.scale), new Quaternionf()));
			d.setViewRange(0.4F);
			d.snapTo(at.getX() + 0.5 + off.x, at.getY() + p.y / 16.0, at.getZ() + 0.5 + off.z, 0, 0);
			LIVE.add(d.getUUID());
			level.addFreshEntity(d);
			out.add(d);
		}
		RACKS.put(flat, out);
	}

	private Home() {
	}
}
