package com.trippocket.app

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.util.UUID
import com.google.android.gms.tasks.Task

@Composable
internal fun TripInviteButton(trip: TripEntity) {
    val context = LocalContext.current
    val ownerUid = FirebaseAuth.getInstance().currentUser?.uid ?: return

    var open by rememberSaveable(ownerUid, trip.id) { mutableStateOf(false) }
    var friendId by rememberSaveable(ownerUid, trip.id) { mutableStateOf("") }
    var message by rememberSaveable(ownerUid, trip.id) { mutableStateOf<Int?>(null) }
    var sending by remember(ownerUid, trip.id) { mutableStateOf(false) }

    OutlinedButton(
        enabled = !sending,
        onClick = {
            friendId = ""
            message = null
            open = true
        }
    ) {
        Text(stringResource(R.string.tp_invite_friend))
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { if (!sending) open = false },
            title = { Text(stringResource(R.string.tp_invite_friend)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = friendId,
                        onValueChange = {
                            friendId = it
                            message = null
                        },
                        label = { Text(stringResource(R.string.tp_invite_friend_id)) },
                        singleLine = true,
                        enabled = !sending
                    )
                    message?.let { messageId ->
                        Text(
                            text = stringResource(messageId),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !sending && friendId.isNotBlank(),
                    onClick = {
                        val recipientUid = friendId.trim()

                        if (!recipientUid.matches(Regex("[A-Za-z0-9_-]{1,128}")) ||
                            recipientUid == ownerUid
                        ) {
                            message = R.string.tp_invite_invalid
                        } else {
                            sending = true
                            message = null

                            sendTripInvitation(
                                context = context,
                                trip = trip,
                                ownerUid = ownerUid,
                                recipientUid = recipientUid
                            ) { success ->
                                sending = false
                                if (success) {
                                    open = false
                                    message = R.string.tp_invite_sent
                                } else {
                                    message = R.string.tp_invite_error
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        stringResource(
                            if (sending) R.string.tp_invite_sending
                            else R.string.tp_invite_send
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(enabled = !sending, onClick = { open = false }) {
                    Text(stringResource(R.string.tp_cancel))
                }
            }
        )
    } else if (message == R.string.tp_invite_sent) {
        Text(
            text = stringResource(R.string.tp_invite_sent),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private fun sendTripInvitation(
    context: Context,
    trip: TripEntity,
    ownerUid: String,
    recipientUid: String,
    onComplete: (Boolean) -> Unit
) {
    val preferences = context.getSharedPreferences("trippocket_shared_trips", Context.MODE_PRIVATE)
    val key = "$ownerUid:${trip.id}"
    val tripId = preferences.getString(key, null) ?: UUID.randomUUID().toString().also {
        preferences.edit().putString(key, it).apply()
    }

    val firestore = FirebaseFirestore.getInstance()
    val title = trip.destination.take(200)
    val sharedTrip = firestore.collection("sharedTrips").document(tripId)

    sharedTrip.set(
        mapOf(
            "ownerUid" to ownerUid,
            "title" to title,
            "departureDate" to trip.departureDate,
            "returnDate" to trip.returnDate
        ),
        SetOptions.merge()
    ).continueWithTask { tripTask ->
        tripTask.getResult()

        firestore.collection("users")
            .document(recipientUid)
            .collection("tripInvitations")
            .document(tripId)
            .set(
                mapOf(
                    "tripId" to tripId,
                    "invitedBy" to ownerUid,
                    "title" to title
                )
            )
    }.addOnCompleteListener { task ->
        onComplete(task.isSuccessful)
    }
}
internal fun publishTripProgram(
    context: Context,
    trip: TripEntity,
    activities: List<TripActivityEntity>,
    ownerUid: String
): Task<Boolean> {
    val preferences = context.getSharedPreferences(
        "trippocket_shared_trips",
        Context.MODE_PRIVATE
    )
    val key = "$ownerUid:${trip.id}"
    val tripId = requireNotNull(preferences.getString(key, null))

    val firestore = FirebaseFirestore.getInstance()
    val sharedTrip = firestore.collection("sharedTrips").document(tripId)

    return firestore.runTransaction { transaction ->
        val snapshot = transaction.get(sharedTrip)

        if (snapshot.getBoolean("programPublished") == true) {
            false
        } else {
            activities.forEach { activity ->
                val document = sharedTrip.collection("activities")
                    .document("local-${activity.id}")

                transaction.set(
                    document,
                    mapOf(
                        "title" to activity.title,
                        "date" to activity.date,
                        "time" to activity.time,
                        "place" to activity.place,
                        "latitude" to activity.latitude,
                        "longitude" to activity.longitude
                    )
                )
            }

            transaction.update(sharedTrip, "programPublished", true)
            true
        }
    }
}