package com.example.app;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.globalpayments.library.terminals.ApigeeConfig;
import com.globalpayments.library.terminals.ConnectionConfig;
import com.globalpayments.library.terminals.Credentials;
import com.globalpayments.library.terminals.c2x.C2XDevice;
import com.globalpayments.library.terminals.entities.TerminalInfo;
import com.globalpayments.library.terminals.enums.ConnectionMode;
import com.globalpayments.library.terminals.enums.Environment;
import com.globalpayments.library.terminals.moby.MobyDevice;
import com.globalpayments.library.terminals.puck1000.Puck1000Device;
import com.globalpayments.library.utilities.PermissionHelper;
import com.globalpayments.library.utilities.PermissionHelper.PermissionsCallBack;
import com.tsys.payments.library.gateway.enums.GatewayType;

import timber.log.Timber;

public class MainActivity extends BaseActivity implements View.OnClickListener, PermissionsCallBack {

    public static final String SAVED_PREFS = "GPAPP_SAVED_PREFS";
    public static final String BLUETOOTH_NAME = "BLUETOOTH_NAME";
    public static final String BLUETOOTH_ADDRESS = "BLUETOOTH_ADDRESS";
    public static final String BLUETOOTH_MESSAGE_SHOWN = "BLUETOOTH_MESSAGE_SHOWN";
    public static final String SAVED_PUBLIC_KEY = "SAVED_PUBLIC_KEY";
    public static final String SAVED_USERNAME = "SAVED_USERNAME";
    public static final String SAVED_PASSWORD = "SAVED_PASSWORD";
    public static final String SAVED_SITE_ID = "SAVED_SITE_ID";
    public static final String SAVED_DEVICE_ID = "SAVED_DEVICE_ID";
    public static final String SAVED_LICENSE_ID = "SAVED_LICENSE_ID";
    public static final String SAVED_MERCHANT_ID = "SAVED_MERCHANT_ID";
    public static final String SAVED_DEVELOPER_ID = "SAVED_DEVELOPER_ID";
    public static final String SAVED_TRANSACTION_KEY = "SAVED_TRANSACTION_KEY";
    public static final String SAVED_APIGEE_APP_ID = "SAVED_APIGEE_APP_ID";
    public static final String SAVED_APIGEE_APP_KEY = "SAVED_APIGEE_APP_KEY";

    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CODE = 1;

    public static C2XDevice c2XDevice;
    public static MobyDevice mobyDevice;
    public static Puck1000Device puck1000Device;
    public static ConnectionConfig puck1000LastConnectionConfig;
    public static String firmwareVersion;
    public static String kernelVersion;
    public static String terminalType;
    public static String terminalSerialNumber;
    public static String terminalAppName;
    public static String terminalAppVersion;
    public static String terminalModel;
    public static String terminalManufacturer;
    public static String terminalBatteryLevel;
    public static String transactionId;
    public static TransactionState transactionState = TransactionState.None;
    public static String cardReaderStatus;
    public static String transactionResult;

    public static String PUBLIC_KEY;
    public static String MERCHANT_ID;
    public static String DEVELOPER_ID;
    public static String TRANSACTION_KEY;
    public static String USERNAME;
    public static String PASSWORD;
    public static String SITE_ID;
    public static String DEVICE_ID;
    public static String LICENSE_ID;
    public static String APIGEE_APP_ID ;
    public static String APIGEE_APP_KEY ;

    private static boolean isAboutClick = false;
    private Switch environmentSwitch;
    private Switch gatewaySwitch;
    private Button about;
    private Button disconnect;
    private Button terminalInfo;
    private Switch safSwitch;
    private Switch surchargeSwitch;
    private Switch provisionalTransactionSwitch;
    private Switch surchargePretaxSwitch;
    private EditText surchargeCustomPercent;
    private int startCounter = 0;

    public static boolean isShowAbout() {
        return isAboutClick;
    }

