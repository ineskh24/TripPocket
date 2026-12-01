package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.OutlinedButton

internal val expenseCategories = listOf(
    "Transport", "Hébergement", "Repas", "Activités", "Santé", "Autre"
)

@Composable
fun TripBudget(trip: TripEntity, viewModel: TripsViewModel) {
    val strings = LocalResources.current
    val expensesFlow = remember(trip.id, viewModel) {
        viewModel.observeExpenses(trip.id)
    }
    val expenses by expensesFlow.collectAsState(initial = emptyList())
    val saveState by viewModel.expenseSaveState.collectAsState()
    var showDialog by rememberSaveable(trip.id) { mutableStateOf(false) }

    LaunchedEffect(saveState) {
        if (saveState == TripSaveState.SAVED) {
            showDialog = false
            viewModel.resetExpenseSaveState()
        }
    }
    val budgetPager = rememberPagerState(pageCount = { 2 })
    val pagerScope = rememberCoroutineScope()
    var openAllocationRequested by rememberSaveable(trip.id) {
        mutableStateOf(false)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(strings.getString(R.string.tp_budget), style = MaterialTheme.typography.titleLarge)

        TabRow(selectedTabIndex = budgetPager.currentPage) {
            Tab(
                selected = budgetPager.currentPage == 0,
                onClick = { pagerScope.launch { budgetPager.animateScrollToPage(0) } },
                text = { Text(stringResource(R.string.tp_budget_tab_spending)) }
            )

            Tab(
                selected = budgetPager.currentPage == 1,
                onClick = { pagerScope.launch { budgetPager.animateScrollToPage(1) } },
                text = { Text(stringResource(R.string.tp_budget_tab_allocation)) }
            )
        }

        HorizontalPager(
            state = budgetPager,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.Top
        ) { page ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    0 -> TripBudgetEditor(trip = trip, viewModel = viewModel) { openEditor ->
                        BudgetSummary(
                            budgetCents = trip.budgetCents,
                            expenses = expenses,
                            onEditBudget = openEditor
                        )
                    }

                    1 -> TripBudgetAllocation(
                        trip = trip,
                        expenses = expenses,
                        viewModel = viewModel,
                        openRequested = openAllocationRequested,
                        onOpenRequestHandled = { openAllocationRequested = false }
                    )
                }
            }
        }
        if (expenses.isEmpty()) {
            Text(strings.getString(R.string.tp_expense_empty))
        } else {
            Text(
                text = strings.getString(R.string.tp_expense_recent),
                style = MaterialTheme.typography.titleMedium
            )

            expenses.forEach { expense ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(expense.label, style = MaterialTheme.typography.titleMedium)
                        val amount = formatTripEuros(BigDecimal.valueOf(expense.amountCents, 2), strings.configuration.locales[0])
                        Text("${strings.expenseCategoryLabel(expense.category)} · $amount")
                    }
                }
            }
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = saveState != TripSaveState.SAVING,
                onClick = {
                    viewModel.resetExpenseSaveState()
                    showDialog = true
                }
            ) {
                Text("+ ${stringResource(R.string.tp_expense_add)}")
            }

            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    pagerScope.launch {
                        budgetPager.scrollToPage(1)
                        openAllocationRequested = true
                    }
                }
            ) {
                Text(stringResource(R.string.tp_allocation_edit))
            }
        }
    }

    if (showDialog) {
        AddExpenseDialog(
            tripId = trip.id,
            saveState = saveState,
            onDismiss = {
                showDialog = false
                viewModel.resetExpenseSaveState()
            },
            onAdd = viewModel::addExpense
        )
    }
}

@Composable
private fun AddExpenseDialog(
    tripId: Long,
    saveState: TripSaveState,
    onDismiss: () -> Unit,
    onAdd: (TripExpenseEntity) -> Unit
) {
    val strings = LocalResources.current
    var label by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Repas") }
    var invalidAmount by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val canEdit = saveState == TripSaveState.IDLE || saveState == TripSaveState.ERROR

    AlertDialog(
        onDismissRequest = { if (canEdit) onDismiss() },
        title = { Text(strings.getString(R.string.tp_expense_new)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(strings.getString(R.string.tp_expense_name)) },
                    enabled = canEdit,
                    singleLine = true
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        invalidAmount = false
                    },
                    label = { Text(strings.getString(R.string.tp_expense_amount)) },
                    enabled = canEdit,
                    isError = invalidAmount,
                    singleLine = true
                )
                Box {
                    TextButton(
                        enabled = canEdit,
                        onClick = { menuOpen = true }
                    ) {
                        Text(strings.getString(R.string.tp_expense_category, strings.expenseCategoryLabel(category)))
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        expenseCategories.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(strings.expenseCategoryLabel(option)) },
                                onClick = {
                                    category = option
                                    menuOpen = false
                                }
                            )
                        }
                    }
                }

                val message = when {
                    invalidAmount -> strings.getString(R.string.tp_expense_amount_invalid)
                    saveState == TripSaveState.ERROR ->
                        strings.getString(R.string.tp_expense_save_error)
                    else -> null
                }

                if (message != null) {
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canEdit && label.isNotBlank(),
                onClick = {
                    val cents = parseBudgetCents(amount)
                    if (cents == null || cents <= 0) {
                        invalidAmount = true
                    } else {
                        onAdd(
                            TripExpenseEntity(
                                tripId = tripId,
                                label = label.trim(),
                                category = category,
                                amountCents = cents
                            )
                        )
                    }
                }
            ) {
                Text(if (saveState == TripSaveState.SAVING) strings.getString(R.string.tp_profile_saving) else strings.getString(R.string.tp_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = canEdit) {
                Text(strings.getString(R.string.tp_cancel))
            }
        }
    )
}

