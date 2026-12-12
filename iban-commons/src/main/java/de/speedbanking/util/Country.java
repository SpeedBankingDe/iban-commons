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

import static java.util.Comparator.comparing;

import java.util.Arrays;

/**
 * Enumeration of all officially assigned ISO 3166-1 Alpha-2 country codes
 * as published by the ISO 3166 Maintenance Agency.
 * <p>
 * Each constant carries the two-letter code (the enum name itself), the
 * corresponding English short name as specified in ISO 3166-1, the
 * three-letter ISO 3166-1 Alpha-3 code, the primary ISO 4217 currency code
 * used in that country or territory, and the associated continent.
 * <p>
 * The list contains all <strong>249 currently assigned</strong> Alpha-2 codes
 * (status: 2025). It intentionally excludes:
 * <ul>
 *   <li>
 *       Deleted/transitionally reserved codes (e.g., {@code CS}, {@code AN})
 *   </li>
 *   <li>
 *       Exceptionally reserved codes used only for specific purposes (e.g., {@code EU}, {@code UN})
 *   </li>
 *   <li>
 *       User-assigned codes ({@code AA}, {@code QM}-{@code QZ}, {@code XA}-{@code XZ},
 *       {@code ZZ}) - <em>except</em> {@code XK} (Kosovo), which is widely adopted
 *       in banking and payment systems; its Alpha-3 code {@code XKX} is likewise
 *       user-assigned, as used by the EU and the ECB
 *   </li>
 * </ul>
 * <p>
 * Notes on currency assignments:
 * <ul>
 *   <li>{@code AQ} (Antarctica) carries a {@code null} {@link Currency} - no currency is in use.</li>
 *   <li>Overseas territories use the currency of their administering state
 *       (e.g., {@code AX} -> {@link Currency#EUR}, {@code GG} -> {@link Currency#GBP}).</li>
 *   <li>Countries using another nation's currency without formal adoption are listed
 *       with the actually circulating currency (e.g., {@code ME}, {@code XK} -> {@link Currency#EUR}).</li>
 *   <li>Currency constants reflect ISO 4217 as of 2025 (e.g., {@code SL} -> {@link Currency#SLE},
 *       {@code BY} -> {@link Currency#BYN}, {@code VE} -> {@link Currency#VES}).</li>
 * </ul>
 * <p>
 * For more information, see:
 * <a href="https://www.iso.org/iso-3166-country-codes.html">ISO 3166-1 Alpha-2 Specification</a>
 *
 * @since 1.8.8 (previously named Iso3166Alpha2 - since 1.8.4)
 */
public enum Country {

    // -------------------------------------------------------------------------
    // A
    // -------------------------------------------------------------------------
    /** Andorra */
    AD("Andorra",                                              "AND", Currency.EUR, Continent.EUROPE),
    /** United Arab Emirates */
    AE("United Arab Emirates",                                 "ARE", Currency.AED, Continent.ASIA),
    /** Afghanistan */
    AF("Afghanistan",                                          "AFG", Currency.AFN, Continent.ASIA),
    /** Antigua and Barbuda */
    AG("Antigua and Barbuda",                                  "ATG", Currency.XCD, Continent.NORTH_AMERICA),
    /** Anguilla */
    AI("Anguilla",                                             "AIA", Currency.XCD, Continent.NORTH_AMERICA),
    /** Albania */
    AL("Albania",                                              "ALB", Currency.ALL, Continent.EUROPE),
    /** Armenia */
    AM("Armenia",                                              "ARM", Currency.AMD, Continent.ASIA),
    /** Angola */
    AO("Angola",                                               "AGO", Currency.AOA, Continent.AFRICA),
    /** Antarctica - no currency in use */
    AQ("Antarctica",                                           "ATA", null,         Continent.ANTARCTICA),
    /** Argentina */
    AR("Argentina",                                            "ARG", Currency.ARS, Continent.SOUTH_AMERICA),
    /** American Samoa */
    AS("American Samoa",                                       "ASM", Currency.USD, Continent.OCEANIA),
    /** Austria */
    AT("Austria",                                              "AUT", Currency.EUR, Continent.EUROPE),
    /** Australia */
    AU("Australia",                                            "AUS", Currency.AUD, Continent.OCEANIA),
    /** Aruba */
    AW("Aruba",                                                "ABW", Currency.AWG, Continent.NORTH_AMERICA),
    /** Åland Islands */
    AX("Åland Islands",                                        "ALA", Currency.EUR, Continent.EUROPE),
    /** Azerbaijan */
    AZ("Azerbaijan",                                           "AZE", Currency.AZN, Continent.ASIA),

