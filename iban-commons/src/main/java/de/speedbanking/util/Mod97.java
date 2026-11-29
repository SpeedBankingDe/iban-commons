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
package de.speedbanking.util;

import static java.util.Objects.requireNonNull;

/**
 * Utility class implementing the <strong>ISO 7064 Mod 97-10</strong> checksum algorithm.
 * <p>
 * This algorithm is used by the <strong>ISO 13616 IBAN standard</strong> and by
 * other financial identifiers such as the SEPA Creditor Identifier (CI).
 * The core computation replaces each uppercase letter {@code A-Z} with its two-digit
 * numeric equivalent ({@code A=10, B=11, ..., Z=35}) and then computes the remainder
 * of the resulting integer modulo {@value #MODULUS}.
 *
 * <h2>IBAN-style calculation (with rearrangement)</h2>
 * {@link #calculate(CharSequence)} and {@link #calculate(char[])} implement
 * the <em>rearrangement step</em> mandated by ISO 13616: the four-character
 * header (country code + check digits at positions 0-3) is processed <em>last</em>,
 * after the BBAN (positions 4 onwards).  A valid IBAN yields a remainder of exactly
 * {@link #VALID_REMAINDER} ({@value #VALID_REMAINDER}).
 *
 * <h2>General-purpose calculation (no rearrangement)</h2>
 * {@link #calculateRange(char[], int, int)} processes a contiguous sub-range of a
 * character array without any rearrangement.  This variant is used internally for
 * National Check Digit (NCD) calculations that operate on BBAN sub-sequences.
 *
 * <h2>Return value on invalid input</h2>
 * Both {@code calculate} variants return {@link #INVALID_REMAINDER}
 * ({@value #INVALID_REMAINDER}) when the input is {@code null} or contains a
 * character that is neither a digit {@code '0'-'9'} nor an uppercase letter
 * {@code 'A'-'Z'}.  Callers must treat this sentinel as a validation failure.
 *
 * <h2>Usage examples</h2>
 * <pre>{@code
 * // Validate an IBAN checksum
 * boolean valid = Mod97.isValid("DE91100000000123456789");
 *
 * // Compute the raw remainder for diagnostics
 * int remainder = Mod97.calculate("DE91100000000123456789"); // -> 1
 *
 * // Calculate the remainder of a BBAN sub-sequence (e.g. for NCD computation)
 * char[] iban = "DE91100000000123456789".toCharArray();
 * int r = Mod97.calculateRange(iban, 4, iban.length - 4);
 * }</pre>
 *
 * @since 1.8.5
 *
 * @see <a href="https://www.iso.org/standard/31531.html">ISO 7064:2003</a>
 * @see <a href="https://www.swift.com/standards/data-standards/iban-international-bank-account-number">SWIFT IBAN</a>
 */
public final class Mod97 {

    /**
     * The modulus used in the ISO 7064 Mod 97-10 algorithm ({@value}).
     */
    public static final int  MODULUS           = 97;

    /**
     * The remainder that indicates a valid IBAN under ISO 7064 Mod 97-10 ({@value}).
     * <p>
     * A correctly constructed IBAN, when processed by {@link #calculate(CharSequence)},
     * always produces this value.
     */
    public static final int  VALID_REMAINDER   = 1;

    /**
     * Sentinel value returned by {@link #calculate} variants when the input is
     * {@code null} or contains an illegal character ({@value}).
     * <p>
     * This value is outside the valid remainder range {@code [0, 96]} and can therefore
     * never arise from a legitimate calculation.  Callers should treat it as a
     * hard validation failure without further inspection.
     */
    public static final int  INVALID_REMAINDER = -1;

    /**
     * The number of characters in the IBAN header (country code + check digits)
     * that are moved to the end during the rearrangement step ({@value}).
     */
    private static final int HEADER_LENGTH     = 4;

    /**
     * Zero-based index of the header's first check digit character ({@value}).
     */
    private static final int CHECK_DIGIT_INDEX_1 = 2;

    /**
     * Zero-based index of the header's second check digit character ({@value}).
     */
    private static final int CHECK_DIGIT_INDEX_2 = 3;

    /**
     * Minimum value a genuine IBAN check digit can take ({@value}).
     * <p>
     * By construction, {@code checkDigit = 98 - (N mod 97)} where {@code N mod 97}
     * lies in {@code [0, 96]}, so a correctly generated check digit always lies in
     * {@code [MIN_CHECK_DIGIT_VALUE, MAX_CHECK_DIGIT_VALUE]}. The values {@code 00}
     * and {@code 01} can therefore never occur in a legitimately generated IBAN -
     * a string carrying one of them can coincidentally still satisfy
     * {@link #VALID_REMAINDER} for its BBAN, which is why this range is checked
     * separately rather than relying on the remainder alone.
     */
    public static final int  MIN_CHECK_DIGIT_VALUE = 2;

