package kr.rift.client.hud;

import java.util.List;
import java.util.function.DoubleFunction;
import java.util.function.ToDoubleFunction;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import kr.rift.combat.Combat;
import kr.rift.combat.Fighter;
import kr.rift.combat.Skill;
import kr.rift.combat.Wire;
import kr.rift.gear.Slot;
import kr.rift.gear.Stats;
import kr.rift.grow.Growth;
import kr.rift.grow.Perk;
import kr.rift.grow.Training;
import kr.rift.net.Packets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** 성장. 왼쪽은 세 갈래의 스킬 나무, 오른쪽은 고른 스킬이 무엇을 얼마나 바꾸는지. */
public final class GrowScreen extends RiftScreen {
	private static final float[] X = {480, 278, 480, 681, 175, 378, 577, 681, 785, 278, 480, 681}, Y = {228, 366, 505, 643};
	private static final float L1 = 888, R0 = 912, R1 = 1302, IN = 928, OUT = 1285;
	private static final int CYAN = 0xFF6FD3EE, AMBER = 0xFFF2A04A, OFF = 0xFF6C7883;
	private static final String[] ROMAN = {"1단", "2단", "3단", "4단"};

	/** 오른쪽 판의 숫자 하나. more: 클수록 좋은가. */
	private record Read(String label, ToDoubleFunction<Stats> get, DoubleFunction<String> show, boolean more) {
	}

	/** 막대 하나. lo~hi 가 막대의 양 끝이다. */
	private record Bar(Read read, double lo, double hi) {
	}

	private static Perk.Tree tree = Perk.Tree.FIGHT;
	private static Perk picked = Perk.SHOOTING;
	private int sure;

	public GrowScreen() {
		super(Component.literal("성장"));
	}

	@Override
	public void tick() {
		sure = Math.max(0, sure - 1);
	}

	private static String whole(double v) {
		return String.format("%,d", Math.round(v));
	}

	private static String percent(double v) {
		return (Math.abs(v * 1000 % 10) < 0.5 || Math.abs(v * 1000 % 10) > 9.5 ? String.valueOf(Math.round(v * 100)) : String.format("%.1f", v * 100)) + "%";
	}

	private static String seconds(double v) {
		return String.format("%.2f초", v);
	}

	private static Read read(Perk p) {
		return switch (p) {
			case SHOOTING -> new Read("소총 피해", s -> s.main(Slot.RIFLE), GrowScreen::whole, true);
			case FENCING -> new Read("블레이드 피해", s -> s.main(Slot.BLADE), GrowScreen::whole, true);
			case AIM -> new Read("치명타 확률", Stats::critChance, GrowScreen::percent, true);
			case BARRIER -> new Read("결계 지속", s -> s.ward() / 20.0, GrowScreen::seconds, true);
			case SWIFT -> new Read("1초에 베는 횟수", s -> 20.0 / s.swing(), v -> String.format("%.1f", v), true);
			case PIERCE -> new Read("약점 피해", Stats::weakPower, GrowScreen::percent, true);
			case HEAT -> new Read("과열 피해", Stats::hotPower, GrowScreen::percent, true);
			case GUARD -> new Read("받아치는 시간", s -> s.guard() / 20.0, GrowScreen::seconds, true);
			case GRIP -> new Read("중력 글러브 피해", s -> s.main(Slot.GAUNTLET), GrowScreen::whole, true);
			case LEGS -> new Read("이동 속도", s -> s.perk(Perk.LEGS), GrowScreen::percent, true);
			case DASHING -> new Read("질주 재사용", s -> s.cooldown(Skill.DASH) / 20.0, GrowScreen::seconds, false);
			case REACH -> new Read("와이어 길이", s -> Wire.RANGE + s.value(Perk.REACH), v -> Math.round(v) + "m", true);
			case DRIVING -> new Read("탈것 최고 속도", s -> s.perk(Perk.DRIVING), GrowScreen::percent, true);
			case SLIDE -> new Read("질주 거리", s -> s.perk(Perk.SLIDE), GrowScreen::percent, true);
			case SLIP -> new Read("흘리는 시간", s -> s.dodge() / 20.0, GrowScreen::seconds, true);
			case REEL -> new Read("와이어 재사용", s -> s.cooldown(Skill.WIRE) / 20.0, GrowScreen::seconds, false);
			case BUMPER -> new Read("들이받기 피해", s -> s.perk(Perk.BUMPER), GrowScreen::percent, true);
			case COURIER -> new Read("배달 보수", s -> s.perk(Perk.COURIER), GrowScreen::percent, true);
			case BODY -> new Read("최대 체력", s -> 20 * Combat.HP_SCALE + s.health(), GrowScreen::whole, true);
			case FLOW -> new Read("1초에 차는 마나", s -> s.manaRegen() * 20, v -> String.format("%.1f", v), true);
			case TUNING -> new Read("드론 피해", s -> s.main(Slot.DRONE), GrowScreen::whole, true);
			case SCAVENGE -> new Read("처치할 때 탄약", s -> Fighter.KILL_AMMO + s.value(Perk.SCAVENGE), v -> Math.round(v) + "발", true);
			case WELL -> new Read("최대 마나", Stats::maxMana, GrowScreen::whole, true);
			case BREATH -> new Read("1초에 차는 체력", s -> s.value(Perk.BREATH), GrowScreen::whole, true);
			case HANDS -> new Read("장전 시간", s -> s.reload() / 20.0, GrowScreen::seconds, false);
			case POUCH -> new Read("예비 탄약", Stats::reserve, v -> Math.round(v) + "발", true);
			case SORTING -> new Read("얻는 파편", s -> s.perk(Perk.SORTING), GrowScreen::percent, true);
			default -> null;
		};
	}

