package com.example

import com.example.util.CurrencyUnit
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.PersianNumberFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JalaliAndFormatterTest {

  @Test
  fun `gregorian to jalali and back matches exact known dates`() {
    // 2026-03-21 == 1405/01/01 (Nowruz 1405)
    val nowruz1405 = JalaliCalendar.gregorianToJalali(2026, 3, 21)
    assertEquals(JalaliDate(1405, 1, 1), nowruz1405)
    assertEquals(Triple(2026, 3, 21), nowruz1405.toGregorian())

    // 2026-12-13 == 1405/09/22
    val dec13 = JalaliCalendar.gregorianToJalali(2026, 12, 13)
    assertEquals(JalaliDate(1405, 9, 22), dec13)
    assertEquals(Triple(2026, 12, 13), dec13.toGregorian())

    // Leap year 1403 Esfand 30 == 2025-03-20
    assertTrue(JalaliDate.isLeapYear(1403))
    assertFalse(JalaliDate.isLeapYear(1405))
    val esfand30 = JalaliDate(1403, 12, 30)
    val gEsfand30 = esfand30.toGregorian()
    assertEquals(Triple(2025, 3, 20), gEsfand30)
    assertEquals(esfand30, JalaliCalendar.gregorianToJalali(gEsfand30.first, gEsfand30.second, gEsfand30.third))
  }

  @Test
  fun `persian number formatting converts digits and units accurately`() {
    assertEquals("۱۴۰۵/۰۹/۲۲", PersianNumberFormatter.toPersianDigits("1405/09/22"))
    assertEquals("1405/09/22", PersianNumberFormatter.toLatinDigits("۱۴۰۵/۰۹/۲۲"))
    assertEquals(
      "۱,۵۰۰,۰۰۰ ریال",
      PersianNumberFormatter.formatAmount(1_500_000L, CurrencyUnit.RIAL),
    )
    assertEquals(
      "۱۵۰,۰۰۰ تومان",
      PersianNumberFormatter.formatAmount(1_500_000L, CurrencyUnit.TOMAN),
    )
    assertEquals(
      "+۲,۰۰۰,۰۰۰ ریال",
      PersianNumberFormatter.formatAmount(2_000_000L, CurrencyUnit.RIAL, showSign = true, isPositive = true),
    )
    assertEquals(
      "-۵۰۰,۰۰۰ ریال",
      PersianNumberFormatter.formatAmount(500_000L, CurrencyUnit.RIAL, showSign = true, isPositive = false),
    )
  }
}
