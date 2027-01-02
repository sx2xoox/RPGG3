package kr.rift.client.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import kr.rift.client.mob.RiftMobRenderer;
import kr.rift.codex.Codex;
import kr.rift.codex.Deed;
import kr.rift.codex.Notebook;
import kr.rift.codex.Specimen;
import kr.rift.combat.Combat;
import kr.rift.craft.Mat;
import kr.rift.fish.Fish;
import kr.rift.gear.Arm;
import kr.rift.gear.Edge;
import kr.rift.gear.Grade;
import kr.rift.gear.Gun;
import kr.rift.gear.Loot;
import kr.rift.gear.Slot;
import kr.rift.gear.Unique;
import kr.rift.mob.RiftMob;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** 도감과 업적. 가운데에서 고르면 오른쪽에 표본이 선다. 표본은 끌어서 돌린다. */
public final class CodexScreen extends RiftScreen {
	private static final float MID = 888, CARD_W = 120, CARD_H = 193, GAP = 9, GRID_Y = 253;
	private static final Identifier PAD = Rift.id("textures/gui/codex/pad.png");

	private enum Kind {
		MOB("몬스터", "bug", "전체", "일반", "정예", "보스"), GEAR("장비", "arms", "전체", "무기", "전설"), FISH("물고기", "fish", "전체", "일반·고급", "희귀", "영웅 이상"), DEED("업적", "trophy", "전체", "진행 중", "이룬 것");

		final String ko, icon;
		final String[] filters;

		Kind(String ko, String icon, String... filters) {
			this.ko = ko;
			this.icon = icon;
			this.filters = filters;
		}
	}

	private static Kind kind = Kind.MOB;
	private static final int[] PICKED = new int[Kind.values().length];
	private int filter, page;
	private float turn = 28;
	private boolean drag;
	private final Map<String, RiftMob> models = new HashMap<>();

	public CodexScreen() {
		super(Component.literal("도감"));
	}

	/** 시험에서 볼 칸을 고른다. */
	public void show(int k, int n) {
		kind = Kind.values()[k];
		filter = 0;
		PICKED[k] = n;
		page = n / per();
	}

	private static Notebook book() {
		return ClientState.notes;
	}

	private static Object[] all(Kind k) {
		return switch (k) {
			case MOB -> Specimen.values();
			case GEAR -> gear();
			case FISH -> Fish.values();
			case DEED -> Deed.values();
		};
	}

	private static Object[] gear() {
		List<Object> out = new ArrayList<>(List.of(Gun.values()));
		out.addAll(List.of(Edge.values()));
		out.addAll(List.of(Unique.values()));
		return out.toArray();
	}

	private static boolean known(Object o) {
		Notebook b = book();
		return switch (o) {
			case Specimen s -> b.of("kill." + s.mob()) > 0;
			case Arm a -> b.of("arm." + a.name()) > 0;
			case Unique u -> b.of("unique." + u.name()) > 0;
			case Fish f -> b.of("fish." + f.name()) > 0;
			default -> true;
		};
	}

	private static String name(Object o) {
		return switch (o) {
			case Specimen s -> I18n.get("entity.rift." + s.mob());
			case Arm a -> a.ko();
			case Unique u -> u.ko;
			case Fish f -> f.ko;
			case Deed d -> d.ko;
			default -> "";
		};
	}

	private boolean fits(Object o) {
		return filter == 0 || switch (o) {
			case Specimen s -> s.rank.ordinal() == filter - 1;
			case Arm a -> filter == 1;
			case Unique u -> filter == 2;
			case Fish f -> filter == (f.grade.ordinal() < 2 ? 1 : f.grade == Grade.RARE ? 2 : 3);
			case Deed d -> book().done(d) == (filter == 2);
			default -> false;
		};
	}

	private static int found(Kind k) {
		Notebook b = book();
		return switch (k) {
			case MOB -> b.specimens();
			case GEAR -> b.gear();
			case FISH -> b.fish();
			case DEED -> b.done().size();
		};
	}

	private static int per() {
		return kind == Kind.DEED ? 10 : 8;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		header("도감", "도감과 업적");
		total();
		kinds();
		grid();
		inspect();
	}

