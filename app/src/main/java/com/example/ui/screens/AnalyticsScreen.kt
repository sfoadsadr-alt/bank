package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BalanceHistoryPoint
import com.example.domain.model.CategoryBreakdown
import com.example.domain.model.DailyFlowSummary
import com.example.ui.WalletUiState
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralWithdrawal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldDeposit
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.PasargadGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.PersianNumberFormatter
import kotlin.math.max

@Composable
fun AnalyticsScreen(
  uiState: WalletUiState,
  modifier: Modifier = Modifier,
) {
  val prefs = uiState.preferences
  val balanceState = uiState.balanceState

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "تحلیل مالی و نمودارها",
          style = MaterialTheme.typography.headlineSmall,
          color = TextPrimary,
        )
      }

      // Summary Totals Card
      item {
        GlassCard(borderColor = GlassCardBorder) {
          Text(
            text = "تراز کلی تراکنش‌های ثبت‌شده",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("کل واریزی‌ها", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  if (prefs.hideBalance) "••••"
                  else PersianNumberFormatter.formatAmount(balanceState.totalDepositsRials, prefs.currencyUnit),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = EmeraldDeposit,
              )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
              Text("کل برداشت‌ها", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  if (prefs.hideBalance) "••••"
                  else PersianNumberFormatter.formatAmount(balanceState.totalWithdrawalsRials, prefs.currencyUnit),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CoralWithdrawal,
              )
            }
          }
        }
      }

      // Balance History Chart
      item {
        GlassCard(modifier = Modifier.testTag("balance_history_chart_card")) {
          Text(
            text = "روند موجودی تاییدشده",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "نمودار بر اساس پیامک‌های دارای مانده حساب رسم می‌شود",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
          Spacer(modifier = Modifier.height(14.dp))

          if (uiState.balanceHistory.size < 2) {
            ChartEmptyPlaceholder("برای رسم روند موجودی حداقل به ۲ تراکنش دارای مانده حساب نیاز است.")
          } else {
            BalanceHistoryLineChart(
              points = uiState.balanceHistory,
              modifier = Modifier.fillMaxWidth().height(170.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = uiState.balanceHistory.first().jalaliLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
              )
              Text(
                text =
                  if (prefs.hideBalance) "••••"
                  else PersianNumberFormatter.formatAmount(
                    uiState.balanceHistory.last().balanceRials,
                    prefs.currencyUnit,
                  ),
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan,
              )
              Text(
                text = uiState.balanceHistory.last().jalaliLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
              )
            }
          }
        }
      }

      // Daily Inflow / Outflow Bar Chart
      item {
        GlassCard(modifier = Modifier.testTag("daily_flow_chart_card")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "واریز و برداشت روزانه",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              LegendDot("واریز", EmeraldDeposit)
              LegendDot("برداشت", CoralWithdrawal)
            }
          }
          Spacer(modifier = Modifier.height(14.dp))

          if (uiState.dailySummaries.isEmpty()) {
            ChartEmptyPlaceholder("هنوز تراکنشی برای نمایش نمودار روزانه وجود ندارد.")
          } else {
            DailyFlowBarChart(
              summaries = uiState.dailySummaries,
              modifier = Modifier.fillMaxWidth().height(160.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              uiState.dailySummaries.forEach { day ->
                Text(
                  text = day.shortLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      // Category Breakdown
      item {
        GlassCard(modifier = Modifier.testTag("category_breakdown_card")) {
          Text(
            text = "تفکیک هزینه‌ها بر اساس دسته‌بندی",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(12.dp))
          if (uiState.expenseCategories.isEmpty()) {
            ChartEmptyPlaceholder("هنوز هزینه (برداشت) ثبت نشده است.")
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              uiState.expenseCategories.forEach { item ->
                CategoryProgressRow(
                  item = item,
                  hideAmounts = prefs.hideBalance,
                  currencyUnit = prefs.currencyUnit,
                )
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(80.dp)) }
    }
  }
}

@Composable
private fun ChartEmptyPlaceholder(message: String) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(imageVector = Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = TextMuted)
    Spacer(modifier = Modifier.height(8.dp))
    Text(text = message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
  }
}

@Composable
private fun LegendDot(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier.width(8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color)
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
  }
}

@Composable
private fun BalanceHistoryLineChart(
  points: List<BalanceHistoryPoint>,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val minBal = points.minOf { it.balanceRials }.toFloat()
    val maxBal = points.maxOf { it.balanceRials }.toFloat()
    val range = max(1f, maxBal - minBal)
    val padY = 16f
    val padX = 12f
    val usableW = (size.width - padX * 2).coerceAtLeast(1f)
    val usableH = (size.height - padY * 2).coerceAtLeast(1f)

    // Subtle horizontal grid lines
    for (i in 0..2) {
      val y = padY + (usableH / 2f) * i
      drawLine(
        color = Color.White.copy(alpha = 0.08f),
        start = Offset(padX, y),
        end = Offset(size.width - padX, y),
        strokeWidth = 1f,
      )
    }

    val coords =
      points.mapIndexed { idx, pt ->
        val xRatio = if (points.size <= 1) 0.5f else idx.toFloat() / (points.size - 1).toFloat()
        val yRatio = (pt.balanceRials.toFloat() - minBal) / range
        val x = padX + xRatio * usableW
        val y = padY + usableH * (1f - yRatio)
        Offset(x, y)
      }

    val linePath = Path().apply {
      coords.forEachIndexed { idx, offset ->
        if (idx == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
      }
    }

    val fillPath = Path().apply {
      addPath(linePath)
      lineTo(coords.last().x, size.height)
      lineTo(coords.first().x, size.height)
      close()
    }

    drawPath(
      path = fillPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(ElectricCyan.copy(alpha = 0.35f), Color.Transparent),
          startY = 0f,
          endY = size.height,
        ),
    )

    drawPath(
      path = linePath,
      color = ElectricCyan,
      style = Stroke(width = 4f, cap = StrokeCap.Round),
    )

    coords.forEach { pt ->
      drawCircle(color = Color(0xFF0A1628), radius = 7f, center = pt)
      drawCircle(color = PasargadGold, radius = 4.5f, center = pt)
    }
  }
}

@Composable
private fun DailyFlowBarChart(
  summaries: List<DailyFlowSummary>,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val maxVal =
      summaries
        .maxOfOrNull { max(it.depositRials, it.withdrawalRials) }
        ?.coerceAtLeast(1L)
        ?.toFloat() ?: 1f

    val groupCount = summaries.size.coerceAtLeast(1)
    val groupWidth = size.width / groupCount
    val barWidth = (groupWidth * 0.28f).coerceIn(8f, 28f)
    val gap = 6f
    val bottomPadding = 6f
    val usableHeight = (size.height - bottomPadding - 8f).coerceAtLeast(1f)

    // Baseline
    drawLine(
      color = Color.White.copy(alpha = 0.12f),
      start = Offset(0f, size.height - bottomPadding),
      end = Offset(size.width, size.height - bottomPadding),
      strokeWidth = 1.5f,
    )

    summaries.forEachIndexed { idx, day ->
      val centerX = idx * groupWidth + groupWidth / 2f

      val depHeight = (day.depositRials.toFloat() / maxVal) * usableHeight
      if (depHeight > 0f) {
        drawRoundRect(
          color = EmeraldDeposit,
          topLeft = Offset(centerX - barWidth - gap / 2f, size.height - bottomPadding - depHeight),
          size = Size(barWidth, depHeight),
          cornerRadius = CornerRadius(6f, 6f),
        )
      }

      val wdHeight = (day.withdrawalRials.toFloat() / maxVal) * usableHeight
      if (wdHeight > 0f) {
        drawRoundRect(
          color = CoralWithdrawal,
          topLeft = Offset(centerX + gap / 2f, size.height - bottomPadding - wdHeight),
          size = Size(barWidth, wdHeight),
          cornerRadius = CornerRadius(6f, 6f),
        )
      }
    }
  }
}

@Composable
private fun CategoryProgressRow(
  item: CategoryBreakdown,
  hideAmounts: Boolean,
  currencyUnit: com.example.util.CurrencyUnit,
) {
  val animatedRatio by animateFloatAsState(
    targetValue = item.ratio,
    animationSpec = spring(),
    label = "categoryRatio",
  )
  val percentText =
    PersianNumberFormatter.formatIntegerPersian((item.ratio * 100f).toInt().coerceIn(0, 100))

  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "${item.category.persianLabel} ($percentText٪)",
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text =
          if (hideAmounts) "••••"
          else PersianNumberFormatter.formatAmount(item.totalRials, currencyUnit),
        style = MaterialTheme.typography.labelLarge,
        color = CoralWithdrawal,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Box(
      modifier =
        Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(ElevatedNavy)
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth(animatedRatio)
            .fillMaxHeight()
            .clip(RoundedCornerShape(4.dp))
            .background(
              Brush.horizontalGradient(listOf(CoralWithdrawal, PasargadGold))
            )
      )
    }
  }
}