    // -------------------------------------------------------------------------
    // B
    // -------------------------------------------------------------------------
    /** Bosnia and Herzegovina */
    BA("Bosnia and Herzegovina",                               "BIH", Currency.BAM, Continent.EUROPE),
    /** Barbados */
    BB("Barbados",                                             "BRB", Currency.BBD, Continent.NORTH_AMERICA),
    /** Bangladesh */
    BD("Bangladesh",                                           "BGD", Currency.BDT, Continent.ASIA),
    /** Belgium */
    BE("Belgium",                                              "BEL", Currency.EUR, Continent.EUROPE),
    /** Burkina Faso */
    BF("Burkina Faso",                                         "BFA", Currency.XOF, Continent.AFRICA),
    /** Bulgaria */
    BG("Bulgaria",                                             "BGR", Currency.BGN, Continent.EUROPE),
    /** Bahrain */
    BH("Bahrain",                                              "BHR", Currency.BHD, Continent.ASIA),
    /** Burundi */
    BI("Burundi",                                              "BDI", Currency.BIF, Continent.AFRICA),
    /** Benin */
    BJ("Benin",                                                "BEN", Currency.XOF, Continent.AFRICA),
    /** Saint Barthélemy */
    BL("Saint Barthélemy",                                     "BLM", Currency.EUR, Continent.NORTH_AMERICA),
    /** Bermuda */
    BM("Bermuda",                                              "BMU", Currency.BMD, Continent.NORTH_AMERICA),
    /** Brunei Darussalam */
    BN("Brunei Darussalam",                                    "BRN", Currency.BND, Continent.ASIA),
    /** Bolivia (Plurinational State of) */
    BO("Bolivia (Plurinational State of)",                     "BOL", Currency.BOB, Continent.SOUTH_AMERICA),
    /** Bonaire, Sint Eustatius and Saba */
    BQ("Bonaire, Sint Eustatius and Saba",                     "BES", Currency.USD, Continent.NORTH_AMERICA),
    /** Brazil */
    BR("Brazil",                                               "BRA", Currency.BRL, Continent.SOUTH_AMERICA),
    /** Bahamas */
    BS("Bahamas",                                              "BHS", Currency.BSD, Continent.NORTH_AMERICA),
    /** Bhutan */
    BT("Bhutan",                                               "BTN", Currency.BTN, Continent.ASIA),
    /** Bouvet Island */
    BV("Bouvet Island",                                        "BVT", Currency.NOK, Continent.ANTARCTICA),
    /** Botswana */
    BW("Botswana",                                             "BWA", Currency.BWP, Continent.AFRICA),
    /** Belarus */
    BY("Belarus",                                              "BLR", Currency.BYN, Continent.EUROPE),
    /** Belize */
    BZ("Belize",                                               "BLZ", Currency.BZD, Continent.NORTH_AMERICA),

    // -------------------------------------------------------------------------
    // C
    // -------------------------------------------------------------------------
    /** Canada */
    CA("Canada",                                               "CAN", Currency.CAD, Continent.NORTH_AMERICA),
    /** Cocos (Keeling) Islands */
    CC("Cocos (Keeling) Islands",                              "CCK", Currency.AUD, Continent.OCEANIA),
    /** Congo, Democratic Republic of the */
    CD("Congo, Democratic Republic of the",                    "COD", Currency.CDF, Continent.AFRICA),
    /** Central African Republic */
    CF("Central African Republic",                             "CAF", Currency.XAF, Continent.AFRICA),
    /** Congo */
    CG("Congo",                                                "COG", Currency.XAF, Continent.AFRICA),
    /** Switzerland */
    CH("Switzerland",                                          "CHE", Currency.CHF, Continent.EUROPE),
    /** Côte d'Ivoire */
    CI("Côte d'Ivoire",                                        "CIV", Currency.XOF, Continent.AFRICA),
    /** Cook Islands */
    CK("Cook Islands",                                         "COK", Currency.NZD, Continent.OCEANIA),
    /** Chile */
    CL("Chile",                                                "CHL", Currency.CLP, Continent.SOUTH_AMERICA),
    /** Cameroon */
    CM("Cameroon",                                             "CMR", Currency.XAF, Continent.AFRICA),
    /** China */
    CN("China",                                                "CHN", Currency.CNY, Continent.ASIA),
    /** Colombia */
    CO("Colombia",                                             "COL", Currency.COP, Continent.SOUTH_AMERICA),
    /** Costa Rica */
    CR("Costa Rica",                                           "CRI", Currency.CRC, Continent.NORTH_AMERICA),
    /** Cuba */
    CU("Cuba",                                                 "CUB", Currency.CUP, Continent.NORTH_AMERICA),
    /** Cabo Verde */
    CV("Cabo Verde",                                           "CPV", Currency.CVE, Continent.AFRICA),
    /** Curaçao */
    CW("Curaçao",                                              "CUW", Currency.ANG, Continent.NORTH_AMERICA),
    /** Christmas Island */
    CX("Christmas Island",                                     "CXR", Currency.AUD, Continent.OCEANIA),
    /** Cyprus */
    CY("Cyprus",                                               "CYP", Currency.EUR, Continent.EUROPE),
    /** Czechia */
    CZ("Czechia",                                              "CZE", Currency.CZK, Continent.EUROPE),

    // -------------------------------------------------------------------------
    // D
    // -------------------------------------------------------------------------
    /** Germany */
    DE("Germany",                                              "DEU", Currency.EUR, Continent.EUROPE),
    /** Djibouti */
    DJ("Djibouti",                                             "DJI", Currency.DJF, Continent.AFRICA),
    /** Denmark */
    DK("Denmark",                                              "DNK", Currency.DKK, Continent.EUROPE),
    /** Dominica */
    DM("Dominica",                                             "DMA", Currency.XCD, Continent.NORTH_AMERICA),
    /** Dominican Republic */
    DO("Dominican Republic",                                   "DOM", Currency.DOP, Continent.NORTH_AMERICA),
    /** Algeria */
    DZ("Algeria",                                              "DZA", Currency.DZD, Continent.AFRICA),

    // -------------------------------------------------------------------------
    // E
    // -------------------------------------------------------------------------
    /** Ecuador */
    EC("Ecuador",                                              "ECU", Currency.USD, Continent.SOUTH_AMERICA),
    /** Estonia */
    EE("Estonia",                                              "EST", Currency.EUR, Continent.EUROPE),
    /** Egypt */
    EG("Egypt",                                                "EGY", Currency.EGP, Continent.AFRICA),
    /** Western Sahara */
    EH("Western Sahara",                                       "ESH", Currency.MAD, Continent.AFRICA),
    /** Eritrea */
    ER("Eritrea",                                              "ERI", Currency.ERN, Continent.AFRICA),
    /** Spain */
    ES("Spain",                                                "ESP", Currency.EUR, Continent.EUROPE),
    /** Ethiopia */
    ET("Ethiopia",                                             "ETH", Currency.ETB, Continent.AFRICA),

