package com.jimmyerc.ftask.auth.application;

import com.jimmyerc.ftask.auth.domain.model.OtpCode;
import com.jimmyerc.ftask.auth.domain.model.OtpPurpose;
import com.jimmyerc.ftask.auth.domain.port.OtpCodeRepository;
import com.jimmyerc.ftask.shared.domain.port.EmailSender;
import com.jimmyerc.ftask.shared.domain.port.EmailSender.EmailMessage;
import com.jimmyerc.ftask.shared.domain.port.PasswordHasher;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Issues, emails and checks one-time codes. Callers own the transaction. */
@Component
public class OtpService {

	private final OtpCodeRepository codes;
	private final PasswordHasher hasher;
	private final EmailSender emailSender;
	private final OtpProperties properties;
	private final Clock clock;
	private final SecureRandom random = new SecureRandom();

	public OtpService(OtpCodeRepository codes, PasswordHasher hasher, EmailSender emailSender,
			OtpProperties properties, Clock clock) {
		this.codes = codes;
		this.hasher = hasher;
		this.emailSender = emailSender;
		this.properties = properties;
		this.clock = clock;
	}

	/** True if a code of that purpose was sent less than {@code resendCooldown} ago. */
	public boolean isInCooldown(UUID userId, OtpPurpose purpose) {
		Instant limit = clock.instant().minus(properties.resendCooldown());
		return codes.findLatest(userId, purpose).filter(code -> code.getCreatedAt().isAfter(limit)).isPresent();
	}

	/** Invalidates the previous codes of that purpose, then emails a new one. */
	public void issueAndSend(UUID userId, String email, String username, OtpPurpose purpose) {
		String code = generateCode();
		codes.invalidateAll(userId, purpose);
		codes.save(OtpCode.issue(userId, purpose, hasher.hash(code), clock.instant(), properties.ttl()));
		emailSender.send(message(email, username, purpose, code));
	}

	/** Consumes the latest code if it matches; a wrong guess counts as an attempt. */
	public boolean verify(UUID userId, OtpPurpose purpose, String rawCode) {
		OtpCode code = codes.findLatest(userId, purpose).orElse(null);
		if (code == null || !code.isUsable(clock.instant(), properties.maxAttempts())) {
			return false;
		}
		boolean matches = rawCode != null && hasher.matches(rawCode.trim(), code.getCodeHash());
		if (matches) {
			code.markUsed();
		} else {
			code.registerFailedAttempt();
		}
		codes.save(code);
		return matches;
	}

	private String generateCode() {
		int bound = (int) Math.pow(10, properties.length());
		return String.format("%0" + properties.length() + "d", random.nextInt(bound));
	}

	private EmailMessage message(String email, String username, OtpPurpose purpose, String code) {
		long minutes = properties.ttl().toMinutes();
		return switch (purpose) {
			case EMAIL_VERIFICATION -> new EmailMessage(email, "FTask: verifica tu correo", """
					Hola, %s:

					Tu código para verificar tu correo en FTask es: %s

					Caduca en %d minutos. Si no creaste una cuenta en FTask, ignora este correo.
					""".formatted(username, code, minutes));
			case LOGIN -> new EmailMessage(email, "FTask: tu código de inicio de sesión", """
					Hola, %s:

					Tu código para iniciar sesión en FTask es: %s

					Caduca en %d minutos. Si no lo pediste tú, ignora este correo; tu cuenta sigue segura.
					""".formatted(username, code, minutes));
		};
	}

}