	private static String comma(long n) {
		return String.format(Locale.ROOT, "%,d", n);
	}

	private void box(float x, float y, float right, float bottom) {
		d.panel(x, y, right - x, bottom - y, 6, PANEL_TOP, PANEL_LOW, EDGE);
	}

	/** 왼쪽은 청록, 끝은 주황으로 물드는 막대. */
	private void bar(float x, float y, float w, float h, float part, boolean warm) {
		d.fill(x, y, x + w, y + h, 0xFF2A3742);
		float end = w * Math.clamp(part, 0, 1);
		int n = 24;
		for (int i = 0; i < n && end > 0; i++) {
			float t = i / (n - 1F), k = warm ? Math.clamp((t - 0.55F) / 0.45F, 0, 1) : 0;
			int c = 0xFF000000 | Math.round(0x50 + (0xF0 - 0x50) * k) << 16 | Math.round(0xC4 + (0xB4 - 0xC4) * k) << 8 | Math.round(0xD8 + (0x58 - 0xD8) * k);
			d.fill(x + end * i / n, y, x + end * (i + 1) / n + 0.6F, y + h, c);
		}
	}

	private void total() {
		box(X1, TOP, MID, 169);
		Notebook b = book();
		float part = b.found() / (float) Notebook.total();
		d.text("전체 수집", 59, 136, 18, true, TEXT);
		d.text((int) (part * 100) + "%", 69 + d.width("전체 수집", 18, true), 136, 18, true, GOLD);
		float w = d.right(" / " + Notebook.total() + " 항목", 871, 135, 14, false, DIM);
		d.right(String.valueOf(b.found()), 871 - w, 135, 14, true, TEXT);
		bar(59, 146, 812, 7, part, true);
	}

	private void kinds() {
		box(X1, 193, 323, BOTTOM);
		d.text("분류", 59, 223, 18, true, TEXT);
		for (Kind k : Kind.values()) {
			float x = 59, y = 246 + k.ordinal() * 58, w = 247, h = 49;
			boolean on = k == kind, hover = over(x, y, w, h);
			d.panel(x, y, w, h, 4, on ? 0xC0235060 : hover ? 0xA0283642 : 0x90202A34, on ? 0xC01C3A48 : 0x90182028, on ? Hud.MP : EDGE);
			if (on) {
				d.fill(x, y + 4, x + 3, y + h - 4, Hud.MP);
			}
			d.icon(Hud.icon(k.icon), x + 13, y + 12, 25, on ? TEXT : DIM);
			d.text(k.ko, x + 48, y + 30, 16, true, on ? TEXT : DIM);
			String n = found(k) + " / " + all(k).length;
			float nw = d.width(n, 13, false) + 14;
			d.panel(x + w - nw - 11, y + 14, nw, 21, 3, 0x80101820, 0x80101820, EDGE);
			d.text(n, x + w - nw - 4, y + 29, 13, false, TEXT);
			spot(x, y, w, h, "kind." + k.name(), () -> {
				kind = k;
				filter = page = 0;
				Sounds.own("tick");
			});
		}
		Notebook b = book();
		d.panel(59, 606, 247, 101, 4, 0xA0202C36, 0xA01A242D, EDGE);
		d.text("등급 " + b.rank(), 71, 631, 16, true, TEXT);
		d.text(b.title(), 79 + d.width("등급 " + b.rank(), 16, true), 631, 15, false, DIM);
		bar(71, 640, 223, 5, b.toNext(), true);
		int n = b.waiting().size();
		long won = b.waiting().stream().mapToLong(o -> o.won).sum();
		d.text("받을 보상", 71, 688, 13, false, DIM);
		d.text(String.valueOf(n), 77 + d.width("받을 보상", 13, false), 688, 14, true, n > 0 ? GOLD : DIM);
		button(182, 668, 112, 30, "claim", n > 0 ? comma(won) + "원 받기" : "모두 받음", n > 0 ? 3 : 0, n > 0, () -> claim(Codex.ALL));
	}

