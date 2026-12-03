package com.globalpayments.library.terminals.puck1000;

import android.content.Context;

import com.castles.credit.constant.ReturnCode;
import com.castles.credit.credit.Credit;
import com.globalpayments.library.authentication.certificates.ApigeeCertificateLifecycle;

/**
 * Castles-only bridge. Certificate enrollment and key management remain in the shared layer.
 */
final class CastlesAuthenticationAdapter {
    private CastlesAuthenticationAdapter() {
    }

    static ReturnCode initialize(Context context, boolean debug,
            ApigeeCertificateLifecycle lifecycle,
            String identity) throws Exception {

        try (ApigeeCertificateLifecycle.PemMaterial material = lifecycle.acquirePem(identity)) {

            return Credit.init(context, debug,
                    material.getCertificatePem(),
                    material.getPrivateKey(),
                    material.getIntermediatePem(),
                    material.getPuckChainPem());
        }
    }
}