    // -------------------------------------------------------------------------
    // F
    // -------------------------------------------------------------------------
    /** Finland */
    FI("Finland",                                              "FIN", Currency.EUR, Continent.EUROPE),
    /** Fiji */
    FJ("Fiji",                                                 "FJI", Currency.FJD, Continent.OCEANIA),
    /** Falkland Islands (Malvinas) */
    FK("Falkland Islands (Malvinas)",                          "FLK", Currency.FKP, Continent.SOUTH_AMERICA),
    /** Micronesia (Federated States of) */
    FM("Micronesia (Federated States of)",                     "FSM", Currency.USD, Continent.OCEANIA),
    /** Faroe Islands */
    FO("Faroe Islands",                                        "FRO", Currency.DKK, Continent.EUROPE),
    /** France */
    FR("France",                                               "FRA", Currency.EUR, Continent.EUROPE),

    // -------------------------------------------------------------------------
    // G
    // -------------------------------------------------------------------------
    /** Gabon */
    GA("Gabon",                                                "GAB", Currency.XAF, Continent.AFRICA),
    /** United Kingdom of Great Britain and Northern Ireland */
    GB("United Kingdom of Great Britain and Northern Ireland", "GBR", Currency.GBP, Continent.EUROPE),
    /** Grenada */
    GD("Grenada",                                              "GRD", Currency.XCD, Continent.NORTH_AMERICA),
    /** Georgia */
    GE("Georgia",                                              "GEO", Currency.GEL, Continent.ASIA),
    /** French Guiana */
    GF("French Guiana",                                        "GUF", Currency.EUR, Continent.SOUTH_AMERICA),
    /** Guernsey */
    GG("Guernsey",                                             "GGY", Currency.GBP, Continent.EUROPE),
    /** Ghana */
    GH("Ghana",                                                "GHA", Currency.GHS, Continent.AFRICA),
    /** Gibraltar */
    GI("Gibraltar",                                            "GIB", Currency.GIP, Continent.EUROPE),
    /** Greenland */
    GL("Greenland",                                            "GRL", Currency.DKK, Continent.NORTH_AMERICA),
    /** Gambia */
    GM("Gambia",                                               "GMB", Currency.GMD, Continent.AFRICA),
    /** Guinea */
    GN("Guinea",                                               "GIN", Currency.GNF, Continent.AFRICA),
    /** Guadeloupe */
    GP("Guadeloupe",                                           "GLP", Currency.EUR, Continent.NORTH_AMERICA),
    /** Equatorial Guinea */
    GQ("Equatorial Guinea",                                    "GNQ", Currency.XAF, Continent.AFRICA),
    /** Greece */
    GR("Greece",                                               "GRC", Currency.EUR, Continent.EUROPE),
    /** Guatemala */
    GT("Guatemala",                                            "GTM", Currency.GTQ, Continent.NORTH_AMERICA),
    /** Guam */
    GU("Guam",                                                 "GUM", Currency.USD, Continent.OCEANIA),
    /** Guinea-Bissau */
    GW("Guinea-Bissau",                                        "GNB", Currency.XOF, Continent.AFRICA),
    /** Guyana */
    GY("Guyana",                                               "GUY", Currency.GYD, Continent.SOUTH_AMERICA),

    // -------------------------------------------------------------------------
    // H
    // -------------------------------------------------------------------------
    /** Hong Kong */
    HK("Hong Kong",                                            "HKG", Currency.HKD, Continent.ASIA),
    /** Heard Island and McDonald Islands */
    HM("Heard Island and McDonald Islands",                    "HMD", Currency.AUD, Continent.ANTARCTICA),
    /** Honduras */
    HN("Honduras",                                             "HND", Currency.HNL, Continent.NORTH_AMERICA),
    /** Croatia */
    HR("Croatia",                                              "HRV", Currency.EUR, Continent.EUROPE),
    /** Haiti */
    HT("Haiti",                                                "HTI", Currency.HTG, Continent.NORTH_AMERICA),
    /** Hungary */
    HU("Hungary",                                              "HUN", Currency.HUF, Continent.EUROPE),

    // -------------------------------------------------------------------------
    // I
    // -------------------------------------------------------------------------
    /** Indonesia */
    ID("Indonesia",                                            "IDN", Currency.IDR, Continent.ASIA),
    /** Ireland */
    IE("Ireland",                                              "IRL", Currency.EUR, Continent.EUROPE),
    /** Israel */
    IL("Israel",                                               "ISR", Currency.ILS, Continent.ASIA),
    /** Isle of Man */
    IM("Isle of Man",                                          "IMN", Currency.GBP, Continent.EUROPE),
    /** India */
    IN("India",                                                "IND", Currency.INR, Continent.ASIA),
    /** British Indian Ocean Territory */
    IO("British Indian Ocean Territory",                       "IOT", Currency.USD, Continent.ASIA),
    /** Iraq */
    IQ("Iraq",                                                 "IRQ", Currency.IQD, Continent.ASIA),
    /** Iran (Islamic Republic of) */
    IR("Iran (Islamic Republic of)",                           "IRN", Currency.IRR, Continent.ASIA),
    /** Iceland */
    IS("Iceland",                                              "ISL", Currency.ISK, Continent.EUROPE),
    /** Italy */
    IT("Italy",                                                "ITA", Currency.EUR, Continent.EUROPE),

