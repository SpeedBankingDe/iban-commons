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

import static de.speedbanking.util.Country.*;

import static java.util.Objects.requireNonNull;

import de.speedbanking.util.Country;
import de.speedbanking.util.Mod97;
import de.speedbanking.util.UtilityClasses;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * Container class for all {@link NationalCheckDigitCalculator} implementations.
 * <p>
 * Contains all National Check Digit (NCD) algorithms used in IBAN structures. Each algorithm
 * is implemented once and shared by all countries using it, e.g. the French Cle RIB by France,
 * Monaco, Tunisia and several West-African countries. The calculator for a country is
 * obtained via {@link #forCountry(IbanRegistry)}, which passes the country to the calculator's
 * constructor.
 * <p>
 * The country-specific algorithms are static methods named after the country defining them,
 * e.g. {@link #fr(NcdCalculatorBase, char[])}, and run inside an {@link AlgorithmNcdCalculator}.
 * Static methods instead of one class per algorithm keep the jar small.
 *
 * <h3>Class hierarchy</h3>
 * <pre>
 * NationalCheckDigitCalculator            (interface)
 * └── NcdCalculatorBase                   (abstract, holds countryData, default validate)
 *     ├── AlgorithmNcdCalculator          (delegates to al, be, ee, es, fi, fr, ...)
 *     ├── NoOpNcdCalculator               (no NCD validation, passthrough)
 *     └── Mod97RemainderOneNcdCalculator  (ISO 7064 MOD 97-10, remainder == 1)
 * </pre>
 *
 * @since 1.8.5
 *
 * @see NationalCheckDigitCalculator
 * @see NcdCalculatorBase
 * @see Mod97RemainderOneNcdCalculator
 */
@SuppressWarnings("checkstyle:VisibilityModifier")
final class NationalCheckDigitCalculators {

    /** IBAN index at which the BBAN starts (always 4: country code + 2 check digits). */
    private static final int BBAN_START               = IbanRegistry.INDEX_BBAN;

    /** Modulus used by ISO 7064 MOD 97-10 algorithms. */
    private static final int MODULO_BASE              = 97;

    /**
     * Magic constant for the MOD 97-10 NCD formula: {@code NCD = 98 - remainder}.
     * Equals {@code MODULO_BASE + 1}.
     */
    private static final int CHECK_DIGIT_MAGIC_NUMBER = 98;

    /**
     * Upper bound of the unreduced running total in {@link #mod97French(char[], int, int)}.
     * <p>
     * Any total below it still fits into a {@code long} after appending a digit
     * ({@code total * 10 + 9}), so the modulo operation can be deferred until the total
     * reaches this bound.
     */
    private static final long FR_REDUCE_THRESHOLD     = (Long.MAX_VALUE - 9) / 10;

    /** Cache for single digits '0' through '9' as arrays. */
    private static final char[][] DIGIT_CACHE =
        IntStream.range(0, 10)
            .mapToObj(i -> new char[] {(char) ('0' + i)})
            .toArray(char[][]::new);

    /** Cache for two-digit character arrays "00" through "99". */
    private static final char[][] TWO_DIGIT_CACHE =
        IntStream.range(0, 100)
            .mapToObj(i -> new char[] {
                (char) ('0' + (i / 10)),
                (char) ('0' + (i % 10))
            })
            .toArray(char[][]::new);

    /** Cache for single uppercase letters 'A' through 'Z' as arrays. */
    private static final char[][] LETTER_CACHE =
        IntStream.range(0, 26)
            .mapToObj(i -> new char[] {(char) ('A' + i)})
            .toArray(char[][]::new);

    /** Weights of the Albanian algorithm, see {@link #al(NcdCalculatorBase, char[])}. */
    private static final int[] AL_WEIGHTS = {9, 7, 3, 1, 9, 7, 3};

    /** Weights of the Estonian algorithm, see {@link #ee(NcdCalculatorBase, char[])}. */
    private static final int[] EE_WEIGHTS = {7, 3, 1};

    /** Weights of the Spanish algorithm, see {@link #es(NcdCalculatorBase, char[])}. */
    private static final int[] ES_WEIGHTS = {1, 2, 4, 8, 5, 10, 9, 7, 3, 6};

    /** Weights of the Finnish algorithm, see {@link #fi(NcdCalculatorBase, char[])}. */
    private static final int[] FI_WEIGHTS = {2, 1};

    /** Weights of the Hungarian algorithm, see {@link #hu(NcdCalculatorBase, char[])}. */
    private static final int[] HU_WEIGHTS = {9, 7, 3, 1};

    /** Weights of the Norwegian algorithm, see {@link #no(NcdCalculatorBase, char[])}. */
    private static final int[] NO_WEIGHTS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    /**
     * Lookup table of the Italian algorithm for characters at <em>odd</em> positions (1-based).
     * Index 0-9 covers digits {@code '0'-'9'}; index 10-35 covers letters {@code 'A'-'Z'}.
     */
    private static final int[] IT_ODD_MAP = {
        1, 0, 5, 7, 9, 13, 15, 17, 19, 21, // '0' - '9'
        1, 0, 5, 7, 9, 13, 15, 17, 19, 21, // 'A' - 'J'
        2, 4, 18, 20, 11, 3, 6, 8, 12, 14, // 'K' - 'T'
        16, 10, 22, 25, 24, 23             // 'U' - 'Z'
    };

    /** Calculator factories by base country. */
    private static final Map<Country, Function<IbanRegistry, NationalCheckDigitCalculator>> FACTORIES = createFactories();

    /** Not instantiable. */
    private NationalCheckDigitCalculators() {
        throw UtilityClasses.cannotInstantiate(getClass());
    }

    /**
     * Creates the NCD calculator for the given country.
     *
     * @param countryData the registry entry of a country with an NCD; must not be {@code null}
     * @return a new calculator for the base country of {@code countryData}, never {@code null}
     * @throws IllegalArgumentException if no NCD algorithm is known for the country
     *
     * @since 1.8.13
     */
    @SuppressWarnings("PMD.UnnecessaryFullyQualifiedName") // Country.fromCode reads clearer than fromCode
    static NationalCheckDigitCalculator forCountry(IbanRegistry countryData) {
        IbanRegistry baseCountry = countryData.getBaseCountry();
        Function<IbanRegistry, NationalCheckDigitCalculator> factory = FACTORIES.get(Country.fromCode(baseCountry.getCountryCode()));
        if (factory == null) {
            throw new IllegalArgumentException(String.format("No national check digit algorithm for %s", baseCountry.getCountryCode()));
        }
        return factory.apply(baseCountry);
    }

    /**
     * Maps each base country with an NCD to the factory of its algorithm.
     *
     * @return the factories by base country
     */
    private static Map<Country, Function<IbanRegistry, NationalCheckDigitCalculator>> createFactories() {
        Map<Country, Function<IbanRegistry, NationalCheckDigitCalculator>> factories = new EnumMap<>(Country.class);
        register(factories, NationalCheckDigitCalculators::al, AL);
        register(factories, NationalCheckDigitCalculators::be, BE);
        register(factories, NationalCheckDigitCalculators::ee, EE);
        register(factories, NationalCheckDigitCalculators::es, ES);
        register(factories, NationalCheckDigitCalculators::fi, FI);
        register(factories, NationalCheckDigitCalculators::hu, HU);
        register(factories, NationalCheckDigitCalculators::no, NO);
        register(factories, NationalCheckDigitCalculators::it, IT, SM);
        register(factories, NationalCheckDigitCalculators::fr, FR, DJ, MC, TN,
            BF, BJ, CF, CM, GQ, KM, SN); // West-African CFA franc zone
        register(factories, Mod97RemainderOneNcdCalculator::new,
            AO, BA, ME, MK, MZ, PT, RS, SI, TL, XK);
        register(factories, NoOpNcdCalculator::new,
            CG, CI, FO, GW, MG, ML, MR, NE, SE, TD, TR);
        return factories;
    }

    /**
     * Registers the given factory for all given countries.
     *
     * @param factories the map to add to
     * @param factory   the calculator factory
     * @param countries the base countries using the algorithm
     */
    private static void register(Map<Country, Function<IbanRegistry, NationalCheckDigitCalculator>> factories,
        Function<IbanRegistry, NationalCheckDigitCalculator> factory, Country... countries) {
        for (Country country : countries) {
            factories.put(country, factory);
        }
    }

    /**
     * Registers the given algorithm for all given countries. The algorithm is named after the
     * first country, the one defining it.
     *
     * @param factories the map to add to
     * @param algorithm the algorithm
     * @param countries the base countries using the algorithm, the defining one first
     */
    private static void register(Map<Country, Function<IbanRegistry, NationalCheckDigitCalculator>> factories,
        BiFunction<NcdCalculatorBase, char[], char[]> algorithm, Country... countries) {
        String name = countries[0].getCode();
        register(factories, countryData -> new AlgorithmNcdCalculator(countryData, name, algorithm), countries);
    }

    /**
     * Returns a character array containing the ASCII digit for {@code value}.
     * <p>
     * This implementation uses a static cache to avoid allocations.
     *
     * @param value a non-negative integer in range [0, 9]
     * @return a cached character array of length 1
     * @throws ArrayIndexOutOfBoundsException if value is not in range [0, 9]
     */
    static char[] oneDigit(int value) {
        return DIGIT_CACHE[value];
    }

    /**
     * Returns a character array containing the two ASCII digit characters
     * of {@code value}, zero-padded (e.g. {@code 7} -> {@code "07"}).
     * <p>
     * This implementation uses a static cache to avoid allocations.
     *
     * @param value a non-negative integer in range [0, 99]
     * @return a cached character array of length 2
     * @throws ArrayIndexOutOfBoundsException if value is not in range [0, 99]
     */
    static char[] twoDigits(int value) {
        return TWO_DIGIT_CACHE[value];
    }

    /**
     * Returns a character array containing the uppercase ASCII letter
     * corresponding to the given alphabetic index.
     *
     * @param index a value in range [0, 25] where 0 is 'A' and 25 is 'Z'
     * @return a cached character array of length 1
     * @throws ArrayIndexOutOfBoundsException if index is not in range [0, 25]
     */
    static char[] oneLetter(int index) {
        return LETTER_CACHE[index];
    }

    /**
     * Computes the ISO 7064 MOD 97-10 remainder for a sub-sequence of a character sequence.
     * <p>
     * Delegates to {@link Mod97#calculateRange(char[], int, int)}.
     *
     * @param data   the source character array
     * @param offset start index (inclusive)
     * @param length number of characters to process
     * @return the MOD 97 remainder in range [0, 96]
     */
    static int mod97(char[] data, int offset, int length) {
        return Mod97.calculateRange(data, offset, length);
    }

    /**
     * National Check Digit algorithm for <strong>Albania ({@link IbanRegistry#AL AL})</strong>.
     * <p>
     * <strong>BBAN structure:</strong> 7n bank/branch + 1n NCD + 16n account = 24 digits (IBAN length 28).
     * <p>
     * <strong>Algorithm:</strong>
     * Weighted MOD 10 applied to the 7-digit bank/branch prefix.
     * Weights: {@code {9, 7, 3, 1, 9, 7, 3}} (cyclic). Result: {@code (10 - sum % 10) % 10}.
     *
     * @param c    the calculator of the country
     * @param iban the normalized IBAN
     * @return the check digit
     * @see <a href="https://www.bankofalbania.org/rc/doc/IBAN_Regulation_26774.pdf">Bank of Albania decision 26/2022, annex 4</a>
     */
    static char[] al(NcdCalculatorBase c, char[] iban) {
        int s = 0;
        for (int i = 0; i < AL_WEIGHTS.length; i++) {
            s += (iban[BBAN_START + i] - '0') * AL_WEIGHTS[i];
        }
        return oneDigit((10 - s % 10) % 10);
    }

    /**
     * National Check Digit algorithm for <strong>Belgium ({@link IbanRegistry#BE BE})</strong>.
     * <p>
     * <strong>BBAN structure:</strong> 3n bank + 7n account + 2n NCD = 12 digits (IBAN length 16).
     * <p>
     * <strong>Algorithm:</strong>
     * MOD 97 applied to the 10-digit prefix (bank code + account number).
     * NCD = remainder, except remainder {@code 0} yields NCD = {@code 97}.
     * Result range: {@code 01-97}.
     *
     * @param c    the calculator of the country
     * @param iban the normalized IBAN
     * @return the check digits
     */
    static char[] be(NcdCalculatorBase c, char[] iban) {
        int remainder = mod97(iban, BBAN_START, c.ncdComponent.getBeginIndex() - BBAN_START);
        return twoDigits(remainder == 0 ? 97 : remainder);
    }

    /**
     * National Check Digit algorithm for <strong>Estonia ({@link IbanRegistry#EE EE})</strong>.
     * <p>
     * <strong>BBAN structure:</strong> 2n bank + 2n branch + 11n account + 1n NCD
     *  = 16 digits (IBAN length 20). The 13 digits between bank code and NCD are used, which
     * hold the domestic account number left-padded with zeros.
     * <p>
     * <strong>Algorithm:</strong>
     * Weighted MOD 10 with weights {@code {7, 3, 1}} (cyclic, right-to-left, starting with the
     * digit next to the NCD). Result: {@code (10 - sum % 10) % 10}.
     *
     * @param c    the calculator of the country
     * @param iban the normalized IBAN
     * @return the check digit
     * @see <a href="https://www.pangaliit.ee/arveldused/iban/siseriiklik-kontonumber">Pangaliit: domestic account number (Estonian)</a>
     */
    static char[] ee(NcdCalculatorBase c, char[] iban) {
        int ncdBegin = c.ncdComponent.getBeginIndex();
        int accountStart = BBAN_START + 2; // after 2n bank code
        int s = 0;
        for (int i = 0; i < ncdBegin - accountStart; i++) {
            s += (iban[ncdBegin - 1 - i] - '0') * EE_WEIGHTS[i % EE_WEIGHTS.length];
        }
        return oneDigit((10 - s % 10) % 10);
    }

    /**
     * National Check Digit algorithm for <strong>Spain ({@link IbanRegistry#ES ES})</strong>.
     * <p>
     * <strong>BBAN structure:</strong> 4n bank + 4n branch + 2n DC + 10n account = 20 digits
     * (IBAN length 24).
     * <p>
     * <strong>Dígito de Control (DC):</strong>
     * Two separate check digits at positions {@code DC[0]} and {@code DC[1]}:
     * <ul>
     *   <li>{@code DC[0]}: computed from bank (4 digits) + branch (4 digits) using
     *       weights {@code {4, 8, 5, 10, 9, 7, 3, 6}} (weights[2..9], simulating a
     *       virtual "00" prefix with weights[0..1]).</li>
     *   <li>{@code DC[1]}: computed from account number (10 digits) using
     *       weights {@code {1, 2, 4, 8, 5, 10, 9, 7, 3, 6}}.</li>
     * </ul>
     * <p>
     * <strong>Algorithm:</strong>
     * Weighted MOD 11. Result = {@code 11 - (sum % 11)}, mapping 11 -> 0 and 10 -> 1.
     *
     * @param c    the calculator of the country
     * @param iban the normalized IBAN
     * @return the check digits
     */
    static char[] es(NcdCalculatorBase c, char[] iban) {
        // DC[0]: bank (4) + branch (4), weight offset 2 simulates "00" prefix
        int firstDigit  = calculateMod11Spanish(iban, BBAN_START, 8, 2);
        // DC[1]: account number (10 digits) after the NCD field
        int secondDigit = calculateMod11Spanish(iban, c.ncdComponent.getEndIndex(), 10, 0);
        return twoDigits(firstDigit * 10 + secondDigit);
    }

    /**
     * Computes a single Spanish DC digit using weighted MOD 11.
     * <p>
     * Formula: {@code result = 11 - (sum % 11)}, with special cases
     * {@code 11 -> 0} and {@code 10 -> 1}.
     *
     * @param iban         the IBAN character array
     * @param offset       start index in the array
     * @param length       number of digits to process
     * @param weightOffset starting index into {@link #ES_WEIGHTS}
     * @return a single digit in range [0, 9]
     */
    private static int calculateMod11Spanish(char[] iban, int offset, int length, int weightOffset) {
        int sum = 0;
        for (int i = 0; i < length; i++) {
            sum += (iban[offset + i] - '0') * ES_WEIGHTS[weightOffset + i];
        }
        int remainder = 11 - (sum % 11);
        if (remainder == 11) {
            return 0;
        } else if (remainder == 10) {
            return 1;
        } else {
            return remainder;
        }
    }

    /**
     * National Check Digit algorithm for <strong>Finland ({@link IbanRegistry#FI FI})</strong> and
     * <strong>Åland Islands ({@link IbanRegistry#AX AX})</strong>.
     * <p>
     * <strong>BBAN structure:</strong> 6n bank + 7n account + 1n NCD = 14 digits
     * (IBAN length 18).
     * <p>
     * <strong>Algorithm:</strong>
     * Luhn (MOD 10) applied right-to-left over the 13-digit prefix.
     * Weights {@code {2, 1}} alternate from the rightmost digit leftward.
     * Products ≥ 10 are reduced by summing their digits.
     * NCD = {@code (10 - sum % 10) % 10}.
     *
     * @param c    the calculator of the country
     * @param iban the normalized IBAN
     * @return the check digit
     */
    static char[] fi(NcdCalculatorBase c, char[] iban) {
        int ncdBegin = c.ncdComponent.getBeginIndex();
        int sum = 0;
        for (int i = 0; i < ncdBegin - BBAN_START; i++) {
            int product = (iban[ncdBegin - 1 - i] - '0') * FI_WEIGHTS[i % FI_WEIGHTS.length];
            if (product >= 10) {
                product = (product / 10) + (product % 10);
            }
            sum += product;
        }
        return oneDigit((10 - (sum % 10)) % 10);
    }

    /**
     * National Check Digit algorithm for <strong>France ({@link IbanRegistry#FR FR})</strong> and all associated
     * territories.
     * <p>
     * Territories sharing this algorithm:
     * <ul>
     *   <li>Guadeloupe ({@link IbanRegistry#GP GP})</li>
     *   <li>Martinique ({@link IbanRegistry#MQ MQ})</li>
     *   <li>French Guiana ({@link IbanRegistry#GF GF})</li>
     *   <li>Réunion ({@link IbanRegistry#RE RE})</li>
     *   <li>French Polynesia ({@link IbanRegistry#PF PF})</li>
     *   <li>French Southern Territories ({@link IbanRegistry#TF TF})</li>
     *   <li>Mayotte ({@link IbanRegistry#YT YT})</li>
     *   <li>New Caledonia ({@link IbanRegistry#NC NC})</li>
     *   <li>Saint Barthélemy ({@link IbanRegistry#BL BL})</li>
     *   <li>Saint Martin ({@link IbanRegistry#MF MF})</li>
     *   <li>Saint Pierre and Miquelon ({@link IbanRegistry#PM PM})</li>
     *   <li>Wallis and Futuna ({@link IbanRegistry#WF WF})</li>
     * </ul>
     * Countries using the same formula:
     * <ul>
     *   <li>Monaco ({@link IbanRegistry#MC MC})</li>
     *   <li>Benin ({@link IbanRegistry#BJ BJ})</li>
     *   <li>Burkina Faso ({@link IbanRegistry#BF BF})</li>
     *   <li>Cameroon ({@link IbanRegistry#CM CM})</li>
     *   <li>Central African Republic ({@link IbanRegistry#CF CF})</li>
     *   <li>Comoros ({@link IbanRegistry#KM KM})</li>
     *   <li>Djibouti ({@link IbanRegistry#DJ DJ})</li>
     *   <li>Equatorial Guinea ({@link IbanRegistry#GQ GQ})</li>
     *   <li>Senegal ({@link IbanRegistry#SN SN})</li>
     *   <li>Tunisia ({@link IbanRegistry#TN TN})</li>
     * </ul>
     * <p>
     * <strong>RIB - Clé RIB (Relevé d'Identité Bancaire):</strong>
     * Two-digit checksum {@code 01-97} at the end of the BBAN.
     * <p>
     * <strong>Algorithm:</strong>
     * MOD 97 with French-specific letter substitution (see {@link #getFrenchRIBValue(char)}).
     * NCD = {@code 97 - (prefix_remainder × 100 mod 97)}, always in range 01-97.
     * <p>
     * <strong>Letter mapping</strong> (differs from ISO 7064 A=10, B=11...):
     * <table>
     *   <caption>French RIB letter values</caption>
     *   <tr><th>Value</th><th>Letters</th></tr>
     *   <tr><td>1</td><td>A, J</td></tr>
     *   <tr><td>2</td><td>B, K, S</td></tr>
     *   <tr><td>3</td><td>C, L, T</td></tr>
     *   <tr><td>4</td><td>D, M, U</td></tr>
     *   <tr><td>5</td><td>E, N, V</td></tr>
     *   <tr><td>6</td><td>F, O, W</td></tr>
     *   <tr><td>7</td><td>G, P, X</td></tr>
     *   <tr><td>8</td><td>H, Q, Y</td></tr>
     *   <tr><td>9</td><td>I, R, Z</td></tr>
     * </table>
     *
     * @param c    the calculator of the country
     * @param iban the normalized IBAN
     * @return the check digits
     */
    static char[] fr(NcdCalculatorBase c, char[] iban) {
        int remainder = mod97French(iban, BBAN_START, c.ncdComponent.getBeginIndex() - BBAN_START);
        return twoDigits(MODULO_BASE - (remainder * 100) % MODULO_BASE);
    }

    /**
     * Computes MOD 97 using the French RIB letter-to-digit mapping.
     * <p>
     * Unlike {@link Mod97#calculateRange(CharSequence, int, int)} (ISO 7064, A=10...Z=35),
     * each letter is mapped to a <em>single</em> digit 1-9 (see {@link #getFrenchRIBValue(char)})
     * and fed as one digit into the streaming accumulator.
     * <p>
     * The running total is only reduced modulo {@value #MODULO_BASE} once it reaches
     * {@link #FR_REDUCE_THRESHOLD}, roughly every 16 digits instead of on every character.
     *
     * @param data   the character array
     * @param offset start index (inclusive)
     * @param length number of characters to process
     * @return MOD 97 remainder in range [0, 96]
     */
    static int mod97French(char[] data, int offset, int length) {
        long total = 0;
        for (int i = 0; i < length; i++) {
            total = total * 10 + getFrenchRIBValue(data[offset + i]);
            if (total >= FR_REDUCE_THRESHOLD) {
                total %= MODULO_BASE;
            }
        }
        return (int) (total % MODULO_BASE);
    }

    /**
     * Maps a character to its French RIB single-digit value (0-9).
     * <p>
     * Digits {@code '0'-'9'} map to themselves.
     * Letters follow a cyclic 1-9 pattern that repeats across A-I, J-R, and S-Z
     * (with S=2 rather than S=1, skipping 1 in the third group).
     *
     * @param ch the input character (digit or uppercase ASCII letter)
     * @return the RIB value in range [0, 9]; 0 for unrecognised characters
     */
    static int getFrenchRIBValue(char ch) {
        if (ch >= '0' && ch <= '9') {
            return ch - '0';
        }
        if (ch >= 'A' && ch <= 'Z') {
            if (ch <= 'I') {
                return ch - 'A' + 1; // A=1 ... I=9
            }
            if (ch <= 'R') {
                return ch - 'J' + 1; // J=1 ... R=9
            }
            return ch - 'S' + 2;    // S=2 ... Z=9 (skips 1)
        }
        return 0;
    }

    /**
     * National Check Digit algorithm for <strong>Hungary ({@link IbanRegistry#HU HU})</strong>.
     * <p>
     * <strong>BBAN structure:</strong> 3n bank + 4n branch + 1n NCD1 + 15n account + 1n NCD2
     * = 24 digits (IBAN length 28). This implementation computes the <em>second</em> check digit
     * (NCD2), which covers the 15-digit account number starting at IBAN index 12.
     * <p>
     * <strong>Algorithm:</strong>
     * Weighted MOD 10 with weights {@code {9, 7, 3, 1}} (cyclic). The NCD has weight 1 and is
     * chosen so that the total sum including it is a multiple of 10, i.e.
     * {@code (10 - sum % 10) % 10}.
     *
     * @param c    the calculator of the country
     * @param iban the normalized IBAN
     * @return the check digit
     * @see <a href="https://njt.jog.gov.hu/jogszabaly/2017-35-20-2C">MNB decree 35/2017, annex 1 (Hungarian)</a>
     */
    static char[] hu(NcdCalculatorBase c, char[] iban) {
        int accountStart = BBAN_START + 8; // after 3n bank + 4n branch + 1n NCD1
        int s = 0;
        for (int i = 0; i < 15; i++) {
            s += (iban[accountStart + i] - '0') * HU_WEIGHTS[i % HU_WEIGHTS.length];
        }
        return oneDigit((10 - s % 10) % 10);
    }

    /**
     * National Check Digit algorithm for <strong>Italy ({@link IbanRegistry#IT IT})</strong> and
     * <strong>San Marino ({@link IbanRegistry#SM SM})</strong>.
     * <p>
     * <strong>BBAN structure:</strong> 1a CIN + 5n bank + 5n branch + 12c account = 23 chars
     * (IBAN length 27). The CIN is at {@code BBAN_START} (IBAN index 4); the algorithm
     * processes the remaining 22 characters from index 5 onward.
     * <p>
     * <strong>CIN (Codice di Controllo / Codice Identificativo Numero):</strong>
     * A single letter {@code 'A'-'Z'} derived from the 22-character BBAN suffix (bank + branch
     * + account).
     * <p>
     * <strong>Algorithm:</strong>
     * <ol>
     *   <li>Assign a numeric value to each character:
     *     <ul>
     *       <li><em>Odd positions</em> (1st, 3rd, ...): use {@link #IT_ODD_MAP}.</li>
     *       <li><em>Even positions</em> (2nd, 4th, ...): digits map to 0-9, letters to 0-25.</li>
     *     </ul>
     *   </li>
     *   <li>Sum all values and take {@code sum % 26}.</li>
     *   <li>Convert result (0-25) to letter {@code 'A'-'Z'}.</li>
     * </ol>
     *
     * @param c    the calculator of the country
     * @param iban the normalized IBAN
     * @return the check character
     */
    static char[] it(NcdCalculatorBase c, char[] iban) {
        int cinIndex = c.ncdComponent.getBeginIndex();
        int bbanEnd  = c.countryData.getIbanLength();
        int sum = 0;
        for (int i = cinIndex + 1; i < bbanEnd; i++) {
            char ch = iban[i];
            if ((i - cinIndex - 1) % 2 == 0) {
                sum += IT_ODD_MAP[ch <= '9' ? ch - '0' : ch - 'A' + 10];
            } else {
                sum += ch <= '9' ? ch - '0' : ch - 'A';
            }
        }
        return oneLetter(sum % 26);
    }

    /**
     * National Check Digit algorithm for <strong>Norway ({@link IbanRegistry#NO NO})</strong>.
     * <p>
     * <strong>BBAN structure:</strong> 4n bank + 6n account + 1n NCD = 11 digits
     * (IBAN length 15).
     * <p>
     * <strong>Algorithm:</strong>
     * Weighted MOD 11 with weights {@code {5, 4, 3, 2, 7, 6, 5, 4, 3, 2}} applied to the
     * 10-digit prefix (bank + account). NCD = {@code remainder == 0 ? 0 : 11 - remainder}.
     * <p>
     * <strong>Special case - result {@code 10}:</strong>
     * No single check digit exists, banks do not issue such account numbers. The algorithm
     * returns {@code null} then, so validation fails and {@link IbanBuilder} does not use the
     * account number.
     *
     * @param c    the calculator of the country
     * @param iban the normalized IBAN
     * @return the check digit, or {@code null} if the account number admits none
     */
    static char[] no(NcdCalculatorBase c, char[] iban) {
        int sum = 0;
        for (int i = 0; i < c.ncdComponent.getBeginIndex() - BBAN_START; i++) {
            sum += (iban[BBAN_START + i] - '0') * NO_WEIGHTS[i];
        }
        int remainder = sum % 11;
        int result    = (remainder == 0) ? 0 : (11 - remainder);
        return result == 10 ? null : oneDigit(result);
    }

    /**
     * Abstract base class for all NCD calculators.
     * <p>
     * Provides:
     * <ul>
     *   <li>The {@link #countryData} and {@link #ncdComponent} of the country passed
     *       to the constructor.</li>
     *   <li>A default {@link #validateNationalCheckDigit} implementation that extracts
     *       the NCD from the IBAN and compares it to {@link #calculateNationalCheckDigit}.</li>
     *   <li>A {@link #toString()} that includes the algorithm name and the country code.</li>
     * </ul>
     * <p>
     * Subclasses must implement {@link #calculateNationalCheckDigit(char[])} and may
     * override {@link #validateNationalCheckDigit(char[])} when a more efficient or
     * structurally different validation is required (e.g., {@link Mod97RemainderOneNcdCalculator}).
     */
    abstract static class NcdCalculatorBase implements NationalCheckDigitCalculator {

        /** Country-specific registry data, i.e. the enum entry in {@link IbanRegistry} passed at construction time. */
        final IbanRegistry            countryData;

        /** The National Check Digit (NCD) component within the IBAN. */
        final IbanComponent           ncdComponent;

        /**
         * Creates the calculator for the given country.
         *
         * @param countryData the registry entry of a country with an NCD; must not be {@code null}
         * @throws NullPointerException if {@code countryData} is {@code null} or has no NCD component
         */
        NcdCalculatorBase(IbanRegistry countryData) {
            this.countryData = requireNonNull(countryData, "countryData must not be null");
            ncdComponent = requireNonNull(countryData.getNationalCheckDigitComponent(),
                () -> String.format("%s has no national check digit", countryData.getCountryCode()));
        }

        /**
         * Performs a high-performance validation of the National Check Digit (NCD).
         * <p>
         * Instead of extracting sub-arrays, this implementation operates directly on the
         * shared {@code iban} array using offsets. This eliminates heap allocations
         * during the validation of country-specific checksums (e.g., Italy's CIN).
         *
         * @param iban the normalized IBAN character array
         * @return {@code true} if the stored NCD matches the computed NCD, {@code false} also if
         *         the BBAN admits no NCD at all
         */
        @Override
        public boolean validateNationalCheckDigit(char[] iban) {
            // use coordinates instead of allocating a new array via existingNcd.applyTo(iban)
            int start = ncdComponent.getBeginIndex();
            int length = ncdComponent.getLength();

            // the computed NCD should ideally return a primitive or use a small cached buffer
            char[] computedNcd = calculateNationalCheckDigit(iban);

            // perform an in-place comparison to stay within L1 cache and avoid allocation
            if (computedNcd == null || length != computedNcd.length) {
                return false;
            }

            for (int i = 0; i < length; i++) {
                if (iban[start + i] != computedNcd[i]) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Returns the name of the algorithm, by default the simple class name.
         *
         * @return the algorithm name
         */
        String name() {
            return getClass().getSimpleName();
        }

        /**
         * Returns a human-readable representation in the format
         * {@code "Algorithm[XX, NCD component]"}, e.g. {@code "FR[MC, NCD ...]"}.
         *
         * @return a non-{@code null} string identifying algorithm and country
         */
        @Override
        public final String toString() {
            return String.format("%s[%s, NCD %s]", name(), countryData.getCountryCode(), ncdComponent);
        }
    }

    /**
     * Calculator delegating to one of the algorithms of the enclosing class.
     */
    static final class AlgorithmNcdCalculator extends NcdCalculatorBase {

        private final String                                        name;
        private final BiFunction<NcdCalculatorBase, char[], char[]> algorithm;

        /**
         * Creates the calculator for the given country.
         *
         * @param countryData the registry entry of a country using the algorithm
         * @param name        the algorithm name
         * @param algorithm   the algorithm
         */
        AlgorithmNcdCalculator(IbanRegistry countryData, String name, BiFunction<NcdCalculatorBase, char[], char[]> algorithm) {
            super(countryData);
            this.name = name;
            this.algorithm = algorithm;
        }

        @Override
        public char[] calculateNationalCheckDigit(char[] iban) {
            return algorithm.apply(this, iban);
        }

        @Override
        String name() {
            return name;
        }
    }

    /**
     * Calculator for countries where no standardised NCD algorithm is specified by the
     * SWIFT IBAN Registry.
     * <p>
     * {@link #calculateNationalCheckDigit} returns the NCD already present in the
     * IBAN unchanged (passthrough). {@link #validateNationalCheckDigit} always returns
     * {@code true} without looking at the IBAN.
     *
     * @since 1.8.13
     */
    static final class NoOpNcdCalculator extends NcdCalculatorBase {

        /**
         * Creates the calculator for the given country.
         *
         * @param countryData the registry entry of a country without a specified NCD algorithm
         */
        NoOpNcdCalculator(IbanRegistry countryData) {
            super(countryData);
        }

        /**
         * Returns the NCD value already present in {@code iban} without recomputing it.
         *
         * @param iban the normalized IBAN
         * @return the current NCD field extracted verbatim from {@code iban}
         */
        @Override
        public char[] calculateNationalCheckDigit(char[] iban) {
            return ncdComponent.extractFrom(iban);
        }

        /**
         * Accepts any NCD, since the country specifies no algorithm to check it against.
         * <p>
         * Skips the inherited compare, which would copy the NCD field only to compare it
         * with itself.
         *
         * @param iban the normalized IBAN
         * @return {@code true} always
         */
        @Override
        public boolean validateNationalCheckDigit(char[] iban) {
            return true;
        }
    }

    /**
     * Calculator for countries that use the ISO 7064 MOD 97-10 algorithm where the
     * <em>full</em> BBAN (including the NCD) must produce a remainder of exactly {@code 1}
     * when divided by {@code 97}.
     * <p>
     * This is the standard algorithm used by {@link IbanRegistry#AO AO}, {@link IbanRegistry#BA BA}, {@link IbanRegistry#ME ME}, {@link IbanRegistry#MK MK},
     * {@link IbanRegistry#MZ MZ}, {@link IbanRegistry#PT PT}, {@link IbanRegistry#RS RS}, {@link IbanRegistry#SI SI},
     * {@link IbanRegistry#TL TL} and {@link IbanRegistry#XK XK}.
     * <p>
     * <strong>Calculation:</strong>
     * {@code NCD = 98 - ((prefix_remainder × 100) mod 97)}, where
     * {@code prefix_remainder} is {@code mod97} applied to all BBAN digits before the
     * NCD field.
     * <p>
     * <strong>Validation:</strong>
     * {@code mod97(full_BBAN) == 1}.
     *
     * @see <a href="https://www.iso.org/standard/31531.html">ISO 7064:2003</a>
     *
     * @since 1.8.13
     */
    static final class Mod97RemainderOneNcdCalculator extends NcdCalculatorBase {

        /**
         * Creates the calculator for the given country.
         *
         * @param countryData the registry entry of a country using this algorithm
         */
        Mod97RemainderOneNcdCalculator(IbanRegistry countryData) {
            super(countryData);
        }

        /**
         * Computes the two-digit NCD using the MOD 97-10 formula:
         * {@code 98 - ((prefix_remainder × 100) mod 97)}.
         *
         * @param iban the normalized IBAN
         * @return two-element {@code char[]} with the zero-padded NCD (e.g. {@code {'0', '7'}})
         */
        @Override
        public char[] calculateNationalCheckDigit(char[] iban) {
            int remainder = mod97(iban, BBAN_START, ncdComponent.getBeginIndex() - BBAN_START);
            remainder = (remainder * 100) % MODULO_BASE;

            return twoDigits(CHECK_DIGIT_MAGIC_NUMBER - remainder);
        }

        /**
         * Validates by verifying that {@code mod97(full_BBAN) == 1}.
         *
         * @param iban the normalized IBAN
         * @return {@code true} if the full BBAN produces remainder {@code 1}
         */
        @Override
        public boolean validateNationalCheckDigit(char[] iban) {
            int bbanLength = countryData.getIbanLength() - BBAN_START;
            return mod97(iban, BBAN_START, bbanLength) == 1;
        }
    }

}
