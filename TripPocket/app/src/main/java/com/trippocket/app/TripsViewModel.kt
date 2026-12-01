package com.trippocket.app

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TripSaveState {
    IDLE, SAVING, SAVED, ERROR
}

class TripsViewModel(
    application: Application,
    private val accountId: String
) : AndroidViewModel(application) {
    private val database = TripDatabase.getInstance(application, accountId)

    private val repository = TripRepository(
        database.tripDao(),
        database.tripActivityDao(),
        database.tripExpenseDao(),
        database.tripPlaceDao(),
        database.cityDao(),
        database.tripBudgetAllocationDao()
    )

    val trips = repository.trips.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _saveState = MutableStateFlow(TripSaveState.IDLE)
    val saveState = _saveState.asStateFlow()

    private val _activitySaveState = MutableStateFlow(TripSaveState.IDLE)
    val activitySaveState = _activitySaveState.asStateFlow()

    private val _expenseSaveState = MutableStateFlow(TripSaveState.IDLE)
    val expenseSaveState = _expenseSaveState.asStateFlow()

    private val _placeSaveState = MutableStateFlow(TripSaveState.IDLE)
    val placeSaveState = _placeSaveState.asStateFlow()

    fun observeActivities(tripId: Long) = repository.observeActivities(tripId)

    fun observeExpenses(tripId: Long) = repository.observeExpenses(tripId)

    fun observePlaces(tripId: Long) = repository.observePlaces(tripId)

    suspend fun listDestinations(): List<DestinationSuggestion> {
        return repository.listDestinations()
    }

    fun addTrip(trip: TripEntity) {
        save(_saveState) {
            repository.addTrip(trip)
        }
    }

    fun addActivity(activity: TripActivityEntity) {
        save(_activitySaveState) {
            if (activity.id == 0L) {
                repository.addActivity(activity)
            } else {
                repository.updateActivity(activity)

                val reminderName = activityReminderWorkName(accountId, activity.id)
                WorkManager.getInstance(getApplication<Application>())
                    .cancelUniqueWork(reminderName)
            }
        }
    }

    fun addExpense(expense: TripExpenseEntity) {
        save(_expenseSaveState) {
            repository.addExpense(expense)
        }
    }

    fun addPlace(place: TripPlaceEntity) {
        save(_placeSaveState) {
            repository.addPlace(place)
        }
    }

    fun resetSaveState() = reset(_saveState)

    fun resetActivitySaveState() = reset(_activitySaveState)

    fun resetExpenseSaveState() = reset(_expenseSaveState)

    fun resetPlaceSaveState() = reset(_placeSaveState)

    private val _budgetSaveState = MutableStateFlow(TripSaveState.IDLE)
    val budgetSaveState = _budgetSaveState.asStateFlow()

    fun updateBudget(tripId: Long, budgetCents: Long) {
        save(_budgetSaveState) {
            repository.updateBudget(tripId, budgetCents)
        }
    }

    fun resetBudgetSaveState() = reset(_budgetSaveState)
    private val _allocationSaveState = MutableStateFlow(TripSaveState.IDLE)
    val allocationSaveState = _allocationSaveState.asStateFlow()

    fun observeBudgetAllocations(tripId: Long) =
        repository.observeBudgetAllocations(tripId)

    fun saveBudgetAllocations(allocations: List<TripBudgetAllocationEntity>) {
        save(_allocationSaveState) {
            repository.saveBudgetAllocations(allocations)
        }
    }

    fun resetAllocationSaveState() = reset(_allocationSaveState)
    private fun save(
        state: MutableStateFlow<TripSaveState>,
        operation: suspend () -> Unit
    ) {
        if (state.value == TripSaveState.SAVING) return

        state.value = TripSaveState.SAVING
        viewModelScope.launch {
            try {
                operation()
                state.value = TripSaveState.SAVED
            } catch (_: SQLiteException) {
                state.value = TripSaveState.ERROR
            }
        }
    }

    private fun reset(state: MutableStateFlow<TripSaveState>) {
        if (state.value != TripSaveState.SAVING) {
            state.value = TripSaveState.IDLE
        }
    }
}