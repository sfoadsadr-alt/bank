package com.example.util

import java.util.Calendar
import java.util.TimeZone

data class JalaliDate(
  val year: Int,
  val month: Int,
  val day: Int,
) : Comparable<JalaliDate> {

  init {
    require(month in 1..12) { "Invalid Jalali month: $month" }
    require(day in 1..daysInMonth(year, month)) {
      "Invalid Jalali day: $day for $year/$month"
    }
  }

  fun monthName(): String = MONTH_NAMES[month - 1]

  fun formatShort(persianDigits: Boolean = true): String {
    val raw = "%04d/%02d/%02d".format(year, month, day)
    return if (persianDigits) PersianNumberFormatter.toPersianDigits(raw) else raw
  }

  fun formatMonthDay(persianDigits: Boolean = true): String {
    val raw = "$day ${monthName()}"
    return if (persianDigits) PersianNumberFormatter.toPersianDigits(raw) else raw
  }

  fun formatFull(persianDigits: Boolean = true): String {
    val (gy, gm, gd) = toGregorian()
    val cal = Calendar.getInstance(IRAN_TIME_ZONE).apply {
      set(Calendar.YEAR, gy)
      set(Calendar.MONTH, gm - 1)
      set(Calendar.DAY_OF_MONTH, gd)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val weekdayName =
      when (dayOfWeek) {
        Calendar.SATURDAY -> "شنبه"
        Calendar.SUNDAY -> "یکشنبه"
        Calendar.MONDAY -> "دوشنبه"
        Calendar.TUESDAY -> "سه‌شنبه"
        Calendar.WEDNESDAY -> "چهارشنبه"
        Calendar.THURSDAY -> "پنج‌شنبه"
        Calendar.FRIDAY -> "جمعه"
        else -> ""
      }
    val raw = "$weekdayName $day ${monthName()} $year"
    return if (persianDigits) PersianNumberFormatter.toPersianDigits(raw) else raw
  }

  fun toGregorian(): Triple<Int, Int, Int> = JalaliCalendar.jalaliToGregorian(year, month, day)

  fun toStartOfDayMillis(timeZone: TimeZone = IRAN_TIME_ZONE): Long {
    val (gy, gm, gd) = toGregorian()
    return Calendar.getInstance(timeZone).apply {
      set(Calendar.YEAR, gy)
      set(Calendar.MONTH, gm - 1)
      set(Calendar.DAY_OF_MONTH, gd)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  fun toEndOfDayMillis(timeZone: TimeZone = IRAN_TIME_ZONE): Long {
    val (gy, gm, gd) = toGregorian()
    return Calendar.getInstance(timeZone).apply {
      set(Calendar.YEAR, gy)
      set(Calendar.MONTH, gm - 1)
      set(Calendar.DAY_OF_MONTH, gd)
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59)
      set(Calendar.MILLISECOND, 999)
    }.timeInMillis
  }

  fun toMillisWithTime(
    hour: Int,
    minute: Int,
    second: Int = 0,
    timeZone: TimeZone = IRAN_TIME_ZONE,
  ): Long {
    val (gy, gm, gd) = toGregorian()
    return Calendar.getInstance(timeZone).apply {
      set(Calendar.YEAR, gy)
      set(Calendar.MONTH, gm - 1)
      set(Calendar.DAY_OF_MONTH, gd)
      set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
      set(Calendar.MINUTE, minute.coerceIn(0, 59))
      set(Calendar.SECOND, second.coerceIn(0, 59))
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  override fun compareTo(other: JalaliDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }

  companion object {
    val IRAN_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Tehran")

    val MONTH_NAMES =
      listOf(
        "فروردین",
        "اردیبهشت",
        "خرداد",
        "تیر",
        "مرداد",
        "شهریور",
        "مهر",
        "آبان",
        "آذر",
        "دی",
        "بهمن",
        "اسفند",
      )

    fun isLeapYear(jy: Int): Boolean = JalaliCalendar.isLeapJalaliYear(jy)

    fun daysInMonth(jy: Int, jm: Int): Int =
      when (jm) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isLeapYear(jy)) 30 else 29
        else -> throw IllegalArgumentException("Invalid Jalali month: $jm")
      }
  }
}

object JalaliCalendar {
  private val gDaysInMonth = intArrayOf(0, 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

  fun isLeapGregorianYear(gy: Int): Boolean =
    (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)

  fun isLeapJalaliYear(jy: Int): Boolean {
    // 33-year Birashk / Iranian standard leap cycle accurate across 1200..1550 SH
    val breaks = intArrayOf(1, 5, 9, 13, 17, 22, 26, 30)
    val mod = ((jy % 33) + 33) % 33
    val normalized = if (mod == 0) 33 else mod
    return breaks.contains(normalized)
  }

  fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
    val gy2 = if (gm > 2) gy + 1 else gy
    val days =
      355666 +
        (365 * gy) +
        ((gy2 + 3) / 4) -
        ((gy2 + 99) / 100) +
        ((gy2 + 399) / 400) +
        gd +
        (1 until gm).sumOf { gDaysInMonth[it] }
    var jy = -1595 + 33 * (days / 12053)
    var jDays = days % 12053
    jy += 4 * (jDays / 1461)
    jDays %= 1461
    if (jDays > 365) {
      jy += (jDays - 1) / 365
      jDays = (jDays - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (jDays < 186) {
      jm = 1 + jDays / 31
      jd = 1 + jDays % 31
    } else {
      jm = 7 + (jDays - 186) / 30
      jd = 1 + (jDays - 186) % 30
    }
    return JalaliDate(jy, jm, jd)
  }

  fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
    val jyAdj = jy + 1595
    var days =
      -355668 +
        (365 * jyAdj) +
        ((jyAdj / 33) * 8) +
        (((jyAdj % 33) + 3) / 4) +
        jd +
        if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
      gy += 100 * (--days / 36524)
      days %= 36524
      if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      gy += (days - 1) / 365
      days = (days - 1) % 365
    }
    var gd = days + 1
    val salA = intArrayOf(0, 31, if (isLeapGregorianYear(gy)) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var gm = 1
    while (gm <= 12 && gd > salA[gm]) {
      gd -= salA[gm]
      gm++
    }
    return Triple(gy, gm, gd)
  }

  fun fromTimestamp(
    epochMillis: Long,
    timeZone: TimeZone = JalaliDate.IRAN_TIME_ZONE,
  ): JalaliDate {
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    return gregorianToJalali(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun formatTime(
    epochMillis: Long,
    timeZone: TimeZone = JalaliDate.IRAN_TIME_ZONE,
    persianDigits: Boolean = true,
  ): String {
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    val raw = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    return if (persianDigits) PersianNumberFormatter.toPersianDigits(raw) else raw
  }
}
