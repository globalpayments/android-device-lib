package com.globalpayments.library.terminals;

/**
 * Integrator-supplied configuration for PUCK1000 certificate enrollment through Apigee. The SDK must not persist or log
 * the App Key.
 *
 * <p>Construct this configuration before initiating a connection. Do not mutate it while
 * a connection is in progress.</p>
 */
public final class ApigeeConfig {
    public enum Environment {TEST, PRODUCTION}
    private static final String CERT_SERVICE_CASTLES = "castles";
    public static final String CERT_SERVICE_CASTLES_DEV = "castles-dev";

    private String appId;
    private String appKey;
    private String certService = CERT_SERVICE_CASTLES;
    private Environment environment = Environment.TEST;
    private int renewalThresholdDays = 30;

    public ApigeeConfig appId(String value) {
        this.appId = requireNonBlank(value, "appId");
        return this;
    }

    public ApigeeConfig appKey(String value) {
        this.appKey = requireNonBlank(value, "appKey");
        return this;
    }

    /**
     * certService is optional and defaults to "castles".
     * EVT/DVT: Set .certService(ApigeeConfig.CERT_SERVICE_CASTLES_DEV) to
     * use the development certificate service.
     * PVT: Do not specify .certService(). The SDK automatically uses
     * the default "castles" service.
     * @param value
     * @return
     */
    public ApigeeConfig certService(String value) {

        String service = requireNonBlank(value, "certService");
        if (!CERT_SERVICE_CASTLES.equals(service)
                && !CERT_SERVICE_CASTLES_DEV.equals(service)) {
            throw new IllegalArgumentException("certService must be castles or castles-dev");
        }

        this.certService = service;
        return this;
    }

    public ApigeeConfig environment(Environment value) {
        if (value == null) {
            throw new IllegalArgumentException("environment is required");
        }
        this.environment = value;
        return this;
    }

    public ApigeeConfig renewalThresholdDays(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("renewalThresholdDays must be >= 0");
        }
        this.renewalThresholdDays = value;
        return this;
    }

    public String getAppId() {
        return appId;
    }

    public String getAppKey() {
        return appKey;
    }

    public String getCertService() {
        return certService;
    }

    public Environment getEnvironment() {
        return environment;
    }

    public int getRenewalThresholdDays() {
        return renewalThresholdDays;
    }

    public void validate() {
        requireNonBlank(appId, "appId");
        requireNonBlank(appKey, "appKey");
    }

    private static String requireNonBlank(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }
}