    // -------------------------------------------------------------------------
    // J
    // -------------------------------------------------------------------------
    /** Jersey */
    JE("Jersey",                                               "JEY", Currency.GBP, Continent.EUROPE),
    /** Jamaica */
    JM("Jamaica",                                              "JAM", Currency.JMD, Continent.NORTH_AMERICA),
    /** Jordan */
    JO("Jordan",                                               "JOR", Currency.JOD, Continent.ASIA),
    /** Japan */
    JP("Japan",                                                "JPN", Currency.JPY, Continent.ASIA),

    // -------------------------------------------------------------------------
    // K
    // -------------------------------------------------------------------------
    /** Kenya */
    KE("Kenya",                                                "KEN", Currency.KES, Continent.AFRICA),
    /** Kyrgyzstan */
    KG("Kyrgyzstan",                                           "KGZ", Currency.KGS, Continent.ASIA),
    /** Cambodia */
    KH("Cambodia",                                             "KHM", Currency.KHR, Continent.ASIA),
    /** Kiribati */
    KI("Kiribati",                                             "KIR", Currency.AUD, Continent.OCEANIA),
    /** Comoros */
    KM("Comoros",                                              "COM", Currency.KMF, Continent.AFRICA),
    /** Saint Kitts and Nevis */
    KN("Saint Kitts and Nevis",                                "KNA", Currency.XCD, Continent.NORTH_AMERICA),
    /** Korea (Democratic People's Republic of) */
    KP("Korea (Democratic People's Republic of)",              "PRK", Currency.KPW, Continent.ASIA),
    /** Korea, Republic of */
    KR("Korea, Republic of",                                   "KOR", Currency.KRW, Continent.ASIA),
    /** Kuwait */
    KW("Kuwait",                                               "KWT", Currency.KWD, Continent.ASIA),
    /** Cayman Islands */
    KY("Cayman Islands",                                       "CYM", Currency.KYD, Continent.NORTH_AMERICA),
    /** Kazakhstan */
    KZ("Kazakhstan",                                           "KAZ", Currency.KZT, Continent.ASIA),

    // -------------------------------------------------------------------------
    // L
    // -------------------------------------------------------------------------
    /** Lao People's Democratic Republic */
    LA("Lao People's Democratic Republic",                     "LAO", Currency.LAK, Continent.ASIA),
    /** Lebanon */
    LB("Lebanon",                                              "LBN", Currency.LBP, Continent.ASIA),
    /** Saint Lucia */
    LC("Saint Lucia",                                          "LCA", Currency.XCD, Continent.NORTH_AMERICA),
    /** Liechtenstein */
    LI("Liechtenstein",                                        "LIE", Currency.CHF, Continent.EUROPE),
    /** Sri Lanka */
    LK("Sri Lanka",                                            "LKA", Currency.LKR, Continent.ASIA),
    /** Liberia */
    LR("Liberia",                                              "LBR", Currency.LRD, Continent.AFRICA),
    /** Lesotho */
    LS("Lesotho",                                              "LSO", Currency.LSL, Continent.AFRICA),
    /** Lithuania */
    LT("Lithuania",                                            "LTU", Currency.EUR, Continent.EUROPE),
    /** Luxembourg */
    LU("Luxembourg",                                           "LUX", Currency.EUR, Continent.EUROPE),
    /** Latvia */
    LV("Latvia",                                               "LVA", Currency.EUR, Continent.EUROPE),
    /** Libya */
    LY("Libya",                                                "LBY", Currency.LYD, Continent.AFRICA),

    // -------------------------------------------------------------------------
    // M
    // -------------------------------------------------------------------------
    /** Morocco */
    MA("Morocco",                                              "MAR", Currency.MAD, Continent.AFRICA),
    /** Monaco */
    MC("Monaco",                                               "MCO", Currency.EUR, Continent.EUROPE),
    /** Moldova, Republic of */
    MD("Moldova, Republic of",                                 "MDA", Currency.MDL, Continent.EUROPE),
    /** Montenegro */
    ME("Montenegro",                                           "MNE", Currency.EUR, Continent.EUROPE),
    /** Saint Martin (French part) */
    MF("Saint Martin (French part)",                           "MAF", Currency.EUR, Continent.NORTH_AMERICA),
    /** Madagascar */
    MG("Madagascar",                                           "MDG", Currency.MGA, Continent.AFRICA),
    /** Marshall Islands */
    MH("Marshall Islands",                                     "MHL", Currency.USD, Continent.OCEANIA),
    /** North Macedonia */
    MK("North Macedonia",                                      "MKD", Currency.MKD, Continent.EUROPE),
    /** Mali */
    ML("Mali",                                                 "MLI", Currency.XOF, Continent.AFRICA),
    /** Myanmar */
    MM("Myanmar",                                              "MMR", Currency.MMK, Continent.ASIA),
    /** Mongolia */
    MN("Mongolia",                                             "MNG", Currency.MNT, Continent.ASIA),
    /** Macao */
    MO("Macao",                                                "MAC", Currency.MOP, Continent.ASIA),
    /** Northern Mariana Islands */
    MP("Northern Mariana Islands",                             "MNP", Currency.USD, Continent.OCEANIA),
    /** Martinique */
    MQ("Martinique",                                           "MTQ", Currency.EUR, Continent.NORTH_AMERICA),
    /** Mauritania */
    MR("Mauritania",                                           "MRT", Currency.MRU, Continent.AFRICA),
    /** Montserrat */
    MS("Montserrat",                                           "MSR", Currency.XCD, Continent.NORTH_AMERICA),
    /** Malta */
    MT("Malta",                                                "MLT", Currency.EUR, Continent.EUROPE),
    /** Mauritius */
    MU("Mauritius",                                            "MUS", Currency.MUR, Continent.AFRICA),
    /** Maldives */
    MV("Maldives",                                             "MDV", Currency.MVR, Continent.ASIA),
    /** Malawi */
    MW("Malawi",                                               "MWI", Currency.MWK, Continent.AFRICA),
    /** Mexico */
    MX("Mexico",                                               "MEX", Currency.MXN, Continent.NORTH_AMERICA),
    /** Malaysia */
    MY("Malaysia",                                             "MYS", Currency.MYR, Continent.ASIA),
    /** Mozambique */
    MZ("Mozambique",                                           "MOZ", Currency.MZN, Continent.AFRICA),

