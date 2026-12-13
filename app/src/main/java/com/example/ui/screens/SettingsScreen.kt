package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.WalletUiState
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralWithdrawal
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldDeposit
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GlassSubtleBorder
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.CurrencyUnit
import com.example.util.JalaliCalendar
import com.example.util.PersianNumberFormatter

@Composable
fun SettingsScreen(
  uiState: WalletUiState,
  onRequestSmsPermission: () -> Unit,
  onOpenAppSettings: () -> Unit,
  onSyncInbox: () -> Unit,
  onOpenManualImport: () -> Unit,
  onCurrencyChange: (CurrencyUnit) -> Unit,
  onAutoSyncChange: (Boolean) -> Unit,
  onHideBalanceChange: (Boolean) -> Unit,
  onWidgetExpenseChange: (Boolean) -> Unit,
  onClearAllData: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val prefs = uiState.preferences
  var showClearConfirm by remember { mutableStateOf(false) }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      containerColor = ElevatedNavy,
      title = { Text("پاک‌سازی داده‌های محلی", color = TextPrimary) },
      text = {
        Text(
          "تمام تراکنش‌ها و تاریخچه همگام‌سازی ذخیره شده روی این دستگاه حذف خواهند شد. پیامک‌های اصلی گوشی دست‌نخورده باقی می‌مانند.",
          color = TextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showClearConfirm = false
            onClearAllData()
          },
          modifier = Modifier.testTag("confirm_clear_data_btn"),
        ) {
          Text("تایید و حذف", color = CoralWithdrawal)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("انصراف", color = TextSecondary)
        }
      },
    )
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).testTag("settings_lazy_column"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "تنظیمات و همگام‌سازی",
          style = MaterialTheme.typography.headlineSmall,
          color = TextPrimary,
        )
      }

      // SMS Permissions Status
      item {
        GlassCard(borderColor = GlassCardBorder) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (uiState.permissionStatus.allGranted) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = if (uiState.permissionStatus.allGranted) EmeraldDeposit else AmberWarning,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "وضعیت دسترسی پیامک",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text =
              if (uiState.permissionStatus.allGranted) {
                "دسترسی خواندن و دریافت آنی پیامک‌های بانک پاسارگاد فعال است."
              } else {
                "برای همگام‌سازی خودکار صندوق پیامک، دسترسی READ_SMS و RECEIVE_SMS مورد نیاز است. در صورت عدم دسترسی، ورود دستی پیامک همچنان فعال است."
              },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          if (!uiState.permissionStatus.allGranted) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onRequestSmsPermission,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = TextPrimary),
                modifier = Modifier.weight(1f).height(48.dp).testTag("settings_grant_sms_btn"),
              ) {
                Text("درخواست مجوز")
              }
              OutlinedButton(
                onClick = onOpenAppSettings,
                border = BorderStroke(1.dp, GlassSubtleBorder),
                modifier = Modifier.weight(1f).height(48.dp).testTag("settings_open_system_btn"),
              ) {
                Icon(Icons.Filled.Settings, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تنظیمات سیستم", color = TextSecondary)
              }
            }
          }
        }
      }

      // Sync & Manual Import Card
      item {
        GlassCard {
          Text(
            text = "همگام‌سازی و ورود پیامک",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          val lastSyncText =
            if (prefs.lastSyncTimestampMillis > 0L) {
              val jDate = JalaliCalendar.fromTimestamp(prefs.lastSyncTimestampMillis).formatShort()
              val jTime = JalaliCalendar.formatTime(prefs.lastSyncTimestampMillis)
              "آخرین همگام‌سازی صندوق: $jDate ساعت $jTime"
            } else {
              "هنوز همگام‌سازی صندوق پیامک انجام نشده است"
            }
          Text(text = lastSyncText, style = MaterialTheme.typography.labelSmall, color = TextSecondary)

          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                if (uiState.permissionStatus.hasReadSms) onSyncInbox() else onRequestSmsPermission()
              },
              enabled = !uiState.isSyncing,
              colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = TextPrimary),
              modifier = Modifier.weight(1f).height(48.dp).testTag("settings_sync_inbox_btn"),
            ) {
              Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("همگام‌سازی صندوق")
            }

            OutlinedButton(
              onClick = onOpenManualImport,
              border = BorderStroke(1.dp, GlassCardBorder),
              modifier = Modifier.weight(1f).height(48.dp).testTag("settings_manual_import_btn"),
            ) {
              Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("ورود دستی", color = ElectricCyan)
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          HorizontalDivider(color = GlassSubtleBorder)
          Spacer(modifier = Modifier.height(8.dp))

          SettingsToggleRow(
            title = "ثبت خودکار پیامک‌های دریافتی",
            subtitle = "پردازش آنی پیامک جدید بانک پاسارگاد در پس‌زمینه",
            checked = prefs.autoSyncEnabled,
            onCheckedChange = onAutoSyncChange,
            testTag = "switch_auto_sync",
          )
        }
      }

      // Display & Widget Preferences
      item {
        GlassCard {
          Text(
            text = "تنظیمات نمایش و ویجت",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text("واحد نمایش مبالغ", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
              selected = prefs.currencyUnit == CurrencyUnit.RIAL,
              onClick = { onCurrencyChange(CurrencyUnit.RIAL) },
              label = { Text("ریال") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElevatedNavy,
                  selectedLabelColor = ElectricCyan,
                  containerColor = DeepNavy,
                  labelColor = TextSecondary,
                ),
              modifier = Modifier.testTag("unit_rial_chip"),
            )
            FilterChip(
              selected = prefs.currencyUnit == CurrencyUnit.TOMAN,
              onClick = { onCurrencyChange(CurrencyUnit.TOMAN) },
              label = { Text("تومان") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElevatedNavy,
                  selectedLabelColor = ElectricCyan,
                  containerColor = DeepNavy,
                  labelColor = TextSecondary,
                ),
              modifier = Modifier.testTag("unit_toman_chip"),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))
          HorizontalDivider(color = GlassSubtleBorder)
          Spacer(modifier = Modifier.height(8.dp))

          SettingsToggleRow(
            title = "مخفی کردن مبالغ در برنامه",
            subtitle = "نمایش نقطه‌ای مبالغ برای حفظ حریم خصوصی",
            checked = prefs.hideBalance,
            onCheckedChange = onHideBalanceChange,
            testTag = "switch_hide_balance",
          )

          Spacer(modifier = Modifier.height(6.dp))

          SettingsToggleRow(
            title = "نمایش هزینه امروز در ویجت",
            subtitle = "نمایش جمع برداشت‌های روز جاری در ویجت صفحه اصلی",
            checked = prefs.widgetShowTodayExpense,
            onCheckedChange = onWidgetExpenseChange,
            testTag = "switch_widget_expense",
          )
        }
      }

      // Security & Privacy Guarantee
      item {
        GlassCard(borderColor = EmeraldDeposit.copy(alpha = 0.35f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = EmeraldDeposit)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "امنیت و حریم خصوصی محلی",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "• تمام اطلاعات مالی منحصراً در پایگاه‌داده محلی گوشی ذخیره می‌شود.\n• برنامه هیچ مجوز اینترنتی ندارد و هیچ داده‌ای به سرور ارسال نمی‌شود.\n• هرگز رمز کارت، رمز دوم یا اطلاعات اینترنت‌بانک درخواست نمی‌شود.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
      }

      // Sync History Logs
      if (uiState.syncLogs.isNotEmpty()) {
        item {
          GlassCard {
            Text(
              text = "گزارش همگام‌سازی‌های اخیر",
              style = MaterialTheme.typography.titleSmall,
              color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            uiState.syncLogs.take(5).forEach { log ->
              val date = JalaliCalendar.fromTimestamp(log.syncedAtMillis).formatShort()
              val time = JalaliCalendar.formatTime(log.syncedAtMillis)
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "$date • $time",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
                Text(
                  text =
                    "جدید: ${PersianNumberFormatter.formatIntegerPersian(log.importedCount)} | تکراری: ${
                      PersianNumberFormatter.formatIntegerPersian(log.duplicateCount)
                    }",
                  style = MaterialTheme.typography.labelSmall,
                  color = ElectricCyan,
                )
              }
            }
          }
        }
      }

      // Clear Data Danger Zone
      item {
        OutlinedButton(
          onClick = { showClearConfirm = true },
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CoralWithdrawal.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_all_data_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteForever,
            contentDescription = null,
            tint = CoralWithdrawal,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("پاک‌سازی کامل داده‌های محلی", color = CoralWithdrawal)
        }
      }

      item { Spacer(modifier = Modifier.height(80.dp)) }
    }
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      Spacer(modifier = Modifier.height(2.dp))
      Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = TextPrimary,
          checkedTrackColor = RoyalBlue,
          uncheckedThumbColor = TextSecondary,
          uncheckedTrackColor = ElevatedNavy,
        ),
      modifier = Modifier.testTag(testTag),
    )
  }
}
