package com.jimmyerc.ftask.auth.infrastructure.security;

import com.jimmyerc.ftask.auth.application.TokenProperties;
import com.jimmyerc.ftask.auth.domain.port.AccessTokenIssuer;
import com.jimmyerc.ftask.shared.infrastructure.security.JwtProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
class JwtAccessTokenIssuer implements AccessTokenIssuer {

	private final JwtEncoder encoder;
	private final JwtProperties jwtProperties;
	private final TokenProperties tokenProperties;
	private final Clock clock;

	JwtAccessTokenIssuer(JwtEncoder encoder, JwtProperties jwtProperties, TokenProperties tokenProperties,
			Clock clock) {
		this.encoder = encoder;
		this.jwtProperties = jwtProperties;
		this.tokenProperties = tokenProperties;
		this.clock = clock;
	}

	@Override
	public AccessToken issue(UUID userId, String email) {
		Instant now = clock.instant();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(jwtProperties.issuer())
				.subject(userId.toString())
				.claim("email", email)
				.issuedAt(now)
				.expiresAt(now.plus(tokenProperties.accessTokenTtl()))
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new AccessToken(token, tokenProperties.accessTokenTtl());
	}

}
