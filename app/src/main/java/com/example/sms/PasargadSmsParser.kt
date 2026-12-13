package com.example.sms

import com.example.domain.model.TransactionCategory
import com.example.domain.model.TransactionSource
import com.example.domain.model.TransactionType
import com.example.domain.model.WalletTransaction
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.PersianNumberFormatter
import java.security.MessageDigest

sealed interface SmsParseResult {
  data class Parsed(val transaction: WalletTransaction) : SmsParseResult
  data class Ignored(val reason: String) : SmsParseResult
}

object PasargadSmsParser {

  private val pasargadSenderMarkers =
    listOf("pasargad", "bpi", "20002020", "30002020", "50002020", "10002020", "پاسارگاد")

  private val otherBankMarkers =
    listOf(
      "بانک ملت",
      "بانک ملی",
      "بانک سامان",
      "بانک صادرات",
      "بانک تجارت",
      "بانک سپه",
      "بانک مسکن",
      "بانک کشاورزی",
      "بانک رفاه",
      "بانک شهر",
      "بانک دی",
      "بانک سینا",
      "بانک آینده",
      "بلوبانک",
      "ویپاد",
      "مهر ایران",
      "رسالت",
    )

  private val otpOrNoiseMarkers =
    listOf(
      "رمز یکبار مصرف",
      "رمز دوم",
      "رمز پویا",
      "کد تایید",
      "کد ورود",
      "کد فعال",
      "کد احراز",
      "پویا",
      "otp",
      "cvv2",
      "انقضا",
      "تبریک",
      "قرعه کشی",
      "جشنواره",
      "رمز:",
    )

  private val withdrawalKeywords =
    listOf(
      "برداشت",
      "خرید",
      "پرداخت",
      "کسر",
      "بدهکار",
      "کارمزد",
      "دریافت وجه",
      "انتقال از",
      "قبض",
      "بدهی",
      "کارت به کارت از",
    )

  private val depositKeywords =
    listOf(
      "واریز",
      "بستانکار",
      "افزایش موجودی",
      "انتقال به",
      "دریافتی",
      "عودت",
      "برگشت وجه",
      "حقوق",
      "سود",
      "شارژ حساب",
    )

  private val balanceKeywords =
    listOf(
      "موجودی فعلی",
      "موجودی جدید",
      "موجودی کل",
      "مانده قابل برداشت",
      "مانده حساب",
      "موجودی",
      "مانده",
    )

  private val amountKeywords =
    listOf("مبلغ تراکنش", "مبلغ", "برداشت از حساب", "برداشت", "واریز به حساب", "واریز", "خرید", "پرداخت", "انتقال")

  // Patterns in normalized Latin digits & Persian text
  private val explicitMablaghRegex =
    Regex("""مبلغ(?:\s+تراکنش)?\s*[:\-]?\s*([+\-]?\s*[\d,]+\s*[+\-]?)\s*(ریال|تومان|ريال)?""")

  private val actionAmountRegex =
    Regex(
      """(?:برداشت(?:\s+از\s+حساب)?|واریز(?:\s+به\s+حساب)?|خرید|پرداخت|انتقال)\s*[:\-]?\s*([+\-]?\s*[\d,]{3,}\s*[+\-]?)\s*(ریال|تومان|ريال)?"""
    )

  private val signedAmountRegex =
    Regex(
      """(?:^|[\s\n*;/])([+\-]\s*[\d,]{3,}|[\d,]{3,}\s*[+\-])\s*(ریال|تومان|ريال)?(?=$|[\s\n*;/])"""
    )

  private val unitAmountRegex =
    Regex("""([+\-]?\s*[\d,]+\s*[+\-]?)\s*(ریال|تومان|ريال)""")

  private val balanceRegex =
    Regex(
      """(?:موجودی(?:\s+(?:فعلی|جدید|کل))?|مانده(?:\s+(?:حساب|قابل\s+برداشت))?)\s*[:\-]?\s*(نامشخص|[\d,]{1,})\s*(ریال|تومان|ريال)?"""
    )

  private val accountRegex =
    Regex("""(?:حساب|سپرده|شماره\s+حساب)\s*[:\-]?\s*([0-9][0-9.\-]{5,}[0-9])""")

  private val cardRegex =
    Regex("""(?:کارت|شماره\s+کارت)\s*[:\-]?\s*([56][0-9]{3}[\-*xX\u2022]{4,}[0-9]{4})|([56][0-9]{3}[\-*xX\u2022]{4,}[0-9]{4})""")

