package kr.rift.client.hud;

import kr.rift.client.ClientState;
import kr.rift.net.Packets;
import kr.rift.run.Raid;
import kr.rift.world.Alarm;
import kr.rift.world.Places;
import kr.rift.world.Roads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** 도시 침식 경보가 울리는 동안의 표시: 위 가운데의 경보 줄, 오른쪽의 할 일, 사거리 자리. */
final class Siege {
	/** 이 안에 있으면 맞서는 중으로 본다. */
	private static final double NEAR = 84;

	static boolean on() {
		return ClientState.alarm.state() != Alarm.NONE && !ClientState.raid.in();
	}

	static Vec3 site() {
		return new Vec3(Roads.x(ClientState.alarm.i()), Roads.Y, Roads.z(ClientState.alarm.j()));
	}

	static String name() {
		return Places.junction(ClientState.alarm.i(), ClientState.alarm.j()).name();
	}

	static double far(LocalPlayer p) {
		return p.position().subtract(site()).horizontalDistance();
	}

	static void draw(Draw d, LocalPlayer p) {
		Packets.Alarm a = ClientState.alarm;
		// 거인이 나오면 그 자리에 거인의 체력이 뜬다
		if (!on() || a.state() == Alarm.GIANT && far(p) < NEAR) {
			return;
		}
		boolean closed = a.state() == Alarm.CLOSED, blink = a.state() == Alarm.WARN && a.left() <= 200 && p.tickCount % 20 < 8;
		int edge = closed ? Hud.MP : a.state() == Alarm.WARN ? Hud.HEAT : Hud.HP, back = blink ? 0xD84A1E22 : 0xD0141B22;
		String what = closed ? "균열 닫힘" : "도시 침식 경보", value = switch (a.state()) {
			case Alarm.WARN -> Raid.clock(a.left());
			case Alarm.FIGHT -> Math.max(1, a.wave()) + "/" + a.waves();
			case Alarm.GIANT -> "바위거인";
			default -> "";
		};
		float mid = Draw.W / 2F, w = d.width(what, 18, true) + (value.isEmpty() ? 0 : 12 + d.width(value, 20, true)), h = w / 2 + 24, y = 38;
		d.panel(mid - h, y, h * 2, 38, 2, back, back, edge);
		d.fill(mid + h - 10, y - 5, mid + h + 6, y - 3, edge);
		d.fill(mid + h + 4, y - 5, mid + h + 6, y + 9, edge);
		d.text(what, mid - w / 2, y + 26, 18, true, edge);
		if (!value.isEmpty()) {
			d.right(value, mid + w / 2, y + 26, 20, true, Hud.TEXT);
		}
	}

	/** 오른쪽 위의 할 일. 그릴 것이 없으면 false. */
	static boolean objective(Draw d, LocalPlayer p) {
		if (!on()) {
			return false;
		}
		Packets.Alarm a = ClientState.alarm;
		double far = far(p);
		if (far > NEAR) {
			// 멀리 있는 사람의 의뢰는 가리지 않는다
			return false;
		}
		switch (a.state()) {
			case Alarm.WARN -> Alerts.lines(d, far < 24 ? "차도에서 벗어나기" : "균열에 대비하기", name(), Hud.HEAT);
			case Alarm.FIGHT -> Alerts.lines(d, "균열에서 나온 침식체 처치", a.wave() == 0 ? name() : a.down() + " / " + a.size(), Hud.HEAT);
			case Alarm.GIANT -> Alerts.lines(d, "바위거인 쓰러뜨리기", "가슴의 핵이 열릴 때 피해가 커집니다", Hud.HEAT);
			default -> Alerts.lines(d, "균열이 닫혔습니다", name(), Hud.MP);
		}
		return true;
	}

	static void marks(Draw d, Minecraft mc, LocalPlayer p) {
		double far = far(p);
		if (!on() || ClientState.alarm.state() == Alarm.CLOSED || far < 30) {
			return;
		}
		float[] on = Alerts.onScreen(d, mc, site().add(0, 6, 0));
		if (on != null) {
			d.icon(Hud.icon("warn"), on[0] - 12, on[1] - 12, 24, Hud.HP);
			d.text(name(), on[0] + 18, on[1] + 5, 15, true, Hud.HP);
			d.text(Math.round(far) + "m", on[0] + 26 + d.width(name(), 15, true), on[1] + 5, 15, false, Hud.TEXT);
		}
	}

	private Siege() {
	}
}