	private static List<Bar> bars() {
		return switch (tree) {
			case FIGHT -> List.of(new Bar(read(Perk.AIM), 0, 0.6), new Bar(new Read("치명타 피해", Stats::critPower, GrowScreen::percent, true), 1, 3), new Bar(read(Perk.PIERCE), 1, 2), new Bar(read(Perk.HEAT), 1, 2));
			case MOVE -> List.of(new Bar(read(Perk.LEGS), 0.9, 1.1), new Bar(read(Perk.DASHING), 3, 1), new Bar(read(Perk.REACH), 40, 65), new Bar(read(Perk.DRIVING), 0.8, 1.15));
			case AID -> List.of(new Bar(read(Perk.BODY), 0, 1600), new Bar(read(Perk.WELL), 0, 220), new Bar(read(Perk.FLOW), 0, 14), new Bar(read(Perk.HANDS), 2.2, 0.5));
		};
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		Growth me = Training.mine;
		header("성장", String.format("%,d원", ClientState.purse.money));
		tree(me);
		detail(me);
	}

	private void tree(Growth me) {
		d.panel(X1, TOP, L1 - X1, BOTTOM - TOP, 7, PANEL_TOP, PANEL_LOW, 0x80708898);
		float w = d.width("레벨 " + me.level(), 20, true);
		d.text("레벨 " + me.level(), X1 + 17, 138, 20, true, TEXT);
		long left = Growth.need(me.level()) - me.into();
		d.text(me.level() >= Growth.TOP ? "끝까지 올랐습니다" : "다음 레벨까지 " + String.format("%,d", left), X1 + 17, 159, 13, false, DIM);
		float at = me.level() >= Growth.TOP ? 1 : me.into() / (float) Growth.need(me.level());
		d.fill(X1 + 31 + w, 129, X1 + 31 + w + 150, 133, 0x50889AA8);
		d.fill(X1 + 31 + w, 129, X1 + 31 + w + 150 * at, 133, CYAN);
		float x = 430;
		for (Perk.Tree t : Perk.Tree.values()) {
			boolean on = t == tree;
			d.panel(x, 120, 84, 32, 5, on ? 0xC0245866 : over(x, 120, 84, 32) ? 0xA0344250 : 0x80202A34, on ? 0xC0245866 : 0x80202A34, on ? CYAN : 0x607890A0);
			d.center(t.ko, x + 42, 141, 15, true, on ? 0xFFBFEFF8 : DIM);
			spot(x, 120, 84, 32, "tree." + t.name(), () -> {
				tree = t;
				picked = t.perks().getFirst();
				sure = 0;
				Sounds.own("tick");
			});
			x += 92;
		}
		w = d.right(String.valueOf(me.points()), L1 - 17, 143, 22, true, me.points() > 0 ? CYAN : FAINT);
		d.right("스킬 점수", L1 - 25 - w, 142, 14, false, DIM);
		d.fill(X1 + 17, 169, L1 - 17, 170, LINE);
		// 옅은 모눈. 칸을 눈으로 따라가게 한다
		for (int i = 0; i < 8; i++) {
			d.fill(155 + i * 98, 176, 156 + i * 98, 712, 0x0CB8C8D4);
		}
		for (int i = 0; i < 4; i++) {
			if (i > 0) {
				d.fill(X1 + 17, 305 + (i - 1) * 138.5F, L1 - 17, 306 + (i - 1) * 138.5F, 0x38B8C8D4);
			}
			float y0 = Y[i] - 48, y1 = Y[i] + 67;
			d.fill(87, y0, 88, y1, 0x60A8B8C4);
			d.fill(87, y0, 93, y0 + 1, 0x60A8B8C4);
			d.fill(87, y1, 93, y1 + 1, 0x60A8B8C4);
			d.center(ROMAN[i], 70, Y[i] + 14, 13, false, DIM);
		}
		List<Perk> all = tree.perks();
		for (Perk p : all) {
			for (Perk from : p.parents()) {
				edge(me, from, p);
			}
		}
		all.forEach(p -> node(me, p));
	}

