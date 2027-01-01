package kr.rift.street;

/** 길을 달리는 차. 이름은 tools/assets/traffic.py 가 내보낸 모형과 같다. 길이와 너비는 절반 값이다. */
public enum Model {
	BUS("bus", 4.9, 1.25, 3.2F, 0.4F, 0.44F, 9.1F), BUS_GREEN("bus_g", 4.9, 1.25, 3.2F, 0.4F, 0.44F, 9.1F), TAXI("taxi", 2.3, 0.97, 1.5F, 0.48F, 0.34F, 0),
	DARK("car_0", 2.3, 0.97, 1.5F, 0.44F, 0.34F, 0), WHITE("car_1", 2.3, 0.97, 1.5F, 0.44F, 0.34F, 0), NAVY("car_2", 2.3, 0.97, 1.5F, 0.44F, 0.34F, 0), SILVER("car_3", 2.3, 0.97, 1.5F, 0.44F, 0.34F, 0),
	TRUCK("truck", 2.7, 0.98, 2.1F, 0.4F, 0.35F, 0), TRUCK_BLUE("truck_b", 2.7, 0.98, 2.1F, 0.4F, 0.35F, 0),
	/** 세워 두기만 하는 것들. */
	POLICE("police", 2.3, 0.97, 1.7F, 0, 0.34F, 0), RESCUE("rescue", 2.7, 1.02, 2.8F, 0, 0.35F, 0), SCOOTER("scooter", 1.1, 0.4, 1.5F, 0, 0.25F, 0);

	public final String id;
	public final double half, wide;
	public final float height, cruise, wheel, stop;

	Model(String id, double half, double wide, float height, float cruise, float wheel, float stop) {
		this.id = id;
		this.half = half;
		this.wide = wide;
		this.height = height;
		this.cruise = cruise;
		this.wheel = wheel;
		this.stop = stop;
	}

	boolean bus() {
		return stop > 0;
	}
}
