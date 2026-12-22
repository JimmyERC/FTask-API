package com.jimmyerc.ftask.user.infrastructure.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param url       project URL, e.g. {@code https://<ref>.supabase.co} (local: {@code http://127.0.0.1:54321})
 * @param secretKey secret ({@code sb_secret_...}) or legacy service_role key; never exposed to clients
 * @param bucket    public bucket holding the profile pictures
 */
@ConfigurationProperties("ftask.storage.supabase")
public record SupabaseStorageProperties(String url, String secretKey, String bucket) {
}
