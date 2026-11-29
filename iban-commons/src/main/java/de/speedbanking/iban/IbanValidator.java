/*
 * Copyright © 2025-2026 Markus Spann, SpeedBankingDe
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.speedbanking.iban;

import static de.speedbanking.iban.IbanRegistry.MAX_IBAN_LENGTH;
import static de.speedbanking.iban.IbanRegistry.MIN_IBAN_LENGTH;
import static de.speedbanking.util.CharUtil.isDigitOrUpperCase;
import static de.speedbanking.util.CharUtil.isLowerCase;
import static de.speedbanking.util.CharUtil.isNotDigit;

import de.speedbanking.util.Mod97;
import de.speedbanking.util.UtilityClasses;

import java.util.stream.Stream;

/**
 * The core engine for <strong>International Bank Account Number (IBAN)</strong> validation.
 *
 * <h2>Validation pipeline</h2>
 * Every validation call follows a strict fail-fast sequence that aborts at the
 * first error detected:
 * <ol>
 *   <li><strong>Normalization</strong> - raw input is stripped of spaces and/or
 *       converted to uppercase into a thread-local buffer (no heap allocation).</li>
 *   <li><strong>Length check</strong> - overall length against ISO 13616 bounds.</li>
 *   <li><strong>Country lookup</strong> - two-letter code resolved via
 *       {@link IbanRegistry#getBaseEntryByCode(char, char)} using an O(1) array index.</li>
 *   <li><strong>Country length check</strong> - normalized length against the
 *       country-specific expected length.</li>
 *   <li><strong>BBAN structure check</strong> - country-specific digit/letter pattern
 *       via {@link CountryValidator#validateIban(char[])}.</li>
 *   <li><strong>ISO 7064 Mod 97-10</strong> - check digit verification, performed last
 *       as it is the most expensive step.</li>
 * </ol>
 *
 * <h2>Performance design</h2>
 * The hot validation path ({@link #isValid(CharSequence)}) is deliberately separated
 * from the diagnostic path ({@link #validate(CharSequence)}) to avoid object allocations
 * on the boolean fast-path.
 * <p>
 * Normalization writes directly into a pre-allocated {@link ThreadLocal} {@code char[]}
 * buffer ({@link #VALIDATION_BUFFER}), eliminating {@code char[]} allocations and GC
 * pressure even under high concurrency.
 * <p>
 * {@link String} inputs take a dedicated
 * {@link #normalize(String, int, char[], boolean, boolean)} overload.
 * The Java compiler resolves this overload statically via the {@link #isValid(String)}
 * and {@link #validate(String)} entry points, so callers passing {@link String} literals
 * or variables pay no runtime dispatch cost.
 * <p>
 * All internal loops in {@link CountryValidator} and {@link Mod97} operate directly on
 * {@code char[]} arrays. {@link CountryValidator} is a single final class whose checks are
 * derived from the BBAN pattern, which keeps the hot callsite monomorphic and allows
 * the JIT to inline aggressively.
 *
 * <h2>Thread safety</h2>
 * This class is thread-safe. The {@link #VALIDATION_BUFFER} thread-local isolates
 * mutable state per thread. All other fields are effectively immutable.
 *
 * @since 1.8.0
 */
public final class IbanValidator {

    /**
     * Return value for a failed Mod 97-10 calculation.
     * <p>
     * Delegates to {@link Mod97#INVALID_REMAINDER} for a consistent sentinel across the API.
     */
    static final int                         INVALID_MOD97            = Mod97.INVALID_REMAINDER;

    /** Sentinel value indicating a normalization or validation error. */
    @SuppressWarnings("EnumOrdinal")
    private static final int                 INPUT_ILLEGAL_CHARACTERS = -IbanValidationError.ILLEGAL_CHARACTERS.ordinal();

    /** Sentinel value indicating that the input length exceeded the maximum allowed bounds. */
    @SuppressWarnings("EnumOrdinal")
    private static final int                 INPUT_INCORRECT_LENGTH   = -IbanValidationError.INCORRECT_LENGTH.ordinal();

