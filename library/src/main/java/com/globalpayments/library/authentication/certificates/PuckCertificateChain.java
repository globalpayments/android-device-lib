package com.globalpayments.library.authentication.certificates;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts a previously validated PEM certificate chain into the individual PEM strings accepted by the Castles
 * Credit.init() certificate-chain argument.
 */
final class PuckCertificateChain {
    private static final int MAX_CERTIFICATES = 16;
    private static final Pattern CERTIFICATE = Pattern.compile(
            "-----BEGIN CERTIFICATE-----\\s*([A-Za-z0-9+/=\\s]+?)\\s*-----END CERTIFICATE-----");

    private PuckCertificateChain() {
    }

    static List<String> splitValidatedPem(String pemChain) {
        if (pemChain == null || pemChain.isEmpty()) {
            throw new IllegalArgumentException("PUCK certificate chain is empty");
        }

        Matcher matcher = CERTIFICATE.matcher(pemChain);
        List<String> certificates = new ArrayList<>();
        int consumed = 0;

        while (matcher.find()) {
            if (!pemChain.substring(consumed, matcher.start()).trim().isEmpty()) {
                throw new IllegalArgumentException("Unexpected content in PUCK certificate chain");
            }
            if (certificates.size() == MAX_CERTIFICATES) {
                throw new IllegalArgumentException("PUCK certificate chain exceeds maximum length");
            }

            String base64 = matcher.group(1).replaceAll("\\s+", "");
            if (!validBase64(base64)) {
                throw new IllegalArgumentException("Invalid Base64 in PUCK certificate chain");
            }
            String certificatePem = matcher.group().trim() + "\n";
            certificates.add(certificatePem);
            consumed = matcher.end();
        }

        if (!pemChain.substring(consumed).trim().isEmpty()) {
            throw new IllegalArgumentException("Unexpected content after PUCK certificate chain");
        }
        if (certificates.isEmpty()) {
            throw new IllegalArgumentException("PUCK certificate chain contains no PEM certificates");
        }
        return Collections.unmodifiableList(certificates);
    }

    private static boolean validBase64(String value) {
        if (value.isEmpty() || value.length() % 4 != 0) {
            return false;
        }
        int paddingStart = value.indexOf('=');
        if (paddingStart >= 0) {
            if (value.length() - paddingStart > 2) {
                return false;
            }
            for (int i = paddingStart; i < value.length(); i++) {
                if (value.charAt(i) != '=') {
                    return false;
                }
            }
        } else {
            paddingStart = value.length();
        }
        for (int i = 0; i < paddingStart; i++) {
            char c = value.charAt(i);
            boolean allowed = (c >= 'A' && c <= 'Z')
                    || (c >= 'a' && c <= 'z')
                    || (c >= '0' && c <= '9')
                    || c == '+' || c == '/';
            if (!allowed) {
                return false;
            }
        }
        return true;
    }
}
