package kr.rift.client.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.Keys;
import kr.rift.client.fx.Sounds;
import kr.rift.combat.Combat;
import kr.rift.gear.Affix;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.gear.Slot;
import kr.rift.gear.Stats;
import kr.rift.net.Packets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** 장비 화면. 왼쪽에 낀 장비, 가운데에 가방, 오른쪽에 비교. 보관함(chest) 화면을 쓰지 않고 직접 그린다. */
public final class GearScreen extends Screen {
	private static final int TEXT = Hud.TEXT, DIM = 0xE0B4BEC6, FAINT = 0x90A8B4BE, LINE = 0x40B8C8D4, EDGE = 0x5098A8B4, GOOD = 0xFF6FD08C, BAD = 0xFFE8716A, GOLD = 0xFFF0A848, DARK = 0xFF10161C;
	private static final int PANEL_TOP = 0xD81A232D, PANEL_LOW = 0xE0131A22;
	private static final float X1 = 42, X2 = 346, X3 = 911, TOP = 106, BOTTOM = 720, RIGHT = 1302, CELL = 56, STEP = 64.4F, GRID_X = 363, GRID_Y = 203;
	private static final int COLUMNS = 8, SURE = 50;
	private static final Identifier FADE = tex("fade"), HALO = tex("halo");
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	private enum Filter {
		ALL("전체"), WEAPON("무기"), VEST("조끼"), CORE("코어");

		final String ko;

		Filter(String ko) {
			this.ko = ko;
		}

		boolean fits(Gear g) {
			return this == ALL || (g.slot() == Slot.VEST ? this == VEST : g.slot() == Slot.CORE ? this == CORE : this == WEAPON);
		}
	}

	private enum Sort {
		RECENT("최근 순", Comparator.comparingInt(g -> -g.id())), GRADE("등급 순", Comparator.<Gear>comparingInt(g -> -g.grade().ordinal()).thenComparingDouble(g -> -g.score())),
		POWER("성능 순", Comparator.comparingDouble(g -> -g.score())), KIND("종류 순", Comparator.<Gear>comparingInt(g -> g.slot().ordinal()).thenComparingDouble(g -> -g.score()));

		final String ko;
		final Comparator<Gear> order;

		Sort(String ko, Comparator<Gear> order) {
			this.ko = ko;
			this.order = order;
		}
	}

	/** 이번 프레임에 그린 누를 수 있는 곳. 그림과 판정이 같은 좌표를 쓴다. */
	private record Spot(float x, float y, float w, float h, String name, Runnable act) {
		boolean has(float px, float py) {
			return px >= x && px < x + w && py >= y && py < y + h;
		}
	}

	private static Filter filter = Filter.ALL;
	private static Sort sort = Sort.RECENT;
	private final List<Spot> spots = new ArrayList<>();
	private int selected = -1, sure;
	/** 한 번 더 눌러야 실행되는 단추. 실수로 분해하지 않게 한다. */
	private String asking = "";
	private float mx, my;
	private Draw d;

	public GearScreen() {
		super(Component.translatable("key.rift.gear"));
	}

	private static Identifier tex(String n) {
		return Rift.id("textures/gui/gear/" + n + ".png");
	}

	private static Identifier art(Slot s, boolean small) {
		return tex(s.name().toLowerCase(Locale.ROOT) + (small ? "_s" : ""));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void tick() {
		if (sure > 0 && --sure == 0) {
			asking = "";
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		extractBlurredBackground(g);
		new Draw(g, minecraft, true).dim(0xA80D141C);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		d = new Draw(g, minecraft, true);
		double gs = minecraft.getWindow().getGuiScale();
		mx = d.backX(minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()) * gs);
		my = d.backY(minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()) * gs);
		spots.clear();
		Loadout l = ClientState.kit;
		Gear pick = find(l, selected);
		if (pick == null) {
			pick = shown(l).stream().findFirst().orElse(l.worn.values().stream().findFirst().orElse(null));
			selected = pick == null ? -1 : pick.id();
		}
		header();
		worn(l, pick);
		bag(l, pick);
		inspect(l, pick);
	}

