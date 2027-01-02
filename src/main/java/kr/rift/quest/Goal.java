package kr.rift.quest;

import java.util.List;

/** 의뢰의 한 단계. points 는 살펴볼 자리들이고, 첫 번째가 그 단계의 중심이다. look 은 그 자리에 놓인 물건의 이름이고 없으면 빈 글자. */
public record Goal(Type type, String text, List<Spot> points, int count, List<String> mobs, String look) {
	public Goal(Type type, String text, List<Spot> points, int count, List<String> mobs) {
		this(type, text, points, count, mobs, "");
	}

	public enum Type {
		/** 그곳까지 간다. */
		GO,
		/** 표시된 자리마다 잠시 머문다. */
		SCAN,
		/** 그 근처의 침식체를 쓰러뜨린다. */
		KILL,
		/** 침식 거리를 한 번 정리한다. */
		NEST,
		/** 폐역이나 백화점에 들어갔다가 살아 나온다. look 이 그곳의 이름이다. */
		RUIN,
		/** 한강에서 물고기를 낚는다. */
		FISH,
		/** 배달을 마친다. */
		DELIVER,
		/** 공방에서 물건을 만든다. */
		CRAFT,
		/** 항만의 좌초선을 쓰러뜨린다. */
		WRECK,
		/** 메신저로 알린다. */
		TALK
	}

	public record Spot(double x, double y, double z) {
		public double far(double px, double pz) {
			return Math.hypot(px - x, pz - z);
		}
	}

	public Spot at() {
		return points.isEmpty() ? null : points.getFirst();
	}
}