  private val fullDateRegex =
    Regex("""\b(13\d{2}|14\d{2}|\d{2})[/\-](\d{1,2})[/\-](\d{1,2})\b""")

  private val monthDayRegex =
    Regex("""(?<![/\-\d])(\d{1,2})/(\d{1,2})(?![/\-\d])""")

  private val timeRegex =
    Regex("""(?:ساعت\s*)?\b([01]?\d|2[0-3]):([0-5]\d)(?::([0-5]\d))?\b""")

  fun isPasargadMessage(senderAddress: String, rawBody: String): Boolean {
    val normalizedSender = PersianNumberFormatter.normalizePersianText(senderAddress).lowercase()
    val normalizedBody = PersianNumberFormatter.normalizePersianText(rawBody).lowercase()

    if (otherBankMarkers.any { normalizedBody.contains(it) }) {
      return false
    }

    val senderMatch = pasargadSenderMarkers.any { normalizedSender.contains(it) }
    val bodyMatch =
      normalizedBody.contains("پاسارگاد") ||
        normalizedBody.contains("pasargad") ||
        normalizedBody.contains("bpi") ||
        normalizedBody.contains("502229") ||
        normalizedBody.contains("5022-29") ||
        normalizedBody.contains("5022*") ||
        normalizedBody.contains("639347")

    return senderMatch || bodyMatch
  }

  fun parse(
    rawBody: String,
    senderAddress: String = "",
    receivedAtMillis: Long = System.currentTimeMillis(),
    source: TransactionSource = TransactionSource.SMS_MANUAL,
    requirePasargadSignature: Boolean = true,
  ): SmsParseResult {
    val trimmed = rawBody.trim()
    if (trimmed.isEmpty()) {
      return SmsParseResult.Ignored("متن پیامک خالی است")
    }

    val normalized = PersianNumberFormatter.normalizePersianText(trimmed)
    val lowerNormalized = normalized.lowercase()

    if (requirePasargadSignature && !isPasargadMessage(senderAddress, trimmed)) {
      return SmsParseResult.Ignored("پیامک متعلق به بانک پاسارگاد نیست")
    }

    if (otherBankMarkers.any { lowerNormalized.contains(it) }) {
      return SmsParseResult.Ignored("پیامک متعلق به بانک دیگری است")
    }

    if (otpOrNoiseMarkers.any { lowerNormalized.contains(it) } &&
      !containsExplicitTransactionAndAmount(normalized)
    ) {
      return SmsParseResult.Ignored("پیامک غیرتراکنشی (رمز پویا یا اطلاع‌رسانی)")
    }

    // 1. Extract balance and account/card first so their ranges are excluded from amount matching
    val balanceMatch = balanceRegex.find(normalized)
    val accountMatch = accountRegex.find(normalized)
    val cardMatch = cardRegex.find(normalized)

    val excludedRanges = listOfNotNull(balanceMatch?.range, accountMatch?.range, cardMatch?.range)

    val balanceAfterRials: Long? =
      if (balanceMatch == null) {
        null
      } else {
        val rawBalToken = balanceMatch.groupValues[1].trim()
        if (rawBalToken == "نامشخص") {
          null
        } else {
          val parsedNum = rawBalToken.replace(",", "").toLongOrNull()
          val unitToken = balanceMatch.groupValues.getOrNull(2).orEmpty()
          if (parsedNum != null && parsedNum >= 0L) {
            if (unitToken == "تومان") parsedNum * 10L else parsedNum
          } else {
            null
          }
        }
      }

    // 2. Extract transaction amount + any +/- sign attached to it
    val extractedAmount = extractAmount(normalized, excludedRanges)
      ?: return SmsParseResult.Ignored("مبلغ معتبر در پیامک یافت نشد")

    val (amountRials, detectedAmountSign) = extractedAmount
    if (amountRials <= 0L) {
      return SmsParseResult.Ignored("مبلغ تراکنش باید بزرگ‌تر از صفر باشد")
    }

    // 3. Determine TransactionType (DEPOSIT vs WITHDRAWAL)
    val txType = determineTransactionType(lowerNormalized, detectedAmountSign)
      ?: return SmsParseResult.Ignored("نوع تراکنش (واریز یا برداشت) قابل تشخیص نیست")

    // 4. Extract Account or Masked Card
    val accountNumber =
      accountMatch?.groupValues?.get(1)?.trim('.', '-', ' ')
        ?: cardMatch?.let { m ->
          m.groupValues[1].ifBlank { m.groupValues[2] }.trim()
        }

    // 5. Extract Jalali Date and Time (or fall back safely to receivedAtMillis)
    val refJalali = JalaliCalendar.fromTimestamp(receivedAtMillis)
    val extractedDate = extractJalaliDate(normalized, refJalali.year)
    val extractedTime = extractTime(normalized)

    val jalaliDate = extractedDate ?: refJalali
    val refTimeText = JalaliCalendar.formatTime(receivedAtMillis, persianDigits = false)
    val (hour, minute, second) =
      extractedTime ?: run {
        val parts = refTimeText.split(":")
        Triple(parts[0].toInt(), parts[1].toInt(), 0)
      }

    val timestampMillis =
      if (extractedDate != null || extractedTime != null) {
        jalaliDate.toMillisWithTime(hour, minute, second)
      } else {
        receivedAtMillis
      }

    val jalaliDateText = jalaliDate.formatShort(persianDigits = true)
    val jalaliTimeText =
      PersianNumberFormatter.toPersianDigits("%02d:%02d".format(hour, minute))

    val category = inferCategory(lowerNormalized, txType)
    val description = buildDescription(txType, category, accountNumber)

    val fingerprint =
      computeFingerprint(
        type = txType,
        amountRials = amountRials,
        balanceAfterRials = balanceAfterRials,
        accountNumber = accountNumber,
        jalaliDate = jalaliDate,
        hour = hour,
        minute = minute,
        bodyUsedTimestamp = extractedDate == null && extractedTime == null,
        normalizedBody = lowerNormalized,
      )

    return SmsParseResult.Parsed(
      WalletTransaction(
        fingerprint = fingerprint,
        type = txType,
        amountRials = amountRials,
        balanceAfterRials = balanceAfterRials,
        hasVerifiedBalance = balanceAfterRials != null,
        accountNumber = accountNumber,
        timestampMillis = timestampMillis,
        jalaliDateText = jalaliDateText,
        jalaliTimeText = jalaliTimeText,
        jalaliYear = jalaliDate.year,
        jalaliMonth = jalaliDate.month,
        jalaliDay = jalaliDate.day,
        category = category,
        description = description,
        senderAddress = senderAddress.ifBlank { "بانک پاسارگاد" },
        rawSmsBody = trimmed,
        source = source,
      )
    )
  }

  fun parseMultiple(
    bulkText: String,
    senderAddress: String = "بانک پاسارگاد",
    receivedAtMillis: Long = System.currentTimeMillis(),
    source: TransactionSource = TransactionSource.SMS_MANUAL,
  ): List<SmsParseResult> {
    val chunks = splitBulkMessages(bulkText)
    return chunks.map { chunk ->
      parse(
        rawBody = chunk,
        senderAddress = senderAddress,
        receivedAtMillis = receivedAtMillis,
        source = source,
        requirePasargadSignature = true,
      )
    }
  }

  fun splitBulkMessages(bulkText: String): List<String> {
    val trimmed = bulkText.trim()
    if (trimmed.isEmpty()) return emptyList()

    // Split on explicit separator lines (---, ===) or double blank lines or repeated Pasargad headers
    val explicitSeparator = Regex("""(?m)^\s*[-=_]{3,}\s*$|\n\s*\n+""")
    val initialBlocks = trimmed.split(explicitSeparator).map { it.trim() }.filter { it.isNotEmpty() }

    val result = mutableListOf<String>()
    val headerSplitRegex = Regex("""(?=(?:بانک\s+پاسارگاد|ب\.?\s*پاسارگاد))""")
    for (block in initialBlocks) {
      val subBlocks =
        block.split(headerSplitRegex)
          .map { it.trim() }
          .filter { it.isNotEmpty() }
      if (subBlocks.size > 1) {
        result.addAll(subBlocks)
      } else {
        result.add(block)
      }
    }
    return result
  }

  private fun containsExplicitTransactionAndAmount(normalized: String): Boolean {
    val hasVerb =
      withdrawalKeywords.any { normalized.contains(it) } ||
        depositKeywords.any { normalized.contains(it) }
    val hasUnitAmount = unitAmountRegex.containsMatchIn(normalized)
    return hasVerb && hasUnitAmount
  }

