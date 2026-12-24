package com.jimmyerc.ftask.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** The real time, unless a test stops it at an instant. */
public class TestClock extends Clock {

	private volatile Instant stoppedAt;

	public void stopAt(Instant instant) {
		stoppedAt = instant;
	}

	public void reset() {
		stoppedAt = null;
	}

	@Override
	public Instant instant() {
		Instant instant = stoppedAt;
		return instant == null ? Instant.now() : instant;
	}

	@Override
	public ZoneId getZone() {
		return ZoneOffset.UTC;
	}

	@Override
	public Clock withZone(ZoneId zone) {
		return Clock.fixed(instant(), zone);
	}

}