    // -------------------------------------------------------------------------
    // N
    // -------------------------------------------------------------------------
    /** Namibia */
    NA("Namibia",                                              "NAM", Currency.NAD, Continent.AFRICA),
    /** New Caledonia */
    NC("New Caledonia",                                        "NCL", Currency.XPF, Continent.OCEANIA),
    /** Niger */
    NE("Niger",                                                "NER", Currency.XOF, Continent.AFRICA),
    /** Norfolk Island */
    NF("Norfolk Island",                                       "NFK", Currency.AUD, Continent.OCEANIA),
    /** Nigeria */
    NG("Nigeria",                                              "NGA", Currency.NGN, Continent.AFRICA),
    /** Nicaragua */
    NI("Nicaragua",                                            "NIC", Currency.NIO, Continent.NORTH_AMERICA),
    /** Netherlands */
    NL("Netherlands",                                          "NLD", Currency.EUR, Continent.EUROPE),
    /** Norway */
    NO("Norway",                                               "NOR", Currency.NOK, Continent.EUROPE),
    /** Nepal */
    NP("Nepal",                                                "NPL", Currency.NPR, Continent.ASIA),
    /** Nauru */
    NR("Nauru",                                                "NRU", Currency.AUD, Continent.OCEANIA),
    /** Niue */
    NU("Niue",                                                 "NIU", Currency.NZD, Continent.OCEANIA),
    /** New Zealand */
    NZ("New Zealand",                                          "NZL", Currency.NZD, Continent.OCEANIA),

    // -------------------------------------------------------------------------
    // O
    // -------------------------------------------------------------------------
    /** Oman */
    OM("Oman",                                                 "OMN", Currency.OMR, Continent.ASIA),

    // -------------------------------------------------------------------------
    // P
    // -------------------------------------------------------------------------
    /** Panama */
    PA("Panama",                                               "PAN", Currency.USD, Continent.NORTH_AMERICA),
    /** Peru */
    PE("Peru",                                                 "PER", Currency.PEN, Continent.SOUTH_AMERICA),
    /** French Polynesia */
    PF("French Polynesia",                                     "PYF", Currency.XPF, Continent.OCEANIA),
    /** Papua New Guinea */
    PG("Papua New Guinea",                                     "PNG", Currency.PGK, Continent.OCEANIA),
    /** Philippines */
    PH("Philippines",                                          "PHL", Currency.PHP, Continent.ASIA),
    /** Pakistan */
    PK("Pakistan",                                             "PAK", Currency.PKR, Continent.ASIA),
    /** Poland */
    PL("Poland",                                               "POL", Currency.PLN, Continent.EUROPE),
    /** Saint Pierre and Miquelon */
    PM("Saint Pierre and Miquelon",                            "SPM", Currency.EUR, Continent.NORTH_AMERICA),
    /** Pitcairn */
    PN("Pitcairn",                                             "PCN", Currency.NZD, Continent.OCEANIA),
    /** Puerto Rico */
    PR("Puerto Rico",                                          "PRI", Currency.USD, Continent.NORTH_AMERICA),
    /** Palestine, State of */
    PS("Palestine, State of",                                  "PSE", Currency.ILS, Continent.ASIA),
    /** Portugal */
    PT("Portugal",                                             "PRT", Currency.EUR, Continent.EUROPE),
    /** Palau */
    PW("Palau",                                                "PLW", Currency.USD, Continent.OCEANIA),
    /** Paraguay */
    PY("Paraguay",                                             "PRY", Currency.PYG, Continent.SOUTH_AMERICA),

    // -------------------------------------------------------------------------
    // Q
    // -------------------------------------------------------------------------
    /** Qatar */
    QA("Qatar",                                                "QAT", Currency.QAR, Continent.ASIA),

    // -------------------------------------------------------------------------
    // R
    // -------------------------------------------------------------------------
    /** Réunion */
    RE("Réunion",                                              "REU", Currency.EUR, Continent.AFRICA),
    /** Romania */
    RO("Romania",                                              "ROU", Currency.RON, Continent.EUROPE),
    /** Serbia */
    RS("Serbia",                                               "SRB", Currency.RSD, Continent.EUROPE),
    /** Russian Federation */
    RU("Russian Federation",                                   "RUS", Currency.RUB, Continent.EUROPE),
    /** Rwanda */
    RW("Rwanda",                                               "RWA", Currency.RWF, Continent.AFRICA),

