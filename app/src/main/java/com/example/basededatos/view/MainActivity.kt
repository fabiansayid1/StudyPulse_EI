package com.example.basededatos.view

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.basededatos.databinding.ActivityMainBinding
import com.example.basededatos.network.AuthSessionStore
import com.example.basededatos.network.GoogleAuthSession
import com.example.basededatos.network.UserProfile
import com.example.basededatos.viewmodel.AppViewModelFactory
import com.example.basededatos.viewmodel.AuthViewModel
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var authViewModel: AuthViewModel
    private lateinit var authSessionStore: AuthSessionStore
    private lateinit var facebookCallbackManager: CallbackManager

    private var googleCredentialRequestActive = false
    private var restoringSession = false

    private val registerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val email = result.data
                ?.getStringExtra(ProfileExtras.EMAIL)
                .orEmpty()

            if (email.isNotBlank()) {
                binding.etCorreo.setText(email)
                binding.etPassword.text?.clear()

                Snackbar.make(
                    binding.root,
                    "Cuenta creada. Inicia sesión con tu correo y contraseña.",
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        authSessionStore = AuthSessionStore(application)

        authViewModel = ViewModelProvider(
            this,
            AppViewModelFactory(application)
        )[AuthViewModel::class.java]

        configureFacebookLogin()
        observeAuthentication()

        binding.btnIngresar.setOnClickListener {
            val email = binding.etCorreo.text
                ?.toString()?.trim().orEmpty()

            val password = binding.etPassword.text
                ?.toString().orEmpty()

            if (email.isBlank() || password.isBlank()) {
                Snackbar.make(
                    binding.root,
                    "Escribe tu correo y contraseña.",
                    Snackbar.LENGTH_LONG
                ).show()
            } else {
                authViewModel.login(email, password)
            }
        }

        binding.tvCrearCuenta.setOnClickListener {
            registerLauncher.launch(
                Intent(this, RegisterActivity::class.java)
            )
        }

        binding.btnGoogle.setOnClickListener {
            startGoogleSignIn()
        }

        binding.btnFacebook.setOnClickListener {
            startFacebookSignIn()
        }

        restoreSession()
    }

    private fun configureFacebookLogin() {
        facebookCallbackManager = CallbackManager.Factory.create()

        LoginManager.getInstance().registerCallback(
            facebookCallbackManager,
            object : FacebookCallback<LoginResult> {

                override fun onSuccess(result: LoginResult) {
                    googleCredentialRequestActive = false
                    authViewModel.loginWithFacebookToken(
                        result.accessToken.token
                    )
                }

                override fun onCancel() {
                    googleCredentialRequestActive = false
                    renderLoading(
                        authViewModel.state.value?.isLoading == true
                    )
                }

                override fun onError(error: FacebookException) {
                    googleCredentialRequestActive = false
                    renderLoading(
                        authViewModel.state.value?.isLoading == true
                    )

                    Snackbar.make(
                        binding.root,
                        "Error de Facebook: ${error.localizedMessage ?: error.javaClass.simpleName}",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    private fun observeAuthentication() {
        authViewModel.state.observe(this) { state ->

            renderLoading(state.isLoading)

            state.errorMessage?.let { message ->
                if (restoringSession) {
                    authSessionStore.clear()
                }

                restoringSession = false

                Snackbar.make(
                    binding.root,
                    message,
                    Snackbar.LENGTH_LONG
                ).show()
            }

            state.profile?.let { profile ->
                restoringSession = false
                openHome(profile)
            }
        }
    }

    private fun restoreSession() {
        val savedSession = authSessionStore.read()
        val firebaseUser = GoogleAuthSession.currentUser(this)

        if (savedSession != null &&
            savedSession.provider != "password"
        ) {
            val matchingFirebaseUser = firebaseUser?.takeIf {
                (!savedSession.uid.isNullOrBlank() && savedSession.uid == it.uid) ||
                        it.email.equals(savedSession.email, ignoreCase = true)
            }

            if (matchingFirebaseUser != null) {
                restoringSession = true
                authViewModel.loginWithFirebaseUser(
                    matchingFirebaseUser
                )
            } else {
                authSessionStore.clear()

                firebaseUser?.let {
                    restoringSession = true
                    authViewModel.loginWithFirebaseUser(it)
                }
            }
        } else if (savedSession != null) {
            restoringSession = true
            authViewModel.restoreLocalSession(savedSession.email)
        } else {
            firebaseUser?.let {
                restoringSession = true
                authViewModel.loginWithFirebaseUser(it)
            }
        }
    }

    private fun startGoogleSignIn() {
        if (!GoogleAuthSession.isConfigured(this)) {
            showMessage(
                "Firebase aún no está conectado. Revisa google-services.json."
            )
            return
        }

        val serverClientId = GoogleAuthSession.webClientId(this)

        if (serverClientId.isNullOrBlank()) {
            showMessage(
                "Firebase no encontró el cliente web de Google."
            )
            return
        }

        val option = GetSignInWithGoogleOption.Builder(
            serverClientId
        ).build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        val credentialManager = CredentialManager.create(this)

        googleCredentialRequestActive = true
        renderLoading(
            authViewModel.state.value?.isLoading == true
        )

        lifecycleScope.launch {
            try {
                val result = credentialManager.getCredential(
                    context = this@MainActivity,
                    request = request
                )

                val credential = result.credential

                if (
                    credential is CustomCredential &&
                    credential.type ==
                    GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCredential =
                        GoogleIdTokenCredential.createFrom(
                            credential.data
                        )

                    authViewModel.loginWithGoogleToken(
                        googleCredential.idToken
                    )
                } else {
                    showMessage(
                        "Google devolvió una credencial no compatible."
                    )
                }

            } catch (_: GoogleIdTokenParsingException) {
                showMessage(
                    "No se pudo leer la credencial de Google."
                )
            } catch (_: GetCredentialCancellationException) {
                // El usuario canceló el inicio de sesión.
            } catch (error: GetCredentialException) {
                showMessage(
                    "Error de Google: ${error.localizedMessage}"
                )
            } finally {
                googleCredentialRequestActive = false
                renderLoading(
                    authViewModel.state.value?.isLoading == true
                )
            }
        }
    }

    private fun startFacebookSignIn() {
        if (!GoogleAuthSession.isConfigured(this)) {
            showMessage(
                "Firebase no está configurado. Revisa google-services.json."
            )
            return
        }

        googleCredentialRequestActive = true
        renderLoading(
            authViewModel.state.value?.isLoading == true
        )

        try {
            LoginManager.getInstance().logInWithReadPermissions(
                this,
                facebookCallbackManager,
                listOf("email", "public_profile")
            )
        } catch (error: FacebookException) {
            googleCredentialRequestActive = false

            renderLoading(
                authViewModel.state.value?.isLoading == true
            )

            showMessage(
                "No se pudo abrir Facebook: ${error.localizedMessage}"
            )
        } catch (error: Exception) {
            googleCredentialRequestActive = false

            renderLoading(
                authViewModel.state.value?.isLoading == true
            )

            showMessage(
                "Error al conectar Facebook: ${error.localizedMessage}"
            )
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        facebookCallbackManager.onActivityResult(
            requestCode,
            resultCode,
            data
        )
    }

    private fun renderLoading(viewModelLoading: Boolean) {
        val isLoading =
            viewModelLoading || googleCredentialRequestActive

        binding.progressLogin.visibility =
            if (isLoading) View.VISIBLE else View.GONE

        binding.btnIngresar.isEnabled = !isLoading
        binding.btnGoogle.isEnabled = !isLoading
        binding.btnFacebook.isEnabled = !isLoading
    }

    private fun showMessage(message: String) {
        Snackbar.make(
            binding.root,
            message,
            Snackbar.LENGTH_LONG
        ).show()
    }

    private fun openHome(profile: UserProfile) {
        authSessionStore.save(profile)

        startActivity(
            Intent(this, HomeActivity::class.java).putProfile(profile)
        )

        finish()
    }
}

fun Intent.putProfile(profile: UserProfile): Intent = apply {
    putExtra(ProfileExtras.NAME, profile.name)
    putExtra(ProfileExtras.UNIVERSITY, profile.university)
    putExtra(ProfileExtras.EMAIL, profile.email)

    putStringArrayListExtra(
        ProfileExtras.SUBJECTS,
        ArrayList(profile.subjects)
    )

    putExtra(ProfileExtras.AUTH_PROVIDER, profile.authProvider)
    putExtra(ProfileExtras.AUTH_UID, profile.authUid)
}