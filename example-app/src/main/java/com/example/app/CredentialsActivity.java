package com.example.app;

import androidx.appcompat.app.AppCompatActivity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.EditText;

public class CredentialsActivity extends BaseActivity {

    private static boolean isNotEmpty(String value) {
        return value != null && !value.isEmpty();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_credentials);
        //load saved credentials, if they exist
        SharedPreferences sharedPreferences = getSharedPreferences(MainActivity.SAVED_PREFS, MODE_PRIVATE);
        String savedPublicKey = sharedPreferences.getString(MainActivity.SAVED_PUBLIC_KEY, null);
        if (!isNotEmpty(savedPublicKey)) {
            savedPublicKey = MainActivity.PUBLIC_KEY;
        }
        String savedUsername = sharedPreferences.getString(MainActivity.SAVED_USERNAME, null);
        if (!isNotEmpty(savedUsername)) {
            savedUsername = MainActivity.USERNAME;
        }
        String savedPassword = sharedPreferences.getString(MainActivity.SAVED_PASSWORD, null);
        if (!isNotEmpty(savedPassword)) {
            savedPassword = MainActivity.PASSWORD;
        }
        String savedSiteId = sharedPreferences.getString(MainActivity.SAVED_SITE_ID, null);
        if (!isNotEmpty(savedSiteId)) {
            savedSiteId = MainActivity.SITE_ID;
        }
        String savedDeviceId = sharedPreferences.getString(MainActivity.SAVED_DEVICE_ID, null);
        if (!isNotEmpty(savedDeviceId)) {
            savedDeviceId = MainActivity.DEVICE_ID;
        }
        String savedLicenseId = sharedPreferences.getString(MainActivity.SAVED_LICENSE_ID, null);
        if (!isNotEmpty(savedLicenseId)) {
            savedLicenseId = MainActivity.LICENSE_ID;
        }
        String savedMerchantId = sharedPreferences.getString(MainActivity.SAVED_MERCHANT_ID, null);
        if (!isNotEmpty(savedMerchantId)) {
            savedMerchantId = MainActivity.MERCHANT_ID;
        }
        String savedDeveloperId = sharedPreferences.getString(MainActivity.SAVED_DEVELOPER_ID, null);
        if (!isNotEmpty(savedDeveloperId)) {
            savedDeveloperId = MainActivity.DEVELOPER_ID;
        }
        String savedTransactionKey = sharedPreferences.getString(MainActivity.SAVED_TRANSACTION_KEY, null);
        if (!isNotEmpty(savedTransactionKey)) {
            savedTransactionKey = MainActivity.TRANSACTION_KEY;
        }
        String saveApigeeAppId = sharedPreferences.getString(MainActivity.SAVED_APIGEE_APP_ID, null);
        if (!isNotEmpty(saveApigeeAppId)) {
            saveApigeeAppId = MainActivity.APIGEE_APP_ID;
        }
        String saveApigeeAppKey = sharedPreferences.getString(MainActivity.SAVED_APIGEE_APP_KEY, null);
        if (!isNotEmpty(saveApigeeAppKey)) {
            saveApigeeAppKey = MainActivity.APIGEE_APP_KEY;
        }

        //set the saved values to the fields
        if (isNotEmpty(savedPublicKey)) {
            ((EditText) findViewById(R.id.public_key)).setText(savedPublicKey);
        }
        if (isNotEmpty(savedUsername)) {
            ((EditText) findViewById(R.id.username)).setText(savedUsername);
        }
        if (isNotEmpty(savedPassword)) {
            ((EditText) findViewById(R.id.password)).setText(savedPassword);
        }
        if (isNotEmpty(savedSiteId)) {
            ((EditText) findViewById(R.id.site_id)).setText(savedSiteId);
        }
        if (isNotEmpty(savedDeviceId)) {
            ((EditText) findViewById(R.id.device_id)).setText(savedDeviceId);
        }
        if (isNotEmpty(savedLicenseId)) {
            ((EditText) findViewById(R.id.license_id)).setText(savedLicenseId);
        }
        if (isNotEmpty(savedMerchantId)) {
            ((EditText) findViewById(R.id.merchant_id)).setText(savedMerchantId);
        }
        if (isNotEmpty(savedDeveloperId)) {
            ((EditText) findViewById(R.id.developer_id)).setText(savedDeveloperId);
        }
        if (isNotEmpty(savedTransactionKey)) {
            ((EditText) findViewById(R.id.transaction_key)).setText(savedTransactionKey);
        }
        if (isNotEmpty(saveApigeeAppId)) {
            ((EditText) findViewById(R.id.apigee_app_id)).setText(saveApigeeAppId);
        }
        if (isNotEmpty(saveApigeeAppKey)) {
            ((EditText) findViewById(R.id.apigee_app_key)).setText(saveApigeeAppKey);
        }

        findViewById(R.id.save_button).setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View view) {
                //get values from fields
                String publicKey = ((EditText) findViewById(R.id.public_key)).getText().toString();
                String username = ((EditText) findViewById(R.id.username)).getText().toString();
                String password = ((EditText) findViewById(R.id.password)).getText().toString();
                String siteId = ((EditText) findViewById(R.id.site_id)).getText().toString();
                String deviceId = ((EditText) findViewById(R.id.device_id)).getText().toString();
                String licenseId = ((EditText) findViewById(R.id.license_id)).getText().toString();
                String merchantId = ((EditText) findViewById(R.id.merchant_id)).getText().toString();
                String developerId = ((EditText) findViewById(R.id.developer_id)).getText().toString();
                String transactionKey = ((EditText) findViewById(R.id.transaction_key)).getText().toString();
                String apigeeAppId = ((EditText) findViewById(R.id.apigee_app_id)).getText().toString().trim();
                String apigeeAppKey = ((EditText) findViewById(R.id.apigee_app_key)).getText().toString().trim();

                //set the new values
                MainActivity.PUBLIC_KEY = publicKey;
                MainActivity.USERNAME = username;
                MainActivity.PASSWORD = password;
                MainActivity.SITE_ID = siteId;
                MainActivity.DEVICE_ID = deviceId;
                MainActivity.LICENSE_ID = licenseId;
                MainActivity.MERCHANT_ID = merchantId;
                MainActivity.DEVELOPER_ID = developerId;
                MainActivity.TRANSACTION_KEY = transactionKey;
                MainActivity.APIGEE_APP_ID = apigeeAppId;
                MainActivity.APIGEE_APP_KEY = apigeeAppKey;

                //save the new values
                SharedPreferences.Editor editor =
                        getSharedPreferences(MainActivity.SAVED_PREFS, MODE_PRIVATE).edit();
                editor.putString(MainActivity.SAVED_PUBLIC_KEY, publicKey);
                editor.putString(MainActivity.SAVED_USERNAME, username);
                editor.putString(MainActivity.SAVED_PASSWORD, password);
                editor.putString(MainActivity.SAVED_SITE_ID, siteId);
                editor.putString(MainActivity.SAVED_DEVICE_ID, deviceId);
                editor.putString(MainActivity.SAVED_LICENSE_ID, licenseId);
                editor.putString(MainActivity.SAVED_MERCHANT_ID, merchantId);
                editor.putString(MainActivity.SAVED_DEVELOPER_ID, developerId);
                editor.putString(MainActivity.SAVED_TRANSACTION_KEY, transactionKey);
                editor.putString(MainActivity.SAVED_APIGEE_APP_ID, apigeeAppId);
                editor.putString(MainActivity.SAVED_APIGEE_APP_KEY, apigeeAppKey);
                editor.commit();

                finish();
            }
        });
    }
}