package com.nebulousprime26.mileage_tracker.feature.trips.list

import com.nebulousprime26.mileage_tracker.data.database.Trip
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal class TripLogFormat(locale: Locale, private val zone: ZoneId) {
    private val fullDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
    private val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    private val time = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val distance = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }
    private val bound = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 340 }

    fun day(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun dayHeading(day: LocalDate, compact: Boolean): String = (if (compact) date else fullDate).format(day)

    fun dateLabel(millis: Long): String = date.format(day(millis))

    fun distanceLabel(km: Double): String = distance.format(km)

    fun filterBound(km: Double): String = bound.format(km)

    fun timeRange(trip: Trip, includeStartDate: Boolean): String {
        val start = Instant.ofEpochMilli(trip.startDate).atZone(zone)
        val end = Instant.ofEpochMilli(trip.endDate).atZone(zone)
        val from = if (includeStartDate) "${date.format(start)} ${time.format(start)}" else time.format(start)
        if (trip.isDraft && trip.endDate <= trip.startDate) return from
        val to = if (start.toLocalDate() == end.toLocalDate()) time.format(end) else "${date.format(end)} ${time.format(end)}"
        return "$from – $to"
    }
}
