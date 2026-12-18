package com.jimmyerc.ftask.user.application;

import com.jimmyerc.ftask.user.domain.exception.UserNotFoundException;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetCurrentUserUseCase {

	private final UserRepository users;
	private final UserProfileAssembler assembler;

	public GetCurrentUserUseCase(UserRepository users, UserProfileAssembler assembler) {
		this.users = users;
		this.assembler = assembler;
	}

	@Transactional(readOnly = true)
	public UserProfile get(UUID userId) {
		return users.findById(userId).map(assembler::toProfile).orElseThrow(UserNotFoundException::new);
	}

}
