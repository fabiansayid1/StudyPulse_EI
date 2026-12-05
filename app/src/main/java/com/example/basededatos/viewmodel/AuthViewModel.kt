package com.example.basededatos.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.basededatos.network.UserProfile
import com.example.basededatos.network.UserStore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class AuthUiState(
    val isLoading: Boolean = false,
    val profile: UserProfile? = null,
    val registeredEmail: String? = null,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val userStore: UserStore
) : ViewModel() {

    private val _state = MutableLiveData(AuthUiState())
    val state: LiveData<AuthUiState> = _state

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _state.value = AuthUiState(isLoading = true)

            try {
                val profile = userStore.login(email, password)

                _state.value = if (profile == null) {
                    AuthUiState(
                        errorMessage = "Correo o contraseña incorrectos."
                    )
                } else {
                    AuthUiState(profile = profile)
                }

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = AuthUiState(
                    errorMessage = "No se pudo iniciar sesión: ${error.localizedMessage}"
                )
            }
        }
    }

    fun restoreLocalSession(email: String) {
        viewModelScope.launch {
            _state.value = AuthUiState(isLoading = true)

            try {
                val profile = userStore.getProfile(email)

                _state.value = if (profile == null) {
                    AuthUiState(
                        errorMessage = "La cuenta guardada ya no existe. Inicia sesión de nuevo."
                    )
                } else {
                    AuthUiState(profile = profile)
                }

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = AuthUiState(
                    errorMessage = "No se pudo recuperar la sesión: ${error.localizedMessage}"
                )
            }
        }
    }

    fun register(profile: UserProfile, password: String) {
        viewModelScope.launch {
            _state.value = AuthUiState(isLoading = true)

            try {
                val saved = userStore.register(profile, password)

                _state.value = if (saved) {
                    AuthUiState(registeredEmail = profile.email)
                } else {
                    AuthUiState(
                        errorMessage = "Ese correo ya está registrado."
                    )
                }

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = AuthUiState(
                    errorMessage = "No se pudo crear la cuenta: ${error.localizedMessage}"
                )
            }
        }
    }

    fun loginWithGoogleToken(idToken: String) {
        viewModelScope.launch {
            _state.value = AuthUiState(isLoading = true)

            try {
                val credential = GoogleAuthProvider.getCredential(
                    idToken,
                    null
                )

                val firebaseUser = FirebaseAuth.getInstance()
                    .signInWithCredential(credential)
                    .await()
                    .user
                    ?: throw IllegalStateException(
                        "Firebase no devolvió una cuenta de usuario."
                    )

                loadFederatedProfile(firebaseUser, "google")

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: FirebaseAuthException) {
                _state.value = AuthUiState(
                    errorMessage = "Error de Firebase con Google (${error.errorCode}): ${error.localizedMessage}"
                )
            } catch (error: Exception) {
                _state.value = AuthUiState(
                    errorMessage = "No se pudo validar Google: ${error.localizedMessage}"
                )
            }
        }
    }

    fun loginWithFacebookToken(accessToken: String) {
        viewModelScope.launch {
            _state.value = AuthUiState(isLoading = true)

            try {
                if (accessToken.isBlank()) {
                    throw IllegalStateException(
                        "Facebook devolvió un token vacío."
                    )
                }

                val credential =
                    FacebookAuthProvider.getCredential(accessToken)

                val firebaseUser = FirebaseAuth.getInstance()
                    .signInWithCredential(credential)
                    .await()
                    .user
                    ?: throw IllegalStateException(
                        "Firebase no devolvió una cuenta de Facebook."
                    )

                loadFederatedProfile(
                    firebaseUser,
                    "facebook.com"
                )

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: FirebaseAuthException) {
                _state.value = AuthUiState(
                    errorMessage = "Error de Firebase con Facebook (${error.errorCode}): ${error.localizedMessage}"
                )
            } catch (error: Exception) {
                _state.value = AuthUiState(
                    errorMessage = "Error al conectar Facebook: ${error.localizedMessage}"
                )
            }
        }
    }

    fun loginWithFirebaseUser(firebaseUser: FirebaseUser) {
        viewModelScope.launch {
            _state.value = AuthUiState(isLoading = true)

            try {
                val provider = firebaseUser.providerData
                    .firstOrNull { it.providerId != "firebase" }
                    ?.providerId ?: "google"

                loadFederatedProfile(
                    firebaseUser,
                    provider
                )

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = AuthUiState(
                    errorMessage = "No se pudo recuperar tu perfil: ${error.localizedMessage}"
                )
            }
        }
    }

    private suspend fun loadFederatedProfile(
        firebaseUser: FirebaseUser,
        provider: String
    ) {
        val email = firebaseUser.email
            ?.takeIf { it.isNotBlank() }
            ?: firebaseUser.providerData
                .firstOrNull { !it.email.isNullOrBlank() }
                ?.email
            ?: "${firebaseUser.uid}@facebook.studypulse.local"

        val profile = userStore.saveFederatedProfile(
            name = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante",
            email = email,
            providerUid = firebaseUser.uid,
            provider = provider
        )

        _state.value = AuthUiState(
            profile = profile
        )
    }
}