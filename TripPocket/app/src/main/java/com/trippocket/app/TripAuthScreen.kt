package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource

@Composable
internal fun TripAuthScreen(
    signedInContent: @Composable (FirebaseUser) -> Unit
) {
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            user = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val signedInUser = user
    if (signedInUser != null) {
        signedInContent(signedInUser)
    } else {
        TripSignInForm(auth)
    }
}

@Composable
private fun TripSignInForm(auth: FirebaseAuth) {
    val strings = LocalResources.current
    val context = LocalContext.current
    val googleWebClientId = stringResource(R.string.default_web_client_id)
    val scope = rememberCoroutineScope()

    var creatingAccount by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TripPocketBrand(onLogin = true)

            if (creatingAccount) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.tp_profile_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(stringResource(R.string.tp_auth_email)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                singleLine = true
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.tp_auth_password)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                singleLine = true
            )

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                onClick = {
                    val address = email.trim()
                    val displayName = name.trim()

                    error = when {
                        creatingAccount && displayName.isBlank() ->
                            strings.getString(R.string.tp_profile_name_required)

                        !Patterns.EMAIL_ADDRESS.matcher(address).matches() ->
                            strings.getString(R.string.tp_auth_bad_email)

                        creatingAccount && password.length < 6 ->
                            strings.getString(R.string.tp_auth_short_password)

                        password.isEmpty() ->
                            strings.getString(R.string.tp_auth_password_required)

                        else -> null
                    }

                    if (error == null) {
                        busy = true

                        if (creatingAccount) {
                            auth.createUserWithEmailAndPassword(address, password)
                                .addOnCompleteListener { task ->
                                    busy = false

                                    if (task.isSuccessful) {
                                        task.result.user?.updateProfile(
                                            userProfileChangeRequest {
                                                this.displayName = displayName
                                            }
                                        )
                                    } else {
                                        error = strings.getString(R.string.tp_auth_create_error)
                                    }
                                }
                        } else {
                            auth.signInWithEmailAndPassword(address, password)
                                .addOnCompleteListener { task ->
                                    busy = false

                                    if (!task.isSuccessful) {
                                        error = strings.getString(R.string.tp_auth_sign_in_error)
                                    }
                                }
                        }
                    }
                }
            ) {
                Text(
                    when {
                        busy -> stringResource(R.string.tp_auth_wait)
                        creatingAccount -> stringResource(R.string.tp_auth_create_account)
                        else -> stringResource(R.string.tp_auth_sign_in)
                    }
                )
            }

            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                onClick = {
                    busy = true
                    error = null

                    scope.launch {
                        try {
                            val option = GetSignInWithGoogleOption.Builder(googleWebClientId).build()

                            val request = GetCredentialRequest.Builder()
                                .addCredentialOption(option)
                                .build()

                            val credential = CredentialManager.create(context)
                                .getCredential(context = context, request = request)
                                .credential

                            if (
                                credential is CustomCredential &&
                                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                            ) {
                                val token = GoogleIdTokenCredential.createFrom(credential.data)
                                val firebaseCredential = GoogleAuthProvider.getCredential(
                                    token.idToken,
                                    null
                                )

                                auth.signInWithCredential(firebaseCredential)
                                    .addOnCompleteListener { task ->
                                        busy = false

                                        if (!task.isSuccessful) {
                                            error = strings.getString(R.string.tp_auth_google_error)
                                        }
                                    }
                            } else {
                                busy = false
                                error = strings.getString(R.string.tp_auth_google_account_error)
                            }
                        } catch (_: GetCredentialCancellationException) {
                            busy = false
                        } catch (_: GetCredentialException) {
                            busy = false
                            error = strings.getString(R.string.tp_auth_google_unavailable)
                        } catch (_: GoogleIdTokenParsingException) {
                            busy = false
                            error = strings.getString(R.string.tp_auth_google_account_error)
                        }
                    }
                }
            ) {
                Text(stringResource(R.string.tp_auth_google))
            }

            TextButton(
                enabled = !busy,
                onClick = {
                    creatingAccount = !creatingAccount
                    password = ""
                    error = null
                }
            ) {
                Text(
                    if (creatingAccount) stringResource(R.string.tp_auth_existing_account)
                    else stringResource(R.string.tp_auth_sign_up)
                )
            }
        }
    }
}
