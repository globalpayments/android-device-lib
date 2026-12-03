package com.globalpayments.library.authentication.certificates;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Guards Castles certificate chain formatting against malformed inputs. */
public final class PuckCertificateChainSecurityTest {
    private static final String FIRST = "-----BEGIN CERTIFICATE-----\nAQID\n-----END CERTIFICATE-----\n";
    private static final String SECOND = "-----BEGIN CERTIFICATE-----\nBAUG\n-----END CERTIFICATE-----\n";

    private static void rejects(String pem) {
        try {
            PuckCertificateChain.splitValidatedPem(pem);
            fail("Expected invalid chain rejection");
        } catch (IllegalArgumentException expected) {
            // Parser must reject malformed input before Castles initialization.
        }
    }

    @Test
    public void preservesCertificateOrder() {
        List<String> chain = PuckCertificateChain.splitValidatedPem(FIRST + SECOND);
        assertEquals(2, chain.size());
        assertEquals(FIRST, chain.get(0));
        assertEquals(SECOND, chain.get(1));
    }

    @Test
    public void returnedChainIsImmutable() {
        List<String> chain = PuckCertificateChain.splitValidatedPem(FIRST);
        try {
            chain.clear();
            fail("Certificate chain must be immutable");
        } catch (UnsupportedOperationException expected) {
            assertEquals(1, chain.size());
        }
    }

    @Test
    public void rejectsPrefixAndSuffixInjection() {
        rejects("untrusted-text\n" + FIRST);
        rejects(FIRST + "\nuntrusted-text");
    }

    @Test
    public void rejectsMalformedBase64() {
        rejects("-----BEGIN CERTIFICATE-----\nA=ID\n-----END CERTIFICATE-----\n");
        rejects("-----BEGIN CERTIFICATE-----\nAQI!\n-----END CERTIFICATE-----\n");
    }

    @Test
    public void rejectsMoreThanSixteenCertificates() {
        StringBuilder input = new StringBuilder();
        for (int i = 0; i < 17; i++) {
            input.append(FIRST);
        }
        rejects(input.toString());
    }

    @Test
    public void rejectsEmptyChain() {
        rejects("");
        rejects(null);
        rejects("  \n  ");
    }

    @Test
    public void whitespaceBetweenPemCertificatesIsAccepted() {
        List<String> chain = PuckCertificateChain.splitValidatedPem(FIRST + "\n  \n" + SECOND);
        assertTrue(chain.size() == 2);
    }
}
