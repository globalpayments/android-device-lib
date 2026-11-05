package com.globalpayments.library.utilities;

import android.content.Context;

import androidx.core.util.Pair;

import com.tsys.payments.library.enums.TerminalError;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import timber.log.Timber;

public class FirmwareUpdateUtils {

    private static final String TAG = FirmwareUpdateUtils.class.getSimpleName();

    // Regex to match exactly 8 digits at the start of the string
    private final Pattern DATE_PATTERN = Pattern.compile("^\\d{8}");

    // Regex to match _V followed by X.X.X (numbers separated by dots)
    private final Pattern VERSION_PATTERN = Pattern.compile("\\d+\\.\\d+\\.\\d+");


    // Firmware assets bundled in the library module (library/src/main/assets/).
    private final String FW_INFO_ASSET = "puck_firmware_meta.json";
    private final String FW_ZIP_ASSET = "puck_firmware.zip";

    public JSONObject isUpdateRequired(Context context, String terminalFirmwareVersion) throws Exception {
        JSONObject info = getFirmwareJson(context);
        String bundledFirmwareVersion = info.optString("version", "");
        ExtractionResult bundledResult = extractDateAndVersion(bundledFirmwareVersion);
        Timber.tag(TAG).d("isUpdateRequired: bundledResult :: " + bundledResult);
        String bundledVersion = bundledResult != null ? bundledResult.version : bundledFirmwareVersion;
        ExtractionResult deviceResult = extractDateAndVersion(terminalFirmwareVersion);
        String deviceVersion = deviceResult != null ? deviceResult.version : null;
        Timber.tag(TAG).d("isUpdateRequired: bundledVersion : %s, deviceVersion : %s", bundledVersion, deviceVersion);

        if (isBundledVersionApplicable(bundledVersion, deviceVersion)) {
            Timber.tag(TAG).d("Connected PUCK firmware (" + deviceVersion + ") is OLDER than the bundled firmware (" + bundledVersion + ").");
            return info;
        } else {
            Timber.tag(TAG).d("Connected PUCK firmware (" + deviceVersion + ") is newer than the bundled firmware (" + bundledVersion + ").");
            return null;
        }
    }

    public Pair<TerminalError, String> handleFirmwareUpdate(Context context) throws Exception {
        // 3) Bundled version is equal or greater: extract firmware.zip from the
        //    library assets and resolve its on-disk path for the SDK.
        File firmwareZip = copyAssetToFile(context, new File(context.getExternalFilesDir(null), FW_ZIP_ASSET), FW_ZIP_ASSET);

        return new Pair<>(null, firmwareZip.getAbsolutePath());
    }

