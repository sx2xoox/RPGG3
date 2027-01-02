package kr.rift.ride;

import net.minecraft.world.phys.Vec3;

/** 탈것 네 가지. 속도는 틱당 블록(1.0 = 72km/h), 자리는 (오른쪽, 위, 앞). */
public enum Ride {
	BIKE("마력 바이크", 1.55F, 0.05F, 5.2F, 0.55F, 0.75F, 1.15F, 1.1F, 0.95F, 70, 1.5F, 1.1F, new Vec3(0, 1.0, -0.3), new Vec3(0, 1.08, -0.85)),
	SEDAN("마력 세단", 1.75F, 0.038F, 4.0F, 0.68F, 1.9F, 1.4F, 1.1F, 1.55F, 110, 3, 1.1F, new Vec3(-0.45, 0.35, -0.05), new Vec3(0.45, 0.35, -0.05), new Vec3(-0.45, 0.35, -0.95), new Vec3(0.45, 0.35, -0.95)),
	SUV("야전 SUV", 1.35F, 0.034F, 3.8F, 0.6F, 2.0F, 1.95F, 1.35F, 1.4F, 150, 3.5F, 1.1F, new Vec3(-0.45, 0.8, -0.1), new Vec3(0.45, 0.8, -0.1), new Vec3(-0.45, 0.8, -1), new Vec3(0.45, 0.8, -1)),
	JETSKI("마력 제트스키", 1.9F, 0.042F, 4.4F, 0.88F, 1.5F, 1.2F, 0.6F, 1.5F, 80, 2.4F, 1.1F, new Vec3(0, 1.16, -0.4), new Vec3(0, 1.38, -1.12));

	public final String ko;
	/** 최고 속도, 가속, 한 틱에 도는 각도(도), 옆으로 미끄러지는 정도. */
	public final float top, accel, turn, slide;
	/** 충돌 상자의 폭과 높이, 오를 수 있는 턱, 앞뒤 범퍼까지의 거리. */
	public final float width, height, step, reach;
	/** 전속력으로 들이받을 때의 피해. */
	public final float ram;
	/** 3인칭에서 더 물러나는 거리, 그릴 때의 배율. */
	public final float back, scale;
	public final Vec3[] seats;

	Ride(String ko, float top, float accel, float turn, float slide, float width, float height, float step, float reach, float ram, float back, float scale, Vec3... seats) {
		this.ko = ko;
		this.top = top;
		this.accel = accel;
		this.turn = turn;
		this.slide = slide;
		this.width = width;
		this.height = height;
		this.step = step;
		this.reach = reach;
		this.ram = ram;
		this.back = back;
		this.scale = scale;
		this.seats = seats;
	}

	/** 물 위에서만 달리는가. */
	public boolean boat() {
		return this == JETSKI;
	}

	/** 몸이 밖으로 드러나게 걸터앉는가. */
	public boolean open() {
		return this == BIKE || this == JETSKI;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	/** 한 틱 동안의 속도 변화. gas 는 -1~1. */
	public float push(float speed, float gas, boolean brake, boolean boost) {
		return push(speed, gas, brake, boost, 1);
	}

	/** tune: 최고 속도에 곱하는 값. */
	public float push(float speed, float gas, boolean brake, boolean boost, float tune) {
		float most = top * tune * (boost ? 1.35F : 1);
		if (brake) {
			return Math.abs(speed) < 0.02F ? 0 : speed * 0.95F;
		}
		if (gas > 0) {
			// 뒤로 가던 중이면 먼저 멈춘다. 최고 속도에 가까울수록 천천히 붙는다
			return speed < 0 ? Math.min(0, speed + 0.09F) : speed > most ? speed * 0.985F : speed + accel * (boost ? 2 : 1) * (1.04F - speed / most);
		}
		if (gas < 0) {
			return speed > 0 ? Math.max(0, speed - 0.075F) : Math.max(-top * 0.22F, speed - accel * 0.5F);
		}
		return Math.abs(speed) < 0.01F ? 0 : speed * 0.985F;
	}

	/** 이 속도에서 한 틱에 돌 수 있는 각도. 서 있으면 돌지 못하고, 빠를수록 무겁다. */
	public float turn(float speed, boolean brake) {
		float v = Math.abs(speed), k = Math.min(1, v / 0.22F) * (1 - 0.55F * Math.min(1, v / top));
		return turn * k * (brake ? 1.5F : 1) * Math.signum(speed);
	}
}