	private static Gear find(Loadout l, int id) {
		return l.bag.stream().filter(g -> g.id() == id).findFirst().orElse(l.worn.values().stream().filter(g -> g.id() == id).findFirst().orElse(null));
	}

	private static List<Gear> shown(Loadout l) {
		return l.bag.stream().filter(filter::fits).sorted(sort.order).toList();
	}

	private void header() {
		d.text("RIFT", X1, 54, 22, true, TEXT);
		float x = X1 + d.width("RIFT", 22, true) + 14;
		d.fill(x, 39, x + 1, 56, LINE);
		d.text("장비", x + 15, 54, 18, true, TEXT);
		d.fill(X1, 70, RIGHT, 71, LINE);
		d.fill(x + 13, 69, x + 17 + d.width("장비", 18, true), 71.5F, Hud.MP);
		float w = d.right(LocalTime.now().format(CLOCK), RIGHT, 53, 14, true, TEXT);
		d.right("침식 " + ClientState.kit.stage + "단계", RIGHT - w - 16, 53, 14, false, DIM);
	}

	private void frame(float x, float right, String title, String count) {
		d.panel(x, TOP, right - x, BOTTOM - TOP, 6, PANEL_TOP, PANEL_LOW, EDGE);
		d.text(title, x + 17, 137, 18, true, TEXT);
		if (count != null) {
			d.text(count, x + 27 + d.width(title, 18, true), 137, 18, false, DIM);
		}
		d.fill(x + 17, 169, right - 17, 170, LINE);
	}

	private void worn(Loadout l, Gear pick) {
		frame(X1, 323, "장착", l.worn.size() + " / 6");
		d.text("지금 끼고 있는 장비", X1 + 17, 157, 13, false, DIM);
		float x = 58, y = 185, w = 249, h = 80;
		for (Slot s : Slot.values()) {
			Gear g = l.worn.get(s);
			int color = g == null ? 0x7C8790 : g.grade().color;
			boolean on = g != null && pick == g, hover = over(x, y, w, h);
			d.panel(x, y, w, h, 4, 0x90202A34, 0x90182028, on ? 0xFF000000 | color : (hover ? 0xB0000000 : 0x60000000) | color);
			d.image(FADE, x + 1, y + 1, w - 2, h - 2, (g == null ? 0x20000000 : hover || on ? 0x70000000 : 0x50000000) | color);
			d.fill(x, y + 1, x + 3.5F, y + h - 1, 0xFF000000 | color);
			d.image(HALO, x + 125, y - 6, 124, h + 12, (g == null ? 0x10000000 : 0x38000000) | color);
			d.image(art(s, false), x + 124, y + 7, 119, 66, g == null ? 0x80FFFFFF : 0xFFFFFFFF);
			d.text(g == null ? "지급품" : g.name(), x + 14, y + 26, 15, true, g == null ? DIM : TEXT);
			d.text(s.ko, x + 14, y + 45, 12, false, DIM);
			String main = s.stat + " " + Math.round(g == null ? s.base : g.main());
			d.text(main, x + 14, y + 65, 13, true, 0xFF000000 | color);
			if (g != null && g.plus() > 0) {
				d.text("+" + g.plus(), x + 22 + d.width(main, 13, true), y + 65, 13, true, TEXT);
			}
			if (g != null) {
				spot(x, y, w, h, "worn." + s.name(), () -> select(g));
				if (g.locked()) {
					d.icon(Hud.icon("lock"), x + w - 18, y + 6, 12, DIM);
				}
			}
			y += 88.4F;
		}
	}