    /**
     * Internal cache of country-specific validators, indexed by the ordinal
     * of the {@link IbanRegistry} enumeration.
     * <p>
     * For performance optimization, this array contains pre-instantiated validators
     * for base countries only (where {@link IbanRegistry#isBaseCountry()} returns {@code true}).
     * Array positions corresponding to non-base countries are initialized with {@code null}.
     * <p>
     * This field is thread-safe as the array and its contained {@link CountryValidator}
     * instances are effectively immutable.
     */
    private static final CountryValidator[] VALIDATORS =
        Stream.of(IbanRegistry.values())
            .map(cd -> cd.isBaseCountry() ? new CountryValidator(cd) : null)
            .toArray(CountryValidator[]::new);

    /**
     * Internal thread-local buffer used to perform IBAN normalization and validation
     * without heap allocations.
     * <p>
     * To maximize throughput in high-concurrency or batch-processing scenarios, this
     * buffer allows the validator to copy and transform raw input (e.g., stripping spaces
     * or upper-casing) within the same memory area. Using a {@link ThreadLocal} ensures
     * thread-safety while avoiding the overhead of frequent {@code char[]} allocations
     * and the resulting garbage collection pressure.
     * <p>
     * The capacity is set to {@code MAX_IBAN_LENGTH}, the longest possible unformatted IBAN.
     */
    // an anonymous subclass, since ThreadLocal.withInitial needs Android API 26,
    // without the diamond operator, which anonymous classes only support from Java 9
    @SuppressWarnings("PMD.UseDiamondOperator")
    private static final ThreadLocal<char[]> VALIDATION_BUFFER = new ThreadLocal<char[]>() {
        @Override
        protected char[] initialValue() {
            return new char[MAX_IBAN_LENGTH];
        }
    };

    /**
     * Private constructor to prevent instantiation of this utility class.
     * @throws UnsupportedOperationException always
     */
    private IbanValidator() {
        throw UtilityClasses.cannotInstantiate(getClass());
    }

    /**
     * Removes the thread-local validation buffer for the calling thread.
     * <p>
     * Useful in managed thread pool environments (e.g. application servers)
     * to prevent potential classloader memory leaks upon thread recycling/shutdown.
     *
     * @since 1.8.9
     */
    public static void clearThreadLocal() {
        VALIDATION_BUFFER.remove();
    }

    /**
     * Returns the validator of the base country of the given registry entry.
     *
     * @param countryData the IBAN registry entry; must not be {@code null}
     * @return the {@link CountryValidator} of the base country; never {@code null}
     */
    @SuppressWarnings("EnumOrdinal")
    static CountryValidator getCountryValidator(IbanRegistry countryData) {
        return VALIDATORS[countryData.getBaseCountry().ordinal()];
    }

    /**
     * Normalizes a {@link CharSequence} into the provided output buffer.
     * <p>
     * Performs two optional transformations: stripping space characters and converting
     * lowercase ASCII letters to uppercase. By writing directly into a pre-allocated
     * buffer, this method avoids heap allocations in the validation hot-path.
     * <p>
     * Characters are read via {@code charAt()} - virtual dispatch whose cost depends on
     * the concrete type at the callsite. Prefer the {@link String} overload
     * ({@link #normalize(String, int, char[], boolean, boolean)}) wherever possible.
     *
     * @param input      the raw character sequence to normalize; must not be {@code null}
     * @param inputLen   the number of characters to process from the input
     * @param output     the destination array; must hold at least {@code inputLen} characters
     * @param allowSpace if {@code true}, space characters are silently omitted from the output
     * @param allowLower if {@code true}, lowercase ASCII {@code 'a'-'z'} are converted to uppercase
     * @return the number of characters written to {@code output},
     *         {@value #INPUT_INCORRECT_LENGTH} if the input exceeds {@value #MAX_IBAN_LENGTH} or
     *         {@value #INPUT_ILLEGAL_CHARACTERS} if an illegal character was encountered
     *
     * @since 1.8.5
     */
    static int normalize(CharSequence input, int inputLen,
        char[] output,
        boolean allowSpace, boolean allowLower) {

        if (!allowSpace && !allowLower) {
            if (inputLen > MAX_IBAN_LENGTH) {
                return INPUT_INCORRECT_LENGTH;
            }
            for (int i = 0; i < inputLen; i++) {
                output[i] = input.charAt(i);
                if (!isDigitOrUpperCase(output[i])) {
                    return INPUT_ILLEGAL_CHARACTERS;
                }
            }
            return inputLen;
        }

        int targetIdx = 0;
        for (int i = 0; i < inputLen; i++) {
            char c = input.charAt(i);
            if (isDigitOrUpperCase(c)) {
                if (targetIdx >= MAX_IBAN_LENGTH) {
                    return INPUT_INCORRECT_LENGTH;
                }
                output[targetIdx++] = c;
            } else if (allowLower && isLowerCase(c)) {
                if (targetIdx >= MAX_IBAN_LENGTH) {
                    return INPUT_INCORRECT_LENGTH;
                }
                output[targetIdx++] = (char) (c - 'a' + 'A');
            } else if (!allowSpace || c != ' ') {
                return INPUT_ILLEGAL_CHARACTERS;
            }
        }
        return targetIdx;
    }

