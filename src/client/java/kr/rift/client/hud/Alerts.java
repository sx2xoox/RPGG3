package kr.rift.client.hud;

import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.client.Keys;
import kr.rift.net.Packets;
import kr.rift.quest.Contact;
import kr.rift.quest.Contracts;
import kr.rift.quest.Goal;
import kr.rift.quest.Job;
import kr.rift.quest.Journal;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** 새 메시지 알림과, 띄워 둔 의뢰의 목표 표시. */
public final class Alerts {
	private static final int SHOW = 150;
	private static final String[] WAYS = {"북", "북동", "동", "남동", "남", "남서", "서", "북서"};
	private static Packets.Ping ping;
	private static int age = SHOW;

	public static void mail(Journal j) {
		ClientState.mail = j;
	}

	public static void ping(Packets.Ping p) {
		// 이어서 오는 메시지는 판을 다시 밀어 넣지 않고 글만 바꾼다
		age = age < SHOW - 14 ? Math.min(age, 6) : 0;
		ping = p;
	}

	public static void tick() {
		age = Math.min(SHOW, age + 1);
	}

	public static void clear() {
		age = SHOW;
	}

	/** 알림이 차지하는 높이. 주운 장비 알림이 그 아래로 비켜난다. */
	static float height() {
		return age < SHOW ? 100 : 0;
	}

	static void draw(Draw d, float partial) {
		if (age >= SHOW || ping == null) {
			return;
		}
		float t = age + partial, a = Math.clamp(Math.min(t / 5, (SHOW - t) / 12), 0, 1), w = 322, x = Draw.W - 40 - w + (1 - Math.min(1, t / 5)) * 30, y = 118, h = 86;
		d.panel(x, y, w, h, 4, alpha(0xD8151D26, a), alpha(0xE0111820, a), alpha(0x5098A8B4, a));
		d.fill(x, y, x + 3.5F, y + h, alpha(Hud.MP, a));
		d.icon(Hud.icon("message"), x + 16, y + 11, 19, alpha(Hud.MP, a));
		d.text("새 메시지", x + 43, y + 27, 15, true, alpha(Hud.TEXT, a));
		d.text(Contact.values()[ping.contact()].ko, x + 51 + d.width("새 메시지", 15, true), y + 27, 15, true, alpha(Hud.MP, a));
		d.text(clip(d, ping.text(), 14, w - 34), x + 17, y + 49, 14, false, alpha(0xFFDCE3E6, a));
		String key = Keys.MESSENGER.getTranslatedKeyMessage().getString().toUpperCase();
		float vw = d.width("보기", 13, false), kw = d.width(key, 12, true) + 12, kx = x + w - 16 - vw - 8 - kw;
		d.panel(kx, y + 59, kw, 18, 3, alpha(0x60202A34, a), alpha(0x60202A34, a), alpha(0xB0A8B4BE, a));
		d.text(key, kx + 6, y + 72, 12, true, alpha(Hud.TEXT, a));
		d.text("보기", kx + kw + 8, y + 73, 13, false, alpha(Hud.DIM, a));
	}

	/** 폭에 맞지 않으면 뒤를 줄인다. */
	static String clip(Draw d, String s, float size, float w) {
		if (d.width(s, size, false) <= w) {
			return s;
		}
		return cut(d, s, size, w);
	}

	/** 뒤에 말줄임표를 붙여 폭에 맞춘다. */
	static String cut(Draw d, String s, float size, float w) {
		int n = s.length();
		while (n > 1 && d.width(s.substring(0, n) + "…", size, false) > w) {
			n--;
		}
		return s.substring(0, n).stripTrailing() + "…";
	}

	/** 띄워 둔 의뢰에서 지금 갈 곳. 없으면 null. */
	static Goal.Spot target(LocalPlayer p) {
		Job job = ClientState.mail.tracked();
		Goal g = job == null ? null : job.goal();
		return g == null || g.points().isEmpty() ? null : g.type() == Goal.Type.SCAN ? g.points().get(Contracts.nearest(g, job.count, p.getX(), p.getZ())) : g.at();
	}

	static String way(LocalPlayer p, Goal.Spot s) {
		double a = Math.toDegrees(Math.atan2(s.x() - p.getX(), p.getZ() - s.z()));
		return Math.round(s.far(p.getX(), p.getZ())) + "m " + WAYS[Math.floorMod(Math.round(a / 45), 8)] + "쪽";
	}

	/** 오른쪽 위 목표 두 줄. 띄워 둔 의뢰가 없으면 false. */
	static boolean objective(Draw d, LocalPlayer p) {
		Job job = ClientState.mail.tracked();
		if (job == null) {
			return false;
		}
		Goal g = job.goal();
		Goal.Spot s = target(p);
		int done = g.type() == Goal.Type.SCAN ? Integer.bitCount(job.count) : job.count;
		String sub = switch (g.type()) {
			case TALK -> Keys.MESSENGER.getTranslatedKeyMessage().getString().toUpperCase() + " 키로 답장";
			case KILL, SCAN -> done + " / " + g.count() + (s.far(p.getX(), p.getZ()) > 24 ? " · " + way(p, s) : "");
			default -> way(p, s);
		};
		lines(d, g.text(), ClientState.mail.tracked.ko + " · " + sub, Hud.HEAT);
		return true;
	}