    // -------------------------------------------------------------------------
    // S
    // -------------------------------------------------------------------------
    /** Saudi Arabia */
    SA("Saudi Arabia",                                         "SAU", Currency.SAR, Continent.ASIA),
    /** Solomon Islands */
    SB("Solomon Islands",                                      "SLB", Currency.SBD, Continent.OCEANIA),
    /** Seychelles */
    SC("Seychelles",                                           "SYC", Currency.SCR, Continent.AFRICA),
    /** Sudan */
    SD("Sudan",                                                "SDN", Currency.SDG, Continent.AFRICA),
    /** Sweden */
    SE("Sweden",                                               "SWE", Currency.SEK, Continent.EUROPE),
    /** Singapore */
    SG("Singapore",                                            "SGP", Currency.SGD, Continent.ASIA),
    /** Saint Helena, Ascension and Tristan da Cunha */
    SH("Saint Helena, Ascension and Tristan da Cunha",         "SHN", Currency.SHP, Continent.AFRICA),
    /** Slovenia */
    SI("Slovenia",                                             "SVN", Currency.EUR, Continent.EUROPE),
    /** Svalbard and Jan Mayen */
    SJ("Svalbard and Jan Mayen",                               "SJM", Currency.NOK, Continent.EUROPE),
    /** Slovakia */
    SK("Slovakia",                                             "SVK", Currency.EUR, Continent.EUROPE),
    /** Sierra Leone */
    SL("Sierra Leone",                                         "SLE", Currency.SLE, Continent.AFRICA),
    /** San Marino */
    SM("San Marino",                                           "SMR", Currency.EUR, Continent.EUROPE),
    /** Senegal */
    SN("Senegal",                                              "SEN", Currency.XOF, Continent.AFRICA),
    /** Somalia */
    SO("Somalia",                                              "SOM", Currency.SOS, Continent.AFRICA),
    /** Suriname */
    SR("Suriname",                                             "SUR", Currency.SRD, Continent.SOUTH_AMERICA),
    /** South Sudan */
    SS("South Sudan",                                          "SSD", Currency.SSP, Continent.AFRICA),
    /** São Tomé and Príncipe */
    ST("São Tomé and Príncipe",                                "STP", Currency.STN, Continent.AFRICA),
    /** El Salvador */
    SV("El Salvador",                                          "SLV", Currency.USD, Continent.NORTH_AMERICA),
    /** Sint Maarten (Dutch part) */
    SX("Sint Maarten (Dutch part)",                            "SXM", Currency.ANG, Continent.NORTH_AMERICA),
    /** Syrian Arab Republic */
    SY("Syrian Arab Republic",                                 "SYR", Currency.SYP, Continent.ASIA),
    /** Eswatini */
    SZ("Eswatini",                                             "SWZ", Currency.SZL, Continent.AFRICA),

    // -------------------------------------------------------------------------
    // T
    // -------------------------------------------------------------------------
    /** Turks and Caicos Islands */
    TC("Turks and Caicos Islands",                             "TCA", Currency.USD, Continent.NORTH_AMERICA),
    /** Chad */
    TD("Chad",                                                 "TCD", Currency.XAF, Continent.AFRICA),
    /** French Southern Territories */
    TF("French Southern Territories",                          "ATF", Currency.EUR, Continent.ANTARCTICA),
    /** Togo */
    TG("Togo",                                                 "TGO", Currency.XOF, Continent.AFRICA),
    /** Thailand */
    TH("Thailand",                                             "THA", Currency.THB, Continent.ASIA),
    /** Tajikistan */
    TJ("Tajikistan",                                           "TJK", Currency.TJS, Continent.ASIA),
    /** Tokelau */
    TK("Tokelau",                                              "TKL", Currency.NZD, Continent.OCEANIA),
    /** Timor-Leste */
    TL("Timor-Leste",                                          "TLS", Currency.USD, Continent.ASIA),
    /** Turkmenistan */
    TM("Turkmenistan",                                         "TKM", Currency.TMT, Continent.ASIA),
    /** Tunisia */
    TN("Tunisia",                                              "TUN", Currency.TND, Continent.AFRICA),
    /** Tonga */
    TO("Tonga",                                                "TON", Currency.TOP, Continent.OCEANIA),
    /** Türkiye */
    TR("Türkiye",                                              "TUR", Currency.TRY, Continent.ASIA),
    /** Trinidad and Tobago */
    TT("Trinidad and Tobago",                                  "TTO", Currency.TTD, Continent.NORTH_AMERICA),
    /** Tuvalu */
    TV("Tuvalu",                                               "TUV", Currency.AUD, Continent.OCEANIA),
    /** Taiwan, Province of China */
    TW("Taiwan, Province of China",                            "TWN", Currency.TWD, Continent.ASIA),
    /** Tanzania, United Republic of */
    TZ("Tanzania, United Republic of",                         "TZA", Currency.TZS, Continent.AFRICA),

    // -------------------------------------------------------------------------
    // U
    // -------------------------------------------------------------------------
    /** Ukraine */
    UA("Ukraine",                                              "UKR", Currency.UAH, Continent.EUROPE),
    /** Uganda */
    UG("Uganda",                                               "UGA", Currency.UGX, Continent.AFRICA),
    /** United States Minor Outlying Islands */
    UM("United States Minor Outlying Islands",                 "UMI", Currency.USD, Continent.OCEANIA),
    /** United States of America */
    US("United States of America",                             "USA", Currency.USD, Continent.NORTH_AMERICA),
    /** Uruguay */
    UY("Uruguay",                                              "URY", Currency.UYU, Continent.SOUTH_AMERICA),
    /** Uzbekistan */
    UZ("Uzbekistan",                                           "UZB", Currency.UZS, Continent.ASIA),

    // -------------------------------------------------------------------------
    // V
    // -------------------------------------------------------------------------
    /** Holy See */
    VA("Holy See",                                             "VAT", Currency.EUR, Continent.EUROPE),
    /** Saint Vincent and the Grenadines */
    VC("Saint Vincent and the Grenadines",                     "VCT", Currency.XCD, Continent.NORTH_AMERICA),
    /** Venezuela (Bolivarian Republic of) */
    VE("Venezuela (Bolivarian Republic of)",                   "VEN", Currency.VES, Continent.SOUTH_AMERICA),
    /** Virgin Islands (British) */
    VG("Virgin Islands (British)",                             "VGB", Currency.USD, Continent.NORTH_AMERICA),
    /** Virgin Islands (U.S.) */
    VI("Virgin Islands (U.S.)",                                "VIR", Currency.USD, Continent.NORTH_AMERICA),
    /** Viet Nam */
    VN("Viet Nam",                                             "VNM", Currency.VND, Continent.ASIA),
    /** Vanuatu */
    VU("Vanuatu",                                              "VUT", Currency.VUV, Continent.OCEANIA),

