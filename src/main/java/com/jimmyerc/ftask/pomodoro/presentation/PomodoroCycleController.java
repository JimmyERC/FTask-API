package com.jimmyerc.ftask.pomodoro.presentation;

import com.jimmyerc.ftask.pomodoro.application.PomodoroCycleUseCase;
import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Pomodoro cycle", description = "Which Pomodoro comes now and which break follows it.")
@RestController
@RequestMapping("/api/v1/pomodoro/cycle")
class PomodoroCycleController {

	private final PomodoroCycleUseCase cycle;

	PomodoroCycleController(PomodoroCycleUseCase cycle) {
		this.cycle = cycle;
	}

	@Operation(summary = "Get the place in the cycle of a Pomodoro that starts now")
	@GetMapping
	PomodoroCycleResponse get(@CurrentUserId UUID userId) {
		return PomodoroCycleResponse.from(cycle.get(userId));
	}

	@Operation(summary = "Count a completed Pomodoro in the cycle, with or without a task")
	@PostMapping("/completed")
	PomodoroCycleResponse complete(@CurrentUserId UUID userId, @Valid @RequestBody CompletedPomodoroRequest request) {
		return PomodoroCycleResponse.from(cycle.complete(userId, request.startedAt(), request.endedAt()));
	}

	@Operation(summary = "Start a new cycle; the sessions and the metrics do not change")
	@PostMapping("/reset")
	PomodoroCycleResponse reset(@CurrentUserId UUID userId) {
		return PomodoroCycleResponse.from(cycle.reset(userId));
	}

}
