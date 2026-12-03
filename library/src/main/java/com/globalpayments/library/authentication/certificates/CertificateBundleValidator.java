package com.globalpayments.library.authentication.certificates;

import android.util.Base64;

import com.globalpayments.library.authentication.apigee.ApigeeCertificateService.IssuedCertificates;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Validates the contents of a certificate enrollment response obtained from authenticated Apigee HTTPS, including the
 * COTS key binding and certificate-chain signatures.
 */
public final class CertificateBundleValidator {
    private static final int MAX_CERTIFICATE_BYTES = 16 * 1024;

    public ValidatedBundle validate(IssuedCertificates issued, PrivateKey privateKey,
            String expectedCommonName, String expectedOrganization) throws Exception {
        if (issued == null || privateKey == null) {
            throw new IllegalArgumentException("Certificate enrollment material is required");
        }

        X509Certificate certificate = decodeCertificate(issued.certificateBase64);
        X509Certificate intermediate = decodeCertificate(issued.intermediateBase64);
        certificate.checkValidity();
        intermediate.checkValidity();

        if (expectedCommonName != null && !hasSubjectRdn(certificate, "CN", expectedCommonName)) {
            throw new CertificateException("COTS certificate common name mismatch");
        }
        if (expectedOrganization != null && !hasSubjectRdn(certificate, "O", expectedOrganization)) {
            throw new CertificateException("COTS certificate organization mismatch");
        }

        verifyPrivateKeyMatches(certificate, privateKey);
        verifyIssuerSignature(certificate, intermediate);

        byte[] puckBytes = Base64.decode(issued.puckChainBase64, Base64.DEFAULT);
        if (puckBytes.length == 0 || puckBytes.length > 256 * 1024) {
            throw new CertificateException("Invalid PUCK chain size");
        }

        String puckPem = new String(puckBytes, StandardCharsets.US_ASCII);
        List<String> chainPem = PuckCertificateChain.splitValidatedPem(puckPem);
        List<X509Certificate> puckChain = new ArrayList<>(chainPem.size());
        for (String pem : chainPem) {
            String base64 = pem.replace("-----BEGIN CERTIFICATE-----", "")
                    .replace("-----END CERTIFICATE-----", "").replaceAll("\\s+", "");
            X509Certificate cert = decodeCertificate(base64);
            cert.checkValidity();
            puckChain.add(cert);
        }

        for (int index = 0; index + 1 < puckChain.size(); index++) {
            verifyIssuerSignature(puckChain.get(index), puckChain.get(index + 1));
        }

        return new ValidatedBundle(certificate, intermediate, puckChain);
    }

    private static void verifyPrivateKeyMatches(X509Certificate certificate, PrivateKey privateKey)
            throws Exception {
        byte[] challenge = new byte[32];
        new SecureRandom().nextBytes(challenge);
        Signature signature = Signature.getInstance("SHA256withECDSA");
        signature.initSign(privateKey);
        signature.update(challenge);
        byte[] proof = signature.sign();
        signature.initVerify(certificate.getPublicKey());
        signature.update(challenge);
        if (!signature.verify(proof)) {
            throw new CertificateException("COTS certificate does not match its private key");
        }
    }

    private static void verifyIssuerSignature(X509Certificate subject, X509Certificate issuer)
            throws Exception {
        if (!subject.getIssuerX500Principal().equals(issuer.getSubjectX500Principal())) {
            throw new CertificateException("Certificate issuer does not match next chain member");
        }
        if (issuer.getBasicConstraints() < 0) {
            throw new CertificateException("Certificate issuer is not a CA");
        }
        boolean[] usage = issuer.getKeyUsage();
        if (usage != null && (usage.length <= 5 || !usage[5])) {
            throw new CertificateException("Certificate issuer is not permitted to sign certificates");
        }
        subject.verify(issuer.getPublicKey());
    }

    private static X509Certificate decodeCertificate(String base64) throws Exception {
        if (base64 == null || base64.trim().isEmpty()) {
            throw new CertificateException("Certificate is missing");
        }
        byte[] der = Base64.decode(base64.replaceAll("\\s+", ""), Base64.DEFAULT);
        if (der.length == 0 || der.length > MAX_CERTIFICATE_BYTES) {
            throw new CertificateException("Certificate size is invalid");
        }
        try (ByteArrayInputStream input = new ByteArrayInputStream(der)) {
            X509Certificate certificate = (X509Certificate)CertificateFactory.getInstance("X.509")
                    .generateCertificate(input);
            if (input.available() != 0) {
                throw new CertificateException("Unexpected trailing certificate data");
            }
            return certificate;
        }
    }

    private static boolean hasSubjectRdn(X509Certificate certificate, String attribute,
            String expected) {
        org.bouncycastle.asn1.x500.X500Name subject = org.bouncycastle.asn1.x500.X500Name
                .getInstance(certificate.getSubjectX500Principal().getEncoded());
        org.bouncycastle.asn1.ASN1ObjectIdentifier type = "CN".equals(attribute)
                ? org.bouncycastle.asn1.x500.style.BCStyle.CN
                : org.bouncycastle.asn1.x500.style.BCStyle.O;
        for (org.bouncycastle.asn1.x500.RDN rdn : subject.getRDNs(type)) {
            if (!rdn.isMultiValued() && expected.equals(rdn.getFirst().getValue().toString())) {
                return true;
            }
        }
        return false;
    }

    public static final class ValidatedBundle {
        public final X509Certificate certificate;
        public final X509Certificate intermediate;
        public final List<X509Certificate> puckChain;

        private ValidatedBundle(X509Certificate certificate, X509Certificate intermediate,
                List<X509Certificate> puckChain) {
            this.certificate = certificate;
            this.intermediate = intermediate;
            this.puckChain = Collections.unmodifiableList(new ArrayList<>(puckChain));
        }
    }
}
