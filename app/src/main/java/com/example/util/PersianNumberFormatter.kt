package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class CurrencyUnit {
  RIAL,
  TOMAN,
}

object PersianNumberFormatter {
  private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

  fun toPersianDigits(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when (ch) {
        in '0'..'9' -> sb.append(persianDigits[ch - '0'])
        in '\u0660'..'\u0669' -> sb.append(persianDigits[ch - '\u0660'])
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun toLatinDigits(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when (ch) {
        in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
        in '\u0660'..'\u0669' -> sb.append(('0' + (ch - '\u0660')))
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun normalizePersianText(input: String): String {
    return toLatinDigits(input)
      .replace('ي', 'ی')
      .replace('ك', 'ک')
      .replace('ة', 'ه')
      .replace('ۀ', 'ه')
      .replace('\u200C', ' ') // ZWNJ to space for reliable keyword matching
      .replace('\u200F', ' ')
      .replace('\u200E', ' ')
      .replace('٬', ',')
      .replace('،', ',')
      .replace('\u066C', ',')
  }

  fun formatAmount(
    amountRials: Long,
    unit: CurrencyUnit = CurrencyUnit.RIAL,
    includeUnit: Boolean = true,
    showSign: Boolean = false,
    isPositive: Boolean = true,
  ): String {
    val displayValue =
      when (unit) {
        CurrencyUnit.RIAL -> kotlin.math.abs(amountRials)
        CurrencyUnit.TOMAN -> kotlin.math.abs(amountRials) / 10L
      }
    val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ',' }
    val formatter = DecimalFormat("#,###", symbols)
    val formattedLatin = formatter.format(displayValue)
    val persianNumber = toPersianDigits(formattedLatin)
    val signPrefix =
      if (showSign && amountRials != 0L) {
        if (isPositive && amountRials > 0L) "+" else "-"
      } else if (amountRials < 0L) {
        "-"
      } else {
        ""
      }
    val unitLabel =
      if (includeUnit) {
        when (unit) {
          CurrencyUnit.RIAL -> " ریال"
          CurrencyUnit.TOMAN -> " تومان"
        }
      } else {
        ""
      }
    return "$signPrefix$persianNumber$unitLabel"
  }

  fun formatIntegerPersian(value: Int): String = toPersianDigits(value.toString())
}
