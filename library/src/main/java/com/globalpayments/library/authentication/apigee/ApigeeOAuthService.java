package com.globalpayments.library.authentication.apigee;

import com.globalpayments.library.terminals.ApigeeConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Shared OAuth client for existing Apigee APIs.
 */
public final class ApigeeOAuthService {
    private static final long EXPIRY_SAFETY_SECONDS = 60;
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private final String appId;
    private final String appKey;
    private final String tokenUrl;
    private final OkHttpClient client;
    private final SecureRandom random;
    private String cachedToken;
    private long expiresAtNanos;

    public ApigeeOAuthService(ApigeeConfig config) {
        this(config, new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .callTimeout(30, TimeUnit.SECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .build(), new SecureRandom());
    }

    ApigeeOAuthService(ApigeeConfig config, OkHttpClient client, SecureRandom random) {
        if (config == null || client == null || random == null) {
            throw new IllegalArgumentException("OAuth dependencies are required");
        }
        config.validate();
        this.tokenUrl = ApigeeEndpointPolicy.oauthUrl(config.getEnvironment());
        this.appId = config.getAppId();
        this.appKey = config.getAppKey();
        // Force redirect handling off even for injected clients.
        this.client = client.newBuilder().followRedirects(false).followSslRedirects(false).build();
        this.random = random;
    }

    public synchronized String getAccessToken() throws OAuthException {
        if (cachedToken != null && System.nanoTime() - expiresAtNanos < 0) {
            return cachedToken;
        }

        byte[] nonceBytes = new byte[16];
        random.nextBytes(nonceBytes);
        String nonce = hex(nonceBytes);
        final String secret;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-512");
            secret = hex(digest.digest((nonce + appKey).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new OAuthException("SHA-512 unavailable", e);
        }

        Request request = new Request.Builder()
                .url(tokenUrl)
                .post(new FormBody.Builder()
                        .add("app_id", appId)
                        .add("nonce", nonce)
                        .add("secret", secret)
                        .add("grant_type", "client_credentials")
                        .build())
                .header("Accept", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                // Never expose response bodies: they may contain sensitive data.
                throw new OAuthException("OAuth request rejected (HTTP " + response.code() + ")");
            }
            ResponseBody body = response.body();
            if (body == null) {
                throw new OAuthException("OAuth response body missing");
            }

            final JsonObject json;
            try {
                json = new JsonParser().parse(body.charStream()).getAsJsonObject();
            } catch (RuntimeException e) {
                throw new OAuthException("OAuth response is not valid JSON", e);
            }
            String token = requiredString(json, "token");
            long lifetime = requiredSeconds(json, "expires_in");
            if (lifetime <= EXPIRY_SAFETY_SECONDS) {
                throw new OAuthException("OAuth token lifetime too short");
            }
            long validSeconds = Math.min(lifetime - EXPIRY_SAFETY_SECONDS, 86400L);
            cachedToken = token;
            expiresAtNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(validSeconds);
            return token;
        } catch (IOException e) {
            throw new OAuthException("OAuth network request failed", e);
        }
    }

    public synchronized void invalidateToken() {
        cachedToken = null;
        expiresAtNanos = 0L;
    }

    private static String requiredString(JsonObject json, String key) throws OAuthException {
        try {
            JsonElement element = json.get(key);
            String result = element.getAsString();
            if (result.trim().isEmpty()) {
                throw new IllegalArgumentException("Empty response field");
            }
            return result;
        } catch (RuntimeException e) {
            throw new OAuthException("OAuth response missing or invalid " + key, e);
        }
    }

    private static long requiredSeconds(JsonObject json, String key) throws OAuthException {
        try {
            return Long.parseLong(json.get(key).getAsString());
        } catch (RuntimeException e) {
            throw new OAuthException("OAuth response missing or invalid " + key, e);
        }
    }

    private static String hex(byte[] data) {
        char[] result = new char[data.length * 2];
        for (int i = 0; i < data.length; i++) {
            int value = data[i] & 0xff;
            result[i * 2] = HEX[value >>> 4];
            result[i * 2 + 1] = HEX[value & 15];
        }
        return new String(result);
    }

    public static final class OAuthException extends Exception {
        public OAuthException(String message) {
            super(message);
        }

        public OAuthException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
