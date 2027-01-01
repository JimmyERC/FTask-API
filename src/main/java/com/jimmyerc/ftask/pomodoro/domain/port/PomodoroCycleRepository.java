package com.jimmyerc.ftask.pomodoro.domain.port;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroCycle;
import java.util.Optional;
import java.util.UUID;

public interface PomodoroCycleRepository {

	Optional<PomodoroCycle> findByUserId(UUID userId);

	/** The cycle of the user, new if there was none, locked until the transaction ends. */
	PomodoroCycle getForUpdate(UUID userId);

	PomodoroCycle save(PomodoroCycle cycle);

}