    // -------------------------------------------------------------------------
    // W
    // -------------------------------------------------------------------------
    /** Wallis and Futuna */
    WF("Wallis and Futuna",                                    "WLF", Currency.XPF, Continent.OCEANIA),
    /** Samoa */
    WS("Samoa",                                                "WSM", Currency.WST, Continent.OCEANIA),

    // -------------------------------------------------------------------------
    // X  (user-assigned, but widely adopted in banking)
    // -------------------------------------------------------------------------
    /** Kosovo (user-assigned; widely adopted in banking and payment systems) */
    XK("Kosovo",                                               "XKX", Currency.EUR, Continent.EUROPE),

    // -------------------------------------------------------------------------
    // Y
    // -------------------------------------------------------------------------
    /** Yemen */
    YE("Yemen",                                                "YEM", Currency.YER, Continent.ASIA),
    /** Mayotte */
    YT("Mayotte",                                              "MYT", Currency.EUR, Continent.AFRICA),

    // -------------------------------------------------------------------------
    // Z
    // -------------------------------------------------------------------------
    /** South Africa */
    ZA("South Africa",                                         "ZAF", Currency.ZAR, Continent.AFRICA),
    /** Zambia */
    ZM("Zambia",                                               "ZMB", Currency.ZMW, Continent.AFRICA),
    /** Zimbabwe */
    ZW("Zimbabwe",                                             "ZWE", Currency.ZWG, Continent.AFRICA);

    /**
     * Dedicated allocation-free registry lookup for {@code Country} constants mapped by their two-letter code.
     */
    private static final Alpha2EnumLookup<Country> LOOKUP = new Alpha2EnumLookup<>(Country.class, Country::name);

    /** The number of letters in an Alpha-3 code. */
    private static final int                       ALPHA3_LEN    = 3;

    /** The number of letters A-Z, the radix of {@link #packAlpha3}. */
    private static final int                       ALPHABET_SIZE = 26;

    /** The packed Alpha-3 codes of all constants in ascending order, see {@link #packAlpha3}. */
    private static final int[]                     ALPHA3_KEYS;

    /** The constants in the order of {@link #ALPHA3_KEYS}. */
    private static final Country[]                 ALPHA3_COUNTRIES;

    static {
        ALPHA3_COUNTRIES = values();
        Arrays.sort(ALPHA3_COUNTRIES, comparing(Country::getAlpha3));
        ALPHA3_KEYS = new int[ALPHA3_COUNTRIES.length];
        for (int i = 0; i < ALPHA3_COUNTRIES.length; i++) {
            String code = ALPHA3_COUNTRIES[i].alpha3;
            ALPHA3_KEYS[i] = packAlpha3(code.charAt(0), code.charAt(1), code.charAt(2));
        }
    }

    /** The English short country name as defined in ISO 3166-1. */
    private final String                           countryName;

    /** The three-letter ISO 3166-1 Alpha-3 code. */
    private final String                           alpha3;

    /**
     * The primary ISO 4217 currency used in this country or territory.
     * <p>
     * {@code null} only for {@link #AQ} (Antarctica), which has no currency in use.
     */
    private final Currency                         currency;

    /**
     * The continent of this country or territory.
     */
    private final Continent                        continent;

    Country(String countryName, String alpha3, Currency currency, Continent continent) {
        this.countryName = countryName;
        this.alpha3      = alpha3;
        this.currency    = currency;
        this.continent   = continent;
    }

    /**
     * Returns the two-letter ISO 3166-1 Alpha-2 code (identical to {@link #name()}).
     * <p>
     * Provided for convenience and symmetry with {@link #getCountryName()}.
     *
     * @return the Alpha-2 code (e.g., {@code "CN"}, {@code "JP"}, etc.)
     */
    public String getCode() {
        return name();
    }

    /**
     * Returns the English short country name as defined in ISO 3166-1.
     *
     * @return the English country name (e.g., {@code "Bolivia (Plurinational State of)"})
     */
    public String getCountryName() {
        return countryName;
    }

    /**
     * Returns the three-letter ISO 3166-1 Alpha-3 code.
     * <p>
     * {@link #XK} (Kosovo) has no code assigned by ISO and returns the user-assigned
     * {@code "XKX"}, as used by the EU and the ECB.
     *
     * @return the Alpha-3 code (e.g., {@code "DEU"}, {@code "CHE"}), never {@code null}
     *
     * @since 1.8.15
     */
    public String getAlpha3() {
        return alpha3;
    }

    /**
     * Returns the primary ISO 4217 currency used in this country or territory.
     * <p>
     * The only constant that returns {@code null} is {@link #AQ} (Antarctica),
     * which has no internationally recognized currency in use.
     *
     * @return the {@link Currency} constant, or {@code null} for {@link #AQ}
     *
     * @since 1.8.5
     */
    public Currency getCurrency() {
        return currency;
    }

    /**
     * Returns the continent of this country or territory.
     *
     * @return the continent
     * @since 1.8.8
     */
    public Continent getContinent() {
        return continent;
    }

    /**
     * Formats this country for log messages, e.g. {@code "Germany (DE)"}.
     *
     * @return the formatted string
     * @since 1.8.12
     */
    public String getLongName() {
        return getCountryName() + " (" + getCode() + ")";
    }

