package com.globalpayments.library.utilities;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FirmwareDataExtractorUtils {

    // Regex to match exactly 8 digits at the start of the string
    private static final Pattern DATE_PATTERN = Pattern.compile("^\\d{8}");

    // Regex to match _V followed by X.X.X (numbers separated by dots) at the very end
    private static final Pattern VERSION_PATTERN = Pattern.compile("_V(\\d+\\.\\d+\\.\\d+)$");

    public static class ExtractionResult {
        public final String date;
        public final String version;

        public ExtractionResult(String date, String version) {
            this.date = date;
            this.version = version;
        }
    }

    /**
     * Extracts the YYYYMMDD date from the start and the X.X.X version from the end of a string.
     *
     * @param input The input filename or string.
     * @return ExtractionResult object containing the found date and version, or null if formats don't match.
     */
    public static ExtractionResult extractDateAndVersion(String input) {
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
            extractedVersion = versionMatcher.group(1); // Group 1 captures just the x.x.x part
        }

        // Return results if both components are successfully matched
        if (extractedDate != null && extractedVersion != null) {
            return new ExtractionResult(extractedDate, extractedVersion);
        }

        return null;
    }
}
