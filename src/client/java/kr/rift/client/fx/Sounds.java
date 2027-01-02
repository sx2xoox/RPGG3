package kr.rift.client.fx;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.gear.LootDrop;
import kr.rift.mob.Colossus;
import kr.rift.mob.RiftMob;
import kr.rift.mob.Sentinel;
import kr.rift.net.Packets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** 전투 소리. 서버가 보낸 효과와 같은 순간에 튼다. 어떤 소리를 겹칠지는 sounds.json 이 정한다. */
public final class Sounds {
	private static final Random RNG = new Random();
	private static final Map<Integer, Integer> SEEN = new HashMap<>();
	private static int reload;
	/** 지금까지 튼 이름(시험용). */
	public static final Map<String, Integer> PLAYED = new HashMap<>();

	public static void play(Vec3 at, String name) {
		Minecraft mc = Minecraft.getInstance();
		float bend = 0.95F + RNG.nextFloat() * 0.1F;       // 연사해도 똑같이 들리지 않게
		for (int i = 1; mc.level != null; i++) {
			Identifier id = Rift.id(i == 1 ? name : name + "." + i + "x");
			if (mc.getSoundManager().getSoundEvent(id) == null) {
				break;
			}
			mc.level.playLocalSound(at.x, at.y, at.z, SoundEvent.createVariableRangeEvent(id), SoundSource.PLAYERS, 1, bend, false);
			PLAYED.merge(name, 1, Integer::sum);
		}
	}

	/** 내 화면에서만 나는 소리. */
	public static void own(String name) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			play(mc.player.getEyePosition(), name);
		}
	}

	static void fx(Packets.Fx fx, boolean mine) {
		Vec3 from = fx.from(), to = fx.to();
		switch (fx.kind()) {
			case Packets.FX_SHOT -> play(from, mine && ClientState.now.overload() >= 80 ? "shot_hot" : "shot");
			case Packets.FX_RAIL -> play(from, "rail");
			case Packets.FX_SHELL -> {
				if (fx.hits() == 1) {
					play(from, "lob");
				}
			}
			case Packets.FX_BLAST -> play(from, "blast");
			case Packets.FX_BLADE -> {
				play(from, "blade");
				if (fx.hits() != 0) {
					play(to, "blade_hit");
				}
			}
			case Packets.FX_HEAVE -> play(from, "heave");
			case Packets.FX_SMASH -> play(from, "smash");
			case Packets.FX_REAP -> {
				play(from, "reap");
				if (fx.hits() != 0) {
					play(to, "blade_hit");
				}
			}
			case Packets.FX_THRUST -> play(from, "thrust");
			case Packets.FX_ARC -> play(to, "arc");
			case Packets.FX_SHOCK -> play(from, "shock");
			case Packets.FX_BURST -> play(from, "burst");
			case Packets.FX_WARD -> play(from, "ward");
			case Packets.FX_PARRY -> play(from, "parry");
			case Packets.FX_DASH -> play(from, "dash");
			case Packets.FX_DRONE -> play(from, "drone");
			case Packets.FX_PULL -> play(to, "pull");
			case Packets.FX_RAY -> play(from, "ray");
			case Packets.FX_SLAM -> play(from, "slam");
			case Packets.FX_SPIKE -> play(from, "spike");
			case Packets.FX_HIT -> play(from, "struck");
			case Packets.FX_SHATTER -> play(from, "shatter");
			case Packets.FX_WIRE -> play(from, fx.hits() != 0 ? "wire" : "wire_miss");
			case Packets.FX_WIRE_END -> play(from, "wire_off");
			case Packets.FX_USE -> play(from, new String[] {"use_kit", "use_clip", "use_cell"}[Math.clamp(fx.hits(), 0, 2)]);
			case Packets.FX_RAM -> play(from, "crash");
			case Packets.FX_BOLT -> play(to, "bolt");
			case Packets.FX_MARK -> play(from, "mark");
			case Packets.FX_FLAME -> play(from, "flame");
			case Packets.FX_NOVA -> play(from, "nova");
			case Packets.FX_CAST -> play(from, "cast");
			case Packets.FX_SPLASH -> play(from, new String[] {"plop", "nibble", "hooked", "snap"}[Math.clamp(fx.hits(), 0, 3)]);
			case Packets.FX_PARCEL -> play(from, fx.hits() == 0 ? "load" : "deliver");
			case Packets.FX_FORGE -> play(from, "forge");
			case Packets.FX_ROCK, Packets.FX_CRATE -> play(from, "rock");
			case Packets.FX_CHAIN, Packets.FX_CLAW -> play(from, "chain");
			case Packets.FX_HORN -> play(from, "horn");
			case Packets.FX_TEAR -> play(from, "tear");
			case Packets.FX_RAKE -> play(to, "struck");
			case Packets.FX_STORM -> play(to, "thunder");
			case Packets.FX_SUN -> {
				if (fx.hits() % 6 == 0) {
					play(from, "flame");
				}
			}
			case Packets.FX_LAMP -> play(from, "chain");
			case Packets.FX_DROP -> play(to, "bolt");
			case Packets.FX_HONK -> play(from, "honk");
			default -> { }
		}
		if (mine && fx.hits() != 0 && fx.kind() != Packets.FX_DRONE && fx.kind() != Packets.FX_SHELL) {
			own(fx.hits() < 0 ? "kill" : fx.kind() != Packets.FX_SHOT && fx.kind() != Packets.FX_RAIL ? "hit" : switch (fx.hits()) {
				case 2 -> "weak";
				case 3 -> "blocked";
				case 4 -> "crit";
				default -> "hit";
			});
		}
	}

	/** 몬스터의 예고 동작, 떨어진 장비, 장전 소리. */
	static void tick(Minecraft mc) {
		int now = ClientState.now.reload();
		if (now > 0 && reload == 0) {
			own("reload");
		} else if (now == 0 && reload > 0) {
			own(ClientState.now.mag() > 0 ? "reload_end" : "dry");
		}
		reload = now;
		Map<Integer, Integer> seen = new HashMap<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof RiftMob m && m.isAlive()) {
				int was = SEEN.getOrDefault(m.getId(), -1), time = m.actionTime + (m.action() << 16);
				seen.put(m.getId(), time);
				String name = "mob." + BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath() + ".";
				if (was >= 0 && (was >> 16 != m.action() || time < was)) {
					play(m.position(), name + m.action());
				}
				if (m instanceof Colossus && m.action() == Colossus.SIGNAL && crossed(was, time, Colossus.AMBER)) {
					play(m.position(), name + "amber");
				} else if (m instanceof Sentinel && m.action() == RiftMob.WINDUP && crossed(was, time, Sentinel.LOCK)) {
					play(m.position(), name + "lock");
				}
			} else if (e instanceof LootDrop d) {
				seen.put(d.getId(), 0);
				if (!SEEN.containsKey(d.getId())) {
					play(d.position(), "drop." + d.grade().ordinal());
				}
			}
		}
		SEEN.clear();
		SEEN.putAll(seen);
	}

	private static boolean crossed(int was, int time, int mark) {
		return was >> 16 == time >> 16 && (was & 0xFFFF) < mark && (time & 0xFFFF) >= mark;
	}

	static void clear() {
		SEEN.clear();
		reload = 0;
	}

	private Sounds() {
	}
}
