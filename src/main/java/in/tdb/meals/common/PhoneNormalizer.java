package in.tdb.meals.common;

import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;

import java.util.Map;
import java.util.regex.Pattern;

public final class PhoneNormalizer {

    private static final Pattern INDIAN_MOBILE_PATTERN = Pattern.compile("^[6-9]\\d{9}$");

    private PhoneNormalizer() {}

    public static String normalizeIndianMobile(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED,
                    "Phone number is required",
                    Map.of("phone", "must be a valid 10-digit Indian mobile number"));
        }
        String digitsOnly = rawPhone.trim().replaceAll("[\\s-]+", "");
        if (digitsOnly.startsWith("+91")) {
            digitsOnly = digitsOnly.substring(3);
        } else if (digitsOnly.startsWith("91") && digitsOnly.length() == 12) {
            digitsOnly = digitsOnly.substring(2);
        }
        if (!INDIAN_MOBILE_PATTERN.matcher(digitsOnly).matches()) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED,
                    "Invalid phone number format",
                    Map.of(
                            "phone",
                            "must be a valid 10-digit Indian mobile number (optional +91)"));
        }
        return "+91" + digitsOnly;
    }
}
