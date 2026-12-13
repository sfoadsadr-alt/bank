package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.WalletTransaction
import com.example.ui.TransactionFilter
import com.example.ui.WalletUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GlassSubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.PersianNumberFormatter

@Composable
fun TransactionsScreen(
  uiState: WalletUiState,
  onSearchQueryChange: (String) -> Unit,
  onFilterChange: (TransactionFilter) -> Unit,
  onSelectTransaction: (WalletTransaction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val prefs = uiState.preferences
  val grouped = uiState.filteredTransactions.groupBy { it.jalaliDateText }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).padding(horizontal = 16.dp),
    ) {
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "تاریخچه تراکنش‌ها",
          style = MaterialTheme.typography.headlineSmall,
          color = TextPrimary,
        )
        Text(
          text = "${PersianNumberFormatter.formatIntegerPersian(uiState.filteredTransactions.size)} مورد",
          style = MaterialTheme.typography.labelMedium,
          color = ElectricCyan,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchQueryChange,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("transactions_search_input"),
        placeholder = { Text("جستجو در مبلغ، حساب، شرح یا تاریخ...", color = TextMuted) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Filled.Close, contentDescription = "پاک کردن جستجو", tint = TextSecondary)
            }
          }
        },
        shape = RoundedCornerShape(14.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = GlassSubtleBorder,
            focusedContainerColor = DeepNavy,
            unfocusedContainerColor = DeepNavy,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
          ),
      )

      Spacer(modifier = Modifier.height(10.dp))

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(TransactionFilter.entries) { filter ->
          val selected = uiState.activeFilter == filter
          FilterChip(
            selected = selected,
            onClick = { onFilterChange(filter) },
            label = { Text(filter.label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = ElevatedNavy,
                selectedLabelColor = ElectricCyan,
                containerColor = DeepNavy,
                labelColor = TextSecondary,
              ),
            border =
              FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = GlassSubtleBorder,
                selectedBorderColor = GlassCardBorder,
              ),
            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      if (uiState.filteredTransactions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          GlassCard(modifier = Modifier.fillMaxWidth().testTag("transactions_empty_state")) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Filled.SearchOff,
                contentDescription = null,
                tint = TextMuted,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "تراکنشی مطابق با فیلتر فعلی پیدا نشد",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary,
              )
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 84.dp, top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          grouped.forEach { (jalaliDate, dayList) ->
            item(key = "header_$jalaliDate") {
              Text(
                text = jalaliDate,
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan,
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
              )
            }
            items(items = dayList, key = { it.id }) { tx ->
              TransactionRowCard(
                transaction = tx,
                currencyUnit = prefs.currencyUnit,
                hideBalance = prefs.hideBalance,
                onClick = { onSelectTransaction(tx) },
              )
            }
          }
        }
      }
    }
  }
}
