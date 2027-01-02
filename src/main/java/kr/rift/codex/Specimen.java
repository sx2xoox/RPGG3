package kr.rift.codex;

import java.util.Locale;

/** 도감에 실리는 침식체. guard 는 정면에서 막아 내는 피해(%)로, MobRules 의 값과 같다. */
public enum Specimen {
	HOUND(Rank.COMMON, 1, 0, "침식된 도심, 폐역", "없음", "버려진 오토바이 부품으로 몸을 이었다. 한 마리가 짖으면 나머지가 옆으로 돈다."),
	SENTINEL(Rank.COMMON, 2, 0, "강변, 아파트 단지", "가까이 붙기", "진짜 가로등 사이에 섞여 선다. 불빛이 길게 뻗으면 그 줄에서 비켜선다."),
	JELLY(Rank.COMMON, 2, 0, "균열이 열린 거리", "공중에 있을 때", "비상구 등을 삼킨 것처럼 생겼다. 터질 때 둘레를 밀어내니 무리 지어 있으면 하나만 쏴도 된다."),
	CRAWLER(Rank.ELITE, 3, 50, "폐역, 갈마재터널", "몸을 세웠을 때의 배", "끊어진 선로가 다시 이어져 기어 다닌다. 머리는 단단하고 옆구리는 그렇지 않다."),
	DYNAMO(Rank.ELITE, 3, 30, "폐역 기계실, 갈마재터널", "방전한 뒤의 심", "고리가 도는 동안은 총알을 흘린다. 크게 방전하고 나면 잠깐 식는다."),
	BULWARK(Rank.ELITE, 4, 75, "침식된 도심", "등의 핵", "앞은 콘크리트 방벽이다. 돌아서는 데 오래 걸리니 뒤를 잡을 시간은 있다."),
	DOZER(Rank.ELITE, 4, 80, "공사장, 갈마재터널", "뒤쪽 배기관", "곧게만 달린다. 벽 앞에서 비켜서면 혼자 들이받고 멈춘다."),
	COLOSSUS(Rank.BOSS, 6, 0, "침식 거리", "깨진 뒤 드러나는 가슴", "신호가 붉어지면 멈춰 서야 한다. 그때 움직인 사람부터 친다."),
	TITAN(Rank.BOSS, 6, 25, "도시 침식 경보", "가슴의 핵", "세 번째 무리가 지나가면 길 끝에 선다. 발치가 오히려 안전하다."),
	LASTTRAIN(Rank.BOSS, 7, 0, "폐역 깊은 곳", "불을 뿜는 입, 등의 배기구", "운행이 끝난 뒤에도 들어오는 열차. 벽에 박고 나면 비틀거린다."),
	MANAGER(Rank.BOSS, 7, 0, "새마루백화점 4층", "팔을 들 때 보이는 가슴", "마네킹과 진열장으로 몸을 세웠다. 조명이 떨어질 자리는 바닥에 먼저 보인다."),
	WRECK(Rank.BOSS, 8, 0, "항만 부두", "등의 결정, 열린 화로", "부두에 얹힌 화물선이 일어섰다. 경적을 울리면 깨어난다."),
	ARCHON(Rank.BOSS, 10, 40, "하늘 교차로", "열린 가슴의 태양", "도시 한 구역을 통째로 들어 올린 것. 날개를 접으면 곧 내려온다.");

	public enum Rank {
		COMMON("일반"), ELITE("정예"), BOSS("보스");

		public final String ko;

		Rank(String ko) {
			this.ko = ko;
		}
	}

	public final String where, weak, text;
	public final Rank rank;
	public final int danger, guard;

	Specimen(Rank rank, int danger, int guard, String where, String weak, String text) {
		this.rank = rank;
		this.danger = danger;
		this.guard = guard;
		this.where = where;
		this.weak = weak;
		this.text = text;
	}

	/** 몬스터 이름이자 기록의 열쇠. */
	public String mob() {
		return name().toLowerCase(Locale.ROOT);
	}
}
