package com.jimmyerc.ftask.pomodoro.presentation;

import com.jimmyerc.ftask.pomodoro.application.RecordSessionUseCase;
import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tasks/{taskId}/sessions")
class PomodoroSessionController {

	private final RecordSessionUseCase sessions;

	PomodoroSessionController(RecordSessionUseCase sessions) {
		this.sessions = sessions;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	RecordedSessionResponse record(@CurrentUserId UUID userId, @PathVariable UUID taskId,
			@Valid @RequestBody SessionRequest request) {
		return RecordedSessionResponse.from(
				sessions.record(userId, taskId, request.startedAt(), request.endedAt(), request.status()));
	}

	@GetMapping
	List<SessionResponse> list(@CurrentUserId UUID userId, @PathVariable UUID taskId) {
		return sessions.list(userId, taskId).stream().map(SessionResponse::from).toList();
	}

}
