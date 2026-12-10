package com.example.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.globalpayments.library.terminals.entities.TerminalResponse;
import com.tsys.payments.library.db.entity.SafTransaction;
import com.tsys.payments.library.domain.TransactionResponse;
import com.tsys.payments.library.enums.TransactionType;
import com.tsys.payments.library.gateway.enums.GatewayAction;
import java.util.List;
import timber.log.Timber;

public class Dialogs {

    private static final String TAG = "Dialogs";
    static AlertDialog pd;

    public static AlertDialog showListDialog(final String title, final Context context,
                                             final String[] list,
                                             final DialogInterface.OnClickListener onClickListener) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setCancelable(false);
        builder.setItems(list, onClickListener);
        return builder.show();
    }


    public static AlertDialog showDialogOK(final Activity context, final String title, String message) {
        LayoutInflater inflater = context.getLayoutInflater();
        View dialog = inflater.inflate(R.layout.custom_dialog, null, false);
        TextView txtView = dialog.findViewById(R.id.dialog_txt);

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        txtView.setText(message.replace("_", " "));
        builder.setView(dialog);
        builder.setCancelable(false);
        builder.setPositiveButton("OK", null);
        return builder.show();
    }

    public static void showProgress(Activity context, String title, String message,
            View.OnClickListener dialogClickListener) {
        showProgress(context, title, message, context.getString(R.string.cancel), dialogClickListener);
    }

    public static void showProgress(Activity context, String title, String message,
            String buttonText, View.OnClickListener dialogClickListener) {
        if (pd != null) {
            dismissProgressDialog();
            pd = null;
        }

        pd = ProgressDialog.show(context, title, message.replace("_", " "));
        pd.setContentView(R.layout.progress_dialog);
        pd.setCancelable(false);

        TextView pdText = pd.findViewById(R.id.progress_Dialog_txt);
        pdText.setText(message.replace("_", " "));
        Button pdButton = pd.findViewById(R.id.progress_button);
        pdButton.setText(buttonText);

        if (dialogClickListener != null) {
            pdButton.setOnClickListener(dialogClickListener);
        } else {
            pdButton.setVisibility(View.INVISIBLE);
        }

        if (pd.getWindow() != null) {
            pd.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        pd.show();
    }

    public static void showProgress(Context context, String title, String message, int percent) {
        TextView pdtext;
        ProgressBar progressBar;
        if (pd != null) {
            dismissProgressDialog();
            pd = null;
        }

        pd = ProgressDialog.show(context, title, message.replace("_", " "));
        pd.setContentView(R.layout.progress_dialog_horizontal);
        pd.setCancelable(false);

        pdtext = pd.findViewById(R.id.progress_Dialog_txt);
        pdtext.setText(message.replace("_", " "));
        progressBar = pd.findViewById(R.id.progress_bar);
        progressBar.setProgress(percent);
        pd.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }

    public static void updateProgress(double percent) {
        updateProgress(percent, null);
    }

    public static void updateProgress(Double percent, String message) {
        if (pd == null) {
            return;
        }
        ProgressBar progressBar = pd.findViewById(R.id.progress_bar);
        if (progressBar != null && percent != null) {
            progressBar.setProgress((int) Math.round(percent));
        }

        if (message != null && !message.isEmpty()) {
            TextView pdtext = pd.findViewById(R.id.progress_Dialog_txt);
            if (pdtext != null) {
                pdtext.setText(message.replace("_", " "));
            }
        }
    }

    public static void hideProgress() {
        if (pd != null) {
            dismissProgressDialog();
            pd = null;
        }
    }

    private static void dismissProgressDialog() {
        if (pd == null || !pd.isShowing()) {
            return;
        }

        try {
            pd.dismiss();
        } catch (IllegalArgumentException e) {
            Timber.tag(TAG).w(e, "Ignoring dialog dismiss after window detachment.");
        }
    }

    public static String constructTransactionMessage(TerminalResponse terminalResponse) {
        String message = "";

        message += "Device Response Code: " + terminalResponse.getDeviceResponseCode() + "\n";
        message += "Response Text: " + terminalResponse.getResponseText() + "\n";
        message += "Authorization Response: " + terminalResponse.getAuthorizationResponse() +"\n";
        if(terminalResponse.getEntryMode() != null) {
            switch (terminalResponse.getEntryMode()) {
                case CHIP:
                case CONTACTLESS:{
                    message += "Issuer Authentication Data: " + terminalResponse.getIssuerAuthenticationData() +"\n";
                    break;
                }
                default:
                    break;
            }
        }

        message += "Transaction ID: " + terminalResponse.getTransactionId() + "\n";
        message += "Transaction Type: " + terminalResponse.getTransactionType() + "\n";
        message += "Entry Mode: " + terminalResponse.getEntryMode() + "\n";
        message += "Card Number: " + terminalResponse.getMaskedCardNumber() + "\n";
        message += "Cardholder Name: " + terminalResponse.getCardholderName();
        if (terminalResponse.getOrigTotal() != null && terminalResponse.getOrigTotal().floatValue() > 0) {
            message += "\nOrig Total: " + terminalResponse.getOrigTotal();
        }
        if (terminalResponse.getApprovedAmount() != null) {
            message += "\nAuth Amount: " + terminalResponse.getApprovedAmount();
        }
        if (terminalResponse.getSurchargeEligibility() != null) {
            message += "\nSurcharge Eligibility: " + terminalResponse.getSurchargeEligibility();
        }
        if (terminalResponse.getSurchargeAmount() != null && terminalResponse.getSurchargeAmount().floatValue() > 0) {
            message += "\nSurcharge Amount: " + terminalResponse.getSurchargeAmount();
        }
        if(terminalResponse.getTransactionType() == "SVA"){
            message += "\nSVA PAN: " + terminalResponse.getSvaPan();
            message += "\nExpiration: " + terminalResponse.getExpirationDate();
        }
        if (terminalResponse.getToken() != null) {
            message += "\nToken: " + terminalResponse.getToken();
            message += "\nCardBrandTxnId: " + terminalResponse.getCardBrandTxnId();
        }
        if (terminalResponse.getTerminalStatusIndicator() != null) {
            message += "\nTerminal Status Indicator: " + terminalResponse.getTerminalStatusIndicator();
        }

        return message.replace("_", " ");
    }

    public static String constructSAFTransactionMessage(List<TransactionResponse> responses) {
        StringBuilder message = new StringBuilder();

        for (int i = 0; i < responses.size(); i++) {
            message.append("SAF Item ").append(i + 1)
                    .append("\nDevice Response Code: ").append(responses.get(i).getTransactionResult())
                    .append("\nTransaction ID: ").append(responses.get(i).getGatewayTransactionId())
                    .append("\nTransaction Type: ").append(responses.get(i).getTransactionType())
                    .append("\nAmount: ").append(responses.get(i).getApprovedAmount() != null ? (responses.get(i).getApprovedAmount() / 100f) : null).append("\n\n");
        }

        return message.toString().replace("_", " ");
    }

    public static String constructSAFListMessage(List<SafTransaction> safTransactions) {
        StringBuilder message = new StringBuilder();

        for (int i = 0; i < safTransactions.size(); i++) {
            message.append("SAF Item ").append(safTransactions.get(i).getSafLocalId())
                    .append("\nSAF ID: ").append(safTransactions.get(i).getSAFUniqueId())
                    .append("\nTransaction ID: ").append(safTransactions.get(i).getGatewayTransactionId())
                    .append("\nTransaction Type: ").append(
                            GatewayAction.values()[safTransactions.get(i).getTransactionType()])
                    .append("\nResponse Code: ").append(safTransactions.get(i).getResponseCode())
                    .append("\nResponse Message: ").append(safTransactions.get(i).getResponseMessage())
                    .append("\nApproved Amount: ").append(safTransactions.get(i).getApprovedAmount()).append("\n\n");
        }

        return message.toString().replace("_", " ");
    }
}