    /**
     * {@link String}-optimized overload of {@link #normalize(CharSequence, int, char[], boolean, boolean)}.
     * <p>
     * The JIT compiler inlines {@link String#charAt(int)} to direct {@code char[]} array access,
     * so this overload avoids the virtual dispatch overhead of the {@link CharSequence} variant.
     * <p>
     * In the transformation path ({@code allowSpace} or {@code allowLower}), in-place editing
     * is safe because the write index {@code targetIdx} is always {@code ≤ i}, so no unread
     * position is ever overwritten.
     *
     * @param input      the raw {@link String} to normalize; must not be {@code null}
     * @param inputLen   the number of characters to process from the input
     * @param output     the destination array; must hold at least {@code inputLen} characters
     * @param allowSpace if {@code true}, space characters are silently omitted from the output
     * @param allowLower if {@code true}, lowercase ASCII {@code 'a'-'z'} are converted to uppercase
     * @return the number of characters written to {@code output},
     *         {@value #INPUT_INCORRECT_LENGTH} if the input exceeds {@value #MAX_IBAN_LENGTH} or
     *         {@value #INPUT_ILLEGAL_CHARACTERS} if an illegal character was encountered
     *
     * @since 1.8.5
     */
    static int normalize(String input, int inputLen,
        char[] output,
        boolean allowSpace, boolean allowLower) {

        if (!allowSpace && !allowLower) {
            if (inputLen > MAX_IBAN_LENGTH) {
                return INPUT_INCORRECT_LENGTH;
            }

            // Fast path: one combined pass - validate and copy simultaneously.
            // The JIT inlines String.charAt() to direct char[] array access,
            // and early exit on the first invalid character avoids processing
            // the rest of the input (critical for invalid-IBAN throughput).
            for (int i = 0; i < inputLen; i++) {
                output[i] = input.charAt(i);
                if (!isDigitOrUpperCase(output[i])) {
                    return INPUT_ILLEGAL_CHARACTERS;
                }
            }
            return inputLen;
        }

        // Transformation path: spaces stripped and/or lowercase converted.
        // In-place editing is safe because targetIdx <= i always holds,
        // so no unread position is ever overwritten.
        int targetIdx = 0;
        for (int i = 0; i < inputLen; i++) {
            char c = input.charAt(i);
            if (isDigitOrUpperCase(c)) {
                if (targetIdx >= MAX_IBAN_LENGTH) {
                    return INPUT_INCORRECT_LENGTH;
                }
                output[targetIdx++] = c;
            } else if (allowLower && isLowerCase(c)) {
                if (targetIdx >= MAX_IBAN_LENGTH) {
                    return INPUT_INCORRECT_LENGTH;
                }
                output[targetIdx++] = (char) (c - 'a' + 'A');
            } else if (!allowSpace || c != ' ') {
                return INPUT_ILLEGAL_CHARACTERS;
            }
        }
        return targetIdx;
    }