	private void edge(Growth me, Perk from, Perk to) {
		float fx = X[from.seat()], tx = X[to.seat()], y0 = Y[from.tier() - 1] + 68, y1 = Y[to.tier() - 1] - 36;
		float a = fx + Math.signum(tx - fx) * 13, b = tx + (to.parents().size() > 1 ? Math.signum(fx - tx) * 11 : 0), bend = y1 - 18;
		boolean met = to.tier() == 4 ? me.rank(from) == from.max : me.rank(from) > 0, dash = !met;
		int c = met ? me.rank(to) > 0 ? 0xE06FD3EE : 0xA0A9C4CE : 0x805E6B76;
		if (a == b) {
			stroke(a, y0, a, y1, dash, c);
		} else {
			stroke(a, y0, a, bend, dash, c);
			stroke(Math.min(a, b), bend, Math.max(a, b), bend, dash, c);
			stroke(b, bend, b, y1, dash, c);
		}
		for (int i = 0; i < 5; i++) {
			d.fill(b - 5 + i, y1 - 1 + i, b + 6 - i, y1 + i, c | 0xFF000000);
		}
	}

	private void stroke(float x0, float y0, float x1, float y1, boolean dash, int c) {
		if (!dash) {
			d.fill(x0, y0, Math.max(x1, x0 + 1.5F), Math.max(y1, y0 + 1.5F), c);
			return;
		}
		float l = Math.max(x1 - x0, y1 - y0);
		for (float t = 0; t < l; t += 6) {
			float e = Math.min(l, t + 3.5F);
			if (x1 > x0) {
				d.fill(x0 + t, y0, x0 + e, y0 + 1.5F, c);
			} else {
				d.fill(x0, y0 + t, x0 + 1.5F, y0 + e, c);
			}
		}
	}

	static Identifier icon(String name) {
		return kr.rift.Rift.id("textures/gui/perk/" + name.toLowerCase(java.util.Locale.ROOT) + ".png");
	}

	private void node(Growth me, Perk p) {
		float x = X[p.seat()], y = Y[p.tier() - 1], l = x - 29, t = y - 29;
		int rank = me.rank(p);
		boolean open = me.open(p), on = p == picked, hover = over(l - 14, t - 4, 86, 98);
		int edge = on ? AMBER : rank > 0 ? CYAN : open ? 0xFF8C9BA7 : 0xFF4A5661, ink = on ? 0xFFF7BE78 : rank > 0 ? 0xFF8FE2F4 : open ? 0xFFB4C0CA : OFF;
		if (on || rank > 0) {
			for (int i = 3; i > 0; i--) {
				d.panel(l - i * 2, t - i * 2, 58 + i * 4, 58 + i * 4, 7 + i * 2, 0, 0, (i == 3 ? 0x12 : i == 2 ? 0x22 : 0x3A) << 24 | edge & 0xFFFFFF);
			}
		}
		int fill = on ? 0xE05A3C22 : rank > 0 ? hover ? 0xF0245060 : 0xE01A3A46 : hover ? 0xE02C3946 : 0xE01A232C;
		d.panel(l, t, 58, 58, 7, fill, rank > 0 || on ? 0xE0141E26 : fill, edge);
		d.icon(icon(p.name()), l + 9, t + 9, 40, ink);
		if (on) {
			corners(l - 6, t - 6, 70, 70, 11, AMBER);
		}
		if (!open) {
			d.panel(l + 46, t - 9, 18, 18, 4, 0xF0161E26, 0xF0161E26, 0);
			d.icon(icon("lock"), l + 48, t - 7, 14, 0xFF9AA6B0);
		}
		d.center(p.ko, x, y + 48, 14, true, on || rank > 0 ? TEXT : open ? DIM : 0xFF7C8893);
		float pw = p.max * 12 - 3;
		for (int i = 0; i < p.max; i++) {
			int c = i < rank ? CYAN : 0;
			d.panel(x - pw / 2 + i * 12, y + 54, 9, 9, 2, c, c, i < rank ? CYAN : open ? 0xFF8C9BA7 : 0xFF4A5661);
		}
		spot(l - 14, t - 4, 86, 98, "perk." + p.name(), () -> {
			picked = p;
			Sounds.own("tick");
		});
	}

