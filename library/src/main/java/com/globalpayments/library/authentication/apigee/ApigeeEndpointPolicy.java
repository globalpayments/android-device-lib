package com.globalpayments.library.authentication.apigee;

import com.globalpayments.library.terminals.ApigeeConfig;

/**
 * Apigee OAuth routes. Never accepts an application URL.
 */
final class ApigeeEndpointPolicy {
    private static final String TEST_OAUTH =
            "https://apis-dev.globalpayments.com/globalpay/accesstoken";

    private static final String TEST_CERTIFICATE_ISSUE =
            "https://apis-dev.globalpayments.com/devices/certificates/v1/issue";

    private static final String PRODUCTION_OAUTH =
            "https://na.apis.globalpayments.com/globalpay/accesstoken";

    private static final String PRODUCTION_CERTIFICATE_ISSUE =
            "https://na.apis.globalpayments.com/devices/certificates/v1/issue";

    private ApigeeEndpointPolicy() {
    }

    static String certificateIssueUrl(ApigeeConfig.Environment environment) {
        if (environment == null) {
            throw new IllegalArgumentException("Apigee environment is required");
        }
        switch (environment) {
            case TEST:
                return TEST_CERTIFICATE_ISSUE;
            case PRODUCTION:
                return PRODUCTION_CERTIFICATE_ISSUE;
            default:
                throw new IllegalArgumentException("Unsupported Apigee environment");
        }
    }

    static String oauthUrl(ApigeeConfig.Environment environment) {
        if (environment == null) {
            throw new IllegalArgumentException("Apigee environment is required");
        }
        switch (environment) {
            case TEST:
                return TEST_OAUTH;
            case PRODUCTION:
                return PRODUCTION_OAUTH;
            default:
                throw new IllegalArgumentException("Unsupported Apigee environment");
        }
    }
}
