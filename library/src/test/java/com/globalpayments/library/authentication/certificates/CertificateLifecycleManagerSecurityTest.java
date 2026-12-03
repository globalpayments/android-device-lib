package com.globalpayments.library.authentication.certificates;

import org.junit.Test;

import java.math.BigInteger;
import java.security.Principal;
import java.security.PublicKey;
import java.security.cert.CertificateExpiredException;
import java.security.cert.CertificateNotYetValidException;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;
import javax.security.auth.x500.X500Principal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Negative-path regression tests: no Android or network dependencies. */
public final class CertificateLifecycleManagerSecurityTest {
    private static final String IDENTITY = "puck1000_123";
    private static final long NOW = 1_800_000_000_000L;
    private static final long DAY = 86_400_000L;

    private static final class Material implements CertificateLifecycleManager.Material {
        private final X509Certificate certificate;
        private boolean closed;

        private Material(long notBefore, long notAfter) {
            certificate = new Certificate(notBefore, notAfter);
        }

        @Override
        public X509Certificate certificate() {
            if (closed) {
                throw new IllegalStateException("Material has been closed");
            }
            return certificate;
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    private static final class Store implements CertificateLifecycleManager.Store {
        private Material loaded;
        private boolean throwOnSave;
        private int saved;

        @Override
        public CertificateLifecycleManager.Material load(String identity) {
            return loaded;
        }

        @Override
        public void save(String identity, CertificateLifecycleManager.Material material) {
            if (throwOnSave) {
                throw new IllegalStateException("Disk unavailable");
            }
            saved++;
        }
    }

    private static final class Certificate extends X509Certificate {
        private final Date validFrom;
        private final Date validUntil;

        private Certificate(long notBefore, long notAfter) {
            validFrom = new Date(notBefore);
            validUntil = new Date(notAfter);
        }

        @Override
        public void checkValidity() throws CertificateExpiredException, CertificateNotYetValidException {
            checkValidity(new Date());
        }

        @Override
        public void checkValidity(Date date)
                throws CertificateExpiredException, CertificateNotYetValidException {
            if (date.before(validFrom)) {
                throw new CertificateNotYetValidException();
            }
            if (!date.before(validUntil)) {
                throw new CertificateExpiredException();
            }
        }

        @Override
        public Date getNotBefore() {
            return new Date(validFrom.getTime());
        }

        @Override
        public Date getNotAfter() {
            return new Date(validUntil.getTime());
        }

        @Override
        public int getVersion() {
            return 3;
        }

        @Override
        public BigInteger getSerialNumber() {
            return BigInteger.ONE;
        }

        @Override
        public Principal getIssuerDN() {
            return new X500Principal("CN=Test CA");
        }

        @Override
        public Principal getSubjectDN() {
            return new X500Principal("CN=Test Device");
        }

        @Override
        public byte[] getTBSCertificate() {
            return new byte[0];
        }

        @Override
        public byte[] getSignature() {
            return new byte[0];
        }

        @Override
        public String getSigAlgName() {
            return "SHA256withECDSA";
        }

        @Override
        public String getSigAlgOID() {
            return "1.2.840.10045.4.3.2";
        }

        @Override
        public byte[] getSigAlgParams() {
            return new byte[0];
        }

        @Override
        public boolean[] getIssuerUniqueID() {
            return null;
        }

        @Override
        public boolean[] getSubjectUniqueID() {
            return null;
        }

        @Override
        public boolean[] getKeyUsage() {
            return null;
        }

        @Override
        public int getBasicConstraints() {
            return -1;
        }

        @Override
        public byte[] getEncoded() {
            return new byte[0];
        }

        @Override
        public void verify(PublicKey key) {
        }

        @Override
        public void verify(PublicKey key, String provider) {
        }

        @Override
        public String toString() {
            return "FakeCertificate";
        }

        @Override
        public PublicKey getPublicKey() {
            return null;
        }

        @Override
        public boolean hasUnsupportedCriticalExtension() {
            return false;
        }

        @Override
        public java.util.Set<String> getCriticalExtensionOIDs() {
            return null;
        }

        @Override
        public java.util.Set<String> getNonCriticalExtensionOIDs() {
            return null;
        }

        @Override
        public byte[] getExtensionValue(String oid) {
            return null;
        }
    }

    private static CertificateLifecycleManager create(
            Store store, CertificateLifecycleManager.Issuer issuer,
            CertificateLifecycleManager.Validator validator) {
        return new CertificateLifecycleManager(store, issuer, validator, 30, () -> NOW);
    }

    @Test
    public void invalidIdentityFailsBeforeAnyStorageOrNetworkCall() throws Exception {
        Store store = new Store();
        AtomicInteger issued = new AtomicInteger();
        CertificateLifecycleManager manager = create(store, identity -> {
            issued.incrementAndGet();
            return new Material(NOW - DAY, NOW + 90 * DAY);
        }, (identity, material) -> {
        });
        try {
            manager.acquire("../invalid");
            fail("Expected identity validation error");
        } catch (IllegalArgumentException expected) {
            assertEquals(0, issued.get());
            assertEquals(0, store.saved);
        }
    }

    @Test
    public void notYetValidStoredCertificateIsClosedAndReplaced() throws Exception {
        Store store = new Store();
        Material future = new Material(NOW + DAY, NOW + 90 * DAY);
        Material replacement = new Material(NOW - DAY, NOW + 90 * DAY);
        store.loaded = future;
        CertificateLifecycleManager manager = create(store, identity -> replacement,
                (identity, material) -> {
                });
        assertSame(replacement, manager.acquire(IDENTITY));
        assertTrue(future.closed);
        assertFalse(replacement.closed);
        assertEquals(1, store.saved);
    }

    @Test
    public void invalidReplacementNeverGetsPersisted() throws Exception {
        Store store = new Store();
        Material untrusted = new Material(NOW - DAY, NOW + 90 * DAY);
        CertificateLifecycleManager manager = create(store, identity -> untrusted,
                (identity, material) -> {
                    throw new SecurityException("Issuer is not trusted");
                });
        try {
            manager.acquire(IDENTITY);
            fail("Expected failure");
        } catch (CertificateLifecycleManager.LifecycleException expected) {
            assertTrue(untrusted.closed);
            assertEquals(0, store.saved);
        }
    }

    @Test
    public void expiredCertificateCannotBeFallbackWhenEnrollmentIsOffline() throws Exception {
        Store store = new Store();
        Material expired = new Material(NOW - 90 * DAY, NOW - DAY);
        store.loaded = expired;
        CertificateLifecycleManager manager = create(store, identity -> {
            throw new IllegalStateException("Apigee unavailable");
        }, (identity, material) -> {
        });
        try {
            manager.acquire(IDENTITY);
            fail("Expected failure");
        } catch (CertificateLifecycleManager.LifecycleException expected) {
            assertTrue(expired.closed);
            assertEquals(0, store.saved);
        }
    }

    @Test
    public void renewalFailureRevalidatesPreviouslyValidCertificate() throws Exception {
        Store store = new Store();
        Material existing = new Material(NOW - DAY, NOW + 5 * DAY);
        store.loaded = existing;
        AtomicInteger validations = new AtomicInteger();
        CertificateLifecycleManager manager = create(store, identity -> {
            throw new IllegalStateException("Apigee unavailable");
        }, (identity, material) -> {
            validations.incrementAndGet();
        });
        assertSame(existing, manager.acquire(IDENTITY));
        assertEquals(2, validations.get());
        assertFalse(existing.closed);
        assertEquals(0, store.saved);
    }

    @Test
    public void persistenceFailureCannotReplaceExistingCredential() throws Exception {
        Store store = new Store();
        store.throwOnSave = true;
        Material existing = new Material(NOW - DAY, NOW + 2 * DAY);
        Material replacement = new Material(NOW - DAY, NOW + 90 * DAY);
        store.loaded = existing;
        CertificateLifecycleManager manager = create(store, identity -> replacement,
                (identity, material) -> {
                });
        assertSame(existing, manager.acquire(IDENTITY));
        assertTrue(replacement.closed);
        assertFalse(existing.closed);
        assertEquals(0, store.saved);
    }

    @Test
    public void failedFallbackRevalidationClosesBothCredentials() throws Exception {
        Store store = new Store();
        Material existing = new Material(NOW - DAY, NOW + 2 * DAY);
        Material replacement = new Material(NOW - DAY, NOW + 90 * DAY);
        store.loaded = existing;
        AtomicInteger validations = new AtomicInteger();
        CertificateLifecycleManager manager = create(store, identity -> replacement,
                (identity, material) -> {
                    if (material == replacement) {
                        throw new SecurityException("New chain not trusted");
                    }
                    if (validations.incrementAndGet() == 2) {
                        throw new SecurityException("Old certificate revoked");
                    }
                });
        try {
            manager.acquire(IDENTITY);
            fail("Expected failure");
        } catch (CertificateLifecycleManager.LifecycleException expected) {
            assertTrue(existing.closed);
            assertTrue(replacement.closed);
            assertEquals(0, store.saved);
        }
    }
}
