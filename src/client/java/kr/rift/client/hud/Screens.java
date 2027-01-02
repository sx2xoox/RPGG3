package kr.rift.client.hud;

import net.minecraft.client.gui.screens.Screen;

/** 시험에서 전용 화면의 단추를 찾는 창구. */
public final class Screens {
	/** 창 픽셀 좌표. 그런 단추가 없으면 null. */
	public static double[] locate(Screen s, String name) {
		if (s instanceof StartScreen f) {
			return f.locate(name);
		}
		return s instanceof RiftScreen r ? r.locate(name) : null;
	}

	private Screens() {
	}
}
