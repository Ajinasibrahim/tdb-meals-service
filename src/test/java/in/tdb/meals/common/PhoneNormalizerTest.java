package in.tdb.meals.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;

import org.junit.jupiter.api.Test;

class PhoneNormalizerTest {

    @Test
    void normalizeIndianMobile_tenDigitNumber_prefixesPlusNinetyOne() {
        // arrange / act
        String normalized = PhoneNormalizer.normalizeIndianMobile("9876543210");

        // assert
        assertThat(normalized).isEqualTo("+919876543210");
    }

    @Test
    void normalizeIndianMobile_withSpacesAndCountryCode_normalizesToE164() {
        // arrange / act
        String normalized = PhoneNormalizer.normalizeIndianMobile("+91 98765-43210");

        // assert
        assertThat(normalized).isEqualTo("+919876543210");
    }

    @Test
    void normalizeIndianMobile_invalidPrefixOrLength_throwsValidationFailed() {
        // arrange / act / assert
        assertThatThrownBy(() -> PhoneNormalizer.normalizeIndianMobile("1234567890"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> PhoneNormalizer.normalizeIndianMobile("98765"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_FAILED);
    }
}
