package kr.rift.craft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import kr.rift.gear.Affix;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Gun;
import kr.rift.gear.Loot;
import kr.rift.gear.Slot;
import kr.rift.gear.Unique;
import kr.rift.shop.Market;

/** 만들 수 있는 것 하나. 장비는 slot, 소모품은 good, 재료 바꾸기는 mat 이 채워져 있다. */
public final class Recipe {
	private static final String[] KIND = {"", "표준형", "강화형", "특수형"};
	public static final List<Recipe> ALL = build();

	public final int id;
	public final String name;
	public final Grade grade;
	public final Slot slot;
	public final Unique unique;
	/** 총이면 그 종류, 아니면 null. */
	public final Gun gun;
	public final Market.Good good;
	public final Mat mat;
	/** 한 번에 나오는 수. */
	public final int makes;
	public final Map<Mat, Integer> needs = new EnumMap<>(Mat.class);
	private final int shards, won;

	private Recipe(int id, String name, Grade grade, Slot slot, Gun gun, Unique unique, Market.Good good, Mat mat, int makes, int won, int shards, int alloy, int circuit, int crystal) {
		this.id = id;
		this.name = name;
		this.grade = grade;
		this.slot = slot;
		this.unique = unique;
		this.gun = gun;
		this.good = good;
		this.mat = mat;
		this.makes = makes;
		this.won = won;
		this.shards = shards;
		int[] n = {alloy, circuit, crystal};
		for (Mat m : Mat.values()) {
			if (n[m.ordinal()] > 0) {
				needs.put(m, n[m.ordinal()]);
			}
		}
	}

	private static List<Recipe> build() {
		List<Recipe> out = new ArrayList<>();
		for (Slot s : Slot.values()) {
			for (Gun gun : s == Slot.RIFLE ? Gun.values() : new Gun[] {null}) {
				String ko = gun == null ? s.ko : gun.ko;
				out.add(new Recipe(out.size(), KIND[1] + " " + ko, Grade.FINE, s, gun, null, null, null, 1, 26_000, 10, 4, 2, 0));
				out.add(new Recipe(out.size(), KIND[2] + " " + ko, Grade.RARE, s, gun, null, null, null, 1, 80_000, 28, 8, 5, 1));
				out.add(new Recipe(out.size(), KIND[3] + " " + ko, Grade.EPIC, s, gun, null, null, null, 1, 240_000, 75, 16, 11, 4));
			}
			for (Unique u : Unique.values()) {
				if (u.slot == s) {
					out.add(new Recipe(out.size(), u.ko, Grade.LEGEND, s, s == Slot.RIFLE && u.gun == null ? Gun.RIFLE : u.gun, u, null, null, 1, 800_000, 220, 34, 24, 12));
				}
			}
		}
		out.add(new Recipe(out.size(), Market.Good.KIT.ko, Market.Good.KIT.grade, null, null, null, Market.Good.KIT, null, 1, 5_000, 2, 1, 0, 0));
		out.add(new Recipe(out.size(), Market.Good.CLIP.ko, Market.Good.CLIP.grade, null, null, null, Market.Good.CLIP, null, 2, 4_000, 0, 1, 0, 0));
		out.add(new Recipe(out.size(), Market.Good.CELL.ko, Market.Good.CELL.grade, null, null, null, Market.Good.CELL, null, 2, 6_000, 0, 0, 1, 0));
		out.add(new Recipe(out.size(), Mat.CIRCUIT.ko, Mat.CIRCUIT.grade, null, null, null, null, Mat.CIRCUIT, 1, 0, 3, 2, 0, 0));
		out.add(new Recipe(out.size(), Mat.ALLOY.ko, Mat.ALLOY.grade, null, null, null, null, Mat.ALLOY, 1, 0, 2, 0, 1, 0));
		out.add(new Recipe(out.size(), Mat.CRYSTAL.ko, Mat.CRYSTAL.grade, null, null, null, null, Mat.CRYSTAL, 1, 0, 30, 3, 3, 0));
		return List.copyOf(out);
	}

	/** 쓸 수 있게 되는 침식 단계. */
	public int stage() {
		return slot == null ? 1 : switch (grade) {
			case RARE -> 2;
			case EPIC -> 4;
			default -> 1;
		};
	}

	/** 장비에 드는 파편과 돈은 만들 단계에 따라 오른다. */
	public int shards(int level) {
		return slot == null ? shards : shards * (4 + level) / 5;
	}

	public int won(int level) {
		return slot == null ? won : Math.round(won * (4 + level) / 5F / 1000) * 1000;
	}

	/** 골라서 꼭 붙일 수 있는 옵션. */
	public List<Affix> choices() {
		return slot == null ? List.of() : Arrays.stream(Affix.values()).filter(a -> a.fits(slot, gun)).toList();
	}

	/** 장비를 만든다. 품질은 절반 위에서 나오고, 고른 옵션은 범위의 위쪽 절반에서 붙는다. */
	Gear forge(int id, int level, Affix pick, Random r) {
		Gear g = Loot.roll(id, slot, gun, level, grade, r);
		List<Gear.Line> lines = new ArrayList<>();
		int mid = (pick.lo + pick.hi + 1) / 2;
		lines.add(new Gear.Line(pick, mid + r.nextInt(pick.hi - mid + 1)));
		g.lines().stream().filter(l -> l.affix() != pick).limit(grade.affixes() - 1).forEach(lines::add);
		return new Gear(id, slot, gun, level, grade, 0.5F + r.nextFloat() / 2, List.copyOf(lines), unique, 0, false);
	}
}
