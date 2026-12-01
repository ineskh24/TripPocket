package com.trippocket.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
internal fun TripBudgetAllocation(
    trip: TripEntity,
    expenses: List<TripExpenseEntity>,
    viewModel: TripsViewModel,
    openRequested: Boolean,
    onOpenRequestHandled: () -> Unit
) {
    val resources = LocalResources.current
    val locale = resources.configuration.locales[0]
    val allocationsFlow = remember(trip.id, viewModel) {
        viewModel.observeBudgetAllocations(trip.id)
    }
    val allocations by allocationsFlow.collectAsState(initial = null)
    val saveState by viewModel.allocationSaveState.collectAsState()
    var open by rememberSaveable(trip.id) { mutableStateOf(false) }

    fun euros(cents: BigDecimal): String =
        formatTripEuros(cents.movePointLeft(2), locale)

    LaunchedEffect(saveState) {
        if (saveState == TripSaveState.SAVED) {
            open = false
            viewModel.resetAllocationSaveState()
        }
    }

    val loadedAllocations = allocations ?: return
    LaunchedEffect(openRequested) {
        if (openRequested) {
            if (saveState != TripSaveState.SAVING) {
                viewModel.resetAllocationSaveState()
                open = true
            }
            onOpenRequestHandled()
        }
    }
    val plannedByCategory = loadedAllocations.associate { it.category to it.plannedCents }
    val spentByCategory = expenses.groupBy { it.category }.mapValues { (_, entries) ->
        entries.sumOf { BigDecimal.valueOf(it.amountCents) }
    }
    val totalBudget = BigDecimal.valueOf(trip.budgetCents)
    val totalPlanned = loadedAllocations.sumOf { BigDecimal.valueOf(it.plannedCents) }
    val unallocated = totalBudget.subtract(totalPlanned)
    val overBudget = unallocated.signum() < 0

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

        Text(
            text = stringResource(
                if (overBudget) R.string.tp_allocation_over else R.string.tp_allocation_available,
                euros(unallocated.abs())
            ),
            color = if (overBudget) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface
        )
        if (totalPlanned.signum() > 0) {
            AllocationRing(
                plannedByCategory = plannedByCategory,
                totalPlanned = totalPlanned,
                totalLabel = euros(totalPlanned),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
        expenseCategories.forEach { category ->
            val planned = BigDecimal.valueOf(plannedByCategory[category] ?: 0L)
            val spent = spentByCategory[category] ?: BigDecimal.ZERO
            val remaining = planned.subtract(spent)

            if (planned.signum() != 0 || spent.signum() != 0) {
                Text(
                    text = resources.expenseCategoryLabel(category),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = stringResource(
                        R.string.tp_allocation_row,
                        euros(planned),
                        euros(spent),
                        euros(remaining)
                    ),
                    color = if (remaining.signum() < 0) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (open) {
        BudgetAllocationDialog(
            trip = trip,
            plannedByCategory = plannedByCategory,
            saveState = saveState,
            onDismiss = {
                open = false
                viewModel.resetAllocationSaveState()
            },
            onSave = viewModel::saveBudgetAllocations
        )
    }
}


@Composable
private fun BudgetAllocationDialog(
    trip: TripEntity,
    plannedByCategory: Map<String, Long>,
    saveState: TripSaveState,
    onDismiss: () -> Unit,
    onSave: (List<TripBudgetAllocationEntity>) -> Unit
) {
    val resources = LocalResources.current
    var amounts by rememberSaveable(trip.id) {
        mutableStateOf(
            ArrayList(expenseCategories.map { category ->
                plannedByCategory[category]
                    ?.takeIf { it > 0 }
                    ?.let { BigDecimal.valueOf(it, 2).toPlainString() }
                    .orEmpty()
            })
        )
    }
    var inputError by rememberSaveable(trip.id) { mutableStateOf<Int?>(null) }
    val saving = saveState == TripSaveState.SAVING
    val error = inputError ?: if (saveState == TripSaveState.ERROR) {
        R.string.tp_allocation_save_error
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.tp_allocation_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                expenseCategories.forEachIndexed { index, category ->
                    OutlinedTextField(
                        value = amounts[index],
                        onValueChange = { value ->
                            amounts = ArrayList(amounts).apply { this[index] = value }
                            inputError = null
                        },
                        label = { Text(resources.expenseCategoryLabel(category)) },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        enabled = !saving,
                        singleLine = true
                    )
                }

                error?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    val parsed = amounts.map {
                        if (it.isBlank()) 0L else parseBudgetCents(it)
                    }

                    if (parsed.any { it == null }) {
                        inputError = R.string.tp_allocation_invalid
                    } else {
                        val cents = parsed.filterNotNull()
                        val total = cents.sumOf { BigDecimal.valueOf(it) }

                        if (total > BigDecimal.valueOf(trip.budgetCents)) {
                            inputError = R.string.tp_allocation_limit
                        } else {
                            inputError = null
                            onSave(expenseCategories.mapIndexed { index, category ->
                                TripBudgetAllocationEntity(
                                    tripId = trip.id,
                                    category = category,
                                    plannedCents = cents[index]
                                )
                            })
                        }
                    }
                }
            ) {
                Text(
                    stringResource(
                        if (saving) R.string.tp_profile_saving else R.string.tp_save
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(R.string.tp_cancel))
            }
        }
    )
}
@Composable
private fun AllocationRing(
    plannedByCategory: Map<String, Long>,
    totalPlanned: BigDecimal,
    totalLabel: String,
    modifier: Modifier = Modifier
) {
    val fallbackColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.size(148.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            var startAngle = -90f

            expenseCategories.forEach { category ->
                val cents = plannedByCategory[category] ?: 0L

                if (cents > 0L) {
                    val sweep = (cents.toDouble() / totalPlanned.toDouble() * 360.0)
                        .toFloat()

                    drawArc(
                        color = budgetCategoryColors[category] ?: fallbackColor,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke)
                    )
                    startAngle += sweep
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(totalLabel, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.tp_budget_allocated),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}