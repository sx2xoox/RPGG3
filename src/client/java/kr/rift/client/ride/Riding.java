package kr.rift.client.ride;

import kr.rift.Rift;
import kr.rift.client.fx.Sounds;
import kr.rift.ride.Ride;
import kr.rift.ride.Vehicle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/** 타고 내릴 때의 시점과 소리. */
public final class Riding {
	/** 타고 있는 사람을 그릴 때 쓰는 값: 기운 정도와 앞뒤 숙임. */
	public record Seat(Ride ride, float lean, float pitch, float steer) {
	}

	public static final RenderStateDataKey<Seat> SEAT = RenderStateDataKey.create(() -> "rift:seat");
	private static CameraType before;
	private static Vehicle on;
	private static final java.util.Map<Integer, Engine> ENGINES = new java.util.HashMap<>();

	public static void tick(Minecraft mc) {
		Vehicle now = mc.player.getVehicle() instanceof Vehicle v ? v : null;
		if (now != on) {
			if (now != null && on == null) {
				before = mc.options.getCameraType();
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
				Sounds.play(now.position(), "ride_on");
			} else if (now == null) {
				if (before != null) {
					mc.options.setCameraType(before);
				}
				before = null;
			}
			on = now;
		}
		Vehicle.brake = Vehicle.driven(mc.player) != null && mc.options.keyJump.isDown() && mc.gui.screen() == null;
		ENGINES.values().removeIf(e -> e.isStopped());
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof Vehicle v) {
				if (v.bump > 0) {
					Sounds.play(v.position(), v.bump > 0.6 ? "crash" : "bump");
					if (v == on && kr.rift.client.ClientState.route.loaded && Vehicle.driven(mc.player) == v) {
						net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new kr.rift.net.Packets.Parcel(kr.rift.parcel.Delivery.HIT, Math.round(v.bump * 100)));
					}
					if (v == on) {
						kr.rift.client.ClientState.hurt = Math.max(kr.rift.client.ClientState.hurt, Math.min(0.5F, v.bump * 0.4F));
					}
					v.bump = 0;
				}
				if (v.isVehicle() && !ENGINES.containsKey(v.getId())) {
					Engine hum = new Engine(v, "engine"), wind = new Engine(v, "engine_wind");
					ENGINES.put(v.getId(), hum);
					mc.getSoundManager().play(hum);
					mc.getSoundManager().play(wind);
				}
			}
		}
	}

	/** 나간 세계의 탈것을 잊는다. */
	public static void clear(Minecraft mc) {
		if (on != null && before != null) {
			mc.options.setCameraType(before);
		}
		on = null;
		before = null;
		ENGINES.clear();
		Vehicle.brake = false;
	}

	/** 속도에 따라 높아지는 엔진과 바람 소리. */
	private static final class Engine extends AbstractTickableSoundInstance {
		private final Vehicle v;
		private final boolean wind;

		Engine(Vehicle v, String name) {
			super(SoundEvent.createVariableRangeEvent(Rift.id(name)), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
			this.v = v;
			wind = name.endsWith("wind");
			looping = true;
			delay = 0;
			volume = 0.01F;
			x = v.getX();
			y = v.getY();
			z = v.getZ();
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}

		@Override
		public void tick() {
			if (v.isRemoved() || !v.isVehicle()) {
				stop();
				return;
			}
			x = v.getX();
			y = v.getY();
			z = v.getZ();
			float f = Math.min(1.4F, Math.abs(v.speed) / v.ride.top), low = v.ride.open() ? v.ride.boat() ? 1 : 1.15F : v.ride == Ride.SEDAN ? 0.85F : 0.65F;
			float loud = wind ? Math.max(0, f - 0.3F) * 0.7F : 0.35F + f * 0.5F;
			volume += (loud - volume) * 0.25F;
			float want = wind ? 0.8F + f * 0.3F : low * (0.7F + f * 0.75F) * (v.boosting() ? 1.15F : 1);
			pitch += (want - pitch) * 0.2F;
		}
	}

	private Riding() {
	}
}