    /**
     * Looks up the enum constant for the given two-letter country code.
     * <p>
     * Accepts any {@link CharSequence} implementation ({@link String}, {@link StringBuilder},
     * {@link StringBuffer}, etc.) so callers are not forced to materialize a {@code String}
     * solely for this lookup.
     * <p>
     * The lookup is case-sensitive; only uppercase codes are recognized
     * (e.g., {@code "LT"} matches, {@code "lt"} does not).
     * <p>
     * Leading or trailing whitespace is <em>not</em> stripped - {@code " DE"} is not
     * a valid two-letter code and returns {@code null}.
     *
     * @param code the two-letter ISO 3166-1 Alpha-2 code (case-sensitive, e.g., {@code "LV"});
     *             may be any {@link CharSequence}
     * @return the matching {@link Country} constant,
     *         or {@code null} if the code is {@code null}, not exactly two characters, or unknown
     */
    public static Country fromCode(CharSequence code) {
        return LOOKUP.fromCode(code);
    }

    /**
     * Looks up the enum constant for the given three-letter ISO 3166-1 Alpha-3 code.
     * <p>
     * Like {@link #fromCode(CharSequence)}, the lookup is allocation-free and case-sensitive
     * (e.g., {@code "DEU"} matches, {@code "deu"} does not), and whitespace is not stripped.
     * {@code "XKX"} returns {@link #XK}.
     *
     * @param code the three-letter Alpha-3 code (case-sensitive); may be any {@link CharSequence}
     * @return the matching {@link Country} constant,
     *         or {@code null} if the code is {@code null}, not exactly three characters, or unknown
     *
     * @since 1.8.15
     */
    public static Country fromAlpha3(CharSequence code) {
        if (code == null || code.length() != ALPHA3_LEN) {
            return null;
        }
        char c1 = code.charAt(0);
        char c2 = code.charAt(1);
        char c3 = code.charAt(2);
        if (!CharUtil.isUpperCase(c1) || !CharUtil.isUpperCase(c2) || !CharUtil.isUpperCase(c3)) {
            return null;
        }
        int idx = Arrays.binarySearch(ALPHA3_KEYS, packAlpha3(c1, c2, c3));
        return idx >= 0 ? ALPHA3_COUNTRIES[idx] : null;
    }

    /**
     * Packs three uppercase letters into a unique int between 0 and 17,575.
     *
     * @param c1 the first uppercase letter
     * @param c2 the second uppercase letter
     * @param c3 the third uppercase letter
     * @return the packed value
     */
    private static int packAlpha3(char c1, char c2, char c3) {
        return ((c1 - 'A') * ALPHABET_SIZE + (c2 - 'A')) * ALPHABET_SIZE + (c3 - 'A');
    }

    /**
     * High-performance check using primitive chars.
     * <p>
     * Zero-allocation, no String or Integer creation.
     *
     * @param c1 the first letter of the two-letter code (case-sensitive)
     * @param c2 the second letter of the two-letter code (case-sensitive)
     * @return {@code true} if the code is an officially assigned ISO 3166-1 Alpha-2 code;
     *         {@code false} otherwise
     */
    public static boolean isAssigned(char c1, char c2) {
        return LOOKUP.isAssigned(c1, c2);
    }

    /**
     * Checks whether the given value is a valid, officially assigned ISO 3166-1 Alpha-2 code.
     * <p>
     * Accepts any {@link CharSequence} implementation ({@link String}, {@link StringBuilder},
     * {@link StringBuffer}, etc.).
     * <p>
     * This method performs an exact lookup against the full list of assigned codes.
     * Pure format checks (two uppercase letters A-Z) are <em>not</em> sufficient -
     * for example, {@code "AA"} or {@code "ZZ"} pass a format check but are not assigned.
     *
     * @param code the two-letter code to check (case-sensitive); may be any {@link CharSequence}
     * @return {@code true} if the code is an officially assigned ISO 3166-1 Alpha-2 code;
     *         {@code false} otherwise
     */
    public static boolean isAssigned(CharSequence code) {
        return LOOKUP.fromCode(code) != null;
    }

    /**
     * Returns a human-readable representation combining the code and country name.
     * <p>
     * Example: {@code "Country[IQ, name=Iraq]"}
     *
     * @return the formatted string
     */
    @Override
    public String toString() {
        return getClass().getSimpleName() + '[' + name() + ", name=" + countryName + ']';
    }

    /**
     * Converts a two-letter ISO 3166-1 Alpha-2 country code (e.g., "DE", "PS")
     * into its corresponding flag emoji representation (e.g., 🇩🇪, 🇵🇸).
     * <p>
     * This conversion relies on the Unicode Regional Indicator Symbol Letters (RIS)
     * which are calculated by adding an offset to the uppercase ASCII value of the letters.
     *
     * @param countryCode the two-letter uppercase Alpha-2 country code, must not be null
     * @return the flag emoji string
     * @throws IllegalArgumentException if the provided {@code countryCode} is null or not a valid
     *                                   two-letter uppercase code
     *
     * @since 1.8.9
     */
    public static String createFlagEmoji(String countryCode) {
        if (countryCode == null
            || countryCode.length() != 2
            || !Character.isUpperCase(countryCode.charAt(0))
            || !Character.isUpperCase(countryCode.charAt(1))) {
            throw new IllegalArgumentException(String.format("Valid country code required: %s", countryCode));
        }

        // the base Unicode value for the Regional Indicator Symbol Letter 'A'
        int regionalIndicatorOffset = 0x1F1E6;

        return new StringBuilder()
            // convert the first letter: ('D' - 'A' + Offset) -> RIS 'D'
            .appendCodePoint(countryCode.charAt(0) - 'A' + regionalIndicatorOffset)
            // convert the second letter: ('E' - 'A' + Offset) -> RIS 'E'
            .appendCodePoint(countryCode.charAt(1) - 'A' + regionalIndicatorOffset)
            .toString();
    }

}
