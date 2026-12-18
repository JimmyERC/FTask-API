package com.jimmyerc.ftask.user.infrastructure.persistence;

import com.jimmyerc.ftask.user.domain.model.User;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class UserRepositoryAdapter implements UserRepository {

	private final SpringDataUserRepository jpa;

	UserRepositoryAdapter(SpringDataUserRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public Optional<User> findById(UUID id) {
		return jpa.findById(id).map(UserRepositoryAdapter::toDomain);
	}

	@Override
	public Optional<User> findByEmail(String email) {
		return jpa.findByEmail(email).map(UserRepositoryAdapter::toDomain);
	}

	@Override
	public boolean existsByEmail(String email) {
		return jpa.existsByEmail(email);
	}

	@Override
	public User save(User user) {
		return toDomain(jpa.save(toEntity(user)));
	}

	private static UserJpaEntity toEntity(User user) {
		return new UserJpaEntity(user.getId(), user.getEmail(), user.getUsername(), user.getPasswordHash(),
				user.getProfilePicturePath(), user.isEmailVerified(), user.getTimezone().getId(),
				user.getCreatedAt(), user.getUpdatedAt());
	}

	private static User toDomain(UserJpaEntity entity) {
		return User.restore(entity.getId(), entity.getEmail(), entity.getUsername(), entity.getPasswordHash(),
				entity.getProfilePicturePath(), entity.isEmailVerified(), ZoneId.of(entity.getTimezone()),
				entity.getCreatedAt(), entity.getUpdatedAt());
	}

}
