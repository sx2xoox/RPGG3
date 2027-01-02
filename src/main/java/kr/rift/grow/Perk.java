package kr.rift.grow;

import java.util.List;

/** 스킬 서른여섯. 갈래마다 열둘이고, 자리와 이어진 모양은 세 갈래가 같다. */
public enum Perk {
	SHOOTING("사격 훈련", 3, 4, "%", "총 피해가 %s 는다"),
	FENCING("검술", 3, 5, "%", "근접 무기 피해가 %s 는다"),
	AIM("급소 조준", 3, 2, "%", "치명타 확률이 %s 오른다"),
	BARRIER("결계 단련", 3, 8, "%", "결계가 %s 오래 간다"),
	SWIFT("빠른 베기", 2, 12, "%", "근접 무기를 %s 빠르게 휘두른다"),
	PIERCE("빈틈 찌르기", 3, 6, "%", "약점을 맞혔을 때 피해가 %s 는다"),
	HEAT("과열 운용", 3, 5, "%", "과열된 동안 피해가 %s 더 는다"),
	GUARD("막는 감각", 3, 0.1F, "초", "결계로 받아칠 수 있는 시간이 %s 길어진다"),
	GRIP("중력 강화", 3, 8, "%", "중력 글러브 피해가 %s 는다"),
	EXECUTE("마무리", 1, 25, "%", "체력이 25% 아래인 적에게 피해를 %s 더 준다"),
	EMBER("남은 열기", 1, 30, "", "과부하를 방출해도 %s이 남는다"),
	SPARK("되받는 전류", 1, 60, "%", "공격을 받아치면 5m 안의 적이 전격탄 %s의 피해를 입는다"),

	LEGS("가벼운 몸", 3, 2, "%", "걷고 뛰는 속도가 %s 빨라진다"),
	DASHING("질주 연습", 3, 8, "%", "질주의 재사용 대기가 %s 줄어든다"),
	REACH("긴 와이어", 3, 3, "m", "와이어가 %s 멀리 닿는다"),
	DRIVING("운전 숙련", 3, 3, "%", "탈것의 최고 속도가 %s 오른다"),
	SLIDE("미끄러지기", 3, 8, "%", "질주로 가는 거리가 %s 늘어난다"),
	SLIP("흘리기", 3, 0.05F, "초", "질주 중에 공격을 흘리는 시간이 %s 길어진다"),
	REEL("빠른 감기", 3, 12, "%", "와이어의 재사용 대기가 %s 줄어든다"),
	BUMPER("단단한 차체", 3, 15, "%", "탈것으로 들이받는 피해가 %s 는다"),
	COURIER("지름길", 3, 5, "%", "배달 보수를 %s 더 받는다"),
	AGAIN("연속 질주", 1, 1, "", "질주로 공격을 흘리면 질주를 바로 다시 쓸 수 있다"),
	AERIAL("공중 사격", 1, 15, "%", "발이 땅에 닿지 않은 동안 피해가 %s 는다"),
	AMBUSH("급습", 1, 20, "%", "탈것에서 내린 뒤 5초 동안 피해가 %s 는다"),

	BODY("체력 단련", 3, 30, "", "최대 체력이 %s 오른다"),
	FLOW("마나 순환", 3, 6, "%", "마나가 %s 빠르게 찬다"),
	TUNING("드론 정비", 3, 6, "%", "드론 피해가 %s 는다"),
	SCAVENGE("탄약 줍기", 3, 4, "발", "적을 쓰러뜨렸을 때 탄약을 %s 더 얻는다"),
	WELL("마나 저장", 3, 6, "", "최대 마나가 %s 오른다"),
	BREATH("숨 고르기", 3, 4, "", "8초 동안 맞지 않으면 1초마다 체력이 %s 찬다"),
	HANDS("빠른 손", 3, 6, "%", "장전 시간이 %s 줄어든다"),
	POUCH("여유 탄약", 3, 24, "발", "예비 탄약을 %s 더 지닌다"),
	SORTING("골라 담기", 3, 8, "%", "침식체에게서 얻는 파편이 %s 는다"),
	RESERVE("비상 전원", 1, 2, "배", "체력이 30% 아래면 마나가 %s 빠르기로 찬다"),
	MARK("표적 지정", 1, 10, "%", "드론이 맞힌 적은 3초 동안 피해를 %s 더 받는다"),
	TOGETHER("함께 버티기", 1, 10, "%", "파티원이 16m 안에 있으면 받는 피해가 %s 줄어든다");

	public enum Tree {
		FIGHT("전투"), MOVE("이동"), AID("지원");

		public final String ko;

		Tree(String ko) {
			this.ko = ko;
		}

		public List<Perk> perks() {
			return List.of(Perk.values()).subList(ordinal() * 12, ordinal() * 12 + 12);
		}
	}

	private static final int[] TIER = {1, 2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4};
	private static final int[][] FROM = {{}, {0}, {0}, {0}, {1}, {1, 2}, {2}, {3}, {3}, {4, 5}, {2, 6}, {7}};

	public final String ko, unit;
	private final String text;
	public final int max;
	/** 한 단계마다 늘어나는 값. */
	public final float per;

	Perk(String ko, int max, float per, String unit, String text) {
		this.ko = ko;
		this.max = max;
		this.per = per;
		this.unit = unit;
		this.text = text;
	}

	public Tree tree() {
		return Tree.values()[ordinal() / 12];
	}

	/** 갈래 안에서의 자리(0~11). */
	public int seat() {
		return ordinal() % 12;
	}

	public int tier() {
		return TIER[seat()];
	}

	/** 이 가운데 하나라도 익혀야 열린다. 마지막 줄은 하나를 끝까지 익혀야 한다. */
	public List<Perk> parents() {
		return java.util.Arrays.stream(FROM[seat()]).mapToObj(i -> values()[ordinal() - seat() + i]).toList();
	}

	public String value(int rank) {
		float v = per * rank;
		return (v == Math.round(v) ? String.valueOf(Math.round(v)) : String.valueOf(Math.round(v * 100) / 100.0)) + unit;
	}

	public String text(int rank) {
		return text.replace("%s", value(Math.max(1, rank)));
	}
}
