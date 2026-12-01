package com.trippocket.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges

private data class ReceivedTripInvitation(
    val tripId: String,
    val title: String,
    val accepted: Boolean
)

@Composable
internal fun TripInvitations(
    userUid: String,
    homeOnly: Boolean = false
) {
    val firestore = remember { FirebaseFirestore.getInstance() }
    val inbox = remember(firestore, userUid) {
        firestore.collection("users")
            .document(userUid)
            .collection("tripInvitations")
    }

    var invitations by remember(userUid) {
        mutableStateOf<List<ReceivedTripInvitation>?>(null)
    }
    var loadingError by remember(userUid) { mutableStateOf(false) }
    var acceptingTripId by remember(userUid) { mutableStateOf<String?>(null) }
    var acceptanceError by remember(userUid) { mutableStateOf(false) }

    DisposableEffect(inbox) {
        val listener = inbox.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            loadingError = error != null
            invitations = snapshot?.documents?.mapNotNull { document ->
                val title = document.getString("title") ?: return@mapNotNull null

                ReceivedTripInvitation(
                    tripId = document.id,
                    title = title,
                    accepted = document.getBoolean("accepted") == true &&
                            !document.metadata.hasPendingWrites()
                )
            }
        }

        onDispose { listener.remove() }
    }

    val visibleInvitations = invitations?.let { entries ->
        if (homeOnly) entries.filter { it.accepted } else entries
    }

    if (homeOnly && visibleInvitations.isNullOrEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(
                if (homeOnly) R.string.tp_shared_trips_home
                else R.string.tp_invitations_title
            ),
            style = MaterialTheme.typography.titleMedium
        )

        when {
            loadingError -> Text(
                text = stringResource(R.string.tp_invitations_load_error),
                color = MaterialTheme.colorScheme.error
            )

            visibleInvitations == null ->
                Text(stringResource(R.string.tp_invitations_loading))

            visibleInvitations.isEmpty() ->
                Text(stringResource(R.string.tp_invitations_empty))

            else -> visibleInvitations.forEach { invitation ->
                key(invitation.tripId) {
                    if (homeOnly) {
                        SharedTripProgramButton(label = invitation.title) {
                            invitation.tripId
                        }
                    } else {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = invitation.title,
                                    style = MaterialTheme.typography.titleSmall
                                )

                                if (invitation.accepted) {
                                    Text(
                                        text = stringResource(R.string.tp_invitation_accepted),
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    SharedTripProgramButton {
                                        invitation.tripId
                                    }
                                } else {
                                    Button(
                                        enabled = acceptingTripId == null,
                                        onClick = {
                                            acceptingTripId = invitation.tripId
                                            acceptanceError = false

                                            val member = firestore
                                                .collection("sharedTrips")
                                                .document(invitation.tripId)
                                                .collection("members")
                                                .document(userUid)

                                            val batch = firestore.batch()
                                            batch.set(member, mapOf("uid" to userUid))
                                            batch.update(
                                                inbox.document(invitation.tripId),
                                                "accepted",
                                                true
                                            )

                                            batch.commit().addOnCompleteListener { task ->
                                                acceptingTripId = null
                                                acceptanceError = !task.isSuccessful
                                            }
                                        }
                                    ) {
                                        Text(
                                            stringResource(
                                                if (acceptingTripId == invitation.tripId) {
                                                    R.string.tp_invitation_accepting
                                                } else {
                                                    R.string.tp_invitation_accept
                                                }
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (acceptanceError) {
            Text(
                text = stringResource(R.string.tp_invitation_accept_error),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}