package kr.rift.client.hud;

import kr.rift.client.fx.Rods;
import kr.rift.client.fx.Sounds;
import kr.rift.fish.Angler;
import kr.rift.fish.Fish;
import kr.rift.net.Packets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** 낚시할 때의 화면: 입질 상자, 도구 네 칸, 건진 것. */
public final class FishHud {
	private static final int TEXT = Hud.TEXT, DIM = Hud.DIM, MP = Hud.MP, HEAT = Hud.HEAT, HP = Hud.HP;
	private static final int BACK = 0xC0182430, EDGE = 0xA0A8BAC6;
	private static final float X = 1093, Y = 368, R = 1302, B = 490;
	/** 장력 바늘이 이 위로 가면 줄이 위험하다. */
	private static final float RISK = 78;
	private static Packets.Caught last;
	private static long when;
	private static float needle;
	private static int clicks;

	public static void caught(Packets.Caught c) {
		last = c;
		when = System.currentTimeMillis();
	}

	/** 시험용. */
	public static Packets.Caught last() {
		return last;
	}

	static boolean draw(Draw d, LocalPlayer p, float partial) {
		Packets.Angle a = Rods.mine();
		if (a == null) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		tools(d, a);
		Angler.State st = Angler.State.values()[a.state()];
		String click = Hud.key(mc.options.keyAttack);
		if (st == Angler.State.BITE || st == Angler.State.FIGHT) {
			needle += (a.tension() - needle) * 0.25F;
			box(d, a, st == Angler.State.BITE, mc.options.keyAttack.isDown(), p.tickCount + partial);
			if (st == Angler.State.FIGHT && mc.options.keyAttack.isDown() && p.tickCount / 3 != clicks) {
				clicks = p.tickCount / 3;
				Sounds.own("reel");
			}
			return true;
		}
		needle = 42;
		if (last != null && System.currentTimeMillis() - when < 4500) {
			card(d, (System.currentTimeMillis() - when) / 1000F);
		}
		if (st == Angler.State.IDLE) {
			Hud.crosshair(d);
			if (!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult h) || !mc.level.getBlockState(h.getBlockPos()).is(kr.rift.block.RiftBlocks.get("fish_box"))) {
				hint(d, click, "던지기");
			}
		} else if (st == Angler.State.WAIT) {
			hint(d, click, "거두기");
		}
		return true;
	}

	private static void hint(Draw d, String key, String text) {
		if (kr.rift.client.ClientState.tipLeft <= 0) {
			Hud.hint(d, key, text);
		}
	}

	private static void frame(Draw d) {
		d.panel(X, Y, R - X, B - Y, 2, BACK, BACK, 0x50A8BAC6);
		for (int i = 0; i < 4; i++) {
			float x = i % 2 == 0 ? X - 1 : R + 1, y = i < 2 ? Y - 1 : B + 1, w = i % 2 == 0 ? 11 : -11, h = i < 2 ? 11 : -11;
			d.fill(Math.min(x, x + w), y - 1, Math.max(x, x + w), y + 1, 0xFFDCE8EE);
			d.fill(x - 1, Math.min(y, y + h), x + 1, Math.max(y, y + h), 0xFFDCE8EE);
		}
	}

	private static void box(Draw d, Packets.Angle a, boolean bite, boolean held, float time) {
		frame(d);
		float cx = (X + R) / 2, cy = 503, r = 112, f = bite ? 0 : needle / 100;
		boolean risk = needle > RISK;
		arc(d, cx, cy, r, 0, 1, 11, 0x50A8BAC6);
		arc(d, cx, cy, r, RISK / 100, 1, 11, 0x70E55451);
		if (f > 0.01F) {
			arc(d, cx, cy, r, 0, Math.min(1, f), 11, risk ? HP : TEXT);
		}
		boolean near = !bite && a.far() <= Angler.NET && a.net() > 0;
		// 물고기는 가까워질수록 오른쪽으로 온다. 내달리면 떨린다
		float fx = bite ? cx : cx - 42 + 84 * (1 - a.far() / 100), shake = bite || a.runs() ? Mth.sin(time * 1.7F) * 2 : 0;
		if (!bite) {
			d.fill(cx - 62, 441, cx + 62, 442.5F, 0x60A8BAC6);
			d.fill(cx + 62 - 124 * Angler.NET / 100, 438, cx + 63.5F - 124 * Angler.NET / 100, 445, near ? MP : DIM);
		}
		d.icon(Hud.icon("fish"), fx - 23, 396 + shake, 46, a.runs() ? HEAT : 0xFFD5DEE3);
		if (bite) {
			d.right("입질!", R - 11, 392, 18, true, MP);
			mark(d, 1236, 380);
		} else if (a.runs()) {
			d.right("도망친다!", R - 9, 388, 14, true, HEAT);
		}
		int c = bite || held && !a.runs() ? MP : a.runs() ? HEAT : 0xFF6FA7B2;
		d.panel(X + 10, 449, R - X - 20, 31, 2, c & 0x38FFFFFF, c & 0x38FFFFFF, c);
		String key = near ? "[3]" : a.runs() ? "[놓기]" : "[클릭]", text = bite ? "낚아채기" : near ? "뜰채로 건지기" : a.runs() ? "줄 늦추기" : "감아올리기";
		float kw = d.width(key, 16, true), w = kw + 7 + d.width(text, 16, true);
		d.text(key, cx - w / 2, 470, 16, true, a.runs() && !near ? HEAT : MP);
		d.text(text, cx - w / 2 + kw + 7, 470, 16, true, TEXT);
	}

	/** 손으로 그은 듯 기운 느낌표. */
	private static void mark(Draw d, float x, float y) {
		d.line(x + 5, y, x, y + 21, 5, MP);
		d.line(x - 1.6F, y + 27, x - 2.6F, y + 31.5F, 5, MP);
	}

	private static void arc(Draw d, float cx, float cy, float r, float from, float to, float w, int color) {
		int n = Math.max(1, Math.round((to - from) * 30));
		for (int i = 0; i < n; i++) {
			double a0 = Math.toRadians(-49 + 98 * (from + (to - from) * i / n)), a1 = Math.toRadians(-49 + 98 * (from + (to - from) * (i + 0.86) / n));
			d.line(cx + r * (float) Math.sin(a0), cy - r * (float) Math.cos(a0), cx + r * (float) Math.sin(a1), cy - r * (float) Math.cos(a1), w, color);
		}
	}

	private static void card(Draw d, float age) {
		Fish f = Fish.values()[last.fish()];
		int alpha = Math.round(255 * Math.min(1, (4.5F - age) / 0.4F)) << 24;
		if (alpha == 0) {
			return;
		}
		float old = d.fade;
		d.fade = old * Math.min(1, (4.5F - age) / 0.4F);
		frame(d);
		int c = 0xFF000000 | f.grade.color;
		d.fill(X, Y + 1, X + 3, B - 1, c);
		d.icon(Hud.icon(f.junk() ? "fish_rig" : "fish"), X + 14, Y + 12, 52, c);
		d.text(f.ko, X + 76, Y + 33, 17, true, TEXT);
		d.text(f.junk() ? f.grade.ko : f.grade.ko + " · " + f.length(last.cm()), X + 76, Y + 54, 14, false, DIM);
		d.fill(X + 14, Y + 76, R - 14, Y + 77, 0x50A8BAC6);
		d.text(String.format("+%,d원", last.won()), X + 14, Y + 104, 18, true, TEXT);
		if (last.best()) {
			d.right("새 기록", R - 14, Y + 103, 14, true, MP);
		}
		d.fade = old;
	}

	private static void tools(Draw d, Packets.Angle a) {
		String[] icon = {"fish_rod", "fish_bait", "fish_net", "fish_rig"};
		int[] n = {-1, a.bait(), a.net(), a.rig()};
		boolean[] on = {true, a.baited() > 0, a.state() == Angler.State.FIGHT.ordinal() && a.far() <= Angler.NET && a.net() > 0, a.heavy()};
		float x = 1070;
		for (int i = 0; i < 4; i++) {
			float w = i == 0 ? 77 : 43;
			d.panel(x, 670, w, 43, 2, BACK, BACK, on[i] ? i == 0 ? 0xFFE4ECF0 : MP : EDGE);
			d.icon(Hud.icon(icon[i]), x + w / 2 - 17 - (i == 0 ? 0 : 3), 673, i == 0 ? 37 : 32, n[i] == 0 ? 0x50C3CBD1 : on[i] && i > 0 ? MP : TEXT);
			if (i > 0) {
				d.right("×" + n[i], x + w - 3, 710, 12, true, n[i] == 0 ? DIM : TEXT);
			}
			if (i == 1 && a.baited() > 0) {
				for (int k = 0; k < 3; k++) {
					d.fill(x + 4 + k * 12.3F, 715.5F, x + 14 + k * 12.3F, 717.5F, k < a.baited() ? MP : 0x50A8BAC6);
				}
			}
			d.center(String.valueOf(i + 1), x + w / 2, 733, 14, true, i == 0 ? TEXT : DIM);
			x += w + 8.8F;
		}
	}

	private FishHud() {
	}
}
