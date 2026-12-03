package com.globalpayments.library.authentication.certificates;

import java.security.cert.X509Certificate;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

/**
 * Manufacturer-independent certificate acquisition and renewal policy. Execute on a worker thread: enrollment and
 * secure storage may block. The caller must close the returned material after terminal initialization.
 */
public final class CertificateLifecycleManager {
    public interface Material extends AutoCloseable {
        X509Certificate certificate();

        @Override
        void close();
    }

    public interface Store {
        Material load(String identity) throws Exception;

        void save(String identity, Material material) throws Exception;
    }

    public interface Issuer {
        Material issue(String identity) throws Exception;
    }

    /**
     * Must verify chain, identity, and private-key ownership on EVERY load and issuance.
     */
    public interface Validator {
        void validate(String identity, Material material) throws Exception;
    }

    public interface Clock {
        long nowMillis();
    }

    private final Store store;
    private final Issuer issuer;
    private final Validator validator;
    private final Clock clock;
    private final int renewalThresholdDays;

    public CertificateLifecycleManager(Store store, Issuer issuer, Validator validator,
            int renewalThresholdDays) {
        this(store, issuer, validator, renewalThresholdDays, System::currentTimeMillis);
    }

    CertificateLifecycleManager(Store store, Issuer issuer, Validator validator,
            int renewalThresholdDays, Clock clock) {
        if (store == null || issuer == null || validator == null || clock == null
                || renewalThresholdDays < 0 || renewalThresholdDays > 3650) {
            throw new IllegalArgumentException("Invalid certificate lifecycle configuration");
        }
        this.store = store;
        this.issuer = issuer;
        this.validator = validator;
        this.clock = clock;
        this.renewalThresholdDays = renewalThresholdDays;
    }

    /**
     * Reuse a validated certificate; renew near expiry. On renewal failure, a still-valid certificate may be reused
     * after revalidation. Invalid or expired material fails closed.
     */
    public synchronized Material acquire(String identity) throws LifecycleException {
        DeviceCertificateKey.validateIdentity(identity);
        Material existing = null;
        boolean existingValid = false;
        Exception loadFailure = null;
        try {
            existing = store.load(identity);
            if (existing != null) {
                validate(identity, existing);
                existingValid = true;

                if (!renewalDue(existing.certificate())) {
                    return existing;
                }
            }
        } catch (Exception failure) {
            loadFailure = failure;
            closeQuietly(existing);
            existing = null;
            existingValid = false;
        }

        Material issued = null;
        try {
            issued = issuer.issue(identity);
            if (issued == null) {
                throw new IllegalStateException("Certificate issuer returned no material");
            }

            validate(identity, issued);
            store.save(identity, issued);
            closeQuietly(existing);
            return issued;
        } catch (Exception failure) {
            closeQuietly(issued);
            if (loadFailure != null) {
                failure.addSuppressed(loadFailure);
            }
            if (existingValid) {
                try {
                    validate(identity, existing);
                    return existing;
                } catch (Exception fallbackFailure) {
                    failure.addSuppressed(fallbackFailure);
                }
            }
            closeQuietly(existing);
            throw new LifecycleException("No valid mutual-authentication certificate available", failure);
        }
    }

    private void validate(String identity, Material material) throws Exception {
        if (material.certificate() == null) {
            throw new IllegalArgumentException("Missing certificate certificate");
        }

        material.certificate().checkValidity(new Date(clock.nowMillis()));
        validator.validate(identity, material);
        material.certificate().checkValidity(new Date(clock.nowMillis()));
    }

    private boolean renewalDue(X509Certificate certificate) {
        Calendar threshold = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        threshold.setTimeInMillis(clock.nowMillis());
        threshold.add(Calendar.DAY_OF_YEAR, renewalThresholdDays);
        return !certificate.getNotAfter().after(threshold.getTime());
    }

    private static void closeQuietly(Material material) {
        if (material != null) {
            try {
                material.close();
            } catch (Exception ignored) {
                // Preserve original enrollment or validation failure.
            }
        }
    }

    public static final class LifecycleException extends Exception {
        public LifecycleException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