	private static void claim(int id) {
		if (ClientPlayNetworking.canSend(Packets.Claim.TYPE)) {
			ClientPlayNetworking.send(new Packets.Claim(id));
			Sounds.own("equip");
		}
	}

	private void grid() {
		box(X2, 193, MID, BOTTOM);
		d.text(kind == Kind.DEED ? "업적" : "표본", 363, 223, 18, true, TEXT);
		d.fill(363, 239, 871, 240, LINE);
		List<Object> list = new ArrayList<>();
		for (Object o : all(kind)) {
			if (fits(o)) {
				list.add(o);
			}
		}
		int pages = Math.max(1, (list.size() + per() - 1) / per());
		page = Math.min(page, pages - 1);
		Object[] every = all(kind);
		for (int i = 0; i < per() && page * per() + i < list.size(); i++) {
			Object o = list.get(page * per() + i);
			int id = List.of(every).indexOf(o);
			if (o instanceof Deed a) {
				deed(a, id, 363 + i % 2 * 258, GRID_Y + i / 2 * 79);
			} else {
				card(o, id, 363 + i % 4 * (CARD_W + GAP), GRID_Y + i / 4 * (CARD_H + GAP));
			}
		}
		d.fill(363, 665, 871, 666, LINE);
		float x = 363;
		for (int i = 0; i < kind.filters.length; i++) {
			String t = kind.filters[i];
			int at = i;
			float w = d.width(t, 14, filter == i);
			d.text(t, x, 698, 14, filter == i, filter == i ? TEXT : over(x - 6, 680, w + 12, 28) ? DIM : FAINT);
			if (filter == i) {
				d.fill(x, 704, x + w, 705.5F, Hud.MP);
			}
			spot(x - 6, 680, w + 12, 28, "filter." + i, () -> {
				filter = at;
				page = 0;
				Sounds.own("tick");
			});
			x += w + 24;
		}
		if (pages > 1) {
			button(776, 679, 28, 27, "prev", "‹", 0, page > 0, () -> page--);
			d.center((page + 1) + " / " + pages, 823, 697, 13, false, DIM);
			button(843, 679, 28, 27, "next", "›", 0, page < pages - 1, () -> page++);
		}
	}

	private void pick(int id) {
		PICKED[kind.ordinal()] = id;
		Sounds.own("tick");
	}

	private void card(Object o, int id, float x, float y) {
		boolean on = PICKED[kind.ordinal()] == id, known = known(o), hover = over(x, y, CARD_W, CARD_H);
		int edge = on ? GOLD : hover ? 0x90B8C8D4 : EDGE;
		d.panel(x, y, CARD_W, CARD_H, 4, on ? 0xC0403626 : known ? 0xC0213644 : 0x80161E26, on ? 0xC02A251E : known ? 0xC0172630 : 0x80121920, edge);
		if (on) {
			d.panel(x + 1, y + 1, CARD_W - 2, CARD_H - 2, 3, 0, 0, GOLD);
		}
		d.fill(x + 1, y + 148, x + CARD_W - 1, y + CARD_H - 2, 0x50101820);
		picture(o, x + 4, y + 6, x + CARD_W - 4, y + 144, known, -32, false);
		float mid = x + CARD_W / 2;
		if (known) {
			d.center(name(o), mid, y + 169, name(o).length() > 8 ? 12 : 14, true, TEXT);
			d.center("확인함", mid, y + 185, 12, false, DIM);
		} else {
			d.icon(Hud.icon("lock"), mid - 12, y + 62, 24, 0xFFA8B4BE);
			d.center("???", mid, y + 176, 14, true, DIM);
		}
		spot(x, y, CARD_W, CARD_H, "card." + id, () -> pick(id));
	}

