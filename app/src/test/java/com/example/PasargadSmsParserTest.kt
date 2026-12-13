package com.example

import com.example.domain.model.TransactionCategory
import com.example.domain.model.TransactionSource
import com.example.domain.model.TransactionType
import com.example.sms.PasargadSmsParser
import com.example.sms.SmsParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasargadSmsParserTest {

  @Test
  fun `parses standard multiline pasargad withdrawal sms accurately`() {
    val sms =
      """
      بانک پاسارگاد
      برداشت از حساب: 201.8100.123456.1
      مبلغ: 1,500,000 ریال
      تاریخ: 1405/09/22 14:22
      موجودی: 42,300,000 ریال
      """.trimIndent()

    val result = PasargadSmsParser.parse(sms, senderAddress = "+9820002020")
    assertTrue(result is SmsParseResult.Parsed)
    val tx = (result as SmsParseResult.Parsed).transaction
    assertEquals(TransactionType.WITHDRAWAL, tx.type)
    assertEquals(1_500_000L, tx.amountRials)
    assertEquals(42_300_000L, tx.balanceAfterRials)
    assertTrue(tx.hasVerifiedBalance)
    assertEquals("201.8100.123456.1", tx.accountNumber)
    assertEquals("۱۴۰۵/۰۹/۲۲", tx.jalaliDateText)
    assertEquals("۱۴:۲۲", tx.jalaliTimeText)
  }

  @Test
  fun `does not confuse numeric-only account number with transaction amount`() {
    val sms =
      """
      بانک پاسارگاد
      برداشت از حساب: 2018100123456
      مبلغ: 750,000 ریال
      1405/09/22 10:05
      مانده: 18,250,000 ریال
      """.trimIndent()

    val result = PasargadSmsParser.parse(sms) as SmsParseResult.Parsed
    assertEquals(750_000L, result.transaction.amountRials)
    assertEquals(18_250_000L, result.transaction.balanceAfterRials)
    assertEquals("2018100123456", result.transaction.accountNumber)
  }

  @Test
  fun `parses persian digits deposit with Arabic yeh kaf and toman conversion`() {
    val sms =
      """
      بانك پاسارگاد
      واريز به حساب: ٣٠١-٨٠٠-٥٥٦٦٧٧-١
      مبلغ: ٢,٥٠٠,٠٠٠ تومان
      ١٤٠٥/٠٩/٢٠ ساعت ٠٩:١٥:٣٠
      مانده حساب: ١٥,٠٠٠,٠٠٠ تومان
      """.trimIndent()

    val result = PasargadSmsParser.parse(sms) as SmsParseResult.Parsed
    assertEquals(TransactionType.DEPOSIT, result.transaction.type)
    assertEquals(25_000_000L, result.transaction.amountRials)
    assertEquals(150_000_000L, result.transaction.balanceAfterRials)
    assertEquals("۱۴۰۵/۰۹/۲۰", result.transaction.jalaliDateText)
    assertEquals("۰۹:۱۵", result.transaction.jalaliTimeText)
  }

  @Test
  fun `parses trailing and leading sign formats without explicit deposit or withdrawal word`() {
    val withdrawalSms =
      """
      ب.پاسارگاد
      حساب 201.110.998877.1
      2,450,000- ریال
      1405/09/18 18:05
      موجودی 19,800,000
      """.trimIndent()

    val wTx = (PasargadSmsParser.parse(withdrawalSms) as SmsParseResult.Parsed).transaction
    assertEquals(TransactionType.WITHDRAWAL, wTx.type)
    assertEquals(2_450_000L, wTx.amountRials)
    assertEquals(19_800_000L, wTx.balanceAfterRials)

    val depositSms =
      """
      بانک پاسارگاد
      حساب 201.110.998877.1
      +12,000,000 ریال
      1405/09/19 11:30
      موجودی: 31,800,000 ریال
      """.trimIndent()

    val dTx = (PasargadSmsParser.parse(depositSms) as SmsParseResult.Parsed).transaction
    assertEquals(TransactionType.DEPOSIT, dTx.type)
    assertEquals(12_000_000L, dTx.amountRials)
    assertEquals(31_800_000L, dTx.balanceAfterRials)
  }

  @Test
  fun `parses card purchase and handles missing or unknown balance honestly`() {
    val sms =
      """
      بانک پاسارگاد
      خرید با کارت 5022********1234
      مبلغ: ۸۵۰,۰۰۰ ریال
      ۰۵/۰۹/۲۲ ۱۲:۴۰
      مانده: نامشخص
      """.trimIndent()

    val tx = (PasargadSmsParser.parse(sms) as SmsParseResult.Parsed).transaction
    assertEquals(TransactionType.WITHDRAWAL, tx.type)
    assertEquals(TransactionCategory.PURCHASE, tx.category)
    assertEquals(850_000L, tx.amountRials)
    assertNull(tx.balanceAfterRials)
    assertFalse(tx.hasVerifiedBalance)
    assertEquals("5022********1234", tx.accountNumber)
    assertEquals("۱۴۰۵/۰۹/۲۲", tx.jalaliDateText)
  }

  @Test
  fun `rejects OTP messages, other banks, empty and malformed messages safely`() {
    val otpSms =
      """
      بانک پاسارگاد
      رمز پویا: 482910
      مبلغ: 500,000 ریال
      اعتبار 2 دقیقه
      """.trimIndent()
    assertTrue(PasargadSmsParser.parse(otpSms) is SmsParseResult.Ignored)

    val otherBankSms =
      """
      بانک ملت
      برداشت: 1,000,000 ریال
      مانده: 5,000,000 ریال
      1405/09/22 10:00
      """.trimIndent()
    assertTrue(PasargadSmsParser.parse(otherBankSms, senderAddress = "+9820002020") is SmsParseResult.Ignored)

    assertTrue(PasargadSmsParser.parse("") is SmsParseResult.Ignored)
    assertTrue(PasargadSmsParser.parse("سلام خوبی؟ فردا میبینمت") is SmsParseResult.Ignored)
    assertTrue(PasargadSmsParser.parse("بانک پاسارگاد مبلغ بدون عدد") is SmsParseResult.Ignored)
  }

  @Test
  fun `bulk import splits multiple sms and produces deterministic deduplication fingerprints`() {
    val bulk =
      """
      بانک پاسارگاد
      واریز به حساب: 201.8100.1.1
      مبلغ: 5,000,000 ریال
      1405/09/21 08:00
      موجودی: 10,000,000 ریال

      بانک پاسارگاد
      برداشت از حساب: 201.8100.1.1
      مبلغ: 1,200,000 ریال
      1405/09/21 15:45
      موجودی: 8,800,000 ریال
      """.trimIndent()

    val results = PasargadSmsParser.parseMultiple(bulk, source = TransactionSource.SMS_MANUAL)
    assertEquals(2, results.size)
    val tx1 = (results[0] as SmsParseResult.Parsed).transaction
    val tx2 = (results[1] as SmsParseResult.Parsed).transaction
    assertNotEquals(tx1.fingerprint, tx2.fingerprint)

    // Re-parsing exact same message with different whitespace yields same fingerprint
    val reParsed =
      (PasargadSmsParser.parse(
        "بانک پاسارگاد  واریز به حساب: 201.8100.1.1  مبلغ: ۵,۰۰۰,۰۰۰ ریال 1405/09/21 08:00 موجودی: 10,000,000 ریال"
      ) as SmsParseResult.Parsed).transaction
    assertEquals(tx1.fingerprint, reParsed.fingerprint)
  }
}
