package de.speedbanking.iban;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.speedbanking.iban.NationalCheckDigitCalculators.NcdCalculatorBase;
import de.speedbanking.test.TestUtil;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigInteger;
import java.util.stream.Stream;

@SuppressWarnings({"checkstyle:MethodName", "PMD.LinguisticNaming"})
final class NationalCheckDigitCalculatorsTest {

    @DisplayName("Private constructor should throw UnsupportedOperationException")
    @Test
    void constructor_utilityClass_isPrivate() {
        TestUtil.assertConstructorIsPrivate(NationalCheckDigitCalculators.class);
    }

    static Stream<IbanRegistry> ncdCountries() {
        return IbanRegistry.ALL_COUNTRIES.stream()
            .filter(IbanRegistry::hasNationalCheckDigit);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("ncdCountries")
    void forCountry_ncdCountry_returnsCalculatorOfBaseCountry(IbanRegistry countryData) {
        NcdCalculatorBase calculator = (NcdCalculatorBase) NationalCheckDigitCalculators.forCountry(countryData);

        assertThat(calculator.countryData).isSameAs(countryData.getBaseCountry());
        assertThat(calculator.ncdComponent).isEqualTo(countryData.getBaseCountry().getNationalCheckDigitComponent());
        assertThat(calculator).hasToString("%s[%s, NCD %s]",
            calculator.name(), countryData.getBaseCountry().getCountryCode(), calculator.ncdComponent);
    }

    @ParameterizedTest(name = "[{index}] {0} -> {1}")
    @CsvSource(delimiter = '|', value = {
        "FR | FR",
        "GP | FR",
        "MC | FR",
        "SN | FR",
        "IT | IT",
        "SM | IT",
        "AO | Mod97RemainderOneNcdCalculator",
        "PT | Mod97RemainderOneNcdCalculator",
        "SE | NoOpNcdCalculator",
    })
    void forCountry_sharedAlgorithm_returnsAlgorithmClass(IbanRegistry countryData, String algorithm) {
        assertThat(((NcdCalculatorBase) NationalCheckDigitCalculators.forCountry(countryData)).name())
            .isEqualTo(algorithm);
    }

    @Test
    void constructor_countryWithoutNcd_throwsNullPointerException() {
        assertThatThrownBy(() -> new NationalCheckDigitCalculators.NoOpNcdCalculator(IbanRegistry.DE))
            .isExactlyInstanceOf(NullPointerException.class)
            .hasMessage("DE has no national check digit");
    }

    @Test
    void constructor_nullCountry_throwsNullPointerException() {
        assertThatThrownBy(() -> new NationalCheckDigitCalculators.NoOpNcdCalculator(null))
            .isExactlyInstanceOf(NullPointerException.class)
            .hasMessage("countryData must not be null");
    }

    @Test
    void forCountry_countryWithoutNcd_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> NationalCheckDigitCalculators.forCountry(IbanRegistry.DE))
            .isExactlyInstanceOf(IllegalArgumentException.class)
            .hasMessage("No national check digit algorithm for DE");
    }

    @ParameterizedTest(name = "[{index}] ''{0}'' -> {1}")
    @CsvSource(delimiter = '|', value = {
        "0 | 0",
        "9 | 9",
        "A | 1",
        "I | 9",
        "J | 1",
        "R | 9",
        "S | 2",
        "Z | 9",
        "a | 0",
        "- | 0",
    })
    void getFrenchRIBValue_character_returnsRibValue(char ch, int expected) {
        assertThat(NationalCheckDigitCalculators.getFrenchRIBValue(ch)).isEqualTo(expected);
    }

    // the running total is only reduced once it nears the long range, so inputs longer
    // than 18 digits must still match an exact BigInteger reference
    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
        "",
        "0",
        "999999999999999999",
        "9999999999999999999",
        "99999999999999999999999999999999999999999999999999999999999999999999",
        "ZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZ",
        "200410100505000013M02606",
        "30002005500000157845Z02"
    })
    void mod97French_input_matchesBigIntegerReference(String input) {
        assertThat(NationalCheckDigitCalculators.mod97French(input.toCharArray(), 0, input.length()))
            .isEqualTo(referenceFrenchRemainder(input));
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
        "SE4550000000058398257466",
        "SE4550000000058398257499",
        "TR330006100519786457841326"
    })
    void validateNationalCheckDigit_noOpCalculator_returnsTrue(String iban) {
        IbanRegistry countryData = IbanRegistry.valueOf(iban.substring(0, 2));
        assertThat(NationalCheckDigitCalculators.forCountry(countryData).validateNationalCheckDigit(iban.toCharArray()))
            .isTrue();
    }

    /**
     * Computes the French RIB Mod 97 remainder of the given characters with {@link BigInteger}.
     *
     * @param input the characters to convert, letters count as their single RIB digit
     * @return the remainder in {@code [0, 96]}
     */
    private static int referenceFrenchRemainder(String input) {
        StringBuilder digits = new StringBuilder("0");
        for (int i = 0; i < input.length(); i++) {
            digits.append(NationalCheckDigitCalculators.getFrenchRIBValue(input.charAt(i)));
        }
        return new BigInteger(digits.toString()).mod(BigInteger.valueOf(97)).intValue();
    }
}
