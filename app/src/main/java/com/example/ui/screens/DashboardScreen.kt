package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.WalletTransaction
import com.example.ui.WalletUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroBalanceCard
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.AmberSoftBg
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralWithdrawal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDeposit
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.PasargadGold
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.PersianNumberFormatter

@Composable
fun DashboardScreen(
  uiState: WalletUiState,
  onSyncInbox: () -> Unit,
  onRequestSmsPermission: () -> Unit,
  onOpenManualImport: () -> Unit,
  onTogglePrivacy: () -> Unit,
  onToggleCurrency: () -> Unit,
  onViewAllTransactions: () -> Unit,
  onSelectTransaction: (WalletTransaction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val prefs = uiState.preferences
  val balanceState = uiState.balanceState

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).testTag("dashboard_lazy_column"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.AccountBalance,
              contentDescription = null,
              tint = PasargadGold,
              modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "کیف پول پاسارگاد",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
              )
              Text(
                text = "مدیریت محلی و امن تراکنش‌های بانکی",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
          }

          IconButton(
            onClick = {
              if (uiState.permissionStatus.hasReadSms) onSyncInbox() else onRequestSmsPermission()
            },
            modifier = Modifier.size(48.dp).testTag("header_sync_button"),
          ) {
            if (uiState.isSyncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = ElectricCyan,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Sync,
                contentDescription = "همگام‌سازی پیامک‌ها",
                tint = ElectricCyan,
              )
            }
          }
        }
      }

      // Hero Balance Card
      item {
        HeroBalanceCard(
          balanceState = balanceState,
          currencyUnit = prefs.currencyUnit,
          hideBalance = prefs.hideBalance,
          onToggleHideBalance = onTogglePrivacy,
          onToggleCurrencyUnit = onToggleCurrency,
        )
      }

      // Monthly Flow Card
      item {
        GlassCard {
          Text(
            text = "خلاصه ماه جاری",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("مجموع واریزی ماه", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  if (prefs.hideBalance) "••••"
                  else PersianNumberFormatter.formatAmount(balanceState.monthDepositRials, prefs.currencyUnit),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = EmeraldDeposit,
              )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
              Text("مجموع هزینه ماه", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  if (prefs.hideBalance) "••••"
                  else PersianNumberFormatter.formatAmount(balanceState.monthExpenseRials, prefs.currencyUnit),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = CoralWithdrawal,
              )
            }
          }
        }
      }

      // Quick Actions Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              if (uiState.permissionStatus.hasReadSms) onSyncInbox() else onRequestSmsPermission()
            },
            enabled = !uiState.isSyncing,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = TextPrimary),
            modifier = Modifier.weight(1f).height(48.dp).testTag("sync_sms_button"),
          ) {
            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (uiState.permissionStatus.hasReadSms) "همگام‌سازی پیامک" else "فعال‌سازی پیامک",
              maxLines = 1,
            )
          }

          OutlinedButton(
            onClick = onOpenManualImport,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GlassCardBorder),
            modifier = Modifier.weight(1f).height(48.dp).testTag("open_manual_import_button"),
          ) {
            Icon(
              Icons.Filled.ContentPaste,
              contentDescription = null,
              tint = ElectricCyan,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("ورود دستی پیامک", color = ElectricCyan, maxLines = 1)
          }
        }
      }

      // Permission notice if denied/not granted
      item {
        AnimatedVisibility(visible = !uiState.permissionStatus.allGranted) {
          GlassCard(borderColor = AmberWarning.copy(alpha = 0.45f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Sms,
                contentDescription = null,
                tint = AmberWarning,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "دسترسی پیامک برای ثبت خودکار فعال نیست",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "برای خواندن پیامک‌های بانک پاسارگاد مجوز را تایید کنید یا از ورود دستی پیامک استفاده نمایید.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = onRequestSmsPermission,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = AmberSoftBg,
                  contentColor = AmberWarning,
                ),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("grant_sms_permission_card_btn"),
            ) {
              Text("اعطای مجوز پیامک")
            }
          }
        }
      }

      // Recent Transactions Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "تراکنش‌های اخیر",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          if (uiState.transactions.isNotEmpty()) {
            TextButton(
              onClick = onViewAllTransactions,
              modifier = Modifier.testTag("view_all_transactions_btn"),
            ) {
              Text("مشاهده همه", color = ElectricCyan)
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // Recent Transactions or Empty State
      if (uiState.transactions.isEmpty()) {
        item {
          GlassCard(modifier = Modifier.testTag("empty_dashboard_card")) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Filled.Sms,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(40.dp),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "هنوز تراکنشی ثبت نشده است",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "همگام‌سازی پیامک‌های بانک پاسارگاد را اجرا کنید یا پیامک تراکنش را به صورت دستی وارد نمایید.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }
        }
      } else {
        items(
          items = uiState.transactions.take(6),
          key = { it.id },
        ) { tx ->
          TransactionRowCard(
            transaction = tx,
            currencyUnit = prefs.currencyUnit,
            hideBalance = prefs.hideBalance,
            onClick = { onSelectTransaction(tx) },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(72.dp)) }
    }
  }
}