  private fun extractAmount(normalized: String, excludedRanges: List<IntRange>): Pair<Long, Char?>? {
    fun overlapsExcluded(range: IntRange): Boolean {
      return excludedRanges.any { ex -> range.first <= ex.last && range.last >= ex.first }
    }

    // Priority 1: Explicitly labeled "مبلغ:" / "مبلغ تراکنش:"
    for (match in explicitMablaghRegex.findAll(normalized)) {
      if (!overlapsExcluded(match.range)) {
        val parsed = parseSignedAmountToken(match.groupValues[1], match.groupValues.getOrNull(2).orEmpty())
        if (parsed != null) return parsed
      }
    }

    // Priority 2: Action-labeled amount ("برداشت:", "واریز:", "خرید:", etc.)
    for (match in actionAmountRegex.findAll(normalized)) {
      if (!overlapsExcluded(match.range)) {
        val parsed = parseSignedAmountToken(match.groupValues[1], match.groupValues.getOrNull(2).orEmpty())
        if (parsed != null) return parsed
      }
    }

    // Priority 3: Explicitly signed amount (+2,500,000 or 2,500,000-)
    for (match in signedAmountRegex.findAll(normalized)) {
      if (!overlapsExcluded(match.range)) {
        val parsed = parseSignedAmountToken(match.groupValues[1], match.groupValues.getOrNull(2).orEmpty())
        if (parsed != null) return parsed
      }
    }

    // Priority 4: Amount followed by ریال or تومان outside excluded phrases
    for (match in unitAmountRegex.findAll(normalized)) {
      if (!overlapsExcluded(match.range)) {
        val parsed = parseSignedAmountToken(match.groupValues[1], match.groupValues[2])
        if (parsed != null) return parsed
      }
    }

    return null
  }

  private fun parseSignedAmountToken(rawToken: String, unitToken: String): Pair<Long, Char?>? {
    val clean = rawToken.replace(" ", "").replace(",", "")
    if (clean.isEmpty()) return null
    val sign: Char? =
      when {
        clean.startsWith("+") || clean.endsWith("+") -> '+'
        clean.startsWith("-") || clean.endsWith("-") -> '-'
        else -> null
      }
    val digitsOnly = clean.trim('+', '-')
    val numeric = digitsOnly.toLongOrNull() ?: return null
    if (numeric <= 0L) return null
    val rials = if (unitToken.trim() == "تومان") numeric * 10L else numeric
    return rials to sign
  }

  private fun determineTransactionType(
    lowerNormalized: String,
    amountSign: Char?,
  ): TransactionType? {
    val hasDepositVerb = depositKeywords.any { lowerNormalized.contains(it) }
    val hasWithdrawalVerb = withdrawalKeywords.any { lowerNormalized.contains(it) }

    return when {
      // Explicit keywords take priority when unambiguous
      hasDepositVerb && !hasWithdrawalVerb -> TransactionType.DEPOSIT
      hasWithdrawalVerb && !hasDepositVerb -> TransactionType.WITHDRAWAL
      // Both appear (e.g. "انتقال از ... به ..." or "افزایش موجودی" + "خرید")
      lowerNormalized.contains("واریز") -> TransactionType.DEPOSIT
      lowerNormalized.contains("برداشت") -> TransactionType.WITHDRAWAL
      amountSign == '+' -> TransactionType.DEPOSIT
      amountSign == '-' -> TransactionType.WITHDRAWAL
      hasWithdrawalVerb -> TransactionType.WITHDRAWAL
      hasDepositVerb -> TransactionType.DEPOSIT
      else -> null
    }
  }

  private fun extractJalaliDate(normalized: String, fallbackYear: Int): JalaliDate? {
    fullDateRegex.find(normalized)?.let { match ->
      val yRaw = match.groupValues[1].toIntOrNull() ?: return@let
      val m = match.groupValues[2].toIntOrNull() ?: return@let
      val d = match.groupValues[3].toIntOrNull() ?: return@let
      val year =
        when {
          yRaw >= 1300 -> yRaw
          yRaw in 0..49 -> 1400 + yRaw
          yRaw in 50..99 -> 1300 + yRaw
          else -> return@let
        }
      return runCatching { JalaliDate(year, m, d) }.getOrNull()
    }

    monthDayRegex.find(normalized)?.let { match ->
      val m = match.groupValues[1].toIntOrNull() ?: return@let
      val d = match.groupValues[2].toIntOrNull() ?: return@let
      if (m in 1..12 && d in 1..31) {
        return runCatching { JalaliDate(fallbackYear, m, d) }.getOrNull()
      }
    }

    return null
  }