    private File copyAssetToFile(Context context, File dest, String assetName) throws IOException {
        File parent = dest.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (InputStream is = context.getAssets().open(assetName);
             OutputStream os = new FileOutputStream(dest)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = is.read(buffer)) != -1) {
                os.write(buffer, 0, read);
            }
        }
        return dest;
    }

    /**
     * Extracts the YYYYMMDD date from the start and the X.X.X version from the end of a string.
     *
     * @param input The input filename or string.
     * @return ExtractionResult object containing the found date and version, or null if formats don't match.
     */
    private ExtractionResult extractDateAndVersion(String input) {
        if (input == null || input.isEmpty()) {
            return null;
        }

        String extractedDate = null;
        String extractedVersion = null;

        // 1. Extract Date from the start
        Matcher dateMatcher = DATE_PATTERN.matcher(input);
        if (dateMatcher.find()) {
            extractedDate = dateMatcher.group();
        }

        // 2. Extract Version from the end
        Matcher versionMatcher = VERSION_PATTERN.matcher(input);
        if (versionMatcher.find()) {
            extractedVersion = versionMatcher.group();
        }

        // Return results if both components are successfully matched
        if (extractedDate != null && extractedVersion != null) {
            return new ExtractionResult(extractedDate, extractedVersion);
        }

        return null;
    }

    /**
     * Returns {@code true} when the firmware bundled in the library assets is equal to or
     * greater than the firmware currently running on the connected PUCK device.
     */
    public boolean isBundledVersionApplicable(String bundledVersion, String deviceVersion) {
        if (bundledVersion == null || bundledVersion.trim().isEmpty()) {
            return false;
        }
        if (deviceVersion == null || deviceVersion.trim().isEmpty()) {
            // Device version unknown: allow the bundled firmware.
            return true;
        }
        return compareVersions(bundledVersion, deviceVersion) > 0;
    }

    /**
     * Read the firmware metadata file & return the json
     *
     * @return firmware json data
     */
    public JSONObject getFirmwareJson(Context context) throws Exception {
        // 1) Read firmware metadata (firmware.json) bundled in the library assets.
        String firmwareJson;
        try (InputStream is = context.getAssets().open(FW_INFO_ASSET)) {
            firmwareJson = readStream(is);
        } catch (Exception e) {
            e.printStackTrace();
            return new JSONObject();
        }
        return new JSONObject(firmwareJson);
    }

    /**
     * Read input stream
     *
     * @param is InputStream to read from
     * @return the content of the InputStream as a String
     * @throws IOException if an I/O error occurs
     */
    private static String readStream(InputStream is) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = is.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toString("UTF-8");
    }

    /**
     * Compares two version strings.
     *
     * @param bundledVersion the firmware version bundled with the SDK
     * @param deviceVersion  the firmware version installed on the device connected
     * @return a negative integer, zero, or a positive integer as the bundledVersion
     * is less than, equal to, or greater than the deviceVersion
     */
    private static int compareVersions(String bundledVersion, String deviceVersion) {
        int[] bundledVersionArray = parseVersion(bundledVersion);
        int[] deviceVersionArray = parseVersion(deviceVersion);
        int length = Math.max(bundledVersionArray.length, deviceVersionArray.length);
        for (int i = 0; i < length; i++) {
            int pa = i < bundledVersionArray.length ? bundledVersionArray[i] : 0;
            int pb = i < deviceVersionArray.length ? deviceVersionArray[i] : 0;
            if (pa != pb) {
                return Integer.compare(pa, pb);
            }
        }
        return 0;
    }

    private static int[] parseVersion(String version) {
        // Keep digit groups only, ignoring prefixes/suffixes such as "V" or "_CTPAY".
        String[] parts = version.replaceAll("[^0-9.]", " ").trim().split("[.\\s]+");
        List<Integer> numbers = new ArrayList<>();
        for (String part : parts) {
            if (!part.isEmpty()) {
                try {
                    numbers.add(Integer.parseInt(part));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        int[] result = new int[numbers.size()];
        for (int i = 0; i < numbers.size(); i++) {
            result[i] = numbers.get(i);
        }
        return result;
    }


    /**
     * Determines whether the firmware's version is below 24, based on the complete firmware name.
     *
     * @param firmwareName the complete firmware name (e.g. "20240101_PUCK_..._V0.0.24")
     * @return {@code true} if the extracted version is less than 24, {@code false} otherwise
     */
    public boolean isTerminalVersionLessThan24(String firmwareName) {
        ExtractionResult result = extractDateAndVersion(firmwareName);
        if (result == null || result.version == null) {
            Timber.tag(TAG).d("isTerminalVersionLessThan24: Unable to extract version from firmware name: %s", firmwareName);
            return false;
        }
        int[] versionParts = parseVersion(result.version);
        if (versionParts.length < 3) {
            Timber.tag(TAG).d("isTerminalVersionLessThan24: Unable to parse version: %s", result.version);
            return false;
        }
        return versionParts[0] >= 0 && versionParts[1] >= 0 && versionParts[2] < 24;
    }

    public static class ExtractionResult {
        public final String date;
        public final String version;

        public ExtractionResult(String date, String version) {
            this.date = date;
            this.version = version;
        }
    }
}
