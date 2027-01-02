package kr.rift.client.hud;

import com.mojang.blaze3d.platform.InputConstants;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.Keys;
import kr.rift.client.fx.Sounds;
import kr.rift.net.Packets;
import kr.rift.shop.Market;
import kr.rift.quest.Contact;
import kr.rift.quest.Contracts;
import kr.rift.quest.Goal;
import kr.rift.quest.Job;
import kr.rift.quest.Journal;
import kr.rift.quest.Mission;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** 메신저. 왼쪽에 연락처, 가운데에 대화, 오른쪽에 그 사람이 맡긴 의뢰. */
public final class MessengerScreen extends RiftScreen {
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("M월 d일");
	private static final int SAID = 15, ROW = 20;
	private static Contact open;
	/** 거리에서 방금 만난 사람. 다음에 열 때 이 사람부터 보인다. */
	private static Contact met;
	/** 위로 올려 본 만큼. 0 이면 가장 최근 대화. */
	private int back, age;

	public MessengerScreen() {
		super(Component.translatable("key.rift.messenger"));
	}

	private static long last(Job j) {
		return j.log.isEmpty() ? 0 : j.log.getLast().at();
	}

	private static List<Contact> order(Journal m) {
		return m.jobs.keySet().stream().filter(c -> !m.jobs.get(c).log.isEmpty()).sorted(Comparator.comparingLong((Contact c) -> -last(m.jobs.get(c)))).toList();
	}

	@Override
	protected void init() {
		List<Contact> all = order(ClientState.mail);
		if (met != null && all.contains(met)) {
			open = met;
			met = null;
			return;
		}
		// 안 읽은 사람이 있으면 그 사람부터, 없으면 보던 대화
		open = all.stream().filter(c -> ClientState.mail.jobs.get(c).unread > 0).findFirst().orElse(all.contains(open) ? open : all.isEmpty() ? null : all.getFirst());
	}

	@Override
	public void tick() {
		age++;
		Job j = job();
		if (open == null) {
			init();
		} else if (j != null && j.unread > 0 && age % 5 == 0) {
			send(Contracts.READ, 0);
		}
	}

	public static void pick(Contact c) {
		met = c;
	}

	private static Job job() {
		return open == null ? null : ClientState.mail.jobs.get(open);
	}

	private static void send(int op, int index) {
		if (ClientPlayNetworking.canSend(Packets.Note.TYPE)) {
			ClientPlayNetworking.send(new Packets.Note(op, open.ordinal(), index));
		}
	}