    /**
     * Performs a full IBAN validation and returns {@code true} if successful.
     * <p>
     * The validation process includes:
     * <ul>
     *   <li>Normalization based on {@link IbanConfig} (handling of spaces and casing)</li>
     *   <li>Basic length and format checks</li>
     *   <li>Country-specific length and BBAN structure validation via {@link IbanRegistry}</li>
     *   <li>ISO 7064 Mod 97-10 check digit verification</li>
     * </ul>
     * <p>
     * Unlike the {@code validate} methods, this path is optimized for speed and
     * does not allocate a result object. It always performs a full check against
     * the {@link IbanRegistry} to ensure the country code and length are valid.
     *
     * @param iban the IBAN character sequence to validate (may be unnormalized
     *             depending on {@link IbanConfig} settings)
     * @return {@code true} if the IBAN is valid according to all criteria, {@code false} otherwise
     * @see IbanConfig#isAllowSpace()
     * @see IbanConfig#isAllowLowercase()
     * @since 1.8.0
     */
    public static boolean isValid(CharSequence iban) {
        if (iban == null) {
            return false;
        }

        int len = iban.length();
        if (len < MIN_IBAN_LENGTH) {
            return false;
        }

        // normalize to shared char[] once - all downstream calls use direct array access
        char[] normIban = VALIDATION_BUFFER.get();
        IbanConfig config = IbanConfig.get();

        len = normalize(iban, len,
            normIban,
            config.allowsSpace(),
            config.allowsLowercase());

        if (len < MIN_IBAN_LENGTH) { // MIN_IBAN_LENGTH includes check for invalid input
            return false;
        }

        // country code: lookup ensures it consists of 2 uppercase letters
        IbanRegistry countryData = IbanRegistry.getBaseEntryByCode(normIban[0], normIban[1]);

        return countryData != null
            && len == countryData.getIbanLength()
            // BBAN structure check (country-specific)
            && getCountryValidator(countryData).validateIban(normIban, config.validatesNcd())
            && Mod97.isValid(normIban, len);
    }

    /**
     * {@link String}-optimized overload of {@link #isValid(CharSequence)}.
     * <p>
     * Resolved statically by the Java compiler when the caller passes a {@link String},
     * routing normalization through {@link #normalize(String, int, char[], boolean, boolean)}.
     *
     * @param iban the IBAN string to validate (may be unnormalized
     *             depending on {@link IbanConfig} settings)
     * @return {@code true} if the IBAN is valid according to all criteria, {@code false} otherwise
     * @see #isValid(CharSequence)
     * @since 1.8.5
     */
    public static boolean isValid(String iban) {
        if (iban == null) {
            return false;
        }

        int len = iban.length();
        if (len < MIN_IBAN_LENGTH) {
            return false;
        }

        char[] normIban = VALIDATION_BUFFER.get();
        IbanConfig config = IbanConfig.get();

        len = normalize(iban, len,
            normIban,
            config.allowsSpace(),
            config.allowsLowercase());

        if (len < MIN_IBAN_LENGTH || len > MAX_IBAN_LENGTH) {
            return false;
        }

        IbanRegistry countryData = IbanRegistry.getBaseEntryByCode(normIban[0], normIban[1]);

        return countryData != null
            && len == countryData.getIbanLength()
            && getCountryValidator(countryData).validateIban(normIban, config.validatesNcd())
            && Mod97.isValid(normIban, len);
    }

    /**
     * Validates the given IBAN using the default space configuration.
     * <p>
     * This is a convenience method that delegates to {@link #validate(CharSequence, boolean)}
     * using {@link IbanConfig#isAllowSpace()}.
     *
     * @param rawIban the IBAN character sequence to validate
     * @return an {@link IbanValidationResult} carrying either the normalized IBAN and
     *         country data (on success) or the failure reason (on failure)
     * @see #validate(CharSequence, boolean)
     * @since 1.8.0
     */
    static IbanValidationResult validate(CharSequence rawIban) {
        return validate(rawIban, IbanConfig.isAllowSpace());
    }

