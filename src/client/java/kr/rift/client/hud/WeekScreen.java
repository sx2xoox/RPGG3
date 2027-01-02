package kr.rift.client.hud;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import kr.rift.net.Packets;
import kr.rift.week.Board;
import kr.rift.week.Bounty;
import kr.rift.week.Sheet;
import kr.rift.week.Tier;
import kr.rift.week.Weekly;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** 왼쪽은 이번 주에 걸린 의뢰 넷, 오른쪽은 순위표. 내 줄은 어느 쪽에서든 보인다. */
public final class WeekScreen extends RiftScreen {
	private static final float LEFT = 660, TABLE = 684;
	private static final int ROWS = 6;
	private static final Identifier SHARD = Hud.icon("shard");
	private int page, age;
	private boolean prizes;

	public WeekScreen() {
		super(Component.literal("주간 의뢰와 순위"));
		ask(Weekly.REFRESH);
	}

	private static void ask(int op) {
		if (ClientPlayNetworking.canSend(Packets.WeekAct.TYPE)) {
			ClientPlayNetworking.send(new Packets.WeekAct(op));
		}
	}

	@Override
	public void tick() {
		if (++age % 100 == 0) {
			ask(Weekly.REFRESH);
		}
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s != null && e.isLeftMouse()) {
			s.act().run();
			return true;
		}
		return super.mouseClicked(e, twice);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		header("주간", "월요일 06시에 새로 걸립니다");
		bounties();
		if (prizes) {
			prizes();
		} else {
			table();
		}
	}

	private static String comma(long n) {
		return String.format(Locale.ROOT, "%,d", n);
	}

	private static Identifier art(String name) {
		return Rift.id("textures/gui/week/" + name + ".png");
	}

	private static int part(int color, int alpha) {
		return alpha << 24 | color & 0xFFFFFF;
	}

	/** 두 색 사이. */
	private static int mix(int a, int b, float t) {
		int out = 0;
		for (int k = 0; k < 32; k += 8) {
			int x = a >>> k & 255, y = b >>> k & 255;
			out |= Math.round(x + (y - x) * t) << k;
		}
		return out;
	}

	private void head(float x, float right, String title, String chip, String note) {
		d.panel(x, TOP, right - x, BOTTOM - TOP, 6, PANEL_TOP, PANEL_LOW, EDGE);
		d.text(title, x + 17, 136, 18, true, TEXT);
		if (chip != null) {
			float at = x + 27 + d.width(title, 18, true), w = d.width(chip, 13, true) + 16;
			d.panel(at, 119, w, 23, 3, 0x90503818, 0x90402C14, 0x90D8923C);
			d.text(chip, at + 8, 135, 13, true, 0xFFF6BE6C);
		}
		d.text(note, x + 17, 157, 13, false, DIM);
		d.fill(x + 17, 169, right - 17, 170, LINE);
		d.fill(x + 17, 665, right - 17, 666, LINE);
	}

	// ---------------------------------------------------------------- 의뢰

	private void bounties() {
		Sheet s = ClientState.week;
		long left = Math.max(0, s.left() - (System.currentTimeMillis() - ClientState.weekAt) / 1000);
		head(X1, LEFT, "이번 주 의뢰", String.format(Locale.ROOT, "%d일 %02d:%02d 남음", left / 86400, left / 3600 % 24, left / 60 % 60), "한 주에 네 가지가 걸립니다. 못 받은 보상은 주가 바뀔 때 들어옵니다.");
		List<Bounty> list = Bounty.of(s.week());
		for (int i = 0; i < list.size(); i++) {
			card(list.get(i), i + 1, 59, 185 + i * 119);
		}
		float x = X1 + 17;
		d.text("가진 파편", x, 698, 14, false, DIM);
		x += d.width("가진 파편", 14, false) + 10;
		d.icon(SHARD, x, 682, 21, 0xFFB9D8F0);
		d.text(comma(ClientState.kit.shards), x + 27, 699, 16, true, TEXT);
		int n = s.mine().waiting(s.week()).size();
		button(LEFT - 17 - 176, 679, 176, 29, "claim", n > 0 ? "보상 " + n + "개 받기" : "받을 보상 없음", n > 0 ? 3 : 0, n > 0, () -> {
			ask(Weekly.CLAIM);
			Sounds.own("equip");
		});
	}

	private void card(Bounty b, int no, float x, float y) {
		float w = 584, h = 108, split = x + 427;
		Board.Row me = ClientState.week.mine();
		int n = b.progress(me.notes()), c = b.group.color;
		boolean done = n >= b.goal, paid = me.paid().contains(b.name());
		d.panel(x, y, w, h, 4, mix(0xD01A242E, part(c, 0xD0), paid ? 0.1F : 0.3F), mix(0xD0141C24, part(c, 0xD0), paid ? 0.05F : 0.16F), part(c, paid ? 0x50 : 0xA0));
		d.fill(x, y + 3, x + 3.5F, y + h - 3, paid ? part(c, 0x70) : c);
		int ink = paid ? DIM : TEXT;
		d.text(String.format(Locale.ROOT, "%02d", no), x + 19, y + 22, 13, false, DIM);
		d.text(b.ko, x + 19, y + 42, 17, true, ink);
		d.text(b.text, x + 19, y + 63, 14, false, paid ? FAINT : DIM);
		String chip = "난이도 " + b.level;
		float cw = d.width(chip, 13, true) + 16;
		d.panel(split - 17 - cw, y + 23, cw, 22, 3, part(c, 0x58), part(c, 0x40), 0);
		d.text(chip, split - 9 - cw, y + 39, 13, true, mix(c, 0xFFFFFFFF, 0.35F));
		// 진행 막대. 목표가 작으면 하나하나, 크면 넷으로 나눈 자리에 눈금을 긋는다
		float x0 = x + 19, x1 = split - 84, by = y + 79;
		d.fill(x0, by, x1, by + 7, 0xC02C3842);
		if (n > 0) {
			float end = x0 + (x1 - x0) * n / b.goal;
			d.fill(x0, by, end, by + 7, paid ? 0x8050B8C4 : 0xFF49C3CF);
			d.fill(x0, by, end, by + 2, paid ? 0x3090E8EC : 0xFF8CEFF0);
		}
		int ticks = b.goal <= 6 ? b.goal : 4;
		for (int k = 1; k < ticks; k++) {
			float at = x0 + (x1 - x0) * k / ticks;
			d.fill(at - 0.8F, by - 3, at + 0.8F, by + 10, k * b.goal <= n * ticks ? 0xFFD6F8F8 : 0xFF5C6973);
		}
		float gw = d.right(" / " + b.goal, split - 17, y + 88, 14, false, DIM);
		d.right(comma(n), split - 17 - gw, y + 88, 15, true, done ? GOOD : ink);
		d.fill(split, y + 16, split + 1, y + h - 16, LINE);
		float right = x + w - 17;
		if (paid) {
			d.icon(Hud.icon("done"), split + 64, y + 26, 29, GOOD);
			d.center("받았습니다", split + 78, y + 78, 14, true, DIM);
			return;
		}
		String won = "+" + comma(b.won) + "원";
		float ww = d.width(won, 14, true) + 18;
		d.panel(right - ww, y + 23, ww, 27, 3, 0xA01E4434, 0xA0183628, 0x904DB98A);
		d.text(won, right - ww + 9, y + 42, 14, true, 0xFFA9E6C4);
		String give = (b.mat == null ? "파편" : b.mat.ko) + " " + b.count;
		float iw = d.width(give, 14, true) + 50;
		d.panel(right - iw, y + 58, iw, 27, 3, 0xA0283440, 0xA01E2832, EDGE);
		d.image(Rift.id("textures/gui/shop/" + (b.mat == null ? "shard_s" : b.mat.name().toLowerCase(Locale.ROOT)) + ".png"), right - iw + 4, y + 61, 37, 21, 0xFFFFFFFF);
		d.text(give, right - iw + 42, y + 77, 14, true, TEXT);
	}

	// ---------------------------------------------------------------- 순위

	private static String clock(int ticks) {
		return ticks == 0 ? "기록 없음" : String.format(Locale.ROOT, "%02d:%02d.%02d", ticks / 1200, ticks / 20 % 60, ticks % 20 * 5);
	}

	private void table() {
		Sheet s = ClientState.week;
		head(TABLE, RIGHT, "이번 주 순위", null, "쓰러뜨리고, 살아 나오고, 나르고, 낚은 만큼 점수가 쌓입니다");
		float x = TABLE + 16, w = RIGHT - TABLE - 32;
		d.panel(x, 185, w, 27, 3, 0xA0202C36, 0xA01A242D, EDGE);
		d.text("순위", x + 15, 204, 13, false, DIM);
		d.text("이름", x + 64, 204, 13, false, DIM);
		d.right("최단 탈출", x + 364, 204, 13, false, DIM);
		d.right("점수", x + 481, 204, 13, false, DIM);
		d.right("등급", x + w - 32, 204, 13, false, DIM);
		int pages = Math.max(1, (s.lines().size() + ROWS - 1) / ROWS);
		page = Math.min(page, pages - 1);
		boolean here = s.rank() > page * ROWS && s.rank() <= (page + 1) * ROWS;
		for (int i = 0; i < ROWS; i++) {
			int k = page * ROWS + i;
			float y = 220 + i * 73;
			// 내가 이 쪽에 없으면 마지막 줄에 내 기록을 붙인다
			if (i == ROWS - 1 && s.rank() > 0 && !here) {
				row(new Sheet.Line(minecraft.player.getStringUUID(), s.mine().name(), s.mine().score(), s.mine().best()), s.rank(), x, y, w, true);
			} else if (k < s.lines().size()) {
				row(s.lines().get(k), k + 1, x, y, w, k + 1 == s.rank());
			} else {
				d.panel(x, y, w, 65, 4, 0x50182129, 0x50141C23, 0x28889AA8);
				if (k == 0) {
					d.center("아직 이번 주 기록이 없습니다", x + w / 2, y + 38, 14, false, DIM);
				}
			}
		}
		if (pages > 1) {
			button(x, 679, 28, 29, "prev", "‹", 0, page > 0, () -> page--);
			d.center((page + 1) + " / " + pages, x + 54, 698, 13, false, DIM);
			button(x + 80, 679, 28, 29, "next", "›", 0, page < pages - 1, () -> page++);
		} else {
			d.text("이번 주 참가 " + s.people() + "명", x + 1, 698, 14, false, DIM);
		}
		foot("보상 보기");
	}

	private void foot(String label) {
		button(RIGHT - 16 - 218, 679, 106, 29, "prizes", label, 0, true, () -> {
			prizes = !prizes;
			Sounds.own("tick");
		});
		button(RIGHT - 16 - 104, 679, 104, 29, "refresh", "새로 고침", 0, true, () -> {
			ask(Weekly.REFRESH);
			Sounds.own("tick");
		});
	}

	private void row(Sheet.Line l, int rank, float x, float y, float w, boolean mine) {
		float h = 65;
		d.panel(x, y, w, h, 4, mine ? 0xE0236470 : 0xB0202B35, mine ? 0xE01A4652 : 0xB0182129, mine ? Hud.MP : EDGE);
		if (mine) {
			d.fill(x, y + 3, x + 3.5F, y + h - 3, Hud.MP);
		}
		String no = String.format(Locale.ROOT, "%02d", rank);
		if (rank <= 3) {
			d.image(art("hex_" + new String[] {"gold", "silver", "bronze"}[rank - 1]), x + 12, y + 14, 37, 37, 0xFFFFFFFF);
			d.center(no, x + 30.5F, y + 38.5F, 15, true, 0xFFFFFFFF);
		} else {
			d.center(no, x + 30.5F, y + (mine ? 32 : 39), 16, true, 0xFF74DDE2);
		}
		if (mine && rank > 3) {
			d.center("나", x + 30.5F, y + 51, 12, true, 0xFF74DDE2);
		}
		face(UUID.fromString(l.id()), x + 63, y + 12, 41, 0);
		Tier t = Tier.of(l.score()), up = t.next();
		d.text(l.name(), x + 114, y + 29, 16, true, TEXT);
		d.text(mine ? "상위 " + Math.max(1, Math.round(100F * rank / Math.max(1, ClientState.week.people()))) + "%" + (up == null ? " · 가장 높은 등급" : " · " + up.ko + " 등급까지 " + comma(up.score - l.score()) + "점") : t.ko + " 등급", x + 114, y + 49, 13, false, mine ? 0xFFC8ECEE : DIM);
		d.right(clock(l.best()), x + 364, y + 29 + (mine ? 0 : 9), l.best() == 0 ? 13 : 16, l.best() != 0, l.best() == 0 ? FAINT : TEXT);
		d.right(comma(l.score()) + "점", x + 481, y + 29 + (mine ? 0 : 9), 16, true, TEXT);
		d.image(art("wing_" + t.art), x + w - 75, y + 9, 60, 47, 0xFFFFFFFF);
	}

	private void prizes() {
		head(TABLE, RIGHT, "등급 보상", null, "주가 바뀌면 그때의 등급에 맞춰 바로 들어옵니다");
		float x = TABLE + 16, w = RIGHT - TABLE - 32, y = 185;
		int mine = ClientState.week.mine().score();
		for (Tier t : new Tier[] {Tier.GOLD, Tier.SILVER, Tier.BRONZE}) {
			boolean on = Tier.of(mine) == t;
			d.panel(x, y, w, 96, 4, on ? 0xE0236470 : 0xB0202B35, on ? 0xE01A4652 : 0xB0182129, on ? Hud.MP : EDGE);
			d.image(art("wing_" + t.art), x + 17, y + 15, 84, 66, 0xFFFFFFFF);
			d.text(t.ko + " 등급", x + 122, y + 43, 17, true, TEXT);
			d.text(comma(t.score) + "점부터", x + 122, y + 65, 14, false, DIM);
			d.right("+" + comma(t.won) + "원", x + w - 17, y + 43, 16, true, 0xFFA9E6C4);
			d.right("파편 " + t.shards + " · " + t.mat.ko + " " + t.count, x + w - 17, y + 65, 14, false, DIM);
			y += 104;
		}
		d.text("순위 보상", x + 1, 524, 16, true, TEXT);
		d.text("등급 보상에 더해 드립니다", x + 11 + d.width("순위 보상", 16, true), 524, 13, false, DIM);
		for (int k = 0; k < 3; k++) {
			float bx = x + k * 198, bw = 190;
			d.panel(bx, 540, bw, 108, 4, 0xB0202B35, 0xB0182129, EDGE);
			d.image(art("hex_" + new String[] {"gold", "silver", "bronze"}[k]), bx + bw / 2 - 21, 552, 42, 42, 0xFFFFFFFF);
			d.center("0" + (k + 1), bx + bw / 2, 579, 16, true, 0xFFFFFFFF);
			d.center("+" + comma(Tier.PODIUM[k]) + "원", bx + bw / 2, 628, 16, true, 0xFFA9E6C4);
		}
		foot("순위 보기");
	}
}
