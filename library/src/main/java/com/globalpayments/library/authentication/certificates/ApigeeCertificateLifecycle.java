package com.globalpayments.library.authentication.certificates;

import android.content.Context;
import android.util.Base64;

import java.nio.charset.StandardCharsets;

import com.globalpayments.library.authentication.apigee.ApigeeCertificateService;
import com.globalpayments.library.authentication.apigee.ApigeeOAuthService;
import com.globalpayments.library.terminals.ApigeeConfig;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;
import java.util.List;
import javax.security.auth.DestroyFailedException;

/**Validation and encrypted storage. */
public final class ApigeeCertificateLifecycle {
    private static final int MAX_FIELD = 256 * 1024;
    private static final int VERSION = 1;
    private final CertificateLifecycleManager manager;

    /** Enrollment material is issued over authenticated Apigee HTTPS.*/
    public ApigeeCertificateLifecycle(Context context, ApigeeConfig config, String subjectDn,
            String expectedCommonName, String expectedOrganization) {
        if (context == null || config == null || subjectDn == null) {
            throw new IllegalArgumentException("Lifecycle configuration required");
        }
        config.validate();
        AndroidCertificateStore store = new AndroidCertificateStore(context);
        CertificateBundleValidator validator = new CertificateBundleValidator();
        DeviceCertificateKey keyGenerator = new DeviceCertificateKey();
        ApigeeCertificateService api = new ApigeeCertificateService(
                config, new ApigeeOAuthService(config));

        CertificateLifecycleManager.Store persistence = new CertificateLifecycleManager.Store() {
            @Override
            public CertificateLifecycleManager.Material load(String identity) throws Exception {
                try (AndroidCertificateStore.StoredMaterial stored = store.load(identity)) {
                    if (stored == null) {
                        return null;
                    }
                    byte[] encoded = stored.copyBundle();
                    byte[] privateKey = stored.copyPrivateKeyPkcs8();
                    try {
                        return decode(encoded, privateKey, validator,
                                expectedCommonName, expectedOrganization);
                    } finally {
                        Arrays.fill(encoded, (byte) 0);
                        Arrays.fill(privateKey, (byte) 0);
                    }
                }
            }

            @Override
            public void save(String identity, CertificateLifecycleManager.Material material) throws Exception {
                Credential credential = (Credential) material;
                byte[] encoded = encode(credential.issued);
                byte[] privateKey = credential.copyPrivateKey();
                try {
                    store.save(identity, encoded, privateKey);
                } finally {
                    Arrays.fill(encoded, (byte) 0);
                    Arrays.fill(privateKey, (byte) 0);
                }
            }
        };

        CertificateLifecycleManager.Issuer issuer = identity -> {
            DeviceCertificateKey.Enrollment enrollment;
            try {
                enrollment = keyGenerator.createCsr(identity, subjectDn);
            } catch (Exception e) {
                throw new IllegalStateException("MA enrollment failed during CSR generation", e);
            }

            byte[] key = enrollment.copyPkcs8();
            try {
                ApigeeCertificateService.IssuedCertificates issued;
                try {
                    issued = api.issue(enrollment.getCsrBase64());
                } catch (Exception e) {
                    throw new IllegalStateException("MA enrollment failed during Apigee certificate issuance", e);
                }

                byte[] encoded = null;
                try {
                    encoded = encode(issued);
                    return decode(encoded, key, validator,
                            expectedCommonName, expectedOrganization);
                } catch (Exception e) {
                    throw new IllegalStateException("MA enrollment failed during certificate validation", e);
                } finally {
                    if (encoded != null) {
                        Arrays.fill(encoded, (byte) 0);
                    }
                }
            } finally {
                Arrays.fill(key, (byte) 0);
            }
        };

        CertificateLifecycleManager.Validator check = (identity, material) -> {
            Credential credential = (Credential) material;
            credential.revalidate(validator, expectedCommonName, expectedOrganization);
        };
        manager = new CertificateLifecycleManager(persistence, issuer, check,
                config.getRenewalThresholdDays());
    }

    public CertificateLifecycleManager.Material acquire(String identity)
            throws CertificateLifecycleManager.LifecycleException {
        return manager.acquire(identity);
    }

    /** Returns validated PEM strings for terminal initialization. Close immediately after use. */
    public PemMaterial acquirePem(String identity)
            throws CertificateLifecycleManager.LifecycleException {

        try (CertificateLifecycleManager.Material material = acquire(identity)) {
            Credential credential = (Credential)material;
            byte[] pkcs8 = credential.copyPrivateKey();
            try {
                return new PemMaterial(
                        certificatePem(credential.issued.certificateBase64),
                        privateKey(pkcs8),
                        certificatePem(credential.issued.intermediateBase64),
                        chainPem(credential.issued.puckChainBase64));
            } finally {
                Arrays.fill(pkcs8, (byte)0);
            }
        } catch (Exception e) {
            throw new CertificateLifecycleManager.LifecycleException(
                    "Unable to prepare validated certificate material", e);
        }
    }


    private static String certificatePem(String encoded) {
        if (encoded == null || encoded.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Certificate data cannot be empty"
            );
        }

        String normalized = encoded.replaceAll("\\s+", "");