	private void deed(Deed a, int id, float x, float y) {
		Notebook b = book();
		boolean on = PICKED[kind.ordinal()] == id, done = b.done(a), waits = done && !b.paid(a);
		float w = 250, h = 71;
		d.panel(x, y, w, h, 4, on ? 0xC0403626 : done ? 0xB0213644 : 0x80182129, on ? 0xC02A251E : done ? 0xB0172630 : 0x80141C23, on ? GOLD : over(x, y, w, h) ? 0x90B8C8D4 : EDGE);
		d.icon(Hud.icon("trophy"), x + 13, y + 20, 30, done ? GOLD : 0xFF5C6973);
		d.text(a.ko, x + 55, y + 27, 15, true, done ? TEXT : DIM);
		if (waits) {
			d.icon(Hud.icon("diamond"), x + w - 20, y + 12, 9, GOLD);
		}
		int n = b.progress(a);
		bar(x + 55, y + 40, 183, 4, n / (float) a.goal, false);
		d.text(done ? waits ? "보상 받기 전" : "이뤘음" : "진행 중", x + 55, y + 60, 12, false, waits ? GOLD : DIM);
		d.right(comma(n) + " / " + comma(a.goal), x + w - 12, y + 60, 12, false, DIM);
		spot(x, y, w, h, "card." + id, () -> pick(id));
	}

	// ---------------------------------------------------------------- 표본

	private void picture(Object o, float x0, float y0, float x1, float y1, boolean known, float yaw, boolean big) {
		float w = x1 - x0, h = y1 - y0, midX = (x0 + x1) / 2, midY = (y0 + y1) / 2;
		switch (o) {
			case Specimen s -> mob(s, x0, y0, x1, y1, known, yaw);
			case Fish f -> {
				RiftMobRenderer.State r = state(models.computeIfAbsent("hound", n -> RiftMobs.create(n, minecraft.level)), known, yaw - 62);
				if (r != null) {
					r.other = "fish_" + f.name().toLowerCase(Locale.ROOT);
					boolean tall = f == Fish.BOTTLE;
					d.model(r, x0, y0, x1, y1, Math.min(w / (f.junk() ? 1.5F : f == Fish.EEL ? 2.4F : f == Fish.GIANT ? 3.1F : 2.1F), h / 1.2F), tall ? 0.58F : 0.45F);
				}
			}
			case Arm a -> gearArt(GearScreen.art(a), midX, midY, Math.min(w * (big ? 0.94F : 1.1F), 262), known, null);
			case Unique u -> gearArt(u.arm != null ? GearScreen.art(u.arm) : GearScreen.art(u.slot, false), midX, midY, Math.min(w * (big ? 0.94F : 1.1F), 262), known, Grade.LEGEND);
			default -> { }
		}
	}

	private void gearArt(Identifier tex, float midX, float midY, float w, boolean known, Grade glow) {
		if (known && glow != null) {
			d.image(Rift.id("textures/gui/gear/halo.png"), midX - w * 0.55F, midY - w * 0.4F, w * 1.1F, w * 0.8F, 0x50000000 | glow.color & 0xFFFFFF);
		}
		float h = w * 66 / 119;
		d.image(tex, midX - w / 2, midY - h / 2, w, h, known ? 0xFFFFFFFF : 0xFF10181F);
	}

	private void mob(Specimen s, float x0, float y0, float x1, float y1, boolean known, float yaw) {
		RiftMobRenderer.State r = state(models.computeIfAbsent(s.mob(), n -> RiftMobs.create(n, minecraft.level)), known, yaw);
		if (r != null) {
			float[] f = fit(s);
			d.model(r, x0, y0, x1, y1, Math.min((x1 - x0) / f[0], (y1 - y0) / f[1]), f[2]);
		}
	}