    /**
     * Performs a full IBAN validation and returns an {@link IbanValidationResult}.
     * <p>
     * This is the preferred method for factory methods (like {@code Iban.parse()})
     * as it aborts validation on the first failure and carries the normalized data
     * and country metadata on success, or the specific error reason on failure.
     *
     * @param rawIban    the IBAN character sequence to validate, potentially containing spaces
     * @param allowSpace whether to allow spaces during validation
     * @return an {@link IbanValidationResult} - never {@code null}
     * @since 1.8.5
     */
    static IbanValidationResult validate(CharSequence rawIban, boolean allowSpace) {
        if (rawIban == null) {
            return IbanValidationResult.invalid(IbanValidationError.EMPTY);
        }

        int rawLen = rawIban.length();
        if (rawLen == 0) {
            return IbanValidationResult.invalid(IbanValidationError.EMPTY);
        }

        IbanConfig config = IbanConfig.get();
        boolean allowLower = config.allowsLowercase();

        // normalize to char[] once - all downstream calls use direct array access
        char[] normIban = VALIDATION_BUFFER.get();

        int normLen = normalize(rawIban, rawLen,
            normIban,
            allowSpace, allowLower);

        if (normLen == INPUT_ILLEGAL_CHARACTERS) {
            return IbanValidationResult.invalid(IbanValidationError.ILLEGAL_CHARACTERS);
        }

        if (normLen < MIN_IBAN_LENGTH || normLen > MAX_IBAN_LENGTH) {
            return IbanValidationResult.invalid(
                normLen == 0 ? IbanValidationError.EMPTY : IbanValidationError.INCORRECT_LENGTH);
        }

        // country code: lookup ensures it consists of 2 uppercase letters
        IbanRegistry countryData = IbanRegistry.getBaseEntryByCode(normIban[0], normIban[1]);

        if (countryData == null) {
            return IbanValidationResult.invalid(IbanValidationError.INVALID_COUNTRY);
        }

        if (normLen != countryData.getIbanLength()) {
            return IbanValidationResult.invalid(IbanValidationError.INCORRECT_LENGTH_COUNTRY, countryData);
        }

        if (isNotDigit(normIban[IbanRegistry.INDEX_CHECK_DIGIT1])
            || isNotDigit(normIban[IbanRegistry.INDEX_CHECK_DIGIT2])) {
            return IbanValidationResult.invalid(IbanValidationError.INVALID_CHECK_DIGITS, countryData);
        }

        // check BBAN structure (country-specific)
        if (!getCountryValidator(countryData).validateIban(normIban, config.validatesNcd())) {
            return IbanValidationResult.invalid(IbanValidationError.INVALID_STRUCTURE, countryData);
        }

        // check Mod 97 (most expensive operation - performed last)
        if (!Mod97.isValid(normIban, normLen)) {
            return IbanValidationResult.invalid(IbanValidationError.INVALID_CHECKSUM, countryData);
        }

        /*
         * Create the success result.
         * Reuse the original input only if it was already normalized
         * (no space stripping, no lowercase conversion).
         * Otherwise, MUST create a stable copy from the transient validation buffer.
         */
        return IbanValidationResult.valid(
            !allowSpace && !allowLower
                ? rawIban
                : String.valueOf(normIban, 0, normLen),
            countryData);
    }

    /**
     * Validates an already normalized IBAN, uppercase and without spaces, up to and including
     * its BBAN structure, but not its checksum.
     * <p>
     * Used by {@link IbanBuilder} on its own working buffer, which avoids the copy into the
     * validation buffer, the checksum calculation and the result object of {@link #validate(CharSequence)}.
     *
     * @param iban the normalized IBAN, exactly as long as the IBAN; must not be {@code null}
     * @return the first validation error found, or {@code null} if the structure is valid
     * @since 1.8.12
     */
    static IbanValidationError validateStructure(char[] iban) {
        return validateStructure(iban, true);
    }

    /**
     * Like {@link #validateStructure(char[])}, but lets the caller skip the National Check Digit.
     *
     * @param iban     the normalized IBAN, exactly as long as the IBAN; must not be {@code null}
     * @param checkNcd whether to check the National Check Digit, subject to {@link IbanConfig#isValidateNcd()}
     * @return the first validation error found, or {@code null} if the structure is valid
     * @since 1.8.15
     */
    static IbanValidationError validateStructure(char[] iban, boolean checkNcd) {
        if (iban.length < MIN_IBAN_LENGTH || iban.length > MAX_IBAN_LENGTH) {
            return IbanValidationError.INCORRECT_LENGTH;
        }

        IbanRegistry countryData = IbanRegistry.getBaseEntryByCode(iban[0], iban[1]);
        if (countryData == null) {
            return IbanValidationError.INVALID_COUNTRY;
        } else if (iban.length != countryData.getIbanLength()) {
            return IbanValidationError.INCORRECT_LENGTH_COUNTRY;
        } else if (isNotDigit(iban[IbanRegistry.INDEX_CHECK_DIGIT1]) || isNotDigit(iban[IbanRegistry.INDEX_CHECK_DIGIT2])) {
            return IbanValidationError.INVALID_CHECK_DIGITS;
        }
        CountryValidator validator = getCountryValidator(countryData);
        if (checkNcd ? !validator.validateIban(iban) : !validator.validateBbanPattern(iban)) {
            return IbanValidationError.INVALID_STRUCTURE;
        }
        return null;
    }

    /**
     * {@link String}-optimized overload of {@link #validate(CharSequence)}.
     * <p>
     * Resolved statically by the Java compiler when the caller passes a {@link String},
     * routing normalization through {@link #normalize(String, int, char[], boolean, boolean)}.
     *
     * @param rawIban the IBAN string to validate
     * @return an {@link IbanValidationResult} - never {@code null}
     * @see #validate(CharSequence)
     * @since 1.8.5
     */
    static IbanValidationResult validate(String rawIban) {
        return validate(rawIban, IbanConfig.isAllowSpace());
    }