        return "-----BEGIN CERTIFICATE-----\n"
                + wrapBase64(normalized)
                + "-----END CERTIFICATE-----\n";
    }

    private PrivateKey privateKey(byte[] pkcs8) throws NoSuchAlgorithmException, InvalidKeySpecException {
        return KeyFactory.getInstance("EC")
                .generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }

    private static String privateKeyPem(byte[] pkcs8) {
        return "-----BEGIN PRIVATE KEY-----\n"
                + wrapBase64(Base64.encodeToString(pkcs8, Base64.NO_WRAP))
                + "-----END PRIVATE KEY-----\n";
    }

    private static List<String> chainPem(String encoded) {

        String decoded = new String(
                Base64.decode(encoded, Base64.DEFAULT),
                StandardCharsets.UTF_8);
        return PuckCertificateChain.splitValidatedPem(decoded);
    }

    private static String wrapBase64(String base64) {
        StringBuilder wrapped = new StringBuilder(base64.length() + base64.length() / 64 + 1);
        for (int offset = 0; offset < base64.length(); offset += 64) {
            wrapped.append(base64, offset, Math.min(offset + 64, base64.length()));
            wrapped.append('\n');
        }
        return wrapped.toString();
    }

    /** Holds PEM strings only for the lifetime of a Castles initialization call. */
    public static final class PemMaterial implements AutoCloseable {
        private String certificatePem;
        private PrivateKey privateKey;
        private String intermediatePem;
        private List<String> puckChainPem;

        private PemMaterial(String certificatePem, PrivateKey privateKey,
                String intermediatePem, List<String> puckChainPem) {
            this.certificatePem = certificatePem;
            this.privateKey = privateKey;
            this.intermediatePem = intermediatePem;
            this.puckChainPem = puckChainPem;
        }

        private void ensureOpen() {
            if (privateKey == null) {
                throw new IllegalStateException("PEM material already closed");
            }
        }

        public String getCertificatePem() {
            ensureOpen();
            return certificatePem;
        }

        public PrivateKey getPrivateKey() {
            ensureOpen();
            return privateKey;
        }

        public String getIntermediatePem() {
            ensureOpen();
            return intermediatePem;
        }

        public List<String> getPuckChainPem() {
            ensureOpen();
            return puckChainPem;
        }

        @Override
        public void close() {
            certificatePem = null;

            if (privateKey != null) {
                try {
                    privateKey.destroy();
                } catch (DestroyFailedException | RuntimeException ignored) {
                    // Some JCA providers do not support explicit key destruction.
                } finally {
                    privateKey = null;
                }
            }
            intermediatePem = null;
            puckChainPem = null;
        }
    }

    private static Credential decode(byte[] encoded, byte[] pkcs8,
            CertificateBundleValidator validator, String commonName, String organization) throws Exception {

        ApigeeCertificateService.IssuedCertificates issued = decodeIssued(encoded);
        PrivateKey key = KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
        CertificateBundleValidator.ValidatedBundle bundle = validator.validate(
                issued, key, commonName, organization);
        return new Credential(issued, pkcs8.clone(), bundle.certificate);
    }


    private static byte[] encode(ApigeeCertificateService.IssuedCertificates issued) throws Exception {
        // IssuedCertificates has a private constructor; retain the three original encoded fields.
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                DataOutputStream output = new DataOutputStream(bytes)) {
            output.writeInt(VERSION);
            writeField(output, issued.certificateBase64);
            writeField(output, issued.intermediateBase64);
            writeField(output, issued.puckChainBase64);
            output.flush();
            return bytes.toByteArray();
        }
    }

    private static ApigeeCertificateService.IssuedCertificates decodeIssued(byte[] encoded) throws Exception {
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(encoded))) {
            if (input.readInt() != VERSION) {
                throw new java.io.IOException("Unsupported certificate record version");
            }
            String certificate = readField(input);
            String intermediate = readField(input);
            String chain = readField(input);
            if (input.available() != 0) {
                throw new java.io.IOException("Trailing certificate record data");
            }
            return ApigeeCertificateService.IssuedCertificates.of(certificate, intermediate, chain);
        }
    }

    private static void writeField(DataOutputStream output, String value) throws Exception {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length == 0 || bytes.length > MAX_FIELD) {
            throw new java.io.IOException("Invalid certificate field length");
        }
        output.writeInt(bytes.length);
        output.write(bytes);
    }

    private static String readField(DataInputStream input) throws Exception {
        int length = input.readInt();
        if (length <= 0 || length > MAX_FIELD || length > input.available()) {
            throw new java.io.IOException("Invalid certificate field length");
        }
        byte[] bytes = new byte[length];
        input.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** Owns private-key bytes. Call close() immediately after use. */
    private static final class Credential implements CertificateLifecycleManager.Material {
        private final ApigeeCertificateService.IssuedCertificates issued;
        private final X509Certificate certificate;
        private byte[] key;

        private Credential(ApigeeCertificateService.IssuedCertificates issued,
                byte[] key, X509Certificate certificate) {
            this.issued = issued;
            this.key = key;
            this.certificate = certificate;
        }

        @Override
        public X509Certificate certificate() {
            ensureOpen();
            return certificate;
        }

        private byte[] copyPrivateKey() {
            ensureOpen();
            return key.clone();
        }

        private void revalidate(CertificateBundleValidator validator,
                String commonName, String organization) throws Exception {
            ensureOpen();
            PrivateKey privateKey = KeyFactory.getInstance("EC")
                    .generatePrivate(new PKCS8EncodedKeySpec(key));
            validator.validate(issued, privateKey, commonName, organization);
        }

        private void ensureOpen() {
            if (key == null) {
                throw new IllegalStateException("Credential already closed");
            }
        }

        @Override
        public void close() {
            if (key != null) {
                Arrays.fill(key, (byte) 0);
                key = null;
            }
        }
    }
}
