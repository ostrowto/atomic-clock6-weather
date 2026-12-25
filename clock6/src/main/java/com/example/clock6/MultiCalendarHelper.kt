package com.example.clock6

import android.content.SharedPreferences
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.TimeZone

enum class CalendarLang(val code: String, val badge: String, val displayName: String) {
    PL("pl", "PL", "Polski (PL)"),
    DE("de", "DE", "Deutsch (DE)"),
    EN("en", "EN", "English (EN)");

    companion object {
        fun fromCode(code: String?): CalendarLang = entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PL
    }
}

enum class GermanState(val code: String, val displayName: String) {
    ALL("ALL", "Bundesweit (Standard)"),
    BW("BW", "Baden-Württemberg"),
    BY("BY", "Bayern"),
    BE("BE", "Berlin"),
    BB("BB", "Brandenburg"),
    HB("HB", "Bremen"),
    HH("HH", "Hamburg"),
    HE("HE", "Hessen"),
    MV("MV", "Mecklenburg-Vorpommern"),
    NI("NI", "Niedersachsen"),
    NW("NW", "Nordrhein-Westfalen"),
    RP("RP", "Rheinland-Pfalz"),
    SL("SL", "Saarland"),
    SN("SN", "Sachsen"),
    ST("ST", "Sachsen-Anhalt"),
    SH("SH", "Schleswig-Holstein"),
    TH("TH", "Thüringen");

    companion object {
        fun fromCode(code: String?): GermanState = entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ALL

        fun fromRegionText(regionName: String?, regionCode: String? = null): GermanState {
            val rc = regionCode?.uppercase(Locale.ROOT)?.removePrefix("DE-").orEmpty()
            entries.firstOrNull { it != ALL && it.code == rc }?.let { return it }
            val rn = regionName?.lowercase(Locale.ROOT).orEmpty()
            return when {
                rn.contains("baden") -> BW
                rn.contains("bayern") || rn.contains("bavaria") -> BY
                rn.contains("berlin") -> BE
                rn.contains("brandenburg") -> BB
                rn.contains("bremen") -> HB
                rn.contains("hamburg") -> HH
                rn.contains("hessen") || rn.contains("hesse") -> HE
                rn.contains("mecklenburg") -> MV
                rn.contains("niedersachsen") || rn.contains("lower saxony") -> NI
                rn.contains("nordrhein") || rn.contains("north rhine") || rn.contains("nrw") -> NW
                rn.contains("rheinland") || rn.contains("rhineland") -> RP
                rn.contains("saarland") -> SL
                rn.contains("sachsen-anhalt") || rn.contains("saxony-anhalt") -> ST
                rn.contains("sachsen") || rn.contains("saxony") -> SN
                rn.contains("schleswig") -> SH
                rn.contains("thüringen") || rn.contains("thueringen") || rn.contains("thuringia") -> TH
                else -> ALL
            }
        }
    }
}

enum class EnRegion(val code: String, val displayName: String) {
    INTL("INTL", "International"),
    US("US", "United States (US)"),
    UK("UK", "United Kingdom (UK)");

    companion object {
        fun fromCode(code: String?): EnRegion = entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INTL
    }
}

data class CalendarConfig(
    val isAuto: Boolean = true,
    val lang: CalendarLang = CalendarLang.PL,
    val germanState: GermanState = GermanState.ALL,
    val enRegion: EnRegion = EnRegion.INTL
) {
    fun badgeText(): String = when (lang) {
        CalendarLang.PL -> "PL"
        CalendarLang.DE -> if (germanState == GermanState.ALL) "DE" else "DE·${germanState.code}"
        CalendarLang.EN -> if (enRegion == EnRegion.INTL) "EN" else "EN·${enRegion.code}"
    }

    fun locale(): Locale = when (lang) {
        CalendarLang.PL -> Locale.forLanguageTag("pl-PL")
        CalendarLang.DE -> Locale.forLanguageTag("de-DE")
        CalendarLang.EN -> if (enRegion == EnRegion.UK) Locale.UK else Locale.US
    }
}

/**
 * Multi-language holiday & name day engine (PL, DE with all 16 Bundesländer, EN US/UK/INTL).
 * German & US name days derived from open-source MIT-licensed datasets (xnekv03/nameday-api, WadohS/hacs-ephemeride).
 */
object MultiCalendarHelper {
    private const val KEY_AUTO = "cal_auto"
    private const val KEY_LANG = "cal_lang"
    private const val KEY_DE_STATE = "cal_de_state"
    private const val KEY_EN_REGION = "cal_en_region"

    fun detectOfflineConfig(): CalendarConfig {
        val tz = TimeZone.getDefault().id
        val loc = Locale.getDefault()
        val langTag = loc.language.lowercase(Locale.ROOT)
        val country = loc.country.uppercase(Locale.ROOT)

        return when {
            tz.contains("Warsaw") || langTag == "pl" || country == "PL" ->
                CalendarConfig(isAuto = true, lang = CalendarLang.PL)
            tz.contains("Berlin") || tz.contains("Busingen") || langTag == "de" || country == "DE" ->
                CalendarConfig(isAuto = true, lang = CalendarLang.DE, germanState = GermanState.ALL)
            tz.contains("London") || country == "GB" || country == "UK" ->
                CalendarConfig(isAuto = true, lang = CalendarLang.EN, enRegion = EnRegion.UK)
            tz.startsWith("America/") || country == "US" ->
                CalendarConfig(isAuto = true, lang = CalendarLang.EN, enRegion = EnRegion.US)
            else ->
                CalendarConfig(isAuto = true, lang = CalendarLang.EN, enRegion = EnRegion.INTL)
        }
    }

    fun configFromLocation(countryCode: String?, regionName: String?, regionCode: String? = null): CalendarConfig {
        val cc = countryCode?.uppercase(Locale.ROOT).orEmpty()
        return when (cc) {
            "PL" -> CalendarConfig(isAuto = true, lang = CalendarLang.PL)
            "DE" -> CalendarConfig(
                isAuto = true,
                lang = CalendarLang.DE,
                germanState = GermanState.fromRegionText(regionName, regionCode)
            )
            "GB", "UK" -> CalendarConfig(isAuto = true, lang = CalendarLang.EN, enRegion = EnRegion.UK)
            "US" -> CalendarConfig(isAuto = true, lang = CalendarLang.EN, enRegion = EnRegion.US)
            else -> detectOfflineConfig()
        }
    }

    fun loadConfig(prefs: SharedPreferences): CalendarConfig {
        val isAuto = prefs.getBoolean(KEY_AUTO, true)
        if (isAuto) {
            val savedLang = prefs.getString(KEY_LANG, null)
            return if (savedLang != null) {
                CalendarConfig(
                    isAuto = true,
                    lang = CalendarLang.fromCode(savedLang),
                    germanState = GermanState.fromCode(prefs.getString(KEY_DE_STATE, "ALL")),
                    enRegion = EnRegion.fromCode(prefs.getString(KEY_EN_REGION, "INTL"))
                )
            } else {
                detectOfflineConfig()
            }
        }
        return CalendarConfig(
            isAuto = false,
            lang = CalendarLang.fromCode(prefs.getString(KEY_LANG, "pl")),
            germanState = GermanState.fromCode(prefs.getString(KEY_DE_STATE, "ALL")),
            enRegion = EnRegion.fromCode(prefs.getString(KEY_EN_REGION, "INTL"))
        )
    }

