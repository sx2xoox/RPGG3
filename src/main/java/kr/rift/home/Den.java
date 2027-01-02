package kr.rift.home;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.gear.Slot;

/** 한 사람의 집: 어느 집인지, 보관함과 진열대에 무엇이 있는지. */
public final class Den {
	public static final int START = 30, STEP = 30, MAX = 180;
	/** 누가 들어올 수 있는가. */
	public static final int NOBODY = 0, CREW = 1, ANYONE = 2;

	public static final Codec<Den> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("flat", -1).forGetter(d -> d.flat),
		Gear.CODEC.listOf().optionalFieldOf("chest", List.of()).forGetter(d -> List.copyOf(d.chest)),
		Gear.CODEC.listOf().optionalFieldOf("shown", List.of()).forGetter(d -> List.copyOf(d.shown.values())),
		Codec.INT.optionalFieldOf("size", START).forGetter(d -> d.size),
		Codec.INT.optionalFieldOf("door", CREW).forGetter(d -> d.door),
		Codec.BOOL.optionalFieldOf("seen", false).forGetter(d -> d.seen),
		Codec.BOOL.optionalFieldOf("wake", false).forGetter(d -> d.wake)).apply(i, Den::new));

	public final List<Gear> chest = new ArrayList<>();
	public final Map<Slot, Gear> shown = new EnumMap<>(Slot.class);
	public int flat = -1, size = START, door = CREW;
	/** seen: 한 번이라도 들어가 봤다. wake: 쓰러지면 집에서 일어난다. */
	public boolean seen, wake;

	public Den() {
	}

	private Den(int flat, Collection<Gear> chest, Collection<Gear> shown, int size, int door, boolean seen, boolean wake) {
		this.flat = flat;
		this.chest.addAll(chest);
		shown.forEach(g -> this.shown.put(g.slot(), g));
		this.size = size;
		this.door = door;
		this.seen = seen;
		this.wake = wake;
	}

	/** 다음 늘리기에 드는 돈. 더 늘릴 수 없으면 -1. */
	public long price() {
		return size >= MAX ? -1 : 60_000L * (size / STEP) * (size / STEP);
	}

	private static Gear cut(List<Gear> from, int id) {
		for (int i = 0; i < from.size(); i++) {
			if (from.get(i).id() == id) {
				return from.remove(i);
			}
		}
		return null;
	}

	public boolean store(Loadout l, int id) {
		Gear g = chest.size() >= size ? null : cut(l.bag, id);
		return g != null && chest.add(g);
	}

	public boolean take(Loadout l, int id) {
		Gear g = l.bag.size() >= Loadout.BAG ? null : cut(chest, id);
		return g != null && l.bag.add(g);
	}

	/** 가방이나 보관함의 장비를 진열대에 건다. 걸려 있던 것은 그 자리로 간다. */
	public boolean show(Loadout l, int id) {
		boolean mine = chest.stream().anyMatch(g -> g.id() == id);
		List<Gear> from = mine ? chest : l.bag;
		Gear g = cut(from, id);
		if (g == null) {
			return false;
		}
		Gear old = shown.put(g.slot(), g);
		if (old != null) {
			from.add(old);
		}
		return true;
	}

	/** 진열대에서 내린다. 보관함이 가득하면 가방으로 간다. */
	public boolean hide(Loadout l, int slot) {
		if (slot < 0 || slot >= Slot.values().length || chest.size() >= size && l.bag.size() >= Loadout.BAG) {
			return false;
		}
		Gear g = shown.remove(Slot.values()[slot]);
		return g != null && (chest.size() < size ? chest : l.bag).add(g);
	}
}
