package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateTimeUtils {
  private val dutchLocale = Locale.forLanguageTag("nl-NL")

  fun nowIsoUtc(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date())
  }

  fun todayIsoDate(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
  }

  fun epochMillisToIsoDate(epochMillis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(epochMillis))
  }

  fun isoDateToUtcMidnightMillis(isoDate: String): Long? {
    return try {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      sdf.timeZone = TimeZone.getTimeZone("UTC")
      sdf.isLenient = false
      sdf.parse(isoDate)?.time
    } catch (_: Exception) {
      null
    }
  }

  fun formatDisplayDate(isoDate: String): String {
    return try {
      val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
      val date = parser.parse(isoDate) ?: return isoDate
      val formatter = SimpleDateFormat("d MMM yyyy", dutchLocale)
      formatter.format(date)
    } catch (_: Exception) {
      isoDate
    }
  }

  fun formatDisplayDateTime(isoUtc: String): String {
    return try {
      val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
      }
      val date = parser.parse(isoUtc) ?: return isoUtc
      val formatter = SimpleDateFormat("d MMM yyyy · HH:mm", dutchLocale)
      formatter.format(date)
    } catch (_: Exception) {
      isoUtc
    }
  }

  fun fileTimestamp(): String {
    val sdf = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    return sdf.format(Calendar.getInstance().time)
  }
}
