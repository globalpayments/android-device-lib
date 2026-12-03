package com.globalpayments.library.authentication.apigee;

import com.globalpayments.library.terminals.ApigeeConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Existing Apigee certificate API client; no manufacturer endpoint or key transmission.
 */
public final class ApigeeCertificateService {
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final int MAX_BODY = 512 * 1024;
    private final ApigeeOAuthService oauth;
    private final OkHttpClient http;
    private final String issueUrl;
    private final String certService;

    public ApigeeCertificateService(ApigeeConfig config, ApigeeOAuthService oauth) {

        this(config, oauth, new OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS).callTimeout(30, TimeUnit.SECONDS)
                .followRedirects(false).followSslRedirects(false).build());
    }

    ApigeeCertificateService(ApigeeConfig config, ApigeeOAuthService oauth, OkHttpClient http) {

        this (requireConfig(config, oauth, http), oauth, http,
                ApigeeEndpointPolicy.certificateIssueUrl(config.getEnvironment()));
    }

    private ApigeeCertificateService(ApigeeConfig validated, ApigeeOAuthService oauth,
            OkHttpClient http, String issueUrl) {

        this.issueUrl = issueUrl;
        this.certService = validated.getCertService();
        this.oauth = oauth;

        this.http = http.newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build();
    }


    private static ApigeeConfig requireConfig(ApigeeConfig config, ApigeeOAuthService oauth,
            OkHttpClient http) {

        if (config == null || oauth == null || http == null) {
            throw new IllegalArgumentException(
                    "Certificate client dependencies are required"
            );
        }

        config.validate();
        return config;
    }

    /**
     * Submits a Base64-encoded PEM PKCS#10 CSR to Apigee. The private key is generated locally and is never
     * transmitted.
     */
    public IssuedCertificates issue(String csrBase64) throws CertificateApiException {
        if (csrBase64 == null || csrBase64.isEmpty() || csrBase64.length() > 32768) {
            throw new IllegalArgumentException("CSR Base64 is required and must be bounded");
        }
        try {
            String token = oauth.getAccessToken();
            Result result = send(csrBase64, token);

            if (result.unauthorized) {
                oauth.invalidateToken();
                result = send(csrBase64, oauth.getAccessToken());
            }

            if (result.unauthorized) {
                throw new CertificateApiException("Certificate enrollment unauthorized (HTTP 401)");
            }
            return parse(result.body);
        } catch (CertificateApiException e) {
            throw e;
        } catch (Exception e) {
            throw new CertificateApiException("Certificate enrollment failed", e);
        }
    }

    private Result send(String csrBase64, String token) throws CertificateApiException {
        JsonObject payload = new JsonObject();
        payload.addProperty("csr", csrBase64);

        Request request = new Request.Builder().url(issueUrl)
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .header("X-Certificate-Service", certService)
                .post(RequestBody.create(JSON, payload.toString())).build();

        try (Response response = http.newCall(request).execute()) {
            if (response.code() == 401) {
                return new Result(true, null);
            }

            if (!response.isSuccessful()) {
                throw new CertificateApiException("Certificate API returned HTTP " + response.code());
            }

            ResponseBody body = response.body();
            if (body == null || body.contentLength() > MAX_BODY) {
                throw new CertificateApiException("Certificate API response missing or oversized");
            }

            byte[] bytes = body.bytes();
            if (bytes.length > MAX_BODY) {
                throw new CertificateApiException("Certificate API response oversized");
            }
            return new Result(false, new String(bytes, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new CertificateApiException("Certificate API network failure", e);
        }
    }

    /** Parses the certificate issuance response returned by Apigee. */
    static IssuedCertificates parse(String response) throws CertificateApiException {
        if (response == null || response.isEmpty() || response.length() > MAX_BODY) {
            throw new CertificateApiException("Certificate API response missing or oversized");
        }
        try {
            JsonObject root = new JsonParser().parse(response).getAsJsonObject();
            if (root.get("code") == null || root.get("code").getAsInt() != 0) {
                throw new CertificateApiException("Certificate API rejected enrollment");
            }
            JsonObject data = root.getAsJsonObject("data");
            if (data == null) {
                throw new CertificateApiException("Certificate API data missing");
            }
            String certificate = required(data, "certificate");
            String intermediate = required(data,
                    data.has("cots_intermediate") ? "cots_intermediate" : "intermediate");
            String chain = required(data, "puck_full_chain");
            return new IssuedCertificates(certificate, intermediate, chain);
        } catch (CertificateApiException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new CertificateApiException("Invalid certificate API response", e);
        }
    }

    private static String required(JsonObject data, String key) throws CertificateApiException {
        JsonElement element = data.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            throw new CertificateApiException("Certificate response missing " + key);
        }

        String value = element.getAsString();
        if (value.trim().isEmpty() || value.length() > MAX_BODY) {
            throw new CertificateApiException("Certificate response invalid " + key);
        }
        return value;
    }

    /**
     * Encoded values are untrusted until locally decoded and certificate-validated.
     */
    public static final class IssuedCertificates {
        public final String certificateBase64;
        public final String intermediateBase64;
        public final String puckChainBase64;

        /**
         * Rehydrate a locally stored response; contents must be validated before use.
         */
        public static IssuedCertificates of(String certificate, String intermediate, String chain) {
            if (certificate == null || intermediate == null || chain == null) {
                throw new IllegalArgumentException("Certificate fields required");
            }
            return new IssuedCertificates(certificate, intermediate, chain);
        }

        private IssuedCertificates(String certificate, String intermediate, String chain) {
            this.certificateBase64 = certificate;
            this.intermediateBase64 = intermediate;
            this.puckChainBase64 = chain;
        }
    }

    private static final class Result {
        final boolean unauthorized;
        final String body;

        Result(boolean unauthorized, String body) {
            this.unauthorized = unauthorized;
            this.body = body;
        }
    }

    public static final class CertificateApiException extends Exception {
        public CertificateApiException(String message) {
            super(message);
        }

        public CertificateApiException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
