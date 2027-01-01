package kr.rift.client.hud;

import java.util.ArrayList;
import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.client.Keys;
import kr.rift.craft.Mat;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.net.Packets;

/** 주운 장비 알림. 오른쪽 위에 메시지처럼 쌓였다가 사라지고, 더 좋은 장비는 바로 끼울 수 있다. */
public final class Finds {
	private static final int SHOW = 160, MAX = 4;

	private static final class Note {
		final Gear gear;
		final String lost;
		int age;

		Note(Gear gear, String lost) {
			this.gear = gear;
			this.lost = lost;
		}
	}

	/** 폐역에서 챙긴 것. 가방이 아니라 전리품 자루에 들어간다. */
	private static final class Loot {
		final Packets.Found p;
		int age;

		Loot(Packets.Found p) {
			this.p = p;
		}
	}

	private static final List<Loot> LOOT = new ArrayList<>();
	private static final List<Note> NOTES = new ArrayList<>();
	private static int shards, shardAge = SHOW, moneyAge = SHOW;
	private static final java.util.Map<Mat, Integer> MATS = new java.util.EnumMap<>(Mat.class);
	private static int matAge = SHOW;
	private static long money;

	public static void got(Packets.Got p) {
		NOTES.addFirst(new Note(p.gear(), p.lost()));
		if (NOTES.size() > MAX) {
			NOTES.removeLast();
		}
	}

	public static void found(Packets.Found p) {
		LOOT.addFirst(new Loot(p));
		while (LOOT.size() > MAX) {
			LOOT.removeLast();
		}
	}

	public static void shards(int gained) {
		shards = shardAge >= SHOW ? gained : shards + gained;
		shardAge = 0;
	}

	/** 쓰러뜨리거나 낚아서 얻은 재료. */
	public static void mat(Mat m, int gained) {
		MATS.put(m, matAge >= SHOW ? gained : MATS.getOrDefault(m, 0) + gained);
		if (matAge >= SHOW) {
			MATS.keySet().removeIf(o -> o != m);
		}
		matAge = 0;
	}

	public static void money(long gained) {
		money = moneyAge >= SHOW / 2 ? gained : money + gained;
		moneyAge = 0;
	}

	public static void tick() {
		matAge++;
		moneyAge++;
		shardAge++;
		NOTES.removeIf(n -> ++n.age > SHOW);
		LOOT.removeIf(n -> ++n.age > SHOW * 2 / 3);
	}

	public static void clear() {
		NOTES.clear();
		LOOT.clear();
		matAge = shardAge = moneyAge = SHOW;
	}

	/** G 키로 끼울 장비: 알림에 떠 있는 것 중 지금 것보다 나은 첫 번째. */
	public static Gear offer() {
		Loadout l = ClientState.kit;
		return NOTES.stream().map(n -> n.gear).filter(g -> l.better(g) && l.bag.stream().anyMatch(b -> b.id() == g.id())).findFirst().orElse(null);
	}

	static void draw(Draw d, float partial) {
		float right = Draw.W - 40, y = 138 + Alerts.height();
		for (Loot n : LOOT) {
			kr.rift.run.Find f = n.p.find();
			float t = n.age + partial, a = Math.clamp(Math.min(t / 5, (SHOW * 2 / 3F - t) / 14), 0, 1), slide = (1 - Math.min(1, t / 5)) * 24;
			int color = alpha(0xFF000000 | f.grade().color, n.p.kept() ? a : a * 0.55F);
			d.fill(right + slide - 3, y - 13, right + slide, y + 25, color);
			d.image(OutcomeScreen.art(f), right - 50 + slide, y - 14, 40, 40, alpha(n.p.kept() ? 0xFFFFFFFF : 0x80FFFFFF, a));
			d.right(f.name(), right - 58 + slide, y, 16, true, color);
			String sub = !n.p.kept() ? "자리가 없어 두고 왔습니다" : kr.rift.shop.Market.won(f.value()) + (n.p.lost().isEmpty() ? "" : " · " + n.p.lost() + " 두고 옴");
			d.right(sub, right - 58 + slide, y + 20, 13, false, alpha(0xE6DCE3E6, a));
			y += 50;
		}
		Gear offer = offer();
		for (Note n : NOTES) {
			Gear g = n.gear;
			float a = fade(n.age + partial), slide = (1 - Math.min(1, (n.age + partial) / 5)) * 24;
			int color = alpha(0xFF000000 | g.grade().color, a), dim = alpha(0xE6DCE3E6, a);
			float x = right - 12 + slide;
			d.fill(right + slide - 3, y - 13, right + slide, y + 25, color);
			d.right(g.name(), x, y, 16, true, color);
			Gear on = ClientState.kit.worn.get(g.slot());
			boolean wearing = on != null && on.id() == g.id();
			float now = on == null ? g.slot().base : on.main();
			String value = g.slot().stat + (wearing ? " " + Math.round(g.main()) : " " + Math.round(now) + " → " + Math.round(g.main()));
			d.right(g.grade().ko + " · " + (g.unique() != null ? g.slot().ko + " · " : "") + value, x, y + 20, 13, false, dim);
			y += 40;
			if (wearing) {
				d.right("장착함", x, y - 1, 13, true, alpha(Hud.MP, a));
				y += 19;
			} else if (g == offer) {
				d.right(Keys.EQUIP.getTranslatedKeyMessage().getString().toUpperCase() + "  바로 장착", x, y - 1, 13, true, alpha(Hud.TEXT, a));
				y += 19;
			}
			if (!n.lost.isEmpty()) {
				d.right("가방이 차서 " + n.lost + " 분해", x, y - 1, 13, false, dim);
				y += 19;
			}
			y += 10;
		}
		if (!NOTES.isEmpty()) {
			d.right(Keys.GEAR.getTranslatedKeyMessage().getString().toUpperCase() + "  장비 화면", right, y, 13, false, alpha(Hud.DIM, fade(NOTES.getFirst().age + partial)));
			y += 24;
		}
		if (shardAge < SHOW / 2) {
			d.right("파편 +" + shards, right, y, 13, true, alpha(Hud.MP, Math.min(1, (SHOW / 2F - shardAge) / 12)));
			y += 20;
		}
		if (matAge < SHOW / 2) {
			for (var e : MATS.entrySet()) {
				d.right(e.getKey().ko + " +" + e.getValue(), right, y, 13, true, alpha(0xFF000000 | e.getKey().grade.color, Math.min(1, (SHOW / 2F - matAge) / 12)));
				y += 20;
			}
		}
		if (moneyAge < SHOW / 2) {
			d.right("+" + kr.rift.shop.Market.won(money), right, y, 13, true, alpha(Hud.TEXT, Math.min(1, (SHOW / 2F - moneyAge) / 12)));
		}
	}

	private static float fade(float age) {
		return Math.clamp(Math.min(age / 5, (SHOW - age) / 14), 0, 1);
	}

	private static int alpha(int c, float a) {
		return Math.round((c >>> 24) * a) << 24 | c & 0xFFFFFF;
	}

	private Finds() {
	}
}
