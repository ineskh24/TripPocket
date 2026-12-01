package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import androidx.compose.material3.IconButton
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
internal val budgetCategoryColors = mapOf(
    "Transport" to Color(0xFF3478ED),
    "Hébergement" to Color(0xFF7357D9),
    "Repas" to Color(0xFFE88737),
    "Activités" to Color(0xFF239D77),
    "Santé" to Color(0xFFC74B83),
    "Autre" to Color(0xFF62748A)
)

@Composable
internal fun BudgetSummary(
    budgetCents: Long,
    expenses: List<TripExpenseEntity>,
    onEditBudget: () -> Unit
) {
    val strings = LocalResources.current
    val budget = BigDecimal.valueOf(budgetCents, 2)
    val totalsByCategory = expenses.groupBy { it.category }.mapValues { (_, entries) ->
        entries.sumOf { BigDecimal.valueOf(it.amountCents, 2) }
    }
    val spent = totalsByCategory.values.fold(BigDecimal.ZERO) { total, amount ->
        total.add(amount)
    }
    val remaining = budget.subtract(spent)
    val progress = if (budgetCents > 0) {
        (spent.toDouble() / budget.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val balanceColor = if (remaining.signum() < 0) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(strings.getString(R.string.tp_budget_total), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.getString(R.string.tp_budget_total),
                    style = MaterialTheme.typography.labelLarge
                )

                val editLabel = strings.getString(R.string.tp_edit_budget)

                IconButton(
                    onClick = onEditBudget,
                    modifier = Modifier.semantics {
                        contentDescription = editLabel
                    }
                ) {
                    Text(
                        text = "✎",
                        modifier = Modifier.clearAndSetSemantics { },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (budgetCents > 0) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = if (remaining.signum() < 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Text(
                text = strings.getString(R.string.tp_budget_spent, formatTripEuros(spent, strings.configuration.locales[0])),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = if (remaining.signum() < 0) {
                    strings.getString(R.string.tp_budget_over, formatTripEuros(remaining.abs(), strings.configuration.locales[0]))
                } else {
                    strings.getString(R.string.tp_budget_remaining, formatTripEuros(remaining, strings.configuration.locales[0]))
                },
                color = balanceColor,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (spent.signum() > 0) {
        val fallbackColor = MaterialTheme.colorScheme.primary
        val categories = totalsByCategory.entries.sortedByDescending { it.value }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = strings.getString(R.string.tp_budget_categories),
                    style = MaterialTheme.typography.titleMedium
                )

                Box(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(148.dp)) {
                        val strokeWidth = 16.dp.toPx()
                        val inset = strokeWidth / 2
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        var startAngle = -90f

                        categories.forEach { (category, amount) ->
                            val sweepAngle =
                                (amount.toDouble() / spent.toDouble() * 360).toFloat()

                            drawArc(
                                color = budgetCategoryColors[category] ?: fallbackColor,
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth)
                            )
                            startAngle += sweepAngle
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatTripEuros(spent, strings.configuration.locales[0]),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = strings.getString(R.string.tp_budget_spent_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                categories.forEach { (category, amount) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(
                                    budgetCategoryColors[category] ?: fallbackColor,
                                    CircleShape
                                )
                        )
                        Text(strings.expenseCategoryLabel(category), modifier = Modifier.weight(1f))
                        Text(
                            text = formatTripEuros(amount, strings.configuration.locales[0]),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