    fun saveConfig(prefs: SharedPreferences, config: CalendarConfig) {
        prefs.edit()
            .putBoolean(KEY_AUTO, config.isAuto)
            .putString(KEY_LANG, config.lang.code)
            .putString(KEY_DE_STATE, config.germanState.code)
            .putString(KEY_EN_REGION, config.enRegion.code)
            .apply()
    }

    fun nameDayLabel(lang: CalendarLang): String = when (lang) {
        CalendarLang.PL -> "Imieniny"
        CalendarLang.DE -> "Namenstage"
        CalendarLang.EN -> "Name day"
    }

    fun menuTitle(lang: CalendarLang): String = when (lang) {
        CalendarLang.PL -> "Język, region i święta"
        CalendarLang.DE -> "Sprache, Region & Feiertage"
        CalendarLang.EN -> "Language, Region & Holidays"
    }

    fun autoLabel(lang: CalendarLang): String = when (lang) {
        CalendarLang.PL -> "Auto (wg lokalizacji / strefy)"
        CalendarLang.DE -> "Auto (Standort / Zeitzone)"
        CalendarLang.EN -> "Auto (location / timezone)"
    }

    fun getEasterSunday(year: Int): LocalDate = PolishCalendarHelper.getEasterSunday(year)

    private fun getBussUndBettag(year: Int): LocalDate {
        val nov22 = LocalDate.of(year, 11, 22)
        return nov22.with(TemporalAdjusters.previousOrSame(DayOfWeek.WEDNESDAY))
    }

    fun getHoliday(year: Int, month: Int, day: Int, config: CalendarConfig): String? = when (config.lang) {
        CalendarLang.PL -> PolishCalendarHelper.getHoliday(year, month, day)
        CalendarLang.DE -> getHolidayDE(year, month, day, config.germanState)
        CalendarLang.EN -> getHolidayEN(year, month, day, config.enRegion)
    }

