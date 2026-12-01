package com.trippocket.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import java.math.BigDecimal

@Composable
internal fun TripBudgetEditor(
    trip: TripEntity,
    viewModel: TripsViewModel,
    content: @Composable (openEditor: () -> Unit) -> Unit
) {
    val saveState by viewModel.budgetSaveState.collectAsState()
    var open by rememberSaveable(trip.id) { mutableStateOf(false) }
    var amount by rememberSaveable(trip.id) { mutableStateOf("") }
    var invalidAmount by rememberSaveable(trip.id) { mutableStateOf(false) }

    val saving = saveState == TripSaveState.SAVING

    LaunchedEffect(saveState) {
        if (saveState == TripSaveState.SAVED) {
            open = false
            viewModel.resetBudgetSaveState()
        }
    }
    content {
        if (!saving) {
            amount = BigDecimal.valueOf(trip.budgetCents, 2).toPlainString()
            invalidAmount = false
            viewModel.resetBudgetSaveState()
            open = true
        }
    }

    if (open) {
        val dismiss: () -> Unit = {
            if (!saving) {
                open = false
                viewModel.resetBudgetSaveState()
            }
        }

        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.tp_edit_budget)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = {
                            amount = it
                            invalidAmount = false
                            viewModel.resetBudgetSaveState()
                        },
                        label = { Text(stringResource(R.string.tp_edit_budget_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        enabled = !saving,
                        isError = invalidAmount,
                        singleLine = true
                    )

                    if (invalidAmount || saveState == TripSaveState.ERROR) {
                        val messageId = if (invalidAmount) {
                            R.string.tp_trip_budget_invalid
                        } else {
                            R.string.tp_edit_budget_error
                        }

                        Text(
                            text = stringResource(messageId),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        val cents = parseBudgetCents(amount)
                        if (cents == null) {
                            invalidAmount = true
                        } else {
                            viewModel.updateBudget(trip.id, cents)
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
                TextButton(onClick = dismiss, enabled = !saving) {
                    Text(stringResource(R.string.tp_cancel))
                }
            }
        )
    }
}