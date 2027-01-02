package kr.rift.street;

import static kr.rift.world.Roads.DX;
import static kr.rift.world.Roads.DZ;
import static kr.rift.world.Roads.LANE;

import kr.rift.combat.Combat;
import kr.rift.net.Packets;
import kr.rift.world.Roads;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 차로를 따라 달리는 차. 신호를 지키고 앞이 막히면 선다. */
public final class Car extends Puppet {
	private static final EntityDataAccessor<Integer> MODEL = SynchedEntityData.defineId(Car.class, EntityDataSerializers.INT), LAMPS = SynchedEntityData.defineId(Car.class, EntityDataSerializers.INT);
	/** 켜진 등: 제동, 오른쪽, 왼쪽. */
	public static final int BRAKE = 1, RIGHT = 2, LEFT = 4;
	/** 교차로 가운데에서 이만큼 떨어진 데까지가 구간이고, 그 안쪽은 곡선으로 돈다. */
	private static final double MOUTH = 6, BRAKING = 0.016, GAP = 1.3;
	private static final int PATIENCE = 160, DWELL = 90;

	/** 지금 구간: 떠난 교차로와 방향, 그리고 다음에 돌 방향. */
	int i, j, d, next = -1;
	double at, speed;
	/** 교차로 안을 지나는 중이면 0~1, 아니면 -1. */
	double bend = -1;
	private double arc;
	private int stuck, dwell, honk;
	private boolean served;

	/** 그리기용: 굴러간 거리와 꺾인 바퀴. */
	public float rolled, rolledO, steer, steerO;

	public Car(EntityType<Car> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		b.define(MODEL, 0);
		b.define(LAMPS, 0);
	}

	public Model model() {
		return Model.values()[entityData.get(MODEL)];
	}

	void model(Model m) {
		entityData.set(MODEL, m.ordinal());
	}

	public int lamps() {
		return entityData.get(LAMPS);
	}

	@Override
	protected AABB makeBoundingBox(Vec3 p) {
		if (entityData == null) {
			return super.makeBoundingBox(p);
		}
		Model m = model();
		double s = Math.abs(Mth.sin(getYRot() * Mth.DEG_TO_RAD)), c = Math.abs(Mth.cos(getYRot() * Mth.DEG_TO_RAD)), x = m.half * s + m.wide * c, z = m.half * c + m.wide * s;
		return new AABB(p.x - x, p.y, p.z - z, p.x + x, p.y + m.height, p.z + z);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (key == MODEL) {
			setPos(position());
		}
	}