    private fun getHolidayDE(year: Int, month: Int, day: Int, state: GermanState): String? {
        val today = LocalDate.of(year, month, day)
        val easter = getEasterSunday(year)

        when {
            month == 1 && day == 1 -> return "Neujahr"
            today == easter.minusDays(2) -> return "Karfreitag"
            today == easter.plusDays(1) -> return "Ostermontag"
            month == 5 && day == 1 -> return "Tag der Arbeit"
            today == easter.plusDays(39) -> return "Christi Himmelfahrt"
            today == easter.plusDays(50) -> return "Pfingstmontag"
            month == 10 && day == 3 -> return "Tag der Deutschen Einheit"
            month == 12 && day == 25 -> return "1. Weihnachtstag"
            month == 12 && day == 26 -> return "2. Weihnachtstag"
        }

        when {
            month == 1 && day == 6 && state in setOf(GermanState.BW, GermanState.BY, GermanState.ST) ->
                return "Heilige Drei Könige"
            month == 3 && day == 8 && state in setOf(GermanState.BE, GermanState.MV) ->
                return "Internationaler Frauentag"
            today == easter && state == GermanState.BB ->
                return "Ostersonntag"
            today == easter.plusDays(49) && state == GermanState.BB ->
                return "Pfingstsonntag"
            today == easter.plusDays(60) && state in setOf(GermanState.BW, GermanState.BY, GermanState.HE, GermanState.NW, GermanState.RP, GermanState.SL) ->
                return "Fronleichnam"
            month == 8 && day == 15 && state in setOf(GermanState.SL, GermanState.BY) ->
                return if (state == GermanState.BY) "Mariä Himmelfahrt (regional BY)" else "Mariä Himmelfahrt"
            month == 9 && day == 20 && state == GermanState.TH ->
                return "Weltkindertag"
            month == 10 && day == 31 && state in setOf(GermanState.BB, GermanState.HB, GermanState.HH, GermanState.MV, GermanState.NI, GermanState.SN, GermanState.ST, GermanState.SH, GermanState.TH) ->
                return "Reformationstag"
            month == 11 && day == 1 && state in setOf(GermanState.BW, GermanState.BY, GermanState.NW, GermanState.RP, GermanState.SL) ->
                return "Allerheiligen"
            state == GermanState.SN && today == getBussUndBettag(year) ->
                return "Buß- und Bettag"
        }

        val mothersDay = LocalDate.of(year, 5, 1).with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.SUNDAY))
        return when {
            month == 2 && day == 14 -> "Valentinstag"
            today == mothersDay -> "Muttertag"
            month == 12 && day == 6 -> "Nikolaus"
            month == 12 && day == 24 -> "Heiligabend"
            month == 12 && day == 31 -> "Silvester"
            else -> null
        }
    }

    private fun getHolidayEN(year: Int, month: Int, day: Int, region: EnRegion): String? {
        val today = LocalDate.of(year, month, day)
        val easter = getEasterSunday(year)

        if (month == 1 && day == 1) return "New Year's Day"
        if (month == 12 && day == 24) return "Christmas Eve"
        if (month == 12 && day == 25) return "Christmas Day"
        if (month == 12 && day == 31) return "New Year's Eve"

        when (region) {
            EnRegion.US -> {
                val mlk = LocalDate.of(year, 1, 1).with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.MONDAY))
                val pres = LocalDate.of(year, 2, 1).with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.MONDAY))
                val mem = LocalDate.of(year, 5, 1).with(TemporalAdjusters.lastInMonth(DayOfWeek.MONDAY))
                val labor = LocalDate.of(year, 9, 1).with(TemporalAdjusters.dayOfWeekInMonth(1, DayOfWeek.MONDAY))
                val col = LocalDate.of(year, 10, 1).with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY))
                val thx = LocalDate.of(year, 11, 1).with(TemporalAdjusters.dayOfWeekInMonth(4, DayOfWeek.THURSDAY))
                val mom = LocalDate.of(year, 5, 1).with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.SUNDAY))
                val dad = LocalDate.of(year, 6, 1).with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.SUNDAY))
                when {
                    today == mlk -> return "Martin Luther King Jr. Day"
                    today == pres -> return "Presidents' Day"
                    today == mem -> return "Memorial Day"
                    month == 6 && day == 19 -> return "Juneteenth"
                    month == 7 && day == 4 -> return "Independence Day"
                    today == labor -> return "Labor Day"
                    today == col -> return "Columbus Day"
                    month == 11 && day == 11 -> return "Veterans Day"
                    today == thx -> return "Thanksgiving Day"
                    today == mom -> return "Mother's Day"
                    today == dad -> return "Father's Day"
                }
            }
            EnRegion.UK -> {
                val earlyMay = LocalDate.of(year, 5, 1).with(TemporalAdjusters.dayOfWeekInMonth(1, DayOfWeek.MONDAY))
                val springBank = LocalDate.of(year, 5, 1).with(TemporalAdjusters.lastInMonth(DayOfWeek.MONDAY))
                val summerBank = LocalDate.of(year, 8, 1).with(TemporalAdjusters.lastInMonth(DayOfWeek.MONDAY))
                when {
                    today == easter.minusDays(2) -> return "Good Friday"
                    today == easter.plusDays(1) -> return "Easter Monday"
                    today == earlyMay -> return "Early May Bank Holiday"
                    today == springBank -> return "Spring Bank Holiday"
                    today == summerBank -> return "Summer Bank Holiday"
                    month == 12 && day == 26 -> return "Boxing Day"
                }
            }
            EnRegion.INTL -> {
                val mom = LocalDate.of(year, 5, 1).with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.SUNDAY))
                when {
                    today == easter.minusDays(2) -> return "Good Friday"
                    today == easter -> return "Easter Sunday"
                    today == easter.plusDays(1) -> return "Easter Monday"
                    month == 4 && day == 22 -> return "Earth Day"
                    month == 5 && day == 1 -> return "International Workers' Day"
                    today == mom -> return "Mother's Day"
                    month == 12 && day == 26 -> return "Boxing Day"
                }
            }
        }

        return when {
            month == 2 && day == 14 -> "Valentine's Day"
            month == 3 && day == 17 -> "St. Patrick's Day"
            month == 10 && day == 31 -> "Halloween"
            else -> null
        }
    }

    fun getNameDays(month: Int, day: Int, config: CalendarConfig): String = when (config.lang) {
        CalendarLang.PL -> PolishCalendarHelper.getNameDays(month, day)
        CalendarLang.DE -> NAME_DAYS_DE["$month-$day"].orEmpty()
        CalendarLang.EN -> NAME_DAYS_EN["$month-$day"].orEmpty()
    }

    fun getInfoText(year: Int, month: Int, day: Int, config: CalendarConfig): String {
        val holiday = getHoliday(year, month, day, config)
        val nameDays = getNameDays(month, day, config)
        val label = nameDayLabel(config.lang)
        return when {
            holiday != null && nameDays.isNotEmpty() -> "★ $holiday • $label: $nameDays"
            holiday != null -> "★ $holiday"
            nameDays.isNotEmpty() -> "$label: $nameDays"
            else -> ""
        }
    }

    private val NAME_DAYS_DE: Map<String, String> = mapOf(
        "1-1" to "Maria, Wilhelm, Manuela",
        "1-2" to "Makarius, Gregor, Otfried",
        "1-3" to "Genoveva, Odilo, Irma",
        "1-4" to "Angelika, Christiane",
        "1-5" to "Emilia, Johann",
        "1-6" to "Kaspar, Melchior, Balthasar",
        "1-7" to "Reinhold, Valentin",
        "1-8" to "Severin, Erhard, Gudula",
        "1-9" to "Adrian, Julian, Alice",
        "1-10" to "Paul, Leonie",
        "1-11" to "Thomas",
        "1-12" to "Ernst, Tatjana, Xenia",
        "1-13" to "Jutta, Hilarius, Hilmar",
        "1-14" to "Felix, Rainer, Engelmar",
        "1-15" to "Arnold, Romedius, Arno",
        "1-16" to "Marcel, Tilman, Dietwald",
        "1-17" to "Anton, Rosalind, Toni",
        "1-18" to "Ulfried, Margitta, Prisca",
        "1-19" to "Mario, Martha, Pia",
        "1-20" to "Fabian, Sebastian, Ursula",
        "1-21" to "Agnes, Meinrad, Ines",
        "1-22" to "Vinzenz, Dietlinde, Jana",
        "1-23" to "Hartmut, Emerentia, Guido",
        "1-24" to "Vera, Bernd, Franz",
        "1-25" to "Wolfram, Pauli",
        "1-26" to "Timotheus, Titus, Paula",
        "1-27" to "Angela, Alrun, Gerd",
        "1-28" to "Manfred, Karl, Karolina",
        "1-29" to "Gerhard, Josef, Gerd",
        "1-30" to "Martina, Adelgunde",
        "1-31" to "Marcella, Rudbert",
        "2-1" to "Brigitta, Brigitte, Reginald",
        "2-2" to "Bodo, Stephan",
        "2-3" to "Blasius, Ansgar, Oskar",
        "2-4" to "Andreas, Veronika, Jenny",
        "2-5" to "Agatha, Albuin, Agathe",
        "2-6" to "Dorothea, Doris, Paul",
        "2-7" to "Richard, Ronan, Ava",
        "2-8" to "Hieronymus, Elfrieda, Philipp",
        "2-9" to "Apollonia, Anna, Katharina",
        "2-10" to "Scholastika, Bruno",
        "2-11" to "Theodora, Maria, Lourdes",
        "2-12" to "Benedikt, Eulalia",
        "2-13" to "Christina, Adolf, Gisela",
        "2-14" to "Valentin, Cyrill, Method",
        "2-15" to "Georgia, Jovita",
        "2-16" to "Juliana, Liane",
        "2-17" to "Alexis, Benignus",
        "2-18" to "Constanze, Simon, Simone",
        "2-19" to "Irmgard, Hedwig, Irma",
        "2-20" to "Corona, Falko, Jacinta",
        "2-21" to "Peter, Enrica, Gunhild",
        "2-22" to "Isabella, Petri, Pit",
        "2-23" to "Polykarp, Romana, Raffaela",
        "2-24" to "Matthias, Mats, Mattes",
        "2-25" to "Walburga, Edeltraud",
        "2-26" to "Mechthild, Gerlinde, Denis",
        "2-27" to "Gabriel, Markus, Baldur",
        "2-28" to "Roman, Oswald, Detlev",
        "2-29" to "Oswald",
        "3-1" to "Albin, Roger, Leontina",
        "3-2" to "Volker, Agnes, Karl",
        "3-3" to "Kunigunde, Friedrich, Camilla",
        "3-4" to "Kasimir, Edwin, Humbert",
        "3-5" to "Gerda, Olivia, Dietmar",
        "3-6" to "Fridolin, Nicole, Nicola",
        "3-7" to "Reinhard, Felicitas, Perpetua",
        "3-8" to "Gerhard",
        "3-9" to "Franziska, Bruno, Dominik",
        "3-10" to "Emil, Gustav",
        "3-11" to "Rosina, Ulrich, Alram",
        "3-12" to "Beatrix, Almut, Serafina",
        "3-13" to "Judith, Pauline, Leander",
        "3-14" to "Mathilde, Eva, Evelyn",
        "3-15" to "Klemens, Louise",
        "3-16" to "Herbert, Rüdiger",
        "3-17" to "Gertrud, Patrick, Gertraud",
        "3-18" to "Edward, Cyrill, Sibylle",
        "3-19" to "Josef, Josefa, Josefine",
        "3-20" to "Claudia, Wolfram",
        "3-21" to "Christian, Axel, Emilia",
        "3-22" to "Lea, Elmar, Reinhilde",
        "3-23" to "Otto, Rebekka, Toribio",
        "3-24" to "Karin, Elias, Heidelinde",
        "3-25" to "Lucia",
        "3-26" to "Ludger, Manuel, Lara",
        "3-27" to "Augusta, Ernst, Heimo",
        "3-28" to "Guntram, Willy, Ingbert",
        "3-29" to "Helmut, Berthold, Ludolf",
        "3-30" to "Amadeus, Diemut",
        "3-31" to "Cornelia, Benjamin, Ben",
        "4-1" to "Irene, Hugo, Irina",
        "4-2" to "Mirjam, Sandra, Frank",
        "4-3" to "Richard, Lisa, Irene",
        "4-4" to "Isidor, Konrad, Kurt",
        "4-5" to "Crescentia, Vinzenz, Juliane",
        "4-6" to "Sixtus, William",
        "4-7" to "Johann, Baptist, Ralph",
        "4-8" to "Walter, Beate, Rose-Marie",
        "4-9" to "Waltraud, Hugo, Casilda",
        "4-10" to "Engelbert, Ezechiel, Gernot",
        "4-11" to "Stanislaus, Reiner, Hildebrand",
        "4-12" to "Herta, Julius, Zeno",
        "4-13" to "Ida, Martin, Gilda",
        "4-14" to "Ernestine, Elmo, Erna",
        "4-15" to "Anastasia, Damian, Una",
        "4-16" to "Bernadette, Magnus, Joachim",
        "4-17" to "Eberhard, Wanda, Isadora",
        "4-18" to "Werner, Wigbert",
        "4-19" to "Gerold, Emma, Leo",
        "4-20" to "Hildegund, Odetta",
        "4-21" to "Alexandra, Anselm",
        "4-22" to "Alfred, Leonidas, Kaj",
        "4-23" to "Georg, Jörg, Jürgen",
        "4-24" to "Wilfried, Egbert, Marion",
        "4-25" to "Markus, Erwin",
        "4-26" to "Helene, Consuela",
        "4-27" to "Zita, Petrus, Montserrat",
        "4-28" to "Hugo, Ludwig, Pierre",
        "4-29" to "Katja, Hugo, Robert",
        "4-30" to "Pauline, Pius, Silvio",
        "5-1" to "Arnold, Berta, Josef",
        "5-2" to "Boris, Zoë",
        "5-3" to "Philipp, Jakob, Alexander",
        "5-4" to "Florian, Valeria, Guido",
        "5-5" to "Sigrid, Jutta",
        "5-6" to "Gundula, Antonia, Britto",
        "5-7" to "Gisela, Notker, Helga",
        "5-8" to "Ida, Ulrike, Klara",
        "5-9" to "Beat, Caroline, Theresia",
        "5-10" to "Isidor, Damian, Veuster",
        "5-11" to "Joachim, Mamertus",
        "5-12" to "Pankratius, Imelda, Joana",
        "5-13" to "Servatius, Rolanda",
        "5-14" to "Bonifatius, Christian, Corona",
        "5-15" to "Sophie, Sonja, Sophia",
        "5-16" to "Adolf, Johann, Nepomuk",
        "5-17" to "Dietmar, Pascal, Antonella",
        "5-18" to "Erich, Erika, Felix",
        "5-19" to "Ivo, Yvonne, Kuno",
        "5-20" to "Bernhardin, Elfriede, Mira",
        "5-21" to "Hermann, Konstantin, Wiltrud",
        "5-22" to "Julia, Rita, Renate",
        "5-23" to "Renate, Désirée, Alma",
        "5-24" to "Dagmar, Esther",
        "5-25" to "Urban, Beda, Magdalena",
        "5-26" to "Marianne, Philipp",
        "5-27" to "August, Bruno, Randolph",
        "5-28" to "Wilhelm, German",
        "5-29" to "Erwin, Maximin, Irmtraud",
        "5-30" to "Ferdinand, Johanna, Felix",
        "5-31" to "Petra, Mechthild, Helma",
        "6-1" to "Simeon, Silvana, Silka",
        "6-2" to "Armin, Erasmus, Blandina",
        "6-3" to "Karl, Silvia, Hildburg",
        "6-4" to "Christa, Eva, Iona",
        "6-5" to "Bonifatius, Erika, Winfried",
        "6-6" to "Norbert, Kevin, Alice",
        "6-7" to "Robert, Raimund, Anita",
        "6-8" to "Medardus, Chlodwig, Elga",
        "6-9" to "Ephrem, Diana, Annamaria",
        "6-10" to "Diana, Heinrich, Olivia",
        "6-11" to "Paula, Barnabas, Alice",
        "6-12" to "Guido, Leo, Florinda",
        "6-13" to "Bernhard, Anton, Antonius",
        "6-14" to "Hartwig, Meinrad",
        "6-15" to "Veit, Lothar, Bernhard",
        "6-16" to "Benno, Luitgard, Julietta",
        "6-17" to "Adolf, Volker, Alena",
        "6-18" to "Elisabeth, Marina, Ilsa",
        "6-19" to "Juliana, Romuald",
        "6-20" to "Adalbert, Margot, Florentina",
        "6-21" to "Alois, Alban, Aloisia",
        "6-22" to "Eberhard, Rotraud, Thomas",
        "6-23" to "Edeltraud, Marion, Ortrud",
        "6-24" to "Johann, Hans, Hannes",
        "6-25" to "Eleonora, Dorothea, Doris",
        "6-26" to "David, Konstantin, Paul",
        "6-27" to "Hemma, Cyrill, Daniel",
        "6-28" to "Harald, Irenäus, Ekkehard",
        "6-29" to "Peter, Paul, Gero",
        "6-30" to "Otto, Bertram, Ehrentrud",
        "7-1" to "Dietrich, Aaron, Regina",
        "7-2" to "Jakob, Heimsuchg, Wiltrud",
        "7-3" to "Thomas, Ramon, Ramona",
        "7-4" to "Ulrich, Berta, Elisabeth",
        "7-5" to "Albrecht, Letizia, Kira",
        "7-6" to "Marietta, Isaias, Goar",
        "7-7" to "Willibald, Edda, Firmin",
        "7-8" to "Kilian, Amalia, Edgar",
        "7-9" to "Veronika, Hermine, Hannes",
        "7-10" to "Engelbert, Raphael, Knud",
        "7-11" to "Olga, Oliver, Benedikt",
        "7-12" to "Henriette, Felix, Eleonore",
        "7-13" to "Heinrich, Sarah, Kunigunde",
        "7-14" to "Roland, Camillo, Goswin",
        "7-15" to "Bonaventura, Egon, Jakob",
        "7-16" to "Carmen, Irmgard",
        "7-17" to "Gabriella, Charlotte, Alexis",
        "7-18" to "Arnulf, Friedrich, Ulf",
        "7-19" to "Marina, Reto, Bernold",
        "7-20" to "Margaretha, Elias, Margarete",
        "7-21" to "Daniel, Stella, Julia",
        "7-22" to "Magdalena, Marlene, Verena",
        "7-23" to "Birgitta, Birgit, Liborius",
        "7-24" to "Christoph, Luise, Christine",
        "7-25" to "Jakob, Valentina",
        "7-26" to "Anna, Joachim, Gloria",
        "7-27" to "Rudolf, Pantaleon, Natalie",
        "7-28" to "Adele, Innozenz, Ada",
        "7-29" to "Martha, Olaf, Flora",
        "7-30" to "Ingeborg, Petrus, Inga",
        "7-31" to "Ignatius, Joseph",
        "8-1" to "Alfons, Peter, Kenneth",
        "8-2" to "Eusebius, Adriana, Julan",
        "8-3" to "Lydia, August, Nikodemus",
        "8-4" to "Johannes, Rainer, Reinhard",
        "8-5" to "Oswald, Maria, Schnee",
        "8-6" to "Gilbert, Christi",
        "8-7" to "Cajetan, Afra, Albert",
        "8-8" to "Dominik, Cyriak, Elgar",
        "8-9" to "Edith, Roman, Altmann",
        "8-10" to "Laurenz, Lars, Astrid",
        "8-11" to "Klara, Philomena, Susanne",
        "8-12" to "Radegunde, Andreas",
        "8-13" to "Hippolyt, Markus, Cassian",
        "8-14" to "Meinhard",
        "8-15" to "Maria, Miriam, Steven",
        "8-16" to "Stefan, Stephanie, Alfried",
        "8-17" to "Gudrun, Hyazinth, Clara",
        "8-18" to "Helena, Claudia, Helene",
        "8-19" to "Sebald, Johann, Bert",
        "8-20" to "Bernhard, Samuel, Bernd",
        "8-21" to "Pius, Maximilian, Pia",
        "8-22" to "Regina, Maria, Sigfried",
        "8-23" to "Rosa, Isolde, Zachäus",
        "8-24" to "Bartholomäus, Michaela, Isolde",
        "8-25" to "Ludwig, Patricia, Ebba",
        "8-26" to "Patricia, Teresa, Margarita",
        "8-27" to "Monika, Gebhard, Vivian",
        "8-28" to "Augustin, Adelinde, Aline",
        "8-29" to "Johannes, Beatrice, Sabine",
        "8-30" to "Felix, Rebekka, Alma",
        "8-31" to "Raimund, Paulinus, Aidan",
        "9-1" to "Verena, Ruth, Ägidius",
        "9-2" to "Ingrid, René, Franz",
        "9-3" to "Gregor, Silvia, Phoebe",
        "9-4" to "Rosalie, Ida, Iris",
        "9-5" to "Roswitha, Urs, Hermine",
        "9-6" to "Magnus, Beate, Bertram",
        "9-7" to "Regina, Otto, Ralph",
        "9-8" to "Adrian, Otmar",
        "9-9" to "Otmar, Edgar",
        "9-10" to "Diethard, Isabella, Carlo",
        "9-11" to "Helga, Felix, Regula",
        "9-12" to "Marie, Mia, Maja",
        "9-13" to "Notburga, Tobias",
        "9-14" to "Albert, Irmgard, Jens",
        "9-15" to "Dolores, Melitta, Melissa",
        "9-16" to "Edith, Ludmilla, Cornelius",
        "9-17" to "Hildegard, Robert, Ariane",
        "9-18" to "Lambert, Rica, Herlinde",
        "9-19" to "Wilhelmine, Januarius, Thorsten",
        "9-20" to "Hertha, Susanna, Candida",
        "9-21" to "Matthäus, Deborah, Jonas",
        "9-22" to "Mauritius, Gundula, Moritz",
        "9-23" to "Linus, Thekla, Gerhild",
        "9-24" to "Rupert, Gerhard, Virgil",
        "9-25" to "Klaus, Irmfried, Serge",
        "9-26" to "Kosmas, Damian, Cosima",
        "9-27" to "Vinzenz, Dietrich, Hiltrud",
        "9-28" to "Wenzel, Lioba, Giselher",
        "9-29" to "Michael, Gabriel, Raphael",
        "9-30" to "Hieronymus, Victor, Viktor",
        "10-1" to "Theresia, Werner, Andrea",
        "10-2" to "Schutzengel, Bianca, Gideon",
        "10-3" to "Ewald, Udo, Bianca",
        "10-4" to "Edwin, Franz, Aurora",
        "10-5" to "Herwig, Meinolf, Gallina",
        "10-6" to "Bruno, Melanie, Adalbero",
        "10-7" to "Justina, Denise, Jörg",
        "10-8" to "Günther, Laura, Gerda",
        "10-9" to "Sibylle, Sara, Dionys",
        "10-10" to "Viktor, Samuel, Gereon",
        "10-11" to "Alexander, Georg, Bruno",
        "10-12" to "Maximilian, Horst, David",
        "10-13" to "Edward, Koloman, Eduard",
        "10-14" to "Burkhard, Calixtus, Alan",
        "10-15" to "Aurelia, Therese, Franziska",
        "10-16" to "Hedwig, Gallus, Carlo",
        "10-17" to "Rudolf, Adelheid, Marie-Louise",
        "10-18" to "Lukas, Justus, Gwenn",
        "10-19" to "Frieda, Isaak, Paul",
        "10-20" to "Wendelin, Ira, Irina",
        "10-21" to "Ursula, Celina, Holger",
        "10-22" to "Cordula, Salome, Ingbert",
        "10-23" to "Johannes, Severin, Uta",
        "10-24" to "Anton, Alois, Aloisia",
        "10-25" to "Ludwig, Daria, Darja",
        "10-26" to "Amandus, Albin, Anastacia",
        "10-27" to "Sabina, Christa, Stefan",
        "10-28" to "Simon, Thaddäus, Freddy",
        "10-29" to "Ermelinda, Franco, Grete",
        "10-30" to "Dieter, Alfons, Angelo",
        "10-31" to "Wolfgang, Melanie, Quentin",
        "11-1" to "Harald, Benno, Otmar",
        "11-2" to "Angela",
        "11-3" to "Hubert, Martin, Silvia",
        "11-4" to "Karl, Karla, Charles",
        "11-5" to "Emmerich, Zacharias, Hardy",
        "11-6" to "Leonhard, Christine, Nina",
        "11-7" to "Engelbert, Carina, Tina",
        "11-8" to "Willehad, Karina",
        "11-9" to "Theodor, Roland, Gregor",
        "11-10" to "Leo, Andrea, Andreas",
        "11-11" to "Martin, Mennas, Leonie",
        "11-12" to "Christian, Kunibert",
        "11-13" to "Eugen, Stanislaus, Livia",
        "11-14" to "Sidonia, Karl",
        "11-15" to "Leopold, Albert, Leopoldine",
        "11-16" to "Margarita, Otmar, Arthur",
        "11-17" to "Gertrud, Hilda, Florin",
        "11-18" to "Odo, Roman, Alda",
        "11-19" to "Elisabeth, Lisa, Elisa",
        "11-20" to "Edmund, Felix, Korbinian",
        "11-21" to "Amalie, Rufus, Amelia",
        "11-22" to "Cäcilia, Salvator, Rufus",
        "11-23" to "Clemens, Detlef, Columban",
        "11-24" to "Flora, Albert, Chrysogon",
        "11-25" to "Katharina, Kathrin, Jasmin",
        "11-26" to "Konrad, Kurt, Anneliese",
        "11-27" to "Uta, Brunhilde, Albrecht",
        "11-28" to "Jakob, Berta, Albrecht",
        "11-29" to "Friedrich, Friederike, Fritz",
        "11-30" to "Andreas, Andrea, Kerstin",
        "12-1" to "Blanka, Natalie, Eligius",
        "12-2" to "Bibiana, Lucius, Blanka",
        "12-3" to "Jason, Xaver, Franz",
        "12-4" to "Barbara, Johannes",
        "12-5" to "Gerald, Reinhard, Niels",
        "12-6" to "Denise, Niklas, Niko",
        "12-7" to "Ambros, Benedikte, Farah",
        "12-8" to "Edith",
        "12-9" to "Valerie, Liborius, Reinmar",
        "12-10" to "Emma, Loretta, Imma",
        "12-11" to "Arthur, Damasus, Tassilo",
        "12-12" to "Johanna, Hartmann",
        "12-13" to "Lucia, Ottilia, Jodok",
        "12-14" to "Berthold, Johannes",
        "12-15" to "Christiane, Nina, Paola",
        "12-16" to "Adelheid, Heidi, Elke",
        "12-17" to "Lazarus, Jolanda, Viviana",
        "12-18" to "Esperanza, Luise, Gratian",
        "12-19" to "Susanna, Benjamin",
        "12-20" to "Julius, Holger, Eike",
        "12-21" to "Ingmar, Hagar, Ingo",
        "12-22" to "Jutta, Francesca, Francesca-Saveria",
        "12-23" to "Victoria, Johannes",
        "12-24" to "Adam, Eva",
        "12-25" to "Anastasia, Natalia, Emanuel",
        "12-26" to "Stephan, Stephanie, Stefan",
        "12-27" to "Johannes, Fabiola",
        "12-28" to "John",
        "12-29" to "David, Tamara, Jessica",
        "12-30" to "Hermine, Minna, Herma",
        "12-31" to "Melanie, Sylvester, Silvester"
    )

    private val NAME_DAYS_EN: Map<String, String> = mapOf(
        "1-1" to "Arleen, Arlen, Arlene",
        "1-2" to "Abel, Abelard, Abella",
        "1-3" to "Gaynor, Geneva, Genevieve",
        "1-4" to "Angel, Angela, Angelica",
        "1-5" to "Ladarius, Ladd, Laird",
        "1-6" to "Cheyanne, Cheyenne, Howell",
        "1-7" to "Alda, Aldea, Alden",
        "1-8" to "Alvis, Elvis, Severin",
        "1-9" to "Belinda, Linda, Lindy",
        "1-10" to "Bethany, Darby, Derby",
        "1-11" to "Annora, Chaya, Honey",
        "1-12" to "Alain, Alaina, Alan",
        "1-13" to "Ivette, Veronica, Vonnie",
        "1-14" to "Alair, Felice, Felicia",
        "1-15" to "Deidre, Deirdre, Deja",
        "1-16" to "Aaliyah, Aleah, Aliyah",
        "1-17" to "Anthony, Antoine, Antoinette",
        "1-18" to "Faustina, Faustine, Fraser",
        "1-19" to "Bob, Bobbi, Bobbie",
        "1-20" to "Fabia, Fabian, Fabiola",
        "1-21" to "Agnes, Ethan, Inez",
        "1-22" to "Enoch, Piper, Vicenta",
        "1-23" to "Emerald, Esmeralda, Rachael",
        "1-24" to "Oral, Orel, Tim",
        "1-25" to "Amari, Amir, Amira",
        "1-26" to "Aubrey, Conan, Coner",
        "1-27" to "Buck, Buckley, Floyd",
        "1-28" to "Carlotta, Charleen, Charlene",
        "1-29" to "Gilda, Goldie, Sheldon",
        "1-30" to "Franklin, Franklyn, Freeman",
        "1-31" to "Cyrus, Kira, Kyra",
        "2-1" to "Birgit, Birgitta, Bret",
        "2-2" to "Aleta, Aletha, Alethea",
        "2-3" to "Ansgar, Barclay, Baxter",
        "2-4" to "Byron, Gilbert, Gilberta",
        "2-5" to "Agatha, Chanel, Chanelle",
        "2-6" to "Amanda, Dolly, Dora",
        "2-7" to "Beau, Beaumont, Beverly",
        "2-8" to "Beula, Beulah, Clay",
        "2-9" to "Apollo, Apollonia, Carson",
        "2-10" to "Amber, Amelinda, Colt",
        "2-11" to "Adolfo, Adolph, Adolpha",
        "2-12" to "Abra, Abraham, Abram",
        "2-13" to "Darcie, Darcy, Kia",
        "2-14" to "Lovell, Lowell, Valentin",
        "2-15" to "Georgette, Georgia, Georgina",
        "2-16" to "Cliff, Clifford, Clifton",
        "2-17" to "Jordan, Jordana, Jordanne",
        "2-18" to "Bentley, Blythe, Flavia",
        "2-19" to "Conradine, Conrad, Cortez",
        "2-20" to "Aimee, Alaric, Alarica",
        "2-21" to "Dallin, Doug, Douglas",
        "2-22" to "Bella, Belle, George",
        "2-23" to "Boswell, Gloria, Gloriana",
        "2-24" to "Maddison, Madison, Madisyn",
        "2-25" to "Artema, Artemis, Welden",
        "2-26" to "Levi, Nestor, Savana",
        "2-27" to "Houston, Leander, Leandra",
        "2-28" to "Chance, Chauncey, Linus",
        "2-29" to "Oswald, Roman",
        "3-1" to "Chapman, Dina, Dinah",
        "3-2" to "Absalom, Aksel, Axel",
        "3-3" to "Alasdair, Alastair, Alec",
        "3-4" to "Casimir, Humbert, Humberto",
        "3-5" to "Ciara, Ciera, Cierra",
        "3-6" to "Carlton, Charlton, Colette",
        "3-7" to "Davon, Devan, Deven",
        "3-8" to "Humfrey, Humphrey, Ponty",
        "3-9" to "Keely, Kelda, Kelley",
        "3-10" to "Les, Lesley, Leslie",
        "3-11" to "Alberta, Albertina, Angus",
        "3-12" to "Graig, Grayson, Greg",
        "3-13" to "Rod, Rodd, Roderica",
        "3-14" to "Adalbert, Albert, Alberto",
        "3-15" to "Eloise, Lois, Louella",
        "3-16" to "Bailee, Bailey, Baylee",
        "3-17" to "Paden, Pat, Patrice",
        "3-18" to "Cyril, Cyrilla, Grover",
        "3-19" to "Donahue, Donavan, Donovan",
        "3-20" to "Dillan, Dillion, Dillon",
        "3-21" to "Arvin, Arwin, Bendix",
        "3-22" to "Lea, Leah, Lee",
        "3-23" to "Calhoun, Drake, Paloma",
        "3-24" to "Gabe, Gabriel, Gabriela",
        "3-25" to "Allegra, Chiquita, Teena",
        "3-26" to "Dudley, Geomar, Hunt",
        "3-27" to "Acher, Archibald, Archie",
        "3-28" to "Gwen, Gwenda, Gwendolyn",
        "3-29" to "Berthold, Fletcher, Pearl",
        "3-30" to "Adin, Adon, Adonia",
        "3-31" to "Ames, Amos, Bambi",
        "4-1" to "April, Arden, Argus",
        "4-2" to "Ebba, Eboni, Ebony",
        "4-3" to "Dick, Dickson, Dix",
        "4-4" to "Cedric, Cedrica, Plato",
        "4-5" to "Chandra, Ethelburga, Irene",
        "4-6" to "Celesta, Celeste, Celestina",
        "4-7" to "Armand, Armanda, Armando",
        "4-8" to "Gillian, Jill, Jillian",
        "4-9" to "Cortney, Courtney, Kortney",
        "4-10" to "Caley, Callie, Cayla",
        "4-11" to "Alger, Algernon, Ari",
        "4-12" to "Destin, Destinee, Destiny",
        "4-13" to "Thom, Thomas, Thomasina",
        "4-14" to "Caradoc, Carey, Cary",
        "4-15" to "Kenya, Octavia, Tavia",
        "4-16" to "Kareem, Magnus, Malvin",
        "4-17" to "Harding, Hardy, Holden",
        "4-18" to "Anthea, Ayana, Ayanna",
        "4-19" to "Garey, Garett, Garret",
        "4-20" to "Ramsey, Rosco, Roscoe",
        "4-21" to "Ansel, Ansell, Anselma",
        "4-22" to "Caia, Caissa, Kai",
        "4-23" to "Brayan, Breana, Breanna",
        "4-24" to "Fidel, Fidelia, Marques",
        "4-25" to "Marc, Marcel, Marcella",
        "4-26" to "Clarence, DeMarco, Demarcus",
        "4-27" to "Laverne, Sam, Samantha",
        "4-28" to "Valeria, Valerian, Valerie",
        "4-29" to "Duke, Hewett, Huey",
        "4-30" to "Miles, Milo, Myles",
        "5-1" to "Mae, May, Patience",
        "5-2" to "Bing, Zoe, Zoey",
        "5-3" to "Joletta, Trey, Troy",
        "5-4" to "Mona, Monica, Monika",
        "5-5" to "Jodi, Jodie, Jody",
        "5-6" to "Morna, Mya, Myah",
        "5-7" to "Ahern, Cooper, Dexter",
        "5-8" to "Acacia, Ace, Hal",
        "5-9" to "Casandra, Cassandra, Grizelda",
        "5-10" to "Cormac, Cormick, Gordon",
        "5-11" to "Asa, Ervin, Erwin",
        "5-12" to "Achilla, Achilles, Grady",
        "5-13" to "Imani, Imelda, Imogene",
        "5-14" to "Asher, Ashlee, Ashleigh",
        "5-15" to "Sofia, Sonia, Sonya",
        "5-16" to "Brand, Branden, Brandi",
        "5-17" to "Pascal, Pascha, Pascual",
        "5-18" to "Aric, Eric, Erica",
        "5-19" to "Dumont, Duncan, Dunstan",
        "5-20" to "Bernadette, Bernardina, Bernardine",
        "5-21" to "Adelric, Adiel, Audric",
        "5-22" to "Jolee, Joleen, Jolene",
        "5-23" to "Allard, Desirae, Desire",
        "5-24" to "Chelsea, Chelsey, Chelsie",
        "5-25" to "Madalyn, Madeleine, Madeline",
        "5-26" to "Felipe, Flip, Phil",
        "5-27" to "Broderick, Brodie, Brody",
        "5-28" to "Bevan, Bevis, Emil",
        "5-29" to "Duana, Duane, Duanna",
        "5-30" to "Joan, Joani, Joann",
        "5-31" to "Camila, Camilla, Camille",
        "6-1" to "Brigham, June, Junella",
        "6-2" to "Elma, Elmer, Elmo",
        "6-3" to "Chloe, Clotilda, Keven",
        "6-4" to "Cora, Coral, Coretta",
        "6-5" to "Boniface, Sancho, Santino",
        "6-6" to "Dante, Donte, Delaney",
        "6-7" to "Keenan, Melody, Nidia",
        "6-8" to "Cain, Caine, Calliope",
        "6-9" to "Cole, Coleman, Colman",
        "6-10" to "Daisy, Greta, Gretchen",
        "6-11" to "Barnabas, Barnaby, Barnett",
        "6-12" to "Ahmad, Ahmed, Aisha",
        "6-13" to "Ivey, Ivy, Lara",
        "6-14" to "Basil, Basilia, Jaren",
        "6-15" to "Alice, Alicia, Alisa",
        "6-16" to "Aurel, Aurelia, Aurelio",
        "6-17" to "Alcine, Botolf, Harvey",
        "6-18" to "Effie, Efrain, Eph",
        "6-19" to "Carisa, Carissa, Jarvis",
        "6-20" to "Earl, Earline, Errol",
        "6-21" to "Summer, Willard, Winton",
        "6-22" to "Alban, Albin, Albion",
        "6-23" to "Audra, Audrey, Dashawn",
        "6-24" to "Hans, Giovanna, Giovanni",
        "6-25" to "Bill, Billie, Billy",
        "6-26" to "Arley, Harlan, Harlene",
        "6-27" to "Lacey, Laci, Lacie",
        "6-28" to "Dara, Darla, Darleen",
        "6-29" to "Emma, Emmett, Heaven",
        "6-30" to "Jaheim, Leanna, Leanne",
        "7-1" to "Aaron, Aron, Arron",
        "7-2" to "Othello, Otis, Otto",
        "7-3" to "Anatol, Anatola, Lindsay",
        "7-4" to "America, Calvert, Calverta",
        "7-5" to "Grace, Gracie, Graciela",
        "7-6" to "Godiva, Isaiah, Isaias",
        "7-7" to "Ralph, Randall, Randolph",
        "7-8" to "Aquila, Aquilina, Easton",
        "7-9" to "Averil, Avery, Junior",
        "7-10" to "Emanuel, Emmanuel, Gage",
        "7-11" to "Alivia, Helga, Livia",
        "7-12" to "Bud, Buddy, Jason",
        "7-13" to "Ezra, Joel, Joelle",
        "7-14" to "Alton, Camden, Cameron",
        "7-15" to "Baldwin, Don, Donald",
        "7-16" to "Carmel, Carmela, Carmelo",
        "7-17" to "Codey, Codie, Cody",
        "7-18" to "Fred, Freda, Freddie",
        "7-19" to "Arcenia, Arcenio, Arsenia",
        "7-20" to "Edna, Edwin, Edwina",
        "7-21" to "Alma, Erna, Ernest",
        "7-22" to "Amaya, Magda, Magdalen",
        "7-23" to "Roma, Roman, Romaine",
        "7-24" to "Amalia, Amelia, Boris",
        "7-25" to "Coby, Colby, Diego",
        "7-26" to "Ana, Anika, Anissa",
        "7-27" to "Joy, Joyce, Lila",
        "7-28" to "Lysander, Lysandra, Sampson",
        "7-29" to "Bea, Beatrice, Beatriz",
        "7-30" to "Casey, Enrica, Enrique",
        "7-31" to "Reed, Reid, Ignacio",
        "8-1" to "Charissa, Charity, Chasity",
        "8-2" to "Alf, Alfie, Alfonsina",
        "8-3" to "Lida, Liddy, Lidia",
        "8-4" to "Barack, Barak, Domenic",
        "8-5" to "Aphra, Areta, Aretha",
        "8-6" to "Adriel, Araceli, Falco",
        "8-7" to "Claude, Claudette, Claudia",
        "8-8" to "Dustin, Dusty, Merrill",
        "8-9" to "Felim, Ledell, Phelan",
        "8-10" to "Herb, Herbert, Herbie",
        "8-11" to "Laila, Layla, Leila",
        "8-12" to "Clair, Claire, Clara",
        "8-13" to "Rad, Radella, Radford",
        "8-14" to "Anahi, Athena, Tamara",
        "8-15" to "Madonna, Malia, Mara",
        "8-16" to "Craig, Kraig, Roch",
        "8-17" to "Hyacinth, Jachinth, Jacinda",
        "8-18" to "Aileen, Eileen, Elaina",
        "8-19" to "Sade, Sadie, Salina",
        "8-20" to "Barnard, Bernard, Bernardo",
        "8-21" to "Gianna, Jane, Janelle",
        "8-22" to "Hayden, Hazel, Heath",
        "8-23" to "Eugene, Eugenia, Geena",
        "8-24" to "Baird, Bard, Bart",
        "8-25" to "Dorcas, Lanard, Lennie",
        "8-26" to "Percival, Percy, Travis",
        "8-27" to "Caesar, Cesar, King",
        "8-28" to "Agustin, August, Augusta",
        "8-29" to "Candace, Candice, Poppy",
        "8-30" to "Raisa, Rhoda, Rosa",
        "8-31" to "Aden, Aidan, Aiden",
        "9-1" to "Debbie, Deborah, Debra",
        "9-2" to "Brock, Brook, Brooke",
        "9-3" to "Page, Paige, Phebe",
        "9-4" to "Becky, Erin, Erina",
        "9-5" to "Bert, Bertha, Bertie",
        "9-6" to "Bartram, Bertram, Nasir",
        "9-7" to "Raegan, Raina, Rana",
        "9-8" to "Adria, Adrian, Adriana",
        "9-9" to "Jada, Jade, Jadee",
        "9-10" to "Anabel, Annabel, Annabella",
        "9-11" to "Patriot Day",
        "9-12" to "Aloise, Aloysia, Guido",
        "9-13" to "Arlando, Milton, Orlando",
        "9-14" to "Keisha, Lakeisha, Latasha",
        "9-15" to "Delora, Delores, Dolores",
        "9-16" to "Cornelia, Cornelius, Cornell",
        "9-17" to "Ariadne, Ariana, Arianna",
        "9-18" to "Clint, Clinton, Corbin",
        "9-19" to "Monroe, Morgan, Morgann",
        "9-20" to "Eustace, Eustacia, Hailee",
        "9-21" to "Maira, Maura, Maureen",
        "9-22" to "Druce, Drucilla, Maurice",
        "9-23" to "Autumn, Linnette, Linnet",
        "9-24" to "Eartha, Ertha, Herta",
        "9-25" to "Barrie, Barry, Braxton",
        "9-26" to "Newton, Renata, Renault",
        "9-27" to "Cosima, Cosimo, Cosmo",
        "9-28" to "Baruch, Preston, Prior",
        "9-29" to "Carmichael, Mia, Micaela",
        "9-30" to "Jerome, Jeronima, Gerome",
        "10-1" to "Carter, Rea, Remington",
        "10-2" to "Ackerley, Ackley, Adair",
        "10-3" to "Erskine, Esmond, India",
        "10-4" to "Damara, Damaris, Berenice",
        "10-5" to "Chester, Cheston, Chet",
        "10-6" to "Bron, Bronson, Brown",
        "10-7" to "Minerva, Miranda, Sargent",
        "10-8" to "Demetrius, Demetria, Demetrio",
        "10-9" to "Denice, Denis, Denise",
        "10-10" to "Dan, Dana, Dane",
        "10-11" to "Canice, Kambelyn, Ken",
        "10-12" to "Christopher, Cristopher, Kester",
        "10-13" to "Eddie, Eddy, Eduardo",
        "10-14" to "Calista, Dwight, Fortino",
        "10-15" to "Essence, Terence, Teresa",
        "10-16" to "Avice, Avis, Gerar",
        "10-17" to "Brad, Braden, Bradford",
        "10-18" to "Blaine, Blair, Blane",
        "10-19" to "Cleo, Cleon, Cleopatra",
        "10-20" to "Acca, Accalia, Deon",
        "10-21" to "Celina, Celine, Nobel",
        "10-22" to "Cordelia, Cordell, Cordella",
        "10-23" to "Fifi, Josefina, Josepha",
        "10-24" to "Denver, Rafael, Rafaela",
        "10-25" to "Denzel, Crispin, Crispina",
        "10-26" to "Madden, Maddock, Maddox",
        "10-27" to "Cale, Caleb, Feodor",
        "10-28" to "Dayanara, Eunice, Jonah",
        "10-29" to "Garrison, Cyrano, Cyrena",
        "10-30" to "Arilda, Xena, Xenia",
        "10-31" to "Cruz, Flint, Flynn",
        "11-1" to "Amabel, Hall, Halsted",
        "11-2" to "Boone, Mort, Morton",
        "11-3" to "Hobart, Hubert, Huberta",
        "11-4" to "Amory, Cara, Carl",
        "11-5" to "Perdita, Tiara, Tiera",
        "11-6" to "Mac, Mack, Mackenzie",
        "11-7" to "Engelbert, Graham, Hollis",
        "11-8" to "Geoff, Geoffrey, Jeff",
        "11-9" to "Orestes, Sullivan, Vaughan",
        "11-10" to "Flora, Florence, Florian",
        "11-11" to "Chandler, Dallas, Jalen",
        "11-12" to "Colan, Colin, Colleen",
        "11-13" to "Brice, Bruce, Bryce",
        "11-14" to "Aphrodite, Chrystal, Cristal",
        "11-15" to "Leopold, Leopolda, Leopoldo",
        "11-16" to "Chase, Chasen, Gertrude",
        "11-17" to "Annalisa, Annelisa, Annelise",
        "11-18" to "Odelia, Odell, Odo",
        "11-19" to "Bessie, Beth, Betsy",
        "11-20" to "Edmond, Edmonda, Edmund",
        "11-21" to "Cade, Cadell, Cadence",
        "11-22" to "Abbey, Abbie, Abby",
        "11-23" to "Clem, Clemence, Clement",
        "11-24" to "Zachariah, Zachary, Zachery",
        "11-25" to "Caitlin, Caitlyn, Carina",
        "11-26" to "Mallory, Rashad, Rashawn",
        "11-27" to "Fergus, Farrel, Farrell",
        "11-28" to "Nola, Nolan, Nolana",
        "11-29" to "Dahlia, Dalia, Daphne",
        "11-30" to "Anderson, Andra, Andre",
        "12-1" to "Bianca, Blanca, Blanche",
        "12-2" to "Tayler, Taylor, Todd",
        "12-3" to "Javier, Malcolm, Malcom",
        "12-4" to "Ada, Adah, Adina",
        "12-5" to "Pandora, Sabas, Savas",
        "12-6" to "Claus, Ira, Nicholas",
        "12-7" to "Ambrose, Ambrosine, Jasmin",
        "12-8" to "Rohan, Spence, Spencer",
        "12-9" to "Delfina, Delfino, Delphina",
        "12-10" to "Emely, Emilee, Emilia",
        "12-11" to "Art, Arthur, Arthurine",
        "12-12" to "Finley, Finn Fiona, Guadalupe",
        "12-13" to "Cinderella, Cindy, Cynth",
        "12-14" to "Boyd, Boyden, Byrd",
        "12-15" to "Adlai, Adler, Carney",
        "12-16" to "Addie, Addy, Adela",
        "12-17" to "Eleazar, Lazar, Lazaro",
        "12-18" to "Griffin, Griffith, Ruff",
        "12-19" to "Daria, Darian, Darien",
        "12-20" to "Ammon, Roxana, Roxanne",
        "12-21" to "Estella, Estelle, Ester",
        "12-22" to "Asta, Astrid, Trista",
        "12-23" to "Hart, Hartman, Latoya",
        "12-24" to "Adan, Adana, Adam",
        "12-25" to "Anastasia, Noel, Noelle",
        "12-26" to "Esteban, Estefania, Estefany",
        "12-27" to "Adwin, Alvern, Alverna",
        "12-28" to "Aspen, Caspar, Gaspar",
        "12-29" to "Dave, David, Davida",
        "12-30" to "Ainsley, Kelsa, Kelsey",
        "12-31" to "Malone, Melania, Melanie"
    )
}
