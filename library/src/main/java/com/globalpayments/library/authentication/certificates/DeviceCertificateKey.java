package com.globalpayments.library.authentication.certificates;

import android.util.Base64;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.pkcs.PKCS10CertificationRequest;
import org.bouncycastle.pkcs.jcajce.JcaPKCS10CertificationRequestBuilder;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;
import java.util.Arrays;

/**
 * Generates an exportable P-256 key for terminal SDKs that require PKCS#8 PEM.
 */
public final class DeviceCertificateKey {
    private static final int PEM_LINE_LENGTH = 64;

    public Enrollment createCsr(String identity, String subjectDn) throws Exception {
        validateIdentity(identity);
        if (subjectDn == null || subjectDn.trim().isEmpty()) {
            throw new IllegalArgumentException("CSR subject required");
        }

        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
        KeyPair pair = generator.generateKeyPair();

        ContentSigner signer = new JcaContentSignerBuilder("SHA256withECDSA")
                .build(pair.getPrivate());
        PKCS10CertificationRequest csr = new JcaPKCS10CertificationRequestBuilder(
                new X500Name(subjectDn), pair.getPublic()).build(signer);

        String csrPem = toPem(csr.getEncoded(),
                "-----BEGIN CERTIFICATE REQUEST-----",
                "-----END CERTIFICATE REQUEST-----");
        String encodedCsrPem = Base64.encodeToString(
                csrPem.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);

        return new Enrollment(encodedCsrPem, pair.getPrivate());
    }

    private static String toPem(byte[] der, String begin, String end) {
        String base64 = Base64.encodeToString(der, Base64.NO_WRAP);
        StringBuilder pem = new StringBuilder(base64.length() + 128);
        pem.append(begin).append('\n');
        for (int offset = 0; offset < base64.length(); offset += PEM_LINE_LENGTH) {
            pem.append(base64, offset, Math.min(offset + PEM_LINE_LENGTH, base64.length()));
            pem.append('\n');
        }
        pem.append(end).append('\n');
        return pem.toString();
    }

    static void validateIdentity(String identity) {
        if (identity == null || !identity.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("Invalid stable certificate identity");
        }
    }

    public static final class Enrollment {
        private final String csrBase64;
        private final PrivateKey privateKey;

        private Enrollment(String csrBase64, PrivateKey privateKey) {
            this.csrBase64 = csrBase64;
            this.privateKey = privateKey;
        }

        public String getCsrBase64() {
            return csrBase64;
        }

        /**
         * Use only for certificate validation, then encrypted storage; never log or persist plaintext.
         */
        public PrivateKey getPrivateKey() {
            return privateKey;
        }

        public byte[] copyPkcs8() {
            byte[] encoded = privateKey.getEncoded();
            if (encoded == null || encoded.length == 0) {
                throw new IllegalStateException("Provider did not export PKCS#8 private key");
            }
            return encoded;
        }
    }
}