	private RiftMobRenderer.State state(RiftMob m, boolean known, float yaw) {
		if (!(minecraft.getEntityRenderDispatcher().getRenderer(m).createRenderState(m, 1) instanceof RiftMobRenderer.State r)) {
			return null;
		}
		r.shadowPieces.clear();
		r.outlineColor = 0;
		r.nameTag = null;
		r.lightCoords = LightCoordsUtil.FULL_BRIGHT;
		r.age = known ? minecraft.player.tickCount + minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false) : 0;
		r.look = r.pitch = r.pace = r.flash = 0;
		r.shade = !known;
		r.yaw = 180 + yaw;
		return r;
	}

	/** 표본마다 차지하는 폭과 높이, 가운데의 높이(블록). */
	private static float[] fit(Specimen s) {
		return switch (s) {
			case HOUND -> new float[] {2.5F, 2.3F, 0.9F};
			case SENTINEL -> new float[] {2.8F, 3.9F, 1.6F};
			case JELLY -> new float[] {2.4F, 3.3F, 1.3F};
			case CRAWLER -> new float[] {5.6F, 3.4F, 0.9F};
			case DYNAMO -> new float[] {4, 5, 2.2F};
			case BULWARK -> new float[] {4.4F, 4.7F, 2.05F};
			case DOZER -> new float[] {5, 4, 1.5F};
			case HOUND_ELITE -> new float[] {6.6F, 6.2F, 2.5F};
			case SENTINEL_ELITE -> new float[] {9, 11.4F, 5.3F};
			case BULWARK_ELITE -> new float[] {8.4F, 9.6F, 4.4F};
			case TELLER -> new float[] {13, 14, 6.4F};
			case COLOSSUS -> new float[] {9.6F, 11.6F, 5.1F};
			case TITAN -> new float[] {24, 29, 13};
			case LASTTRAIN -> new float[] {10.5F, 11.8F, 5.1F};
			case MANAGER -> new float[] {10, 12, 5.3F};
			case WRECK -> new float[] {16, 19, 8.4F};
			case ARCHON -> new float[] {24, 21.5F, 8.6F};
		};
	}

	private void inspect() {
		box(X3, TOP, RIGHT, BOTTOM);
		Object o = all(kind)[Math.min(PICKED[kind.ordinal()], all(kind).length - 1)];
		boolean known = known(o);
		float x = 928, right = 1285;
		d.text(kind == Kind.DEED ? "업적 살펴보기" : "표본 살펴보기", x, 137, 18, true, TEXT);
		if (kind == Kind.MOB || kind == Kind.FISH) {
			d.right("끌어서 돌리기", right, 137, 13, false, DIM);
		}
		d.fill(x, 153, right, 154, LINE);
		String no = String.format(Locale.ROOT, "No. %03d", kind.ordinal() * 100 + PICKED[kind.ordinal()] + 1);
		d.text(no, x, 181, 14, false, DIM);
		d.text(known ? name(o) : "아직 모르는 것", x + d.width(no, 14, false) + 14, 181, 16, true, TEXT);
		badge(o, known, right);
		d.image(PAD, x + 18, 196, 320, 220, 0xFFFFFFFF);
		if (o instanceof Deed a) {
			boolean done = book().done(a);
			d.icon(Hud.icon("trophy"), 1106 - 58, 238, 116, done ? GOLD : 0xFF4A5863);
		} else {
			picture(o, x + 20, 198, right - 20, o instanceof Specimen ? 384 : 372, known, turn, true);
			if (!known) {
				d.icon(Hud.icon("lock"), 1106 - 17, 280, 34, 0xFFC4CED6);
			}
		}
		d.fill(x, 407, right, 408, LINE);
		switch (o) {
			case Specimen s -> mobFacts(s, known, x, right);
			case Fish f -> fishFacts(f, known, x, right);
			case Arm a -> armFacts(a, known, x, right);
			case Unique u -> uniqueFacts(u, known, x, right);
			case Deed a -> deedFacts(a, x, right);
			default -> { }
		}
	}

	private void badge(Object o, boolean known, float right) {
		String t = switch (o) {
			case Specimen s -> s.rank.ko;
			case Unique u -> Grade.LEGEND.ko;
			case Fish f -> known ? f.grade.ko : "";
			default -> "";
		};
		if (t.isEmpty()) {
			return;
		}
		int c = switch (o) {
			case Specimen s -> s.rank == Specimen.Rank.COMMON ? 0xFF9AAAB4 : s.rank == Specimen.Rank.ELITE ? GOLD : BAD;
			case Fish f -> 0xFF000000 | f.grade.color;
			default -> 0xFF000000 | Grade.LEGEND.color;
		};
		float w = d.width(t, 13, true) + 16;
		d.panel(right - w, 166, w, 21, 3, c & 0xFFFFFF | 0x38000000, c & 0xFFFFFF | 0x38000000, c);
		d.text(t, right - w + 8, 181, 13, true, c);
	}

	private void fact(String label, String value, float x, float right, float y) {
		d.text(label, x, y, 14, false, DIM);
		d.right(value, right, y, 14, true, TEXT);
	}

	private void gauge(String label, String value, float part, float x, float right, float y) {
		d.text(label, x, y, 14, false, DIM);
		d.fill(x + 74, y - 7, right - 62, y - 2, 0xFF2A3742);
		d.fill(x + 74, y - 7, x + 74 + (right - 62 - x - 74) * Math.clamp(part, 0, 1), y - 2, 0xFFC4CED6);
		d.right(value, right, y, 14, true, TEXT);
	}

	private float lore(String t, float x, float right, float y) {
		for (String line : wrap(t, right - x, 14)) {
			d.text(line, x, y, 14, false, DIM);
			y += 19;
		}
		return y;
	}

	private void mobFacts(Specimen s, boolean known, float x, float right) {
		d.text("위험도", x, 431, 14, true, DIM);
		float at = x + d.width("위험도", 14, true) + 10;
		for (int i = 0; i < 10; i++) {
			d.fill(at + i * 15, 422, at + i * 15 + 11, 430, i < s.danger ? s.danger > 5 ? BAD : GOLD : 0xFF2A3742);
		}
		int kills = book().of("kill." + s.mob());
		if (known) {
			d.right(comma(kills) + "번 처치", right, 431, 14, false, DIM);
			RiftMob m = models.get(s.mob());
			double hp = m == null ? 0 : m.getAttributeBaseValue(Attributes.MAX_HEALTH) * Combat.HP_SCALE;
			gauge("체력", comma(Math.round(hp)), (float) Math.sqrt(hp / 24000), x, right, 455);
			gauge("정면 방어", s.guard + "%", s.guard / 100F, x, right, 478);
			fact("약점", s.weak, x, right, 501);
		} else {
			fact("약점", "한 번 쓰러뜨리면 기록됩니다", x, right, 463);
		}
		fact("나오는 곳", s.where, x, right, known ? 524 : 488);
		d.fill(x, 535, right, 536, LINE);
		d.text("알려진 전리품", x, 556, 13, false, DIM);
		float cx = x;
		List<String> drops = new ArrayList<>();
		if (known) {
			drops.add("파편 " + Loot.shards(s.mob(), 1));
			for (Mat m : Mat.values()) {
				if (Mat.yield(s.mob(), m) > 0) {
					drops.add(m.ko);
				}
			}
			drops.add(s.rank == Specimen.Rank.BOSS ? "장비 4개" : "장비 " + Math.round(Loot.chance(s.mob()) * 100) + "%");
		} else {
			drops.add("???");
		}
		for (String t : drops) {
			float w = d.width(t, 13, true) + 20;
			d.panel(cx, 563, w, 26, 3, 0x90202C36, 0x90202C36, EDGE);
			d.text(t, cx + 10, 581, 13, true, TEXT);
			cx += w + 7;
		}
		if (known) {
			lore(s.text, x, right, 609);
		}
		d.fill(x, 637, right, 638, LINE);
		d.text("이어진 업적", x, 655, 13, false, DIM);
		List<Deed> near = new ArrayList<>();
		for (Deed a : Deed.values()) {
			if (a.about(s)) {
				near.add(a);
			}
		}
		near.sort((a, b) -> Boolean.compare(a.key.equals("kill."), b.key.equals("kill.")));
		for (int i = 0; i < Math.min(3, near.size()); i++) {
			Deed a = near.get(i);
			float bx = x + i * 121;
			int n = book().progress(a);
			d.panel(bx, 662, 115, 46, 3, 0x90202C36, 0x90202C36, EDGE);
			d.text(a.ko, bx + 9, 678, 13, true, TEXT);
			d.text(comma(n) + " / " + comma(a.goal), bx + 9, 693, 11, false, DIM);
			bar(bx + 9, 699, 97, 3, n / (float) a.goal, false);
		}
	}

	private void fishFacts(Fish f, boolean known, float x, float right) {
		if (!known) {
			lore("한강에서 낚으면 기록됩니다.", x, right, 436);
			return;
		}
		fact("가장 긴 기록", String.format(Locale.ROOT, "%.1fcm", book().of("size." + f.name()) / 10F), x, right, 436);
		fact("알려진 길이", f.lo + "~" + f.hi + "cm", x, right, 462);
		gauge("당기는 힘", String.format(Locale.ROOT, "%.1f", f.power * 10), f.power / 1.6F, x, right, 488);
		fact("잘 무는 때", f.hours(), x, right, 514);
		fact("값", comma(f.won) + "원부터", x, right, 540);
		fact("잡은 수", comma(book().of("fish." + f.name())) + "마리", x, right, 566);
	}

	private void armFacts(Arm a, boolean known, float x, float right) {
		if (!known) {
			lore("전리품으로 얻거나 상점, 공방에서 구하면 기록됩니다.", x, right, 436);
			return;
		}
		gauge("한 방", String.format(Locale.ROOT, "×%.1f", a.power()), a.power() / 8.2F, x, right, 436);
		switch (a) {
			case Gun g -> {
				fact("1초에 쏘는 횟수", String.format(Locale.ROOT, "%.1f", 20F / g.interval), x, right, 462);
				fact("탄창", g.mag + "발", x, right, 488);
				fact("장전", String.format(Locale.ROOT, "%.1f초", g.reload / 20F), x, right, 514);
				fact("한 발의 과부하", String.format(Locale.ROOT, "%.1f", g.overload), x, right, 540);
			}
			case Edge e -> {
				fact("1초에 휘두르는 횟수", String.format(Locale.ROOT, "%.1f", 20F / e.interval), x, right, 462);
				fact("닿는 거리", String.format(Locale.ROOT, "%.1fm", e.reach), x, right, 488);
			}
		}
		d.fill(x, 560, right, 561, LINE);
		d.text("이 무기에만 붙는 전설", x, 584, 13, false, DIM);
		float y = 608;
		for (Unique u : Unique.values()) {
			if (u.arm == a) {
				boolean seen = known(u);
				d.text(seen ? u.ko : "???", x, y, 15, true, seen ? 0xFF000000 | Grade.LEGEND.color : DIM);
				y = lore(seen ? u.text : "아직 얻지 못했습니다.", x, right, y + 20) + 8;
			}
		}
	}

	private void uniqueFacts(Unique u, boolean known, float x, float right) {
		fact("자리", u.arm != null ? u.arm.ko() : u.slot.ko, x, right, 436);
		d.fill(x, 450, right, 451, LINE);
		float y = lore(known ? u.text + "." : "전설 장비로 얻거나 설계도를 익혀 공방에서 만들면 기록됩니다.", x, right, 478);
		if (known) {
			d.text("얻을 수 있는 곳", x, y + 16, 13, false, DIM);
			lore("보스 전리품, 던전 깊은 곳의 상자, 공방", x, right, y + 38);
		}
	}

	private void deedFacts(Deed a, float x, float right) {
		Notebook b = book();
		int n = b.progress(a);
		lore(a.text + ".", x, right, 436);
		d.text("진행", x, 482, 14, false, DIM);
		d.right(comma(n) + " / " + comma(a.goal), right, 482, 15, true, TEXT);
		bar(x, 493, right - x, 6, n / (float) a.goal, b.done(a));
		fact("보상", comma(a.won) + "원", x, right, 530);
		boolean can = b.done(a) && !b.paid(a);
		button(x, 672, right - x, 34, "claim.one", b.paid(a) ? "받았습니다" : can ? "보상 받기" : "아직 이루지 못했습니다", 1, can, () -> claim(a.ordinal()));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s != null && e.isLeftMouse()) {
			s.act().run();
			return true;
		}
		drag = e.isLeftMouse() && over(X3, 190, RIGHT - X3, 216);
		return drag || super.mouseClicked(e, twice);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (drag) {
			turn -= (float) dx * 1.6F;
			return true;
		}
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		drag = false;
		return super.mouseReleased(e);
	}
}