    /**
     * Maximum value a genuine IBAN check digit can take ({@value}).
     * @see #MIN_CHECK_DIGIT_VALUE
     */
    public static final int  MAX_CHECK_DIGIT_VALUE = 98;

    /**
     * Upper bound of the unreduced running total in {@link #accumulate(long, char)}.
     * <p>
     * Any total below it still fits into a {@code long} after appending a letter
     * ({@code total * 100 + 35}), so the expensive modulo operation can be deferred
     * until the total reaches this bound.
     */
    private static final long REDUCE_THRESHOLD = (Long.MAX_VALUE - 35) / 100;

    /**
     * Private constructor - utility class, not instantiable.
     * @throws UnsupportedOperationException always
     */
    private Mod97() {
        throw UtilityClasses.cannotInstantiate(getClass());
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Accumulates a single character into a running Mod 97 total.
     * Returns {@link #INVALID_REMAINDER} if {@code c} is not a digit or uppercase letter.
     *
     * <p>Digits contribute one decimal place ({@code total * 10 + digit}).
     * Letters contribute two decimal places ({@code total * 100 + (c - 'A' + 10)}),
     * mapping {@code A=10 ... Z=35}.
     *
     * <p>The total is only reduced modulo {@value #MODULUS} once it reaches
     * {@link #REDUCE_THRESHOLD}, roughly every 16 digits instead of on every character.
     * Callers must therefore reduce the final total themselves.
     *
     * @param total running total before this character, non-negative and below {@link #REDUCE_THRESHOLD}
     * @param c     the character to accumulate
     * @return updated total in {@code [0, REDUCE_THRESHOLD)}, or {@link #INVALID_REMAINDER}
     */
    private static long accumulate(long total, char c) {
        long next;
        if (c >= '0' && c <= '9') {
            next = total * 10 + (c - '0');
        } else if (c >= 'A' && c <= 'Z') {
            next = total * 100 + (c - 'A' + 10);
        } else {
            return INVALID_REMAINDER;
        }
        return next < REDUCE_THRESHOLD ? next : next % MODULUS;
    }

    /**
     * Returns {@code true} if the two given characters form a check digit value
     * that a genuine IBAN can actually carry, i.e. two decimal digits in
     * {@code [MIN_CHECK_DIGIT_VALUE, MAX_CHECK_DIGIT_VALUE]}.
     *
     * @param c1 the first check digit character (tens place)
     * @param c2 the second check digit character (ones place)
     * @return {@code true} if both characters are digits and their combined value
     *         lies in the valid range
     */
    private static boolean hasValidCheckDigitRange(char c1, char c2) {
        if (c1 < '0' || c1 > '9' || c2 < '0' || c2 > '9') {
            return false;
        }
        int value = (c1 - '0') * 10 + (c2 - '0');
        return value >= MIN_CHECK_DIGIT_VALUE && value <= MAX_CHECK_DIGIT_VALUE;
    }

    // -------------------------------------------------------------------------
    // IBAN-style calculation
    // -------------------------------------------------------------------------

    /**
     * Calculates the ISO 7064 Mod 97-10 remainder for a normalized IBAN character array,
     * applying the standard rearrangement step defined by ISO 13616.
     * <p>
     * The first four characters (country code and check digits) are processed last.
     * Internally, this is implemented as a two-pass iteration:
     * <ol>
     *   <li>BBAN part (index {@value #HEADER_LENGTH} to end)</li>
     *   <li>Header (index {@code 0} to {@value #HEADER_LENGTH}-1)</li>
     * </ol>
     *
     * <p><b>Input requirements:</b>
     * <ul>
     *   <li>Uppercase letters only ({@code A-Z})</li>
     *   <li>Digits ({@code 0-9})</li>
     *   <li>No whitespace or separators</li>
     * </ul>
     *
     * <p><b>Performance characteristics:</b>
     * <ul>
     *   <li>No intermediate allocations</li>
     *   <li>Linear memory access</li>
     *   <li>No modulo operation for index calculation</li>
     * </ul>
     *
     * @param input    the character array containing the normalized IBAN;
     *                 may be {@code null}
     * @param inputLen the number of characters to process; if {@code <= 0},
     *                 {@code input.length} is used
     *
     * @return the remainder in the range {@code [0, 96]}, or
     *         {@link #INVALID_REMAINDER} if:
     *         <ul>
     *           <li>{@code input} is {@code null}</li>
     *           <li>length is less than {@value #HEADER_LENGTH}</li>
     *           <li>an illegal character is encountered</li>
     *         </ul>
     *
     * @since 1.8.5
     */
    public static int calculate(char[] input, int inputLen) {
        if (input == null) {
            return INVALID_REMAINDER;
        }

        int len = inputLen > 0 ? inputLen : input.length;
        if (len < HEADER_LENGTH) {
            return INVALID_REMAINDER;
        }

        long total = 0;

        // 1. BBAN (index 4..end)
        for (int i = HEADER_LENGTH; i < len; i++) {
            total = accumulate(total, input[i]);
            if (total == INVALID_REMAINDER) {
                return INVALID_REMAINDER;
            }
        }

        // 2. Header (index 0..3)
        for (int i = 0; i < HEADER_LENGTH; i++) {
            total = accumulate(total, input[i]);
            if (total == INVALID_REMAINDER) {
                return INVALID_REMAINDER;
            }
        }

        return (int) (total % MODULUS);
    }

    /**
     * Calculates the ISO 7064 Mod 97-10 remainder for a normalized IBAN character array.
     * <p>
     * This is a convenience wrapper for {@link #calculate(char[], int)} using the
     * full array length.
     *
     * @param input the normalized IBAN character array; may be {@code null}
     * @return the remainder in the range {@code [0, 96]}, or
     *         {@link #INVALID_REMAINDER} on invalid input
     *
     * @see #calculate(char[], int)
     */
    public static int calculate(char[] input) {
        if (input == null) {
            return INVALID_REMAINDER;
        }
        return calculate(input, input.length);
    }

    /**
     * Calculates the ISO 7064 Mod 97-10 remainder for a normalized IBAN character sequence,
     * applying the standard rearrangement step defined by ISO 13616.
     * <p>
     * Semantically equivalent to {@link #calculate(char[], int)}, but operates on a
     * {@link CharSequence} to avoid copying when working with {@link String} or
     * {@link StringBuilder}.
     *
     * <p><b>Input requirements:</b>
     * <ul>
     *   <li>Uppercase letters only ({@code A-Z})</li>
     *   <li>Digits ({@code 0-9})</li>
     *   <li>No whitespace or separators</li>
     * </ul>
     *
     * @param iban the normalized IBAN character sequence; may be {@code null}
     * @return the remainder in the range {@code [0, 96]}, or
     *         {@link #INVALID_REMAINDER} if the input is invalid
     *
     * @since 1.8.5
     */
    public static int calculate(CharSequence iban) {
        if (iban == null) {
            return INVALID_REMAINDER;
        }

        int len = iban.length();
        if (len < HEADER_LENGTH) {
            return INVALID_REMAINDER;
        }

        long total = 0;

        // 1. BBAN
        for (int i = HEADER_LENGTH; i < len; i++) {
            total = accumulate(total, iban.charAt(i));
            if (total == INVALID_REMAINDER) {
                return INVALID_REMAINDER;
            }
        }

        // 2. Header
        for (int i = 0; i < HEADER_LENGTH; i++) {
            total = accumulate(total, iban.charAt(i));
            if (total == INVALID_REMAINDER) {
                return INVALID_REMAINDER;
            }
        }

        return (int) (total % MODULUS);
    }

    // -------------------------------------------------------------------------
    // General-purpose calculation
    // -------------------------------------------------------------------------

    /**
     * Calculates the ISO 7064 Mod 97-10 remainder for a contiguous sub-range of a
     * character array, <em>without</em> any rearrangement step.
     * <p>
     * Operates directly on the {@code char[]} - no wrapper allocation, no virtual dispatch.
     * Semantically equivalent to {@link #calculateRange(CharSequence, int, int)} but
     * faster on paths where the data is already available as an array.
     *
     * @param data   the source character array; must not be {@code null}
     * @param offset start index within {@code data} (inclusive)
     * @param length number of characters to process
     * @return the remainder in the range {@code [0, 96]};
     *         or {@link #INVALID_REMAINDER} if an illegal character is encountered
     * @throws NullPointerException      if {@code data} is {@code null}
     * @throws IndexOutOfBoundsException if {@code offset} or {@code offset + length}
     *                                   are outside the array bounds
     *
     * @since 1.8.5
     */
    public static int calculateRange(char[] data, int offset, int length) {
        requireNonNull(data, "Data must not be null");

        if (offset < 0 || length < 0 || offset + length > data.length) {
            throw new IndexOutOfBoundsException(
                String.format("Invalid range (offset: %d, length: %d) for sequence length %d",
                    offset, length, data.length));
        }

        long remainder = 0;
        for (int i = 0; i < length; i++) {
            remainder = accumulate(remainder, data[offset + i]);
            if (remainder == INVALID_REMAINDER) {
                return INVALID_REMAINDER;
            }
        }
        return (int) (remainder % MODULUS);
    }

    /**
     * Calculates the ISO 7064 Mod 97-10 remainder for a contiguous sub-range of a
     * character sequence, <em>without</em> any rearrangement step.
     * <p>
     * Delegates to {@link #calculateRange(char[], int, int)} after converting the
     * subsequence to a temporary char array.  This keeps the character-classification
     * logic in a single place ({@link #accumulate}).
     *
     * @param data   the source character sequence; must not be {@code null}
     * @param offset start index within {@code data} (inclusive)
     * @param length number of characters to process
     * @return the remainder in the range {@code [0, 96]};
     *         or {@link #INVALID_REMAINDER} if an illegal character is encountered
     * @throws NullPointerException      if {@code data} is {@code null}
     * @throws IndexOutOfBoundsException if {@code offset} or {@code offset + length}
     *                                   are outside the sequence bounds
     *
     * @since 1.8.5
     */
    public static int calculateRange(CharSequence data, int offset, int length) {
        requireNonNull(data, "Data must not be null");

        if (offset < 0 || length < 0 || offset + length > data.length()) {
            throw new IndexOutOfBoundsException(
                String.format("Invalid range (offset: %d, length: %d) for sequence length %d",
                    offset, length, data.length()));
        }

        long remainder = 0;
        for (int i = 0; i < length; i++) {
            remainder = accumulate(remainder, data.charAt(offset + i));
            if (remainder == INVALID_REMAINDER) {
                return INVALID_REMAINDER;
            }
        }
        return (int) (remainder % MODULUS);
    }

    // -------------------------------------------------------------------------
    // Convenience boolean wrappers
    // -------------------------------------------------------------------------

    /**
     * Returns {@code true} if the ISO 7064 Mod 97-10 remainder of the given IBAN
     * character array equals {@link #VALID_REMAINDER} ({@value #VALID_REMAINDER}).
     * <p>
     * This is equivalent to:
     * <pre>{@code
     * calculate(iban) == VALID_REMAINDER
     * }</pre>
     *
     *
     * @param iban the normalized IBAN character array (uppercase, no spaces)
     * @return {@code true} if the checksum is valid
     *
     * @since 1.8.5
     */
    public static boolean isValid(char[] iban) {
        return iban != null && iban.length >= HEADER_LENGTH
            && hasValidCheckDigitRange(iban[CHECK_DIGIT_INDEX_1], iban[CHECK_DIGIT_INDEX_2])
            && calculate(iban) == VALID_REMAINDER;
    }

    /**
     * Returns {@code true} if the ISO 7064 Mod 97-10 remainder of the given IBAN
     * character array segment equals {@link #VALID_REMAINDER} ({@value #VALID_REMAINDER}).
     * <p>
     * This variant is optimized for use with shared or pooled buffers where only
     * a specific portion of the array contains the IBAN to be validated; {@code length}
     * may therefore be less than {@code iban.length}, but never more - a {@code length}
     * exceeding the array's actual size is treated as invalid input rather than read
     * out of bounds.
     *
     * @param iban   the normalized IBAN character array
     * @param length the number of characters to process from the array; if it exceeds
     *               {@code iban.length}, this method returns {@code false}
     * @return {@code true} if the checksum is valid, {@code false} otherwise
     *
     * @since 1.8.5
     */
    public static boolean isValid(char[] iban, int length) {
        return iban != null && length >= HEADER_LENGTH && length <= iban.length
            && hasValidCheckDigitRange(iban[CHECK_DIGIT_INDEX_1], iban[CHECK_DIGIT_INDEX_2])
            && calculate(iban, length) == VALID_REMAINDER;
    }

    /**
     * Returns {@code true} if the ISO 7064 Mod 97-10 remainder of the given IBAN
     * character sequence equals {@link #VALID_REMAINDER} ({@value #VALID_REMAINDER}).
     * <p>
     * Equivalent to {@code calculate(iban) == VALID_REMAINDER}.
     *
     * @param iban the normalized IBAN character sequence (uppercase, no spaces)
     * @return {@code true} if the checksum is valid
     *
     * @since 1.8.5
     */
    public static boolean isValid(CharSequence iban) {
        return iban != null && iban.length() >= HEADER_LENGTH
            && hasValidCheckDigitRange(iban.charAt(CHECK_DIGIT_INDEX_1), iban.charAt(CHECK_DIGIT_INDEX_2))
            && calculate(iban) == VALID_REMAINDER;
    }

}
