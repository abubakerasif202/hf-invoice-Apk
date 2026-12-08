package com.hfremovalsadelaide.invoices.ui.validation

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Shared client-side form validation and AUD BigDecimal financial helpers
 * across invoices, customers, bookings, payments, fleet logs, staff, and timesheets.
 */
object FormValidators {

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )
    private val PLAIN_MONEY_REGEX = Regex("^[0-9]+(?:\\.[0-9]{1,2})?$")
    private val FORMATTED_MONEY_REGEX = Regex("^\\$?(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:\\.[0-9]{1,2})?$")
    private val HOURS_REGEX = Regex("^\\d+(?:\\.\\d{1,2})?$")
    private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val GST_DIVISOR_INCLUSIVE = BigDecimal("11")
    private val GST_RATE_EXCLUSIVE = BigDecimal("0.10")

    fun validateRequired(raw: String, fieldLabel: String): String? {
        return if (raw.trim().isEmpty()) "$fieldLabel is required." else null
    }

    fun validateEmail(raw: String, required: Boolean = false): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (required) "Email address is required." else null
        }
        return if (EMAIL_REGEX.matches(trimmed)) {
            null
        } else {
            "Enter a valid email address (e.g. name@example.com)."
        }
    }

    fun validateAustralianPhone(raw: String, required: Boolean = false): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (required) "Phone number is required." else null
        }
        val digits = trimmed.filter { it.isDigit() }
        val allowedChars = trimmed.all { it.isDigit() || it in " +-()." }
        return if (allowedChars && digits.length in 8..15) {
            null
        } else {
            "Enter a valid phone number (8 to 15 digits)."
        }
    }

    fun validateIsoDate(raw: String, required: Boolean = true, fieldLabel: String = "Date"): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (required) "$fieldLabel is required (YYYY-MM-DD)." else null
        }
        if (!ISO_DATE_REGEX.matches(trimmed)) {
            return "Use YYYY-MM-DD format for $fieldLabel."
        }
        return try {
            LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE)
            null
        } catch (_: DateTimeParseException) {
            "Enter a valid calendar date (YYYY-MM-DD)."
        }
    }

    /**
     * Parses a formatted currency string (e.g. "$48,860.00" or "420.50") into an exact [BigDecimal].
     * Returns null if blank or not a valid decimal number.
     */
    fun parseCurrencyDisplay(raw: String?): BigDecimal? {
        val cleaned = raw.orEmpty()
            .trim()
            .replace("$", "")
            .replace(",", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null
        return cleaned.toBigDecimalOrNull()
    }

    /**
     * Strict validation for user-entered AUD money fields.
     * Enforces valid optional currency formatting and up to 2 decimal places without silently rounding invalid strings.
     */
    fun validateMoneyAmount(
        raw: String,
        required: Boolean = true,
        allowZero: Boolean = false,
        fieldLabel: String = "Amount",
        maxAmount: BigDecimal = BigDecimal("9999999.99")
    ): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (required) "$fieldLabel is required." else null
        }
        val value = parseStrictMoney(trimmed, allowFormatting = true)
            ?: return "Enter a valid $fieldLabel (e.g. 420.50)."
        if (!allowZero && value.compareTo(BigDecimal.ZERO) <= 0) {
            return "$fieldLabel must be greater than $0.00."
        }
        if (allowZero && value.compareTo(BigDecimal.ZERO) < 0) {
            return "$fieldLabel cannot be negative."
        }
        if (value > maxAmount) {
            return "$fieldLabel exceeds the maximum allowed amount."
        }
        return null
    }

    /**
     * Parses a strict AUD money string with up to 2 decimal places.
     * When [allowFormatting] is true, optional leading '$' and valid thousands separators are accepted;
     * malformed grouping (e.g. "1,23.45") or repeated symbols (e.g. "$$100") are rejected.
     */
    fun parseStrictMoney(raw: String, allowFormatting: Boolean = true): BigDecimal? {
        val input = raw.trim()
        val pattern = if (allowFormatting) FORMATTED_MONEY_REGEX else PLAIN_MONEY_REGEX
        if (!pattern.matches(input)) return null
        return input.removePrefix("$").replace(",", "").toBigDecimalOrNull()
            ?.setScale(2, RoundingMode.HALF_UP)
    }

    fun validateHours(
        raw: String,
        required: Boolean = false,
        allowZero: Boolean = true,
        maxHours: BigDecimal = BigDecimal("24.00"),
        fieldLabel: String = "Hours"
    ): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (required) "$fieldLabel is required." else null
        }
        if (!HOURS_REGEX.matches(trimmed)) {
            return "Enter valid $fieldLabel (up to 2 decimals)."
        }
        val value = trimmed.toBigDecimalOrNull() ?: return "Enter valid $fieldLabel."
        if (!allowZero && value.compareTo(BigDecimal.ZERO) <= 0) {
            return "$fieldLabel must be greater than 0."
        }
        if (value > maxHours) {
            return "$fieldLabel cannot exceed ${maxHours.stripTrailingZeros().toPlainString()} hours."
        }
        return null
    }

    fun validateNonNegativeInt(
        raw: String,
        required: Boolean = false,
        maxValue: Int = 9_999_999,
        fieldLabel: String = "Value"
    ): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (required) "$fieldLabel is required." else null
        }
        val value = trimmed.toIntOrNull()
            ?: return "$fieldLabel must be a whole number."
        if (value < 0) return "$fieldLabel cannot be negative."
        if (value > maxValue) return "$fieldLabel exceeds maximum allowed value."
        return null
    }

    /**
     * Validates a booking start and end instant pair, enforcing positive duration
     * and a configurable minimum booking duration (default 15 minutes).
     */
    fun validateBookingWindow(
        start: Instant?,
        end: Instant?,
        minDurationMinutes: Long = 15L,
        maxDurationDays: Long = 14L
    ): String? {
        if (start == null || end == null) {
            return "Both start and end date/time are required."
        }
        if (!end.isAfter(start)) {
            return "End time must be after start time."
        }
        val minutes = Duration.between(start, end).toMinutes()
        if (minutes < minDurationMinutes) {
            return "Booking duration must be at least $minDurationMinutes minutes."
        }
        if (minutes > maxDurationDays * 24L * 60L) {
            return "Booking duration cannot exceed $maxDurationDays days."
        }
        return null
    }

    /**
     * Exact Australian GST (10%) calculation from a GST-inclusive gross total:
     * GST = gross / 11 rounded HALF_UP to 2 decimal places.
     */
    fun gstFromInclusive(grossInclGst: BigDecimal): BigDecimal {
        if (grossInclGst <= BigDecimal.ZERO) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        return grossInclGst.divide(GST_DIVISOR_INCLUSIVE, 2, RoundingMode.HALF_UP)
    }

    /**
     * Exact Australian GST (10%) calculation from a GST-exclusive subtotal.
     */
    fun gstFromExclusive(netExclGst: BigDecimal): BigDecimal {
        if (netExclGst <= BigDecimal.ZERO) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        return netExclGst.multiply(GST_RATE_EXCLUSIVE).setScale(2, RoundingMode.HALF_UP)
    }

    /**
     * Computes exact subtotal (ex GST) from a GST-inclusive gross total.
     */
    fun subtotalFromInclusive(grossInclGst: BigDecimal): BigDecimal {
        val scaledGross = grossInclGst.setScale(2, RoundingMode.HALF_UP)
        val gst = gstFromInclusive(scaledGross)
        return scaledGross.subtract(gst).setScale(2, RoundingMode.HALF_UP)
    }
}
