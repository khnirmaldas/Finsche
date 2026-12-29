package com.finsche.app.core.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object CurrencyFormatter {
    const val MASKED_BALANCE = "••••••"

    /** Formats using Indian numbering system (e.g., ₹1,23,456 or ₹1,23,456.50). */
    fun format(
        amount: Double,
        symbol: String = "₹",
        showDecimals: Boolean = false,
        showSign: Boolean = false
    ): String {
        val isNeg = amount < -0.004
        val absVal = abs(amount)
        val formattedNumber = if (showDecimals || (absVal % 1.0 > 0.004)) {
            formatIndian(absVal, withDecimals = true)
        } else {
            formatIndian(absVal, withDecimals = false)
        }
        val sign = when {
            isNeg -> "-"
            showSign && absVal > 0.004 -> "+"
            else -> ""
        }
        return "$sign$symbol$formattedNumber"
    }

    fun formatMasked(symbol: String = "₹"): String = "$symbol $MASKED_BALANCE"

    private fun formatIndian(value: Double, withDecimals: Boolean): String {
        val rounded = if (withDecimals) {
            String.format(Locale.US, "%.2f", value)
        } else {
            value.roundToLong().toString()
        }
        val parts = rounded.split(".")
        val intPart = parts[0]
        val decPart = if (parts.size > 1 && parts[1] != "00") ".${parts[1]}" else ""
        if (intPart.length <= 3) return intPart + decPart

        val lastThree = intPart.takeLast(3)
        val rest = intPart.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree$decPart"
    }

    fun formatCompact(amount: Double, symbol: String = "₹"): String {
        val absVal = abs(amount)
        val prefix = if (amount < 0) "-" else ""
        return when {
            absVal >= 10_000_000 -> "$prefix$symbol${DecimalFormat("0.#", DecimalFormatSymbols(Locale.US)).format(absVal / 10_000_000)}Cr"
            absVal >= 100_000 -> "$prefix$symbol${DecimalFormat("0.#", DecimalFormatSymbols(Locale.US)).format(absVal / 100_000)}L"
            absVal >= 1_000 -> "$prefix$symbol${DecimalFormat("0.#", DecimalFormatSymbols(Locale.US)).format(absVal / 1_000)}k"
            else -> format(amount, symbol)
        }
    }

    /** Keeps only digits and at most one decimal point (with up to 2 fraction digits). */
    fun sanitizeDecimalInput(raw: String, allowNegative: Boolean = false): String {
        val sb = StringBuilder()
        var dotSeen = false
        var fracCount = 0
        raw.forEachIndexed { idx, c ->
            when {
                c == '-' && allowNegative && idx == 0 && sb.isEmpty() -> sb.append(c)
                c.isDigit() -> {
                    if (!dotSeen || fracCount < 2) {
                        sb.append(c)
                        if (dotSeen) fracCount++
                    }
                }
                c == '.' && !dotSeen -> {
                    sb.append(c)
                    dotSeen = true
                }
            }
        }
        return sb.toString()
    }
}

object DateUtils {
    private val displayDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun formatDisplay(date: LocalDate): String = date.format(displayDateFormatter)

    fun formatShort(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatRelative(date: LocalDate): String {
        val today = LocalDate.now()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(displayDateFormatter)
        }
    }

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(monthYearFormatter)

    fun toIso(date: LocalDate): String = date.format(isoFormatter)

    fun fromIso(raw: String?): LocalDate {
        if (raw.isNullOrBlank()) return LocalDate.now()
        return runCatching { LocalDate.parse(raw.take(10), isoFormatter) }
            .getOrDefault(LocalDate.now())
    }

    fun fromEpochMillis(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

    fun toEpochMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Material 3 DatePicker uses UTC midnight millis; use these to avoid TZ off-by-one shifts. */
    fun fromUtcEpochMillis(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate()

    fun toUtcEpochMillis(date: LocalDate): Long =
        date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

    fun greetingForCurrentHour(): String {
        val hour = java.time.LocalTime.now().hour
        return when {
            hour < 12 -> "Good Morning,"
            hour < 17 -> "Good Afternoon,"
            else -> "Good Evening,"
        }
    }
}
