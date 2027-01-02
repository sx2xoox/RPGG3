package kr.rift.client.hud;

import kr.rift.client.ClientState;
import kr.rift.world.Hunt;
import kr.rift.world.Places;
import kr.rift.world.Roads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.phys.Vec3;

/** 정예가 나타난 네거리의 표시. 지도와 레이더, 가까이 가면 화면에도 뜬다. */
final class Prey {
	/** 이 안에 들어서야 화면에 자리를 띄운다. 멀리서는 지도로 충분하다. */
	private static final double SEEN = 420;

	static boolean on() {
		return ClientState.hunt.kind() >= 0 && !ClientState.raid.in();
	}

	static Vec3 site() {
		return new Vec3(Roads.x(ClientState.hunt.i()), Roads.Y, Roads.z(ClientState.hunt.j()));
	}

	static String name() {
		return I18n.get("entity.rift." + Hunt.KINDS.get(ClientState.hunt.kind()));
	}

	static String place() {
		return Places.junction(ClientState.hunt.i(), ClientState.hunt.j()).name();
	}

	static void marks(Draw d, Minecraft mc, LocalPlayer p) {
		if (!on()) {
			return;
		}
		double far = p.position().subtract(site()).horizontalDistance();
		float[] at = far < 34 || far > SEEN ? null : Alerts.onScreen(d, mc, site().add(0, 7, 0));
		if (at != null) {
			d.icon(Hud.icon("warn"), at[0] - 11, at[1] - 11, 22, Hud.HEAT);
			d.text(name(), at[0] + 17, at[1] + 5, 15, true, Hud.HEAT);
			d.text(Math.round(far) + "m", at[0] + 25 + d.width(name(), 15, true), at[1] + 5, 15, false, Hud.TEXT);
		}
	}

	private Prey() {
	}
}
