package kr.rift.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loot;
import kr.rift.gear.Slot;
import kr.rift.ride.Ride;

/** 보급소의 물건과 값. 서버와 화면이 같은 셈을 쓴다. */
public final class Market {
	/** 새 물건이 들어오는 간격(틱). 30분. */
	public static final int RESTOCK = 36000;
	/** 한 진열대에 놓이는 장비 수. */
	public static final int SHELF = 9;
	private static final int[] PRICE = {30_000, 85_000, 240_000, 700_000, 2_000_000};
	/** 일반, 고급, 희귀, 영웅의 무게. 전설은 팔지 않는다. */
	private static final int[] STOCK = {240, 420, 260, 80};
	private static final int SELL = 5;

	/** 언제나 살 수 있는 물건. pack 은 한 번에 주는 양, most 는 지닐 수 있는 한도(0 이면 없음). */
	public enum Good {
		KIT("응급 키트", 18_000, 1, 10, Grade.FINE, "3초에 걸쳐 체력의 45%를 채운다."),
		CLIP("예비 탄창", 9_000, 1, 10, Grade.COMMON, "예비 탄약 48발을 바로 채운다."),
		CELL("마력 전지", 14_000, 1, 10, Grade.RARE, "마나 60을 바로 채운다."),
		SHARD_S("파편 10개", 160_000, 10, 0, Grade.FINE, "장비 강화에 쓴다."),
		SHARD_M("파편 50개", 760_000, 50, 0, Grade.RARE, "장비 강화에 쓴다. 낱개보다 5% 싸다."),
		SHARD_L("파편 200개", 2_880_000, 200, 0, Grade.EPIC, "장비 강화에 쓴다. 낱개보다 10% 싸다.");

		public final String ko, text;
		public final int price, pack, most;
		public final Grade grade;

		Good(String ko, int price, int pack, int most, Grade grade, String text) {
			this.ko = ko;
			this.price = price;
			this.pack = pack;
			this.most = most;
			this.grade = grade;
			this.text = text;
		}

		public boolean carried() {
			return most > 0;
		}
	}

	public static int price(Ride r) {
		return switch (r) {
			case BIKE -> 900_000;
			case SEDAN -> 3_600_000;
			case SUV -> 4_800_000;
			case JETSKI -> 2_400_000;
		};
	}

	/** 장비 값. 단계가 오르면 분해해 얻는 파편과 같은 비율로 오른다. */
	public static int price(Gear g) {
		float k = (4 + g.level()) / 5F * (0.92F + 0.16F * g.roll());
		return Math.round(PRICE[g.grade().ordinal()] * k / 1000) * 1000;
	}

	/** 되팔 때 받는 값. 강화에 든 파편은 값에 넣지 않는다. */
	public static int resale(Gear g) {
		return price(g) / SELL;
	}

	/** 쓰러뜨리고 받는 돈. */
	public static int bounty(String mob, int level) {
		return switch (mob) {
			case "hound" -> 4_000;
			case "sentinel", "jelly" -> 9_000;
			case "bulwark" -> 24_000;
			case "crawler" -> 14_000;
			case "dynamo" -> 13_000;
			case "dozer" -> 34_000;
			case "hound_elite", "sentinel_elite" -> 110_000;
			case "bulwark_elite" -> 150_000;
			case "colossus" -> 320_000;
			case "lasttrain", "manager" -> 420_000;
			case "wreck", "titan", "teller" -> 520_000;
			case "archon" -> 900_000;
			default -> 0;
		} * (4 + level) / 5;
	}

	/** 의뢰에서 받는 돈. 파편과 함께 준다. */
	public static int fee(int shards) {
		return shards * 4_000;
	}

	/** 새 진열. 앞의 아홉은 무기, 뒤의 아홉은 조끼와 코어. */
	public static List<Gear> stock(int level, RandomGenerator r) {
		List<Gear> out = new ArrayList<>();
		Slot[] weapons = {Slot.RIFLE, Slot.BLADE, Slot.DRONE, Slot.GAUNTLET};
		for (int i = 0; i < SHELF * 2; i++) {
			// 종류마다 적어도 두 점은 있게 돌려 가며 놓는다
			Slot s = i < SHELF ? i < 8 ? weapons[i % 4] : weapons[r.nextInt(4)] : (i & 1) == 0 ? Slot.VEST : Slot.CORE;
			out.add(Loot.roll(i, s, level, grade(r), r));
		}
		return out;
	}

	private static Grade grade(RandomGenerator r) {
		int n = r.nextInt(1000), i = 0;
		while (n >= STOCK[i]) {
			n -= STOCK[i++];
		}
		return Grade.values()[i];
	}

	/** 1,234,000원. */
	public static String won(long v) {
		return String.format("%,d원", v);
	}

	private Market() {
	}
}
