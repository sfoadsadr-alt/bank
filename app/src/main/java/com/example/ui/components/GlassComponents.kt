package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.BalanceState
import com.example.domain.model.TransactionCategory
import com.example.domain.model.TransactionType
import com.example.domain.model.WalletTransaction
import com.example.ui.theme.AmberSoftBg
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralSoftBg
import com.example.ui.theme.CoralWithdrawal
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldDeposit
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.GlassSubtleBorder
import com.example.ui.theme.MidnightObsidian
import com.example.ui.theme.PasargadGold
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.CurrencyUnit
import com.example.util.PersianNumberFormatter

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 20.dp,
  borderColor: Color = GlassSubtleBorder,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier =
      modifier
        .clip(shape)
        .background(
          brush =
            Brush.linearGradient(
              colors = listOf(GlassNavySurface, Color(0xCC0A1628)),
            )
        )
        .border(width = 1.dp, color = borderColor, shape = shape)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      content = content,
    )
  }
}

@Composable
fun HeroBalanceCard(
  balanceState: BalanceState,
  currencyUnit: CurrencyUnit,
  hideBalance: Boolean,
  onToggleHideBalance: () -> Unit,
  onToggleCurrencyUnit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(24.dp)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(shape)
        .background(
          brush =
            Brush.linearGradient(
              colors = listOf(Color(0xFF102442), Color(0xFF0A162B), Color(0xFF0D2136)),
            )
        )
        .border(1.dp, GlassCardBorder, shape)
        .testTag("hero_balance_card")
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(ElectricCyan.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.12f, size.height * 0.15f),
            radius = size.width * 0.55f,
          ),
        radius = size.width * 0.55f,
        center = Offset(size.width * 0.12f, size.height * 0.15f),
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(EmeraldDeposit.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.85f),
            radius = size.width * 0.48f,
          ),
        radius = size.width * 0.48f,
        center = Offset(size.width * 0.88f, size.height * 0.85f),
      )
    }

    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.AccountBalanceWallet,
            contentDescription = null,
            tint = PasargadGold,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "موجودی تاییدشده حساب",
            style = MaterialTheme.typography.titleSmall,
            color = TextSecondary,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            onClick = onToggleCurrencyUnit,
            shape = RoundedCornerShape(10.dp),
            color = ElevatedNavy.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, GlassCardBorder),
            modifier = Modifier.testTag("currency_toggle_chip"),
          ) {
            Text(
              text = if (currencyUnit == CurrencyUnit.RIAL) "ریال" else "تومان",
              style = MaterialTheme.typography.labelMedium,
              color = ElectricCyan,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }

          Spacer(modifier = Modifier.width(4.dp))

          IconButton(
            onClick = onToggleHideBalance,
            modifier = Modifier.size(48.dp).testTag("toggle_privacy_button"),
          ) {
            Icon(
              imageVector = if (hideBalance) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = if (hideBalance) "نمایش موجودی" else "مخفی کردن موجودی",
              tint = TextSecondary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      val balanceDisplay =
        when {
          !balanceState.hasAnyVerifiedBalance || balanceState.verifiedBalanceRials == null ->
            "موجودی تاییدشده موجود نیست"
          hideBalance -> "••••••••••"
          else ->
            PersianNumberFormatter.formatAmount(
              amountRials = balanceState.verifiedBalanceRials,
              unit = currencyUnit,
              includeUnit = true,
            )
        }

      Text(
        text = balanceDisplay,
        style =
          if (balanceState.hasAnyVerifiedBalance) {
            MaterialTheme.typography.displaySmall
          } else {
            MaterialTheme.typography.titleMedium
          },
        color = if (balanceState.hasAnyVerifiedBalance) TextPrimary else TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag("hero_balance_value"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Honest balance freshness badge
      when {
        !balanceState.hasAnyVerifiedBalance -> {
          StatusBadge(
            text = "تراکنشی با مانده حساب در پیامک ثبت نشده است",
            containerColor = ElevatedNavy,
            contentColor = TextSecondary,
            icon = Icons.Filled.Info,
          )
        }
        balanceState.isStale -> {
          val staleMsg =
            if (balanceState.newerTransactionsWithoutBalanceCount > 0) {
              "قدیمی • ${PersianNumberFormatter.formatIntegerPersian(balanceState.newerTransactionsWithoutBalanceCount)} تراکنش جدیدتر بدون مانده"
            } else {
              "آخرین مانده تاییدشده: ${balanceState.lastVerifiedJalaliText.orEmpty()}"
            }
          StatusBadge(
            text = staleMsg,
            containerColor = AmberSoftBg,
            contentColor = AmberWarning,
            icon = Icons.Filled.WarningAmber,
          )
        }
        else -> {
          StatusBadge(
            text = "تاییدشده • ${balanceState.lastVerifiedJalaliText.orEmpty()}",
            containerColor = EmeraldSoftBg,
            contentColor = EmeraldDeposit,
            icon = Icons.Filled.Lock,
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      HorizontalDivider(color = GlassSubtleBorder)
      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        StatSplitPill(
          label = "هزینه امروز",
          value =
            if (hideBalance) "••••"
            else PersianNumberFormatter.formatAmount(balanceState.todayExpenseRials, currencyUnit),
          accentColor = CoralWithdrawal,
          bgColor = CoralSoftBg,
          modifier = Modifier.weight(1f).testTag("today_expense_pill"),
        )
        StatSplitPill(
          label = "واریز امروز",
          value =
            if (hideBalance) "••••"
            else PersianNumberFormatter.formatAmount(balanceState.todayDepositRials, currencyUnit),
          accentColor = EmeraldDeposit,
          bgColor = EmeraldSoftBg,
          modifier = Modifier.weight(1f).testTag("today_deposit_pill"),
        )
      }
    }
  }
}

@Composable
private fun StatusBadge(
  text: String,
  containerColor: Color,
  contentColor: Color,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = containerColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun StatSplitPill(
  label: String,
  value: String,
  accentColor: Color,
  bgColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(bgColor)
        .padding(horizontal = 12.dp, vertical = 10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = accentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun TransactionRowCard(
  transaction: WalletTransaction,
  currencyUnit: CurrencyUnit,
  hideBalance: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDeposit = transaction.type == TransactionType.DEPOSIT
  val accentColor = if (isDeposit) EmeraldDeposit else CoralWithdrawal
  val iconBg = if (isDeposit) EmeraldSoftBg else CoralSoftBg
  val iconVector =
    when (transaction.category) {
      TransactionCategory.PURCHASE -> Icons.Filled.ShoppingBag
      TransactionCategory.BILL -> Icons.AutoMirrored.Filled.ReceiptLong
      TransactionCategory.TRANSFER -> Icons.Filled.SwapHoriz
      else ->
        if (isDeposit) Icons.AutoMirrored.Filled.CallReceived else Icons.AutoMirrored.Filled.CallMade
    }

  val shape = RoundedCornerShape(16.dp)
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(shape)
        .background(GlassNavySurface)
        .border(1.dp, GlassSubtleBorder, shape)
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 12.dp)
        .testTag("tx_card_${transaction.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier.size(44.dp).clip(CircleShape).background(iconBg),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = iconVector,
        contentDescription = transaction.type.persianLabel,
        tint = accentColor,
        modifier = Modifier.size(22.dp),
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = transaction.description,
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = "${transaction.jalaliDateText} • ${transaction.jalaliTimeText} • ${transaction.category.persianLabel}",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    Column(horizontalAlignment = Alignment.End) {
      val amountStr =
        if (hideBalance) "••••"
        else {
          PersianNumberFormatter.formatAmount(
            amountRials = transaction.amountRials,
            unit = currencyUnit,
            includeUnit = true,
            showSign = true,
            isPositive = isDeposit,
          )
        }
      Text(
        text = amountStr,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = accentColor,
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(3.dp))
      val balNote =
        when {
          hideBalance -> "مانده: ••••"
          transaction.hasVerifiedBalance && transaction.balanceAfterRials != null ->
            "مانده: ${
              PersianNumberFormatter.formatAmount(
                transaction.balanceAfterRials,
                currencyUnit,
                includeUnit = false,
              )
            }"
          else -> "بدون مانده"
        }
      Text(
        text = balNote,
        style = MaterialTheme.typography.labelSmall,
        color = if (transaction.hasVerifiedBalance) TextSecondary else TextMuted,
        maxLines = 1,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualSmsImportSheet(
  onDismiss: () -> Unit,
  onImport: (String) -> Unit,
) {
  var smsInput by rememberSaveable { mutableStateOf("") }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepNavy,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.ContentPaste,
          contentDescription = null,
          tint = ElectricCyan,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "ورود دستی پیامک بانک پاسارگاد",
          style = MaterialTheme.typography.headlineSmall,
          color = TextPrimary,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "می‌توانید یک یا چند پیامک بانک پاسارگاد را هم‌زمان اینجا جای‌گذاری کنید. پیامک‌های تکراری به صورت خودکار فیلتر می‌شوند.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = smsInput,
        onValueChange = { smsInput = it },
        modifier = Modifier.fillMaxWidth().height(160.dp).testTag("manual_sms_input"),
        placeholder = {
          Text(
            text = "مثال:\nبانک پاسارگاد\nبرداشت از حساب: 201.8100.123456.1\nمبلغ: 1,500,000 ریال\n1405/09/22 14:30\nموجودی: 24,500,000 ریال",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
          )
        },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = GlassSubtleBorder,
            focusedContainerColor = MidnightObsidian,
            unfocusedContainerColor = MidnightObsidian,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
          ),
        shape = RoundedCornerShape(16.dp),
      )

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).height(48.dp).testTag("cancel_manual_import_btn"),
          border = BorderStroke(1.dp, GlassSubtleBorder),
        ) {
          Text("انصراف", color = TextSecondary)
        }
        Button(
          onClick = { onImport(smsInput) },
          enabled = smsInput.isNotBlank(),
          modifier = Modifier.weight(1f).height(48.dp).testTag("confirm_manual_import_btn"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = RoyalBlue,
              contentColor = TextPrimary,
            ),
        ) {
          Text("پردازش و ثبت")
        }
      }
      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
  transaction: WalletTransaction,
  currencyUnit: CurrencyUnit,
  onDismiss: () -> Unit,
  onDelete: (Long) -> Unit,
) {
  var showRawSms by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  val isDeposit = transaction.type == TransactionType.DEPOSIT

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = ElevatedNavy,
      title = { Text("حذف تراکنش", color = TextPrimary) },
      text = {
        Text(
          "آیا از حذف این تراکنش مطمئن هستید؟ این عملیات قابل بازگشت نیست.",
          color = TextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteConfirm = false
            onDelete(transaction.id)
          },
          modifier = Modifier.testTag("confirm_delete_tx_btn"),
        ) {
          Text("حذف", color = CoralWithdrawal)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("انصراف", color = TextSecondary)
        }
      },
    )
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = DeepNavy,
    contentColor = TextPrimary,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
      Text(
        text = transaction.description,
        style = MaterialTheme.typography.headlineSmall,
        color = TextPrimary,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text =
          PersianNumberFormatter.formatAmount(
            amountRials = transaction.amountRials,
            unit = currencyUnit,
            includeUnit = true,
            showSign = true,
            isPositive = isDeposit,
          ),
        style = MaterialTheme.typography.displaySmall,
        color = if (isDeposit) EmeraldDeposit else CoralWithdrawal,
      )

      Spacer(modifier = Modifier.height(16.dp))
      GlassCard {
        DetailRow("نوع تراکنش", transaction.type.persianLabel)
        DetailRow("دسته‌بندی", transaction.category.persianLabel)
        DetailRow("تاریخ و ساعت (جلالی)", "${transaction.jalaliDateText} • ${transaction.jalaliTimeText}")
        DetailRow(
          "موجودی تاییدشده پس از تراکنش",
          if (transaction.hasVerifiedBalance && transaction.balanceAfterRials != null) {
            PersianNumberFormatter.formatAmount(transaction.balanceAfterRials, currencyUnit)
          } else {
            "ثبت نشده در پیامک"
          },
        )
        if (!transaction.accountNumber.isNullOrBlank()) {
          DetailRow(
            "شماره حساب / کارت",
            PersianNumberFormatter.toPersianDigits(transaction.accountNumber),
          )
        }
        DetailRow("منبع ثبت", transaction.source.persianLabel)
      }

      Spacer(modifier = Modifier.height(12.dp))
      TextButton(
        onClick = { showRawSms = !showRawSms },
        modifier = Modifier.testTag("toggle_raw_sms_btn"),
      ) {
        Text(
          text = if (showRawSms) "مخفی کردن متن اصلی پیامک" else "نمایش متن اصلی پیامک",
          color = ElectricCyan,
        )
      }

      AnimatedVisibility(visible = showRawSms) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MidnightObsidian,
          border = BorderStroke(1.dp, GlassSubtleBorder),
          modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        ) {
          Text(
            text = transaction.rawSmsBody,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = { showDeleteConfirm = true },
          border = BorderStroke(1.dp, CoralWithdrawal.copy(alpha = 0.5f)),
          modifier = Modifier.weight(1f).height(48.dp).testTag("delete_tx_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = null,
            tint = CoralWithdrawal,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("حذف تراکنش", color = CoralWithdrawal)
        }

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = ElevatedNavy, contentColor = TextPrimary),
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("بستن")
        }
      }
      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}

@Composable
private fun DetailRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