	private void detail(Growth me) {
		Perk p = picked;
		int rank = me.rank(p);
		boolean full = rank == p.max;
		Stats now = ClientState.stats, then = ClientState.kit.stats(me.with(p));
		d.panel(R0, TOP, R1 - R0, BOTTOM - TOP, 7, PANEL_TOP, PANEL_LOW, 0x80708898);
		d.text(p.ko, IN, 139, 21, true, TEXT);
		float w = d.right(rank + " / " + p.max, OUT, 138, 17, true, rank > 0 ? CYAN : DIM);
		d.right("단계", OUT - w - 9, 138, 14, false, DIM);
		d.text(p.tree().ko + " · " + ROMAN[p.tier() - 1], IN, 159, 13, false, DIM);
		d.fill(IN, 169, OUT, 170, LINE);
		// 고른 스킬
		int ink = me.open(p) ? 0xFF7FDDF0 : 0xFF8895A0;
		for (int i = 0; i < 5; i++) {
			d.panel(1107 - 84 + i * 11, 265 - 84 + i * 11, 168 - i * 22, 168 - i * 22, 84 - i * 11, 0x0A4CC8E6, 0x0A4CC8E6, 0);
		}
		d.icon(icon("frame"), 1107 - 88, 265 - 88, 176, ink);
		d.icon(icon(p.name()), 1107 - 38, 265 - 38, 76, ink);
		for (int s = -1; s <= 1; s += 2) {
			d.line(1107 + s * 76, 265, 1107 + s * 128, 265, 1.5F, 0x706FD3EE);
			d.line(1107 + s * 76, 247, 1107 + s * 92, 236, 1, 0x506FD3EE);
			d.line(1107 + s * 92, 236, 1107 + s * 112, 236, 1, 0x506FD3EE);
			d.line(1107 + s * 76, 283, 1107 + s * 92, 294, 1, 0x506FD3EE);
			d.line(1107 + s * 92, 294, 1107 + s * 112, 294, 1, 0x506FD3EE);
		}
		Read r = read(p);
		float x = IN;
		if (r != null) {
			d.text(r.label, x, 394, 15, false, DIM);
			x += d.width(r.label, 15, false) + 11;
			String big = r.show.apply(r.get.applyAsDouble(now));
			d.text(big, x, 397, 30, true, TEXT);
			x += d.width(big, 30, true) + 11;
			double gap = Math.abs(r.get.applyAsDouble(then) - r.get.applyAsDouble(now));
			if (gap > 1e-4) {
				String t = (r.more ? "+" : "−") + r.show.apply(gap);
				float cw = d.width(t, 14, true) + 30;
				d.panel(x, 377, cw, 23, 4, 0xC01F4A32, 0xC01F4A32, 0);
				d.text(t, x + 9, 393.5F, 14, true, GOOD);
				for (int i = 0; i < 6; i++) {
					float y = r.more ? 385 + i : 391 - i;
					d.fill(x + cw - 12 - i * 0.8F, y, x + cw - 11 + i * 0.8F, y + 1, GOOD);
				}
			}
		} else {
			d.text("고유 효과", x, 394, 20, true, rank > 0 ? CYAN : TEXT);
			x += d.width("고유 효과", 20, true) + 12;
			d.text(rank > 0 ? "익혔습니다" : "한 번만 익히면 됩니다", x, 393, 14, false, DIM);
		}
		d.fill(IN, 413, OUT, 414, LINE);
		float y = 440;
		for (Bar b : bars()) {
			double a = b.read.get.applyAsDouble(now), e = b.read.get.applyAsDouble(then);
			float from = (float) Math.clamp((a - b.lo) / (b.hi - b.lo), 0.02, 1), to = (float) Math.clamp((e - b.lo) / (b.hi - b.lo), 0.02, 1);
			d.text(b.read.label, IN, y, 13, false, DIM);
			d.fill(1046, y - 7, 1222, y - 3, 0x50889AA8);
			d.fill(1046, y - 7, 1046 + 176 * Math.max(from, to), y - 3, GOOD);
			d.fill(1046, y - 7, 1046 + 176 * from, y - 3, 0xFFC4CED6);
			d.right(b.read.show.apply(e), OUT, y, 14, true, Math.abs(e - a) > 1e-4 ? GOOD : TEXT);
			y += 23.5F;
		}
		d.panel(IN, 525, OUT - IN, 60, 5, 0x80303E4B, 0x80283440, 0x607890A0);
		d.fill(IN, 528, IN + 4, 582, CYAN);
		List<String> lines = wrap(p.text(full ? rank : rank + 1), OUT - IN - 32, 14);
		y = lines.size() == 1 ? 560 : 550;
		for (String l : lines) {
			d.text(l, IN + 17, y, 14, false, TEXT);
			y += 21;
		}
		d.text(full ? "끝까지 익힘" : rank + "단계 → " + (rank + 1) + "단계", IN, 611, 16, true, full ? CYAN : AMBER);
		if (!full) {
			d.right("스킬 점수 1", OUT, 611, 14, false, me.points() > 0 ? CYAN : BAD);
		}
		for (int i = 0; i <= p.max; i++) {
			float cx = IN + 24 + (OUT - IN - 48) * i / p.max;
			if (i < p.max) {
				d.fill(cx + 8, 631, IN + 24 + (OUT - IN - 48) * (i + 1) / p.max - 8, 632.5F, i < rank ? CYAN : 0x60889AA8);
			}
			d.icon(Hud.icon("diamond"), cx - 6, 625.5F, 12, i <= rank ? CYAN : i == rank + 1 ? AMBER : 0xFF5E6B76);
			String t = i == 0 ? "없음" : p.per == 1 && p.unit.isEmpty() ? "익힘" : p.value(i);
			d.center(t, cx, 653, 13, false, i == rank + 1 ? AMBER : i <= rank ? TEXT : DIM);
		}
		d.fill(IN, 664, OUT, 665, LINE);
		String bar = me.barred(p);
		button(IN, 676, 128, 32, "learn", "익히기", 0, bar == null, () -> send(Training.LEARN, p.ordinal()));
		if (bar == null) {
			d.panel(IN, 676, 128, 32, 4, over(IN, 676, 128, 32) ? 0xE0307080 : 0xD0245866, 0xD0245866, CYAN);
			d.center("익히기", IN + 64, 697, 15, true, TEXT);
		}
		long cost = (long) me.spent(tree) * Growth.RESET;
		boolean can = cost > 0 && ClientState.purse.money >= cost;
		button(IN + 138, 676, OUT - IN - 138, 32, "forget", sure > 0 ? "한 번 더 누르면 되돌립니다" : cost == 0 ? tree.ko + " 되돌리기" : String.format("%s 되돌리기 · %,d원", tree.ko, cost), sure > 0 ? 2 : 0, can, () -> {
			if (sure == 0) {
				sure = 60;
				Sounds.own("tick");
			} else {
				sure = 0;
				send(Training.FORGET, tree.ordinal());
			}
		});
		if (bar != null && !full) {
			reason(bar);
		}
	}

	/** 익힐 수 없는 까닭은 육각 틀 아래에 적는다. */
	private void reason(String why) {
		d.center(why, 1107, 366, 13, false, BAD);
	}

	private static void send(int op, int id) {
		if (ClientPlayNetworking.canSend(Packets.Train.TYPE)) {
			ClientPlayNetworking.send(new Packets.Train(op, id));
			Sounds.own("equip");
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s != null && e.isLeftMouse()) {
			s.act().run();
			return true;
		}
		return super.mouseClicked(e, twice);
	}
}