    @Override
    public void permissionsGranted() {
        Toast.makeText(this, "Permissions granted!", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void permissionsDenied() {
        Toast.makeText(this, "Permissions Denied!", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        //load saved credentials, if they exist
        SharedPreferences sharedPreferences = getSharedPreferences(MainActivity.SAVED_PREFS, MODE_PRIVATE);
        String savedPublicKey = sharedPreferences.getString(MainActivity.SAVED_PUBLIC_KEY, null);
        String savedUsername = sharedPreferences.getString(MainActivity.SAVED_USERNAME, null);
        String savedPassword = sharedPreferences.getString(MainActivity.SAVED_PASSWORD, null);
        String savedSiteId = sharedPreferences.getString(MainActivity.SAVED_SITE_ID, null);
        String savedDeviceId = sharedPreferences.getString(MainActivity.SAVED_DEVICE_ID, null);
        String savedLicenseId = sharedPreferences.getString(MainActivity.SAVED_LICENSE_ID, null);
        String savedMerchantId = sharedPreferences.getString(MainActivity.SAVED_MERCHANT_ID, null);
        String savedDeveloperId = sharedPreferences.getString(MainActivity.SAVED_DEVELOPER_ID, null);
        String savedTransactionKey = sharedPreferences.getString(MainActivity.SAVED_TRANSACTION_KEY, null);
        String savedApigeeAppId =  sharedPreferences.getString(MainActivity.SAVED_APIGEE_APP_ID, null);
        String savedApigeeAppKey =  sharedPreferences.getString(MainActivity.SAVED_APIGEE_APP_KEY, null);

        if (isNotEmpty(savedPublicKey)) {
            PUBLIC_KEY = savedPublicKey;
        }
        if (isNotEmpty(savedUsername)) {
            USERNAME = savedUsername;
        }
        if (isNotEmpty(savedPassword)) {
            PASSWORD = savedPassword;
        }
        if (isNotEmpty(savedSiteId)) {
            SITE_ID = savedSiteId;
        }
        if (isNotEmpty(savedDeviceId)) {
            DEVICE_ID = savedDeviceId;
        }
        if (isNotEmpty(savedLicenseId)) {
            LICENSE_ID = savedLicenseId;
        }
        if (isNotEmpty(savedMerchantId)) {
            MERCHANT_ID = savedMerchantId;
        }
        if (isNotEmpty(savedDeveloperId)) {
            DEVELOPER_ID = savedDeveloperId;
        }
        if (isNotEmpty(savedTransactionKey)) {
            TRANSACTION_KEY = savedTransactionKey;
        }

          if (isNotEmpty(savedApigeeAppId)) {
            APIGEE_APP_ID = savedApigeeAppId;
        }
        if (isNotEmpty(savedApigeeAppKey)) {
            APIGEE_APP_KEY = savedApigeeAppKey;
        }


        findViewById(R.id.credentials_button).setOnClickListener(this);
        findViewById(R.id.connect_to_device_button).setOnClickListener(this);
        findViewById(R.id.connect_to_moby_button).setOnClickListener(this);
        findViewById(R.id.connect_to_mobyUSB_button).setOnClickListener(this);
        // PUCK1000
        findViewById(R.id.connect_to_puck1000Usb_button).setOnClickListener(this);
        findViewById(R.id.puck1000_terminal_info_button).setOnClickListener(this);
        findViewById(R.id.manual_card_button).setOnClickListener(this);
        findViewById(R.id.transaction_button).setOnClickListener(this);
        findViewById(R.id.ota_update_button).setOnClickListener(this);
        environmentSwitch = findViewById(R.id.environment_switch);
        environmentSwitch.setOnClickListener(this);
        gatewaySwitch = findViewById(R.id.gateway_switch);
        gatewaySwitch.setOnClickListener(this);
        safSwitch = findViewById(R.id.saf_switch);
        safSwitch.setOnClickListener(this);
        provisionalTransactionSwitch = findViewById(R.id.provisional_switch);
        provisionalTransactionSwitch.setOnClickListener(this);
        surchargeSwitch = findViewById(R.id.surcharge_switch);
        surchargeSwitch.setOnClickListener(this);
        surchargePretaxSwitch = findViewById(R.id.surcharge_pretax_switch);
        surchargePretaxSwitch.setOnClickListener(this);
        surchargeCustomPercent = findViewById(R.id.surcharge_custom_edittext);
        about = findViewById(R.id.about_button);
        disconnect = findViewById(R.id.disconnect_button);
        terminalInfo = findViewById(R.id.puck1000_terminal_info_button);
        terminalInfo.setVisibility(View.INVISIBLE);
        terminalInfo.setEnabled(false);
        disconnect.setOnClickListener(this);
        //check location permission
        boolean permissionGranted = checkLocationPermission();
        if (permissionGranted) {
            //check if the message has already been shown before
            boolean bluetoothMessageShown = sharedPreferences.getBoolean(MainActivity.BLUETOOTH_MESSAGE_SHOWN, false);

            //show the message if it hasn't been shown before
            if (!bluetoothMessageShown) {
                SharedPreferences.Editor editor = getSharedPreferences(MainActivity.SAVED_PREFS, MODE_PRIVATE).edit();
                editor.putBoolean(MainActivity.BLUETOOTH_MESSAGE_SHOWN, true);
                editor.commit();
                showAlertDialog(getString(R.string.bluetooth_improved_accuracy),
                        getString(R.string.bluetooth_accuracy_message));
            }
        }
    }

    private static boolean isNotEmpty(String value) {
        return value != null && !value.isEmpty();
    }

    private void showHideButtonDisplay(boolean isVisible) {
        if (mobyDevice != null && mobyDevice.isConnected()) {
            showHideButtonDisplay(isVisible, DeviceType.MOBY);
        }

        if (c2XDevice != null && c2XDevice.isConnected()) {
            showHideButtonDisplay(isVisible, DeviceType.C2X_C3X);
        }

        if (puck1000Device != null && puck1000Device.isConnected()) {
            showHideButtonDisplay(isVisible, DeviceType.PUCK1000);
        }
    }

    @Override
    protected void disconnectEvent(DeviceType deviceType) {
        super.disconnectEvent(deviceType);
        startCounter = 1;
        showHideButtonDisplay(false, deviceType);
    }

    private void showHideButtonDisplay(boolean isVisible, DeviceType type) {
        findViewById(R.id.connect_to_moby_button).setEnabled(!isVisible);
        findViewById(R.id.connect_to_mobyUSB_button).setEnabled(!isVisible);
        findViewById(R.id.connect_to_device_button).setEnabled(!isVisible);
        findViewById(R.id.connect_to_puck1000Usb_button).setEnabled(!isVisible);
        disconnect.setEnabled(isVisible);

        switch (type) {
            case MOBY:
                if (isVisible) {
                    about.setEnabled(true);
                    about.setOnClickListener(this);
                } else {
                    about.setEnabled(false);
                }
                terminalInfo.setVisibility(View.INVISIBLE);
                terminalInfo.setEnabled(false);
                break;
            case PUCK1000:
                terminalInfo.setVisibility(isVisible ? View.VISIBLE : View.INVISIBLE);
                terminalInfo.setEnabled(isVisible);
                about.setEnabled(false);
                break;
            case C2X_C3X:
            default:
                terminalInfo.setVisibility(View.INVISIBLE);
                terminalInfo.setEnabled(false);
                about.setEnabled(false);
                break;
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        startCounter++;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (startCounter > 1) {
            showHideButtonDisplay(true);
        }
    }

    @Override
    protected void onDestroy() {
        if (c2XDevice != null) {
            c2XDevice.cancelScan();
        }
        if (puck1000Device == null) {
            puck1000LastConnectionConfig = null;
        }
        super.onDestroy();
    }

    private boolean areCredentialsNull() {
        boolean isCommonCredentialMissing = USERNAME == null || PASSWORD == null || DEVICE_ID == null;
        // site id and license id are only required for portico credentials, so check if the gateway switch is off before checking those values
        boolean isPorticoCredentialMissing = !gatewaySwitch.isChecked()
                && (SITE_ID == null || LICENSE_ID == null);
        return isCommonCredentialMissing || isPorticoCredentialMissing;
    }

    @Override
    public void onClick(View view) {
        if (view.getId() == R.id.credentials_button) {
            Intent credentialsIntent = new Intent(this, CredentialsActivity.class);
            startActivity(credentialsIntent);
        } else if (view.getId() == R.id.connect_to_device_button) {
            if (areCredentialsNull()) {
                showAlertDialog(getString(R.string.error), getString(R.string.error_credentials_null));
                return;
            }
            try {
                if (c2XDevice == null) {
                    c2XDevice =
                            new C2XDevice(getApplicationContext(), getConnectionConfig(ConnectionMode.BLUETOOTH));
                } else {
                    c2XDevice.setConnectionConfig(getConnectionConfig(ConnectionMode.BLUETOOTH));
                }
            } catch (Exception e) {
                showAlertDialog(getString(R.string.configuration_error), e.getMessage());
                return;
            }
            Intent connectIntent = new Intent(this, BluetoothActivity.class);
            connectIntent.putExtra(BluetoothActivity.EXTRA_CONNECTION_MODE, ConnectionMode.BLUETOOTH);
            startActivity(connectIntent);
        } else if (view.getId() == R.id.connect_to_moby_button) {
            if (areCredentialsNull()) {
                showAlertDialog(getString(R.string.error), getString(R.string.error_credentials_null));
                return;
            }
            try {
                if (mobyDevice == null) {
                    mobyDevice =
                            new MobyDevice(getApplicationContext(), getConnectionConfig(ConnectionMode.BLUETOOTH));
                    // Logs handled via lambda expression
                    mobyDevice.setLogCallback(logDataJson -> {
                        // Handle the log data here
                        Timber.tag(TAG).d("MobyDeviceLog : %s", logDataJson.toString());
                    });
                } else {
                    mobyDevice.setConnectionConfig(getConnectionConfig(ConnectionMode.BLUETOOTH));
                }
            } catch (Exception e) {
                showAlertDialog(getString(R.string.configuration_error), e.getMessage());
                return;
            }
            Intent mobyIntent = new Intent(this, BluetoothActivity.class);
            mobyIntent.putExtra(BluetoothActivity.EXTRA_CONNECTION_MODE, ConnectionMode.BLUETOOTH);
            startActivity(mobyIntent);
        } else if (view.getId() == R.id.connect_to_mobyUSB_button) {
            if (areCredentialsNull()) {
                showAlertDialog(getString(R.string.error), getString(R.string.error_credentials_null));
                return;
            }
            try {
                if (mobyDevice == null) {
                    mobyDevice = new MobyDevice(getApplicationContext(), getConnectionConfig(ConnectionMode.USB));
                    // Logs handled via Handler class
                    mobyDevice.setLogCallback(new ExampleGPLibraryLogHandler());
                } else {
                    mobyDevice.setConnectionConfig(getConnectionConfig(ConnectionMode.USB));
                }
            } catch (Exception e) {
                showAlertDialog(getString(R.string.configuration_error), e.getMessage());
                return;
            }
            Intent mobyUsbIntent = new Intent(this, BluetoothActivity.class);
            mobyUsbIntent.putExtra(BluetoothActivity.EXTRA_CONNECTION_MODE, ConnectionMode.USB);
            startActivity(mobyUsbIntent);
        } else if (view.getId() == R.id.connect_to_puck1000Usb_button) {
            // PUCK1000
            if (areCredentialsNull()) {
                showAlertDialog(getString(R.string.error), getString(R.string.error_credentials_null));
                return;
            }
            try {
                if (puck1000Device == null) {
                    puck1000Device = new Puck1000Device(getApplicationContext(), getConnectionConfig(ConnectionMode.USB));
                    // Logs handled via Handler class
                    puck1000Device.setLogCallback(new ExampleGPLibraryLogHandler());
                } else {
                    puck1000Device.setConnectionConfig(getConnectionConfig(ConnectionMode.USB));
                }
                clearPuckTerminalDetails();
            } catch (Exception e) {
                showAlertDialog(getString(R.string.configuration_error), e.getMessage());
                return;
            }
            Intent puck1000UsbIntent = new Intent(this, BluetoothActivity.class);
            puck1000UsbIntent.putExtra(BluetoothActivity.EXTRA_CONNECTION_MODE, ConnectionMode.USB);
            puck1000UsbIntent.putExtra(BluetoothActivity.EXTRA_IS_PUCK1000, true);
            startActivity(puck1000UsbIntent);
        } else if (view.getId() == R.id.puck1000_terminal_info_button) {
            if (puck1000Device != null && puck1000Device.isConnected()) {
                Intent terminalInfoIntent = new Intent(this, TerminalInfoActivity.class);
                startActivity(terminalInfoIntent);
            } else {
                showAlertDialog(getString(R.string.error), getString(R.string.error_device_not_connected));
            }
        } else if (view.getId() == R.id.manual_card_button) {
            Intent manualIntent = new Intent(this, CardEntryActivity.class);
            startActivity(manualIntent);
        } else if (view.getId() == R.id.transaction_button) {
            Intent transactionIntent = new Intent(this, TransactionListActivity.class);
            startActivity(transactionIntent);
        } else if (view.getId() == R.id.ota_update_button) {
            Intent updateIntent = new Intent(this, OTAUpdateActivity.class);
            startActivity(updateIntent);
        } else if (view.getId() == R.id.environment_switch) {
            if (environmentSwitch.isChecked()) {
                Toast.makeText(this, "Prod is Selected", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Test is Selected", Toast.LENGTH_LONG).show();
            }
            if (deviceIsConnected()) {
                updateConnectionConfigEnvironmentSettings();
            }
        } else if (view.getId() == R.id.gateway_switch) {
            if (gatewaySwitch.isChecked()) {
                Toast.makeText(this, "TransIT is Selected", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Portico is Selected", Toast.LENGTH_LONG).show();
            }
        } else if (view.getId() == R.id.about_button) {
            if (mobyDevice != null && mobyDevice.isConnected()) {
                isAboutClick = true;
                mobyDevice.getDeviceInfo();
            }
        } else if (view.getId() == R.id.disconnect_button) {
            if (mobyDevice != null && mobyDevice.isConnected()) {
                mobyDevice.disconnect();
                // Remove callback on device disconnect
                mobyDevice.removeLogCallback();
                mobyDevice = null;
                startCounter = 1;
                showHideButtonDisplay(false, DeviceType.MOBY);
            } else if (c2XDevice != null && c2XDevice.isConnected()) {
                c2XDevice.disconnect();
                c2XDevice = null;
                startCounter = 1;
                showHideButtonDisplay(false, DeviceType.C2X_C3X);
            } else if (puck1000Device != null && puck1000Device.isConnected()) {
                puck1000Device.disconnect();
                // Remove callback on device disconnect
                puck1000Device.removeLogCallback();
                puck1000Device = null;
                clearPuckTerminalDetails();
                startCounter = 1;
                showHideButtonDisplay(false, DeviceType.PUCK1000);
            } else {
                showHideButtonDisplay(false, DeviceType.All);
            }
        } else if (view.getId() == R.id.saf_switch) {
            if (safSwitch.isChecked()) {
                Toast.makeText(this, "SAF is enabled", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "SAF is disabled", Toast.LENGTH_LONG).show();
            }
        } else if (view.getId() == R.id.surcharge_switch) {
            if (surchargeSwitch.isChecked()) {
                Toast.makeText(this, "Surcharge is enabled", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Surcharge is disabled", Toast.LENGTH_LONG).show();
            }
            if(deviceIsConnected()) {
                updateConnectionConfigSurchargeSettings();
            }
        } else if (view.getId() == R.id.provisional_switch) {
            if (provisionalTransactionSwitch.isChecked()) {
                Timber.tag(TAG).d("onClick: Provisional Transaction switch is enabled");
                Toast.makeText(this, "Provisional Transaction is enabled", Toast.LENGTH_LONG).show();
            } else {
                Timber.tag(TAG).d("onClick: Provisional Transaction switch is disabled");
                Toast.makeText(this, "Provisional Transaction is disabled", Toast.LENGTH_LONG).show();
            }
        } else if (view.getId() == R.id.surcharge_pretax_switch) {
            if (surchargePretaxSwitch.isChecked()) {
                Toast.makeText(this, "Surcharge Pre-Tax is enabled", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Surcharge Pre-Tax is disabled", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void updateConnectionConfigSurchargeSettings() {
        if (mobyDevice != null && mobyDevice.isConnected()) {
            mobyDevice.setSurchargeEnabled(surchargeSwitch.isChecked());
        } else if (c2XDevice != null && c2XDevice.isConnected()) {
            c2XDevice.setSurchargeEnabled(surchargeSwitch.isChecked());
        } else if (puck1000Device != null && puck1000Device.isConnected()) {
            puck1000Device.setSurchargeEnabled(surchargeSwitch.isChecked());
        }
    }

    private void updateConnectionConfigEnvironmentSettings() {
        boolean isDebugMode = !environmentSwitch.isChecked();

        if (mobyDevice != null && mobyDevice.isConnected()) {
            mobyDevice.setDebugMode(isDebugMode);
        } else if (c2XDevice != null && c2XDevice.isConnected()) {
            c2XDevice.setDebugMode(isDebugMode);
        } else if (puck1000Device != null && puck1000Device.isConnected()) {
            puck1000Device.setDebugMode(isDebugMode);
        }
    }

    private boolean deviceIsConnected() {
        return (mobyDevice != null && mobyDevice.isConnected()) ||
               (c2XDevice != null && c2XDevice.isConnected()) ||
               (puck1000Device != null && puck1000Device.isConnected());
    }

    private ConnectionConfig getConnectionConfig(ConnectionMode connType) {
        ConnectionConfig connectionConfig = new ConnectionConfig();
        if (gatewaySwitch.isChecked()) {
            if (TRANSACTION_KEY != null && !TRANSACTION_KEY.isEmpty()) {
                connectionConfig.setCredentials(
                        Credentials.transitCredentials(TRANSACTION_KEY, MERCHANT_ID, DEVICE_ID, DEVELOPER_ID));
            } else {
                connectionConfig.setCredentials(
                        Credentials.transitCredentials(MERCHANT_ID, USERNAME, PASSWORD, DEVICE_ID,
                                DEVELOPER_ID));
            }
        } else {
            connectionConfig.setCredentials(Credentials.porticoCredentials(USERNAME, LICENSE_ID, SITE_ID,
                    PASSWORD, DEVICE_ID));
        }
        connectionConfig.setConnectionMode(connType);
        connectionConfig.setSafEnabled(safSwitch.isChecked());
        connectionConfig.setSafExpirationInDays(5);
        connectionConfig.setProvisionalTransactionEnabled(provisionalTransactionSwitch.isChecked());
        connectionConfig.setSurchargeEnabled(surchargeSwitch.isChecked());
        connectionConfig.setSurchargePreTax(surchargePretaxSwitch.isChecked());
        if (!surchargeCustomPercent.getText().toString().isEmpty()) {
            connectionConfig.setSurchargePercent(getCustomSurchargePercent());
        }
        connectionConfig.setEnvironment(environmentSwitch.isChecked() ? Environment.PRODUCTION : Environment.TEST);
        connectionConfig.setGateway(gatewaySwitch.isChecked() ? GatewayType.TRANSIT : GatewayType.PORTICO);

        ApigeeConfig apigeeConfig = new ApigeeConfig()
                .appId(APIGEE_APP_ID)
                .appKey(APIGEE_APP_KEY)
                .certService(ApigeeConfig.CERT_SERVICE_CASTLES_DEV)
                .environment(ApigeeConfig.Environment.TEST)
                .renewalThresholdDays(366);

        connectionConfig.setApigeeConfig(apigeeConfig);
        return connectionConfig;
    }

    private float getCustomSurchargePercent() {
        String customPercent = surchargeCustomPercent.getText().toString();
        float floatValue;
        try {
            floatValue = Float.parseFloat(customPercent);
        } catch (NumberFormatException e) {
            e.printStackTrace();
            return 0;
        }
        return floatValue;
    }

    /**
     * Check the read location permission
     *
     * @return true if request permission is granted else return false
     */
    private boolean checkLocationPermission() {
        // final String permissionsRequired = Manifest.permission.ACCESS_FINE_LOCATION;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PermissionHelper.checkAndRequestPermissions(
                    this,
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.BLUETOOTH,
                    android.Manifest.permission.BLUETOOTH_ADMIN,
                    android.Manifest.permission.BLUETOOTH_CONNECT,
                    android.Manifest.permission.BLUETOOTH_SCAN,
                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    android.Manifest.permission.RECORD_AUDIO,
                    android.Manifest.permission.INTERNET
            );
        } else {
            // Permission management not supported on pre Android M devices
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(final int requestCode,
            @NonNull final String[] permissions,
            @NonNull final int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        PermissionHelper.onRequestPermissionsResult(this, requestCode, permissions, grantResults, this);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            for (int i = 0; i < permissions.length; i++) {
                checkPermissionResult(permissions[i], grantResults[i]);
            }
        }
    }

    //permission methods

    private void checkPermissionResult(String permission, int grantResult) {
        if (permission.equalsIgnoreCase(Manifest.permission.ACCESS_FINE_LOCATION)) {
            if (grantResult != PackageManager.PERMISSION_GRANTED) {
                //show toast
                Toast.makeText(this, getString(R.string.location_permission_necessary), Toast.LENGTH_SHORT).show();
            }
        }
    }

    public enum TransactionState {
        None,
        Processing,
        Complete
    }

    public static void setPuckTerminalDetails(TerminalInfo terminalInfo) {
        if (terminalInfo == null) {
            clearPuckTerminalDetails();
            return;
        }

        puck1000LastConnectionConfig = puck1000Device.getConnectionConfig();
        terminalType = asDisplayString(terminalInfo.getTerminalType());
        terminalSerialNumber = terminalInfo.getSerialNumber();
        terminalAppName = terminalInfo.getAppName();
        terminalAppVersion = terminalInfo.getAppVersion();
        firmwareVersion = terminalInfo.getFirmwareVersion();
        terminalModel = terminalInfo.getModel();
        terminalManufacturer = terminalInfo.getManufacturer();
        kernelVersion = terminalInfo.getKernelVersion();
        terminalBatteryLevel = asDisplayString(terminalInfo.getBatteryLevel());
    }

    private static String asDisplayString(Object value) {
        return value == null ? null : value.toString();
    }

    public static void clearPuckTerminalDetails() {
        terminalType = null;
        terminalSerialNumber = null;
        terminalAppName = null;
        terminalAppVersion = null;
        firmwareVersion = null;
        terminalModel = null;
        terminalManufacturer = null;
        kernelVersion = null;
        terminalBatteryLevel = null;
    }

}