	private void bag(Loadout l, Gear pick) {
		frame(X2, 888, "가방", l.bag.size() + " / " + Loadout.BAG);
		float x = GRID_X;
		for (Filter f : Filter.values()) {
			float w = d.width(f.ko, 13, true);
			boolean on = f == filter;
			d.text(f.ko, x, 157, 13, on, on ? TEXT : over(x - 6, 142, w + 12, 26) ? DIM : FAINT);
			if (on) {
				d.fill(x, 168, x + w, 170.5F, TEXT);
			}
			spot(x - 6, 142, w + 12, 26, "filter." + f.name(), () -> {
				filter = f;
				selected = -1;
			});
			x += w + 22;
		}
		List<Gear> list = shown(l);
		for (int i = 0; i < Loadout.BAG; i++) {
			float cx = GRID_X + i % COLUMNS * STEP, cy = GRID_Y - 14 + i / COLUMNS * STEP;
			if (i >= list.size()) {
				d.panel(cx, cy, CELL, CELL, 4, 0x40101820, 0x40101820, 0x30889AA8);
				continue;
			}
			Gear g = list.get(i);
			cell(l, g, cx, cy, g == pick);
		}
		if (list.isEmpty()) {
			d.center(l.bag.isEmpty() ? "침식체를 쓰러뜨리면 장비가 떨어진다" : "여기에 맞는 장비가 없다", (X2 + 888) / 2, GRID_Y + 2 * STEP + 18, 14, false, DIM);
		}
		status(l, pick);
		d.fill(GRID_X, 665, 871, 666, LINE);
		d.icon(Hud.icon("shard"), GRID_X - 2, 681, 24, 0xFFB8E4F0);
		d.text(String.format("%,d", l.shards), GRID_X + 28, 699, 18, true, TEXT);
		d.text("파편", GRID_X + 36 + d.width(String.format("%,d", l.shards), 18, true), 699, 14, false, DIM);
		List<Gear> junk = l.junk();
		int gain = junk.stream().mapToInt(Gear::salvage).sum();
		boolean ask = asking.equals("clear");
		button(633, 679, 146, 28, "clear", junk.isEmpty() ? "일반·고급 분해" : ask ? junk.size() + "개 → 파편 " + gain : "일반·고급 분해 " + junk.size(), ask ? 2 : 0, !junk.isEmpty(), () -> confirm("clear", () -> send(Armory.CLEAR, 0, "equip")));
		button(787, 679, 84, 28, "sort", sort.ko, 0, true, () -> sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length]);
	}

	private void cell(Loadout l, Gear g, float x, float y, boolean on) {
		int c = g.grade().color;
		boolean hover = over(x, y, CELL, CELL);
		d.panel(x, y, CELL, CELL, 4, 0x38000000 | c, (hover ? 0x80000000 : 0x60000000) | c, on ? 0xFF000000 | c : (hover ? 0xD0000000 : 0x70000000) | c);
		d.image(art(g.slot(), true), x + 3, y + 1, 50, 50, 0xFFFFFFFF);
		d.fill(x + 4, y + CELL - 5, x + CELL - 4, y + CELL - 3, 0xFF000000 | c);
		if (g.plus() > 0) {
			d.right("+" + g.plus(), x + CELL - 5, y + CELL - 9, 11, true, TEXT);
		}
		if (l.better(g)) {
			d.text("▲", x + 5, y + 14, 11, true, GOOD);
		}
		if (g.locked()) {
			d.icon(Hud.icon("lock"), x + CELL - 16, y + 4, 12, DIM);
		}
		if (on) {
			// 고른 칸을 감싸는 네 귀퉁이
			for (int sx = 0; sx < 2; sx++) {
				for (int sy = 0; sy < 2; sy++) {
					float ex = sx == 0 ? x - 4 : x + CELL + 4, ey = sy == 0 ? y - 4 : y + CELL + 4, dx = sx == 0 ? 12 : -12, dy = sy == 0 ? 12 : -12, t = 1.6F;
					d.fill(Math.min(ex, ex + dx), sy == 0 ? ey : ey - t, Math.max(ex, ex + dx), sy == 0 ? ey + t : ey, 0xFF000000 | c);
					d.fill(sx == 0 ? ex : ex - t, Math.min(ey, ey + dy), sx == 0 ? ex + t : ex, Math.max(ey, ey + dy), 0xFF000000 | c);
				}
			}
		}
		spot(x, y, CELL, CELL, "bag." + g.id(), () -> select(g));
	}

	/** 전체 능력치. 가방 장비를 골랐으면 끼웠을 때 어떻게 바뀌는지 함께 보인다. */
	private void status(Loadout l, Gear pick) {
		Stats now = l.stats(), then = now;
		if (pick != null && l.worn.get(pick.slot()) != pick) {
			Map<Slot, Gear> w = new EnumMap<>(Slot.class);
			w.putAll(l.worn);
			w.put(pick.slot(), pick);
			then = new Stats(w);
		}
		d.fill(GRID_X, 524, 871, 525, LINE);
		d.text("능력치", GRID_X, 549, 14, true, TEXT);
		if (then != now) {
			d.right("고른 장비를 끼면", 871, 549, 12, false, DIM);
		}
		stat(0, 0, "최대 체력", 20 * Combat.HP_SCALE + now.sum(Affix.HEALTH), 20 * Combat.HP_SCALE + then.sum(Affix.HEALTH), "", 1);
		stat(0, 1, "받는 피해", now.taken() * 100, then.taken() * 100, "%", -1);
		stat(0, 2, "결계 지속", now.ward() / 20F, then.ward() / 20F, "초", 1);
		stat(1, 0, "치명타 확률", now.critChance() * 100, then.critChance() * 100, "%", 1);
		stat(1, 1, "치명타 피해", now.critPower() * 100, then.critPower() * 100, "%", 1);
		stat(1, 2, "약점 피해", now.weakPower() * 100, then.weakPower() * 100, "%", 1);
		stat(2, 0, "최대 마나", now.maxMana(), then.maxMana(), "", 1);
		stat(2, 1, "스킬 위력", now.skill(100), then.skill(100), "%", 1);
		stat(2, 2, "재사용 대기", 100 - now.sum(Affix.COOL), 100 - then.sum(Affix.COOL), "%", -1);
	}

	private void stat(int col, int row, String name, float now, float then, String unit, int goodWay) {
		float x = GRID_X + col * 174, y = 577 + row * 26, right = x + 158;
		d.text(name, x, y, 13, false, DIM);
		boolean tenth = unit.equals("초");
		String a = tenth ? String.format("%.1f", now) : String.valueOf(Math.round(now)), b = tenth ? String.format("%.1f", then) : String.valueOf(Math.round(then));
		if (a.equals(b)) {
			d.right(a + unit, right, y, 13, true, TEXT);
		} else {
			float w = d.right(b + unit, right, y, 13, true, (then - now) * goodWay > 0 ? GOOD : BAD);
			d.right(a + " →", right - w - 5, y, 13, false, DIM);
		}
	}

	private void inspect(Loadout l, Gear g) {
		frame(X3, RIGHT, "비교", null);
		float x = 928, right = 1285, mid = (x + right) / 2;
		if (g == null) {
			d.center("고른 장비가 없다", mid, 400, 14, false, DIM);
			return;
		}
		Gear on = l.worn.get(g.slot());
		boolean wearing = on == g;
		int c = 0xFF000000 | g.grade().color;
		d.text(wearing ? "지금 끼고 있다" : on == null ? "지급품과 비교" : "낀 장비와 비교", x, 157, 13, false, DIM);
		d.text(g.name(), x, 197, 18, true, c);
		float w = d.width(g.name(), 18, true);
		if (g.plus() > 0) {
			badge("+" + g.plus(), x + w + 10, 182, c);
		}
		d.text(g.grade().ko + " " + g.slot().ko + " · " + g.level() + "단계", x, 217, 13, false, DIM);
		if (!wearing) {
			String name = on == null ? "지급품" : on.name() + (on.plus() > 0 ? " +" + on.plus() : "");
			d.right(name, right, 217, 13, true, on == null ? DIM : 0xFF000000 | on.grade().color);
			d.right("장착 중", right, 197, 12, false, DIM);
		}
		// 그림 뒤의 옅은 모눈
		for (int i = 0; i <= 12; i++) {
			float gx = x + 28 + i * 25;
			d.fill(gx, 230, gx + 0.7F, 372, 0x14B8C8D4);
		}
		for (int i = 0; i <= 5; i++) {
			d.fill(x + 14, 236 + i * 25, right - 14, 236.7F + i * 25, 0x14B8C8D4);
		}
		d.image(HALO, mid - 150, 216, 300, 170, 0x48000000 | g.grade().color);
		d.image(art(g.slot(), false), mid - 131, 228, 262, 146, 0xFFFFFFFF);

		int now = Math.round(on == null ? g.slot().base : on.main()), main = Math.round(g.main());
		d.text(g.slot().stat, x, 402, 16, false, DIM);
		float mw = d.width(g.slot().stat, 16, false) + 10;
		d.text(String.valueOf(main), x + mw, 403, 28, true, TEXT);
		if (!wearing && main != now) {
			boolean up = main > now;
			String t = (up ? "+" : "−") + Math.abs(main - now);
			float bx = x + mw + d.width(String.valueOf(main), 28, true) + 12, bw = d.width(t, 14, true) + 16;
			d.panel(bx, 385, bw, 21, 3, up ? 0xFF1E4A33 : 0xFF52272A, up ? 0xFF1E4A33 : 0xFF52272A, 0);
			d.text(t, bx + 8, 400, 14, true, up ? GOOD : BAD);
		}
		d.fill(x, 416, right, 417, LINE);

		// 옵션: 막대는 나올 수 있는 범위 안에서 얼마나 잘 붙었는지, 눈금은 낀 장비의 값
		float y = 436;
		List<Gear.Line> lost = new ArrayList<>(on == null || wearing ? List.of() : on.lines());
		for (Gear.Line line : g.lines()) {
			Gear.Line other = lost.stream().filter(o -> o.affix() == line.affix()).findFirst().orElse(null);
			lost.remove(other);
			row(line.affix(), line.value(), other == null ? wearing ? line.value() : 0 : other.value(), x, right, y, g.grade().color);
			y += 22;
		}
		for (Gear.Line line : lost) {
			row(line.affix(), 0, line.value(), x, right, y, g.grade().color);
			y += 22;
		}
		if (g.lines().isEmpty() && lost.isEmpty()) {
			d.text("붙은 옵션이 없다", x, y, 13, false, FAINT);
			y += 22;
		}
		if (g.unique() != null || !wearing && on != null && on.unique() != null) {
			unique(g, wearing ? null : on, x, right, Math.max(y - 6, 520));
		}
		upgrade(l, g, x, right);
		buttons(l, g, wearing, x, right);
	}

	private void row(Affix a, int value, int other, float x, float right, float y, int color) {
		boolean gone = value == 0;
		d.text(a.ko, x, y, 13, false, gone ? FAINT : DIM);
		float bx = x + 118, bw = 128;
		d.fill(bx, y - 6, bx + bw, y - 2.5F, 0x50101820);
		d.fill(bx, y - 6, bx + bw, y - 2.5F, 0x30A8B4BE);
		if (!gone) {
			d.fill(bx, y - 6, bx + bw * share(a, value), y - 2.5F, 0xFF000000 | color);
		}
		if (other > 0 && other != value) {
			float t = bx + bw * share(a, other);
			d.fill(t - 1, y - 9, t + 1, y + 0.5F, TEXT);
		}
		int diff = value - other;
		float w = diff == 0 ? 0 : d.right((diff > 0 ? "+" : "−") + Math.abs(diff), right, y, 12, true, diff > 0 ? GOOD : BAD);
		d.right(gone ? "없음" : value + a.unit, right - 34, y, 13, !gone, gone ? FAINT : TEXT);
	}

	private static float share(Affix a, int v) {
		return 0.2F + 0.8F * (v - a.lo) / (a.hi - a.lo);
	}

	private void unique(Gear g, Gear on, float x, float right, float y) {
		boolean has = g.unique() != null;
		int c = has ? Hud.MP : BAD;
		String title = has ? "고유 효과" : "잃는 고유 효과 · " + on.unique().ko;
		List<String> lines = wrap(has ? g.unique().text : on.unique().text, right - x - 28, 13);
		float h = 30 + lines.size() * 17;
		// 옵션이 많으면 판이 강화 줄에 닿지 않게 위로 붙인다
		y = Math.min(y, 596 - h);
		d.panel(x, y, right - x, h, 3, 0xF01B2B36, 0xF0182630, c & 0x60FFFFFF);
		d.fill(x, y + 1, x + 3, y + h - 1, c);
		d.text(title, x + 14, y + 19, 13, true, has ? TEXT : BAD);
		for (int i = 0; i < lines.size(); i++) {
			d.text(lines.get(i), x + 14, y + 37 + i * 17, 13, false, DIM);
		}
	}

	private List<String> wrap(String t, float w, float size) {
		List<String> out = new ArrayList<>();
		String line = "";
		for (String word : t.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (!line.isEmpty() && d.width(next, size, false) > w) {
				out.add(line);
				next = word;
			}
			line = next;
		}
		out.add(line);
		return out;
	}

	private void upgrade(Loadout l, Gear g, float x, float right) {
		boolean max = g.plus() >= Gear.MAX_PLUS;
		d.fill(x, 603, right, 604, LINE);
		d.text(max ? "+10 강화 완료" : "+" + g.plus() + " → +" + (g.plus() + 1), x, 624, 14, true, GOLD);
		if (!max) {
			boolean enough = l.shards >= g.upgradeCost();
			float w = d.right("파편 " + g.upgradeCost(), right, 624, 14, true, enough ? TEXT : BAD);
			int gain = Math.round(g.with(g.plus() + 1, false).main()) - Math.round(g.main());
			d.right(g.slot().stat + " +" + gain, right - w - 14, 624, 13, false, DIM);
		}
		float step = (right - x - 10) / 10, y = 638;
		for (int i = 0; i <= Gear.MAX_PLUS; i++) {
			float cx = x + 5 + i * step;
			int c = i <= g.plus() ? i == g.plus() ? GOLD : 0xFFD8DEE2 : 0xFF46525C;
			if (i < Gear.MAX_PLUS) {
				d.fill(cx + 7, y - 0.5F, cx + step - 7, y + 0.6F, i < g.plus() ? 0xB0D8DEE2 : 0x7046525C);
			}
			d.line(cx - 4, y, cx + 4, y, 1, c);
			for (int k = 1; k < 4; k++) {
				d.fill(cx - 4 + k, y - k, cx + 4 - k, y + k, c);
			}
			d.center("+" + i, cx, y + 18, 11, i == g.plus(), i == g.plus() ? TEXT : FAINT);
		}
	}

	private void buttons(Loadout l, Gear g, boolean wearing, float x, float right) {
		d.fill(x, 667, right, 668, LINE);
		button(x, 679, 84, 28, "equip", wearing ? "장착 중" : "장착", 1, !wearing, () -> send(Armory.EQUIP, g.id(), "equip"));
		button(x + 94, 679, 108, 28, "upgrade", g.plus() >= Gear.MAX_PLUS ? "강화 끝" : "강화 +" + (g.plus() + 1), 3, g.plus() < Gear.MAX_PLUS && l.shards >= g.upgradeCost(), () -> send(Armory.UPGRADE, g.id(), "drop.2"));
		boolean ask = asking.equals("salvage" + g.id());
		button(x + 212, 679, 107, 28, "salvage", ask ? "파편 +" + g.salvage() : "분해", 2, !wearing && !g.locked(), () -> confirm("salvage" + g.id(), () -> {
			// 다음 장비로 넘어가 이어서 고를 수 있게 한다
			List<Gear> list = shown(l);
			int i = list.indexOf(g);
			selected = list.size() < 2 ? -1 : list.get(i + 1 < list.size() ? i + 1 : i - 1).id();
			send(Armory.SALVAGE, g.id(), "shatter");
		}));
		boolean hover = over(right - 28, 679, 28, 28);
		d.panel(right - 28, 679, 28, 28, 3, g.locked() ? 0xFF3A4650 : 0xC0202A34, g.locked() ? 0xFF3A4650 : 0xC0202A34, hover ? TEXT : EDGE);
		d.icon(Hud.icon("lock"), right - 22, 685, 16, g.locked() ? GOLD : FAINT);
		spot(right - 28, 679, 28, 28, "lock", () -> send(Armory.LOCK, g.id(), "reload_end"));
	}

	/** tone 0 보통, 1 주요(흰색), 2 위험(붉은색), 3 강화(주황). */
	private void button(float x, float y, float w, float h, String name, String label, int tone, boolean can, Runnable act) {
		boolean hover = can && over(x, y, w, h);
		int fill = tone == 1 ? hover ? 0xFFFFFFFF : 0xFFE4E9EC : tone == 2 ? hover ? 0xD0702C30 : 0xB04A2226 : tone == 3 ? hover ? 0xD0745022 : 0xB04E3A1E : hover ? 0xD0344250 : 0xB0202A34;
		int edge = tone == 1 ? 0xFFFFFFFF : tone == 2 ? 0xC0C8544E : tone == 3 ? 0xD0D8923C : EDGE, text = tone == 1 ? DARK : tone == 2 ? 0xFFF39A92 : tone == 3 ? 0xFFF6BE6C : TEXT;
		if (!can) {
			fill = 0x80202A34;
			edge = 0x40889AA8;
			text = FAINT;
		}
		d.panel(x, y, w, h, 3, fill, fill, edge);
		d.center(label, x + w / 2, y + h / 2 + 5, tone == 0 ? 13 : 14, true, text);
		if (can) {
			spot(x, y, w, h, name, act);
		}
	}

	private void badge(String t, float x, float y, int c) {
		d.panel(x, y, d.width(t, 13, true) + 12, 19, 3, c & 0x40FFFFFF, c & 0x40FFFFFF, c);
		d.text(t, x + 6, y + 14, 13, true, c);
	}

	private boolean over(float x, float y, float w, float h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void spot(float x, float y, float w, float h, String name, Runnable act) {
		spots.add(new Spot(x, y, w, h, name, act));
	}

	private void select(Gear g) {
		selected = g.id();
		asking = "";
	}

	private void confirm(String what, Runnable act) {
		if (asking.equals(what)) {
			asking = "";
			act.run();
		} else {
			asking = what;
			sure = SURE;
		}
	}

	private static void send(int op, int id, String sound) {
		if (ClientPlayNetworking.canSend(Packets.GearAct.TYPE)) {
			ClientPlayNetworking.send(new Packets.GearAct(op, id));
			Sounds.own(sound);
		}
	}

	private Spot at(MouseButtonEvent e) {
		if (d == null) {
			return null;
		}
		double gs = Minecraft.getInstance().getWindow().getGuiScale();
		float x = d.backX(e.x() * gs), y = d.backY(e.y() * gs);
		return spots.stream().filter(s -> s.has(x, y)).findFirst().orElse(null);
	}

	/** 누르면 고르고, 가방 장비를 두 번 누르면 끼고, 오른쪽 단추는 잠근다. */
	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s == null) {
			return super.mouseClicked(e, twice);
		}
		boolean bag = s.name.startsWith("bag.");
		if (e.isRightMouse()) {
			if (bag) {
				send(Armory.LOCK, Integer.parseInt(s.name.substring(4)), "reload_end");
			}
		} else if (e.isLeftMouse()) {
			if (twice && bag && s.name.equals("bag." + selected)) {
				send(Armory.EQUIP, selected, "equip");
			} else {
				s.act.run();
				if (bag || s.name.startsWith("filter") || s.name.startsWith("worn") || s.name.equals("sort")) {
					Sounds.own("tick");
				}
			}
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (Keys.GEAR.matches(e)) {
			onClose();
			return true;
		}
		return super.keyPressed(e);
	}

	/** 시험에서 단추를 찾는 데 쓴다. 창 픽셀 좌표를 돌려준다. */
	public double[] locate(String name) {
		Spot s = spots.stream().filter(o -> o.name.equals(name)).findFirst().orElse(null);
		return s == null ? null : d.onWindow(s.x + s.w / 2, s.y + s.h / 2);
	}
}