  private fun extractTime(normalized: String): Triple<Int, Int, Int>? {
    val match = timeRegex.find(normalized) ?: return null
    val h = match.groupValues[1].toIntOrNull() ?: return null
    val m = match.groupValues[2].toIntOrNull() ?: return null
    val s = match.groupValues[3].takeIf { it.isNotBlank() }?.toIntOrNull() ?: 0
    if (h !in 0..23 || m !in 0..59 || s !in 0..59) return null
    return Triple(h, m, s)
  }

  private fun inferCategory(lowerNormalized: String, type: TransactionType): TransactionCategory {
    return when {
      lowerNormalized.contains("قبض") -> TransactionCategory.BILL
      lowerNormalized.contains("خودپرداز") || lowerNormalized.contains("atm") ->
        TransactionCategory.ATM
      lowerNormalized.contains("کارمزد") -> TransactionCategory.FEE
      lowerNormalized.contains("خرید") || lowerNormalized.contains("پایانه") ||
        lowerNormalized.contains("اینترنتی") || lowerNormalized.contains("pos") ->
        TransactionCategory.PURCHASE
      lowerNormalized.contains("پایا") || lowerNormalized.contains("ساتنا") ||
        lowerNormalized.contains("انتقال") || lowerNormalized.contains("کارت به کارت") ->
        TransactionCategory.TRANSFER
      type == TransactionType.DEPOSIT &&
        (lowerNormalized.contains("حقوق") || lowerNormalized.contains("سود") ||
          lowerNormalized.contains("پاداش")) -> TransactionCategory.SALARY_DEPOSIT
      type == TransactionType.DEPOSIT -> TransactionCategory.TRANSFER
      else -> TransactionCategory.OTHER
    }
  }

  private fun buildDescription(
    type: TransactionType,
    category: TransactionCategory,
    accountNumber: String?,
  ): String {
    val base =
      when (category) {
        TransactionCategory.PURCHASE -> "خرید کارتی / پایانه فروش"
        TransactionCategory.TRANSFER ->
          if (type == TransactionType.DEPOSIT) "واریز / انتقال به حساب" else "انتقال وجه از حساب"
        TransactionCategory.BILL -> "پرداخت قبض"
        TransactionCategory.ATM -> "برداشت از خودپرداز"
        TransactionCategory.SALARY_DEPOSIT -> "واریز درآمد / سود سپرده"
        TransactionCategory.FEE -> "کارمزد خدمات بانکی"
        TransactionCategory.OTHER ->
          if (type == TransactionType.DEPOSIT) "واریز به حساب پاسارگاد" else "برداشت از حساب پاسارگاد"
      }
    return if (!accountNumber.isNullOrBlank()) {
      val suffix = PersianNumberFormatter.toPersianDigits(accountNumber.takeLast(6))
      "$base (••$suffix)"
    } else {
      base
    }
  }

  private fun computeFingerprint(
    type: TransactionType,
    amountRials: Long,
    balanceAfterRials: Long?,
    accountNumber: String?,
    jalaliDate: JalaliDate,
    hour: Int,
    minute: Int,
    bodyUsedTimestamp: Boolean,
    normalizedBody: String,
  ): String {
    val canonical =
      if (!bodyUsedTimestamp) {
        listOf(
          type.name,
          amountRials.toString(),
          balanceAfterRials?.toString() ?: "NO_BAL",
          accountNumber.orEmpty().replace(".", "").replace("-", ""),
          "%04d%02d%02d".format(jalaliDate.year, jalaliDate.month, jalaliDate.day),
          "%02d%02d".format(hour, minute),
        ).joinToString("|")
      } else {
        listOf(
          type.name,
          amountRials.toString(),
          balanceAfterRials?.toString() ?: "NO_BAL",
          "%04d%02d%02d%02d%02d".format(jalaliDate.year, jalaliDate.month, jalaliDate.day, hour, minute),
          normalizedBody.replace(Regex("\\s+"), " ").trim(),
        ).joinToString("|")
      }
    val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }
}