	@Override
	public boolean canBeCollidedWith(Entity other) {
		return !(other instanceof Puppet) && !(other instanceof kr.rift.mob.RiftMob);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			rolledO = rolled;
			steerO = steer;
			double dx = getX() - xo, dz = getZ() - zo;
			rolled += (float) Math.sqrt(dx * dx + dz * dz);
			float turn = Mth.wrapDegrees(getYRot() - yRotO);
			steer += (Math.clamp(turn * 6, -28, 28) - steer) * 0.3F;
		}
	}

	// ---------------------------------------------------------------- 서버

	/** 구간 위의 자리. */
	public static Vec3 lane(int i, int j, int d, double at) {
		int r = (d + 1) % 4;
		return new Vec3(Roads.x(i) + DX[d] * at + DX[r] * LANE, Roads.Y, Roads.z(j) + DZ[d] * at + DZ[r] * LANE);
	}

	void place(int i, int j, int d, double at) {
		this.i = i;
		this.j = j;
		this.d = d;
		this.at = at;
		Vec3 p = lane(i, j, d, at);
		snapTo(p.x, p.y, p.z, d * 90 + 180, 0);
	}

	Vec3 ahead() {
		return Vec3.directionFromRotation(0, getYRot());
	}

	private boolean turning(int way) {
		return next >= 0 && Math.floorMod(next - d, 4) == way;
	}

	/** 한 틱 움직인다. */
	void drive(Street s) {
		int len = Roads.length(d), ni = i + DX[d], nj = j + DZ[d];
		if (next < 0) {
			next = s.choose(this, ni, nj);
		}
		Model m = model();
		long now = level().getGameTime();
		if (Street.alarm || Roads.blocked(i, j, d)) {
			// 차를 세우고 비상등을 켠 채 기다린다
			speed = Math.max(0, speed - BRAKING);
			entityData.set(LAMPS, RIGHT | LEFT);
			move(len, ni, nj);
			return;
		}
		double top = m.cruise, free = s.gap(this);
		if (bend < 0) {
			double left = len - MOUTH - at;
			if (left < 18 && next != d) {
				top = Math.min(top, 0.2 + left * 0.012);
			}
			double line = len - Roads.STOP - m.half - at;
			int light = Roads.light(ni, nj, d, now);
			if (line > -0.5 && (light == 0 || light == 1 && line > speed * speed / (2 * BRAKING) * 0.8) && Roads.junction(ni, nj)) {
				free = Math.min(free, line);
			} else if (turning(3) && line > -0.5 && line < 14 && stuck < PATIENCE && s.oncoming(this, ni, nj)) {
				free = Math.min(free, line);
			}
			int stop = m.bus() && !served ? Roads.stop(i, j, d) : -1;
			if (stop > 0) {
				double to = stop + 2.5 - at;
				if (to < 0.35 && to > -1.5) {
					free = 0;
					if (speed < 0.01 && ++dwell > DWELL) {
						served = true;
						dwell = 0;
					}
				} else if (to > 0) {
					free = Math.min(free, to);
				}
			}
		} else if (next != d) {
			top = 0.2;
		}
		double safe = Math.sqrt(2 * BRAKING * Math.max(0, free));
		double was = speed;
		speed = Math.max(0, Math.min(Math.min(speed + 0.008, top > speed ? top : Math.max(top, speed - BRAKING)), safe));
		stuck = speed < 0.01 ? stuck + 1 : 0;
		if (stuck > 70 && --honk <= 0 && s.blocker instanceof ServerPlayer) {
			honk = 90 + random.nextInt(80);
			Combat.fx(this, Packets.FX_HONK, position(), position(), 0);
		}
		int lamps = speed < was - 0.002 || speed < 0.01 ? BRAKE : 0;
		if (next >= 0 && next != d && (bend >= 0 || len - at < 34)) {
			lamps |= turning(1) ? RIGHT : LEFT;
		}
		entityData.set(LAMPS, lamps);
		move(len, ni, nj);
	}

	/** 오래 막혀 있었는가. 차끼리 서로 비키기를 기다리는 일을 푼다. */
	boolean impatient() {
		return stuck > PATIENCE;
	}

	private void move(int len, int ni, int nj) {
		if (bend < 0) {
			at += speed;
			if (at < len - MOUTH) {
				Vec3 p = lane(i, j, d, at);
				put(p, d * 90 + 180);
				return;
			}
			if (next < 0) {
				return;
			}
			bend = (at - (len - MOUTH)) / (arc = next == d ? 2 * MOUTH : turning(1) ? 7.6 : turning(3) ? 11.6 : 9);
		} else {
			bend += speed / arc;
		}
		// 들어온 차로의 끝과 나갈 차로의 처음을 잇는 이차 곡선
		Vec3 a = lane(i, j, d, len - MOUTH), b = lane(ni, nj, next, MOUTH);
		Vec3 c = next == d ? a.add(b).scale(0.5) : (d + next) % 2 == 0 ? new Vec3(Roads.x(ni), a.y, Roads.z(nj)) : DX[d] != 0 ? new Vec3(b.x, a.y, a.z) : new Vec3(a.x, a.y, b.z);
		double t = Math.min(1, bend), u = 1 - t;
		Vec3 p = a.scale(u * u).add(c.scale(2 * u * t)).add(b.scale(t * t)), v = c.subtract(a).scale(u).add(b.subtract(c).scale(t));
		if (bend >= 1) {
			double over = (bend - 1) * arc;
			i = ni;
			j = nj;
			d = next;
			next = -1;
			bend = -1;
			at = MOUTH + over;
			served = false;
			put(lane(i, j, d, at), d * 90 + 180);
			return;
		}
		put(p, (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90);
	}

	private void put(Vec3 p, float yaw) {
		setYRot(Mth.wrapDegrees(yaw));
		setPos(p);
	}

	static double gap() {
		return GAP;
	}
}