    /**
     * {@link String}-optimized overload of {@link #validate(CharSequence, boolean)}.
     * <p>
     * Resolved statically by the Java compiler when the caller passes a {@link String},
     * routing normalization through {@link #normalize(String, int, char[], boolean, boolean)}.
     *
     * @param rawIban    the IBAN string to validate, potentially containing spaces
     * @param allowSpace whether to allow spaces during validation
     * @return an {@link IbanValidationResult} - never {@code null}
     * @see #validate(CharSequence, boolean)
     * @since 1.8.5
     */
    static IbanValidationResult validate(String rawIban, boolean allowSpace) {
        if (rawIban == null) {
            return IbanValidationResult.invalid(IbanValidationError.EMPTY);
        }

        int rawLen = rawIban.length();
        if (rawLen == 0) {
            return IbanValidationResult.invalid(IbanValidationError.EMPTY);
        }

        IbanConfig config = IbanConfig.get();
        boolean allowLower = config.allowsLowercase();

        char[] normIban = VALIDATION_BUFFER.get();

        int normLen = normalize(rawIban, rawLen,
            normIban,
            allowSpace, allowLower);

        if (normLen == INPUT_ILLEGAL_CHARACTERS) {
            return IbanValidationResult.invalid(IbanValidationError.ILLEGAL_CHARACTERS);
        }

        if (normLen < MIN_IBAN_LENGTH || normLen > MAX_IBAN_LENGTH) {
            return IbanValidationResult.invalid(
                normLen == 0 ? IbanValidationError.EMPTY : IbanValidationError.INCORRECT_LENGTH);
        }

        IbanRegistry countryData = IbanRegistry.getBaseEntryByCode(normIban[0], normIban[1]);

        if (countryData == null) {
            return IbanValidationResult.invalid(IbanValidationError.INVALID_COUNTRY);
        }

        if (normLen != countryData.getIbanLength()) {
            return IbanValidationResult.invalid(IbanValidationError.INCORRECT_LENGTH_COUNTRY, countryData);
        }

        if (isNotDigit(normIban[IbanRegistry.INDEX_CHECK_DIGIT1])
            || isNotDigit(normIban[IbanRegistry.INDEX_CHECK_DIGIT2])) {
            return IbanValidationResult.invalid(IbanValidationError.INVALID_CHECK_DIGITS, countryData);
        }

        if (!getCountryValidator(countryData).validateIban(normIban, config.validatesNcd())) {
            return IbanValidationResult.invalid(IbanValidationError.INVALID_STRUCTURE, countryData);
        }

        if (!Mod97.isValid(normIban, normLen)) {
            return IbanValidationResult.invalid(IbanValidationError.INVALID_CHECKSUM, countryData);
        }

        return IbanValidationResult.valid(
            !allowSpace && !allowLower
                ? rawIban
                : String.valueOf(normIban, 0, normLen),
            countryData);
    }

    /**
     * Delegates to {@link Mod97#isValid(CharSequence)}.
     *
     * @param iban the normalized IBAN {@link CharSequence} (uppercase, no spaces)
     * @return {@code true} if the checksum is valid
     */
    public static boolean isMod97Valid(CharSequence iban) {
        return Mod97.isValid(iban);
    }

    /**
     * Calculates the ISO 7064 Mod 97-10 remainder for a normalized IBAN {@link CharSequence},
     * applying the standard rearrangement step (BBAN first, then the 4-character header).
     * <p>
     * Operates directly on the {@link CharSequence} - zero heap allocations for
     * {@link String} and {@link StringBuilder} inputs.
     * Delegates to {@link Mod97#calculate(CharSequence)}.
     *
     * @param iban the normalized IBAN {@link CharSequence} (uppercase, no spaces)
     * @return the remainder (0-96), or {@link #INVALID_MOD97} on invalid input
     */
    public static int calculateMod97(CharSequence iban) {
        if (iban == null) {
            return INVALID_MOD97;
        }

        int len = iban.length();

        if (len < MIN_IBAN_LENGTH || len > MAX_IBAN_LENGTH) {
            return INVALID_MOD97;
        }

        return Mod97.calculate(iban);
    }

}