	private static String time(long at) {
		var t = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault());
		return t.toLocalDate().equals(LocalDate.now()) ? t.format(CLOCK) : t.format(DAY);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		Journal m = ClientState.mail;
		header("메신저", m.finished == 0 ? "" : "끝낸 의뢰 " + m.finished + "건");
		threads(m);
		Job j = job();
		frame(X2, 888, j == null ? "대화" : open.ko, j == null || open.role.isEmpty() ? null : open.role);
		frame(X3, RIGHT, "의뢰", null);
		if (j == null) {
			d.center("아직 온 연락이 없다", (X2 + 888) / 2, 400, 14, false, DIM);
			return;
		}
		d.text(open == Contact.UNKNOWN ? "저장되지 않은 번호" : "신뢰 " + Job.rank(j.trust) + "단계", X2 + 17, 157, 13, false, DIM);
		talk(j, answers(j));
		contract(m, j);
	}

	private void face(Contact c, float x, float y, float size, boolean on) {
		d.icon(Hud.icon("hex_full"), x, y, size, 0xC0141C24);
		if (c.photo() >= 0) {
			// 사진은 육각형으로 오려져 있다
			d.image(Rift.id("textures/gui/face/" + c.photo() + ".png"), x, y, size, size, 0xFFFFFFFF);
			d.icon(Hud.icon("hex"), x, y, size, on ? Hud.MP : 0xC0A8BAC4);
			return;
		}
		d.icon(Hud.icon("hex"), x, y, size, on ? Hud.MP : c == Contact.UNKNOWN ? 0x70A8B4BE : 0xC0A8BAC4);
		d.center(c.mark, x + size / 2, y + size / 2 + 5, 14, true, c == Contact.UNKNOWN ? DIM : TEXT);
	}

	private void threads(Journal m) {
		frame(X1, 323, "연락", null);
		d.text(m.unread() == 0 ? "모두 읽었다" : "안 읽은 메시지 " + m.unread(), X1 + 17, 157, 13, false, m.unread() == 0 ? DIM : Hud.MP);
		float x = 58, y = 185, w = 249, h = 67;
		for (Contact c : order(m)) {
			Job j = m.jobs.get(c);
			boolean on = c == open, hover = over(x, y, w, h);
			d.panel(x, y, w, h, 4, on ? 0xD0224250 : hover ? 0xB0263440 : 0x90202A34, on ? 0xD01B333F : hover ? 0xB01E2933 : 0x90182028, on ? Hud.MP : 0x5098A8B4);
			if (on) {
				d.fill(x, y + 1, x + 4, y + h - 1, Hud.MP);
			}
			face(c, x + 12, y + 12, 42, on);
			Job.Msg last = j.log.getLast();
			float tw = d.right(time(last.at()), x + w - 11, y + 22, 12, false, DIM);
			d.text(Alerts.clip(d, c.ko, 15, w - 82 - tw), x + 63, y + 23, 15, true, TEXT);
			List<String> two = wrap((last.mine() ? "나: " : "") + last.text(), 158, 12);
			d.text(two.getFirst(), x + 63, y + 41, 12, false, j.unread > 0 ? 0xF0DCE3E6 : DIM);
			if (two.size() > 1) {
				d.text(two.size() > 2 ? Alerts.cut(d, two.get(1), 12, 158) : two.get(1), x + 63, y + 56, 12, false, j.unread > 0 ? 0xF0DCE3E6 : DIM);
			}
			if (j.unread > 0) {
				d.icon(Hud.icon("diamond"), x + w - 22, y + 32, 11, Hud.MP);
			}
			spot(x, y, w, h, "thread." + c.name(), () -> {
				open = c;
				back = 0;
				Sounds.own("tick");
			});
			y += 75;
		}
	}

	/** 답장 줄을 그리고, 대화가 쓸 수 있는 아래 끝을 돌려준다. */
	private float answers(Job j) {
		List<Job.Reply> can = j.replies();
		float x = X2 + 17, w = 508, h = 29, y = 704 - can.size() * 35;
		if (can.isEmpty()) {
			return 704;
		}
		d.fill(x, y - 13, x + w, y - 12, LINE);
		float bottom = y - 20;
		for (int i = 0; i < can.size(); i++) {
			int n = i;
			boolean hover = over(x, y, w, h);
			d.panel(x, y, w, h, 4, hover ? 0xD0224250 : 0x90202A34, hover ? 0xD01B333F : 0x90182028, hover ? Hud.MP : 0x6098A8B4);
			d.text(String.valueOf(i + 1), x + 13, y + 20, 14, true, hover ? Hud.MP : DIM);
			d.text(can.get(i).text(), x + 38, y + 20, 14, false, TEXT);
			spot(x, y, w, h, "reply." + i, () -> answer(n));
			y += 35;
		}
		return bottom;
	}

	private void answer(int i) {
		if (job() != null && i < job().replies().size()) {
			send(Contracts.REPLY, i);
			back = 0;
			Sounds.own("send");
		}
	}

	private void talk(Job j, float bottom) {
		float left = X2 + 17, right = 871, y = bottom;
		if (!j.coming.isEmpty() && back == 0) {
			// 상대가 쓰는 중: 점 세 개가 차례로 밝아진다
			y -= 26;
			d.panel(left, y, 52, 24, 5, 0xA0303A44, 0xA0283139, 0);
			for (int i = 0; i < 3; i++) {
				d.icon(Hud.icon("dot"), left + 11 + i * 11, y + 8, 8, age / 5 % 3 == i ? TEXT : 0x70C3CBD1);
			}
			y -= 8;
		}
		for (int i = j.log.size() - 1 - back; i >= 0; i--) {
			Job.Msg m = j.log.get(i);
			boolean map = m.map() && !j.place.name().isEmpty() && mapFits(j, i);
			boolean head = !m.mine() && (i == 0 || j.log.get(i - 1).mine());
			List<String> rows = wrap(m.text(), map ? 236 : 360, SAID);
			float tw = 0;
			for (String r : rows) {
				tw = Math.max(tw, d.width(r, SAID, false));
			}
			float w = tw + 24 + (map ? 168 : 0), h = Math.max(rows.size() * ROW + 14 + (head ? 20 : 0), map ? 108 : 0);
			y -= h;
			if (y < 180) {
				d.center("↑", (left + right) / 2, 186, 13, false, FAINT);
				break;
			}
			float x = m.mine() ? right - w : left;
			d.panel(x, y, w, h, 5, m.mine() ? 0xD0235460 : 0xB0303A44, m.mine() ? 0xD01D4650 : 0xB0283139, 0);
			float ty = y + 22;
			if (head) {
				d.text(open.ko, x + 12, y + 20, 13, true, 0xE0A8BAC4);
				ty += 20;
			}
			for (int k = 0; k < rows.size(); k++) {
				d.text(rows.get(k), x + 12, ty + k * ROW, SAID, false, TEXT);
			}
			if (map) {
				MiniMap.draw(d, x + w - 160, y + 10, 150, 88, j.place.x(), j.place.z(), 1);
			}
			String t = time(m.at());
			if (m.mine()) {
				d.right(t, x - 8, y + h - 6, 12, false, DIM);
			} else {
				d.text(t, x + w + 8, y + h - 6, 12, false, DIM);
			}
			y -= i > 0 && j.log.get(i - 1).mine() == m.mine() ? 6 : 13;
		}
	}

	/** 약도는 지금 이야기 중인 의뢰의 메시지에만 붙인다. 지난 의뢰의 장소는 남아 있지 않다. */
	private static boolean mapFits(Job j, int i) {
		for (int k = i + 1; k < j.log.size(); k++) {
			if (j.log.get(k).map()) {
				return false;
			}
		}
		return j.phase != Job.NONE;
	}

	private void contract(Journal all, Job j) {
		float x = 928, right = 1285;
		Mission m = j.mission();
		if (m == null || j.log.isEmpty()) {
			d.text("맡은 일이 없다", x, 157, 13, false, DIM);
			d.center(open == Contact.UNKNOWN ? "다시 연락이 올지는 모른다" : "새 부탁이 생기면 여기로 온다", (x + right) / 2, 400, 14, false, DIM);
			return;
		}
		boolean active = j.phase == Job.ACTIVE, tracked = all.tracked == open;
		int band = active ? GOLD : Hud.MP;
		d.text(active ? tracked ? "화면에 띄워 둔 의뢰" : "맡은 의뢰" : "아직 답하지 않은 부탁", x, 157, 13, false, DIM);
		d.fill(X3 + 1, 185, RIGHT - 1, 240, active ? 0x66886020 : 0x5524606A);
		d.fill(X3 + 1, 185, X3 + 4.5F, 240, band);
		d.text(active ? "진행 중" : "새 의뢰", x, 206, 13, true, band);
		d.text(Alerts.clip(d, m.title(), 18, right - x), x, 229, 18, true, TEXT);

		List<Goal> goals = m.goals();
		d.text("할 일", x, 271, 15, true, TEXT);
		d.text((active ? j.step : 0) + " / " + goals.size(), x + 12 + d.width("할 일", 15, true), 271, 15, false, DIM);
		d.fill(x, 280, right, 281, LINE);
		float y = 304;
		for (int i = 0; i < goals.size(); i++) {
			Goal goal = goals.get(i);
			boolean done = active && i < j.step, now = active && i == j.step;
			d.icon(Hud.icon(done ? "done" : "todo"), x, y - 13, 18, done ? Hud.MP : now ? GOLD : 0x90A8B4BE);
			d.text(goal.text(), x + 28, y, 15, now, done ? FAINT : now ? TEXT : DIM);
			if (done) {
				d.fill(x + 27, y - 5.5F, x + 30 + d.width(goal.text(), 15, false), y - 4.5F, FAINT);
			}
			if (goal.count() > 1) {
				int n = done ? goal.count() : !now ? 0 : goal.type() == Goal.Type.SCAN ? Integer.bitCount(j.count) : j.count;
				d.right(n + " / " + goal.count(), right, y, 14, now, done ? FAINT : now ? TEXT : DIM);
			}
			y += 28;
		}

		d.text("보상", x, 435, 15, true, TEXT);
		d.fill(x, 444, right, 445, LINE);
		String[][] cards = {{"won", String.format("%,d원", Market.fee(m.pay(ClientState.kit.stage, j.trust)))}, {"shard", "파편 " + m.pay(ClientState.kit.stage, j.trust)}, {"crate", m.crate().ko + " 장비"}, {"trust", "신뢰 +1"}};
		int[] tints = {0xFFDDE4E8, 0xFFB8E4F0, 0xFF000000 | m.crate().color, Hud.MP};
		for (int i = 0; i < 4; i++) {
			float cx = x + i * 90.5F, w = 85;
			d.panel(cx, 455, w, 66, 4, 0x90202A34, 0x90182028, 0x5098A8B4);
			d.icon(Hud.icon(cards[i][0]), cx + w / 2 - 14, 462, 28, tints[i]);
			d.center(cards[i][1], cx + w / 2, 511, 12, true, TEXT);
		}

		Goal.Spot at = m.at();
		d.text(m.where(), x, 550, 15, true, TEXT);
		if (minecraft.player != null) {
			d.right(Alerts.way(minecraft.player, at), right, 550, 14, false, DIM);
		}
		MiniMap.draw(d, x, 561, right - x, 98, at.x(), at.z(), 1);
		d.fill(x, 667, right, 668, LINE);
		if (active) {
			button(x, 679, right - x, 28, "track", tracked ? "화면에서 내리기" : "화면에 띄우기", tracked ? 0 : 1, true, () -> {
				send(Contracts.TRACK, 0);
				Sounds.own("tick");
			});
		} else {
			boolean can = !j.replies().isEmpty();
			button(x, 679, right - x, 28, "take", "의뢰 받기", 1, can, () -> answer(0));
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s == null || !e.isLeftMouse()) {
			return super.mouseClicked(e, twice);
		}
		s.act().run();
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		Job j = job();
		if (j != null) {
			back = Math.clamp(back + (int) Math.signum(dy), 0, Math.max(0, j.log.size() - 3));
		}
		return true;
	}

	/** 숫자 키로도 답할 수 있다. */
	@Override
	public boolean keyPressed(KeyEvent e) {
		if (Keys.MESSENGER.matches(e)) {
			onClose();
			return true;
		}
		int n = e.key() - InputConstants.KEY_1;
		if (n >= 0 && n < 3) {
			answer(n);
			return true;
		}
		return super.keyPressed(e);
	}
}
