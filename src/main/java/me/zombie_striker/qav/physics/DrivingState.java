package me.zombie_striker.qav.physics;

import org.jetbrains.annotations.NotNull;

/**
 * How a vehicle is being driven: the pressed keys, and everything that changes smoothly while it moves.
 * It is not saved, a loaded vehicle is always parked.
 */
public final class DrivingState {
	/** The keys are sent every tick, but a packet can be late */
	private static final int HOLD = 2;

	private int forward, backward, turnRight, turnLeft, handbrake, up, down;
	private double air = 1;

	double steer = 0;
	double travel = Double.NaN;
	double slip = 0;
	double pitch = 0;
	double roll = 0;
	double slope = 0;
	int gear = 1;
	/** 1 to shift up, -1 to shift down */
	int advice = 0;
	double rpm = 0;
	int shiftTicks = 0;
	int driftTicks = 0;
	int boostTicks = 0;
	int impactTicks = 0;
	boolean braking = false;
	boolean grounded = true;
	double lastSpeed = 0;
	long ticks = 0;
	Object stepEntity = null;
	boolean canStep = false;

	public void press(@NotNull Key key) {
		switch (key) {
			case FORWARD: forward = HOLD; break;
			case BACKWARD: backward = HOLD; break;
			case TURN_RIGHT: turnRight = HOLD; break;
			case TURN_LEFT: turnLeft = HOLD; break;
			case HANDBRAKE: handbrake = HOLD; break;
			case UP: up = HOLD; break;
			case DOWN: down = HOLD; break;
		}
	}

	public boolean isPressed(@NotNull Key key) {
		switch (key) {
			case FORWARD: return forward > 0;
			case BACKWARD: return backward > 0;
			case TURN_RIGHT: return turnRight > 0;
			case TURN_LEFT: return turnLeft > 0;
			case UP: return up > 0;
			case DOWN: return down > 0;
			default: return handbrake > 0;
		}
	}

	/**
	 * Must be called at the end of every tick.
	 */
	void release() {
		forward--;
		backward--;
		turnRight--;
		turnLeft--;
		handbrake--;
		up--;
		down--;
	}

	/**
	 * @return the oxygen left in a submarine, from 0 to 1
	 */
	public double getAir() {
		return air;
	}

	public void setAir(double air) {
		this.air = air;
	}

	/**
	 * @return from -1 to 1, positive to the right of the driver
	 */
	public double getSteer() {
		return steer;
	}

	/**
	 * @return the angle in radians between where the vehicle points and where it goes
	 */
	public double getSlip() {
		return slip;
	}

	/**
	 * @return the pitch of the body caused by the acceleration, in radians. Positive when the nose goes down.
	 */
	public double getPitch() {
		return pitch;
	}

	/**
	 * @return the roll of the body in radians, positive to the right
	 */
	public double getRoll() {
		return roll;
	}

	/**
	 * @return the pitch of the ground below the vehicle in radians, positive when the nose is lower
	 */
	public double getSlope() {
		return slope;
	}

	/**
	 * @return which gear the driver should choose with the manual gears: 1 the next one, -1 the previous one, 0 the current one
	 */
	public int getGearAdvice() {
		return advice;
	}

	/**
	 * @return from 1 to 5. With the manual gears also 0 for the neutral and -1 for the reverse
	 */
	public int getGear() {
		return gear;
	}

	/**
	 * @return the speed of the engine, from 0 to 1
	 */
	public double getRpm() {
		return rpm;
	}

	public boolean isDrifting() {
		return driftTicks > 0;
	}

	public int getDriftTicks() {
		return driftTicks;
	}

	public boolean isBoosting() {
		return boostTicks > 0;
	}

	public boolean isBraking() {
		return braking || handbrake > 0;
	}

	public boolean isGrounded() {
		return grounded;
	}

	/**
	 * Gives a short speed boost.
	 */
	public void boost(int ticks) {
		boostTicks = Math.max(boostTicks, ticks);
	}

	public enum Key {
		FORWARD, BACKWARD, TURN_RIGHT, TURN_LEFT, HANDBRAKE,
		/** The ballast tanks of a submarine */
		UP, DOWN
	}
}
