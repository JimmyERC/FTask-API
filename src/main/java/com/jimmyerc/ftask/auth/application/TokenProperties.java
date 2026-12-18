package com.jimmyerc.ftask.auth.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ftask.auth.tokens")
public record TokenProperties(Duration accessTokenTtl, Duration refreshTokenTtl) {
}