	static void lines(Draw d, String title, String sub, int color) {
		float right = Draw.W - 40, w = d.right(title, right, 58, 18, true, Hud.TEXT);
		w += d.right("목표", right - w - 12, 58, 18, true, color) + 12;
		d.icon(Hud.icon("objective"), right - w - 22, 46, 14, color);
		d.fill(right - Math.max(w + 22, 250), 68, right, 69, 0x50B8C8D4);
		d.right(sub, right, 88, 14, false, 0xD8DCE3E6);
	}

	/** 갈 곳을 화면 속 그 자리에 표시하고, 살피는 중이면 조준점 아래에 얼마나 됐는지 보인다. */
	static void marks(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer p) {
		Draw d = new Draw(g, mc, true);
		Packets.Raid raid = ClientState.raid;
		if (raid.hold() > 0 || raid.max() == 0 && !raid.what().isEmpty()) {
			hold(d, raid.what(), raid.max() == 0 ? 0 : raid.hold() / (float) raid.max());
		}
		if (raid.in()) {
			Escape.marks(d, mc, p);
			return;
		}
		Job job = ClientState.mail.tracked();
		Goal goal = job == null ? null : job.goal();
		if (goal != null) {
			if (goal.type() == Goal.Type.SCAN) {
				for (int i = 0; i < goal.points().size(); i++) {
					if ((job.count & 1 << i) == 0) {
						mark(d, mc, p, goal.points().get(i));
					}
				}
			} else if (goal.type() == Goal.Type.GO || goal.type() == Goal.Type.NEST || goal.type() == Goal.Type.RUIN || goal.type() == Goal.Type.KILL && goal.at().far(p.getX(), p.getZ()) > 24) {
				mark(d, mc, p, goal.at());
			}
		}
		int hold = ClientState.now.hold();
		if (hold > 0) {
			List<Goal> now = ClientState.mail.jobs.values().stream().map(Job::goal).filter(o -> o != null && o.type() == Goal.Type.SCAN).toList();
			hold(d, now.isEmpty() ? "" : now.getFirst().text(), hold / (float) Contracts.HOLD);
		}
	}

	/** 조준점 아래: 지금 머물러 하는 일과 얼마나 됐는지. */
	private static void hold(Draw d, String what, float f) {
		float cx = Draw.W / 2F, cy = Draw.H / 2F + 62;
		d.center(what, cx, cy - 8, 14, true, Hud.TEXT);
		if (f > 0) {
			d.fill(cx - 70, cy, cx + 70, cy + 4, Hud.TRACK);
			d.fill(cx - 70, cy, cx - 70 + 140 * f, cy + 4, Hud.MP);
		}
	}

	/** 월드의 한 점이 화면 어디에 있는지. 화면 밖이면 null. */
	static float[] onScreen(Draw d, Minecraft mc, Vec3 world) {
		Camera cam = mc.gameRenderer.mainCamera();
		Vec3 at = world.subtract(cam.position());
		// 너무 멀면 깊이 계산이 튀지 않게 같은 방향의 가까운 점으로 바꾼다
		at = at.scale(Math.min(1, 40 / at.length()));
		Vector4f v = cam.getViewRotationProjectionMatrix(new Matrix4f()).transform(new Vector4f((float) at.x, (float) at.y, (float) at.z, 1));
		if (v.w <= 0.05F || Math.abs(v.x) > v.w || Math.abs(v.y) > v.w) {
			return null;
		}
		return new float[] {d.backX((v.x / v.w + 1) / 2 * mc.getWindow().getWidth()), d.backY((1 - v.y / v.w) / 2 * mc.getWindow().getHeight())};
	}

	private static void mark(Draw d, Minecraft mc, LocalPlayer p, Goal.Spot s) {
		double far = s.far(p.getX(), p.getZ());
		if (far < 4) {
			return;
		}
		float[] on = onScreen(d, mc, new Vec3(s.x(), s.y() + Math.min(8, 1.6 + far * 0.03), s.z()));
		if (on == null) {
			return;
		}
		float x = on[0], y = on[1];
		d.icon(Hud.icon("diamond"), x - 7, y - 7, 14, 0xF0F08A3C);
		d.icon(Hud.icon("diamond"), x - 3, y - 3, 6, 0xFF1A1410);
		// 멀리 있는 곳은 조준점 높이에 오므로 거리는 위에 적는다
		d.center(Math.round(far) + "m", x, y - 13, 13, true, Hud.TEXT);
	}

	private static int alpha(int c, float a) {
		return Math.round((c >>> 24) * a) << 24 | c & 0xFFFFFF;
	}

	private Alerts() {
	}
}
