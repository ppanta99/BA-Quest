package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.BAQuestDataStore
import com.example.data.local.ProjectScenarioEngine
import com.example.data.model.ThemePreference
import com.example.data.remote.FirestoreUserRepository
import com.example.data.remote.GeminiRepository
import com.example.data.remote.OneShotDebugGate
import com.example.ui.BAQuestApp
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OnboardingSlideCatalog
import com.example.ui.theme.BAQuestTheme
import com.example.ui.util.configureAppCheck
import com.example.viewmodel.BAQuestViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val dataStore by lazy { BAQuestDataStore(applicationContext) }
    private val firestoreRepository by lazy { FirestoreUserRepository(applicationContext) }
    private val geminiRepository by lazy { GeminiRepository() }
    private val projectScenarioEngine by lazy { ProjectScenarioEngine(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        OneShotDebugGate.syncFromStorage(this, intent)
        enableEdgeToEdge()

        setContent {
            val systemDark = isSystemInDarkTheme()
            val scope = rememberCoroutineScope()
            var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
            val guestModeState by dataStore.guestModeFlow.collectAsStateWithLifecycle(initialValue = null)
            val onboardingCompletedState by dataStore.onboardingCompletedFlow.collectAsStateWithLifecycle(initialValue = null)
            val storedState by dataStore.stateFlow.collectAsStateWithLifecycle(initialValue = null)
            val currentLocalState = storedState

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            val signedInUser = currentUser
            LaunchedEffect(signedInUser) {
                if (signedInUser != null) {
                    dataStore.setGuestMode(false)
                }
            }

            when {
                signedInUser != null -> {
                    val uid = signedInUser.uid
                    // Key composition and ViewModel by uid so signing out or switching Google accounts
                    // cleanly tears down and recreates Firestore snapshot listeners and user state.
                    key(uid) {
                        val viewModel: BAQuestViewModel = viewModel(
                            key = uid,
                            factory = BAQuestViewModel.Factory(
                                currentUserId = uid,
                                isGuestMode = false,
                                displayName = signedInUser.displayName
                                    ?: signedInUser.email?.substringBefore("@")
                                    ?: "BA Practitioner",
                                email = signedInUser.email,
                                photoUrl = signedInUser.photoUrl?.toString(),
                                firestoreRepository = firestoreRepository,
                                dataStore = dataStore,
                                geminiRepository = geminiRepository,
                                projectScenarioEngine = projectScenarioEngine
                            )
                        )
                        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                        val useDarkTheme = when (uiState.themePreference) {
                            ThemePreference.SYSTEM -> systemDark
                            ThemePreference.DARK -> true
                            ThemePreference.LIGHT -> false
                        }

                        EdgeToEdgeThemeEffect(useDarkTheme = useDarkTheme)
                        BAQuestTheme(darkTheme = useDarkTheme) {
                            BAQuestApp(
                                uiState = uiState,
                                isDarkTheme = useDarkTheme,
                                viewModel = viewModel
                            )
                        }
                    }
                }
                guestModeState == true -> {
                    key("guest_session") {
                        val viewModel: BAQuestViewModel = viewModel(
                            key = "guest_session",
                            factory = BAQuestViewModel.Factory(
                                currentUserId = "",
                                isGuestMode = true,
                                displayName = getString(R.string.guest_display_name),
                                email = null,
                                photoUrl = null,
                                firestoreRepository = firestoreRepository,
                                dataStore = dataStore,
                                geminiRepository = geminiRepository,
                                projectScenarioEngine = projectScenarioEngine
                            )
                        )
                        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                        val useDarkTheme = when (uiState.themePreference) {
                            ThemePreference.SYSTEM -> systemDark
                            ThemePreference.DARK -> true
                            ThemePreference.LIGHT -> false
                        }

                        EdgeToEdgeThemeEffect(useDarkTheme = useDarkTheme)
                        BAQuestTheme(darkTheme = useDarkTheme) {
                            BAQuestApp(
                                uiState = uiState,
                                isDarkTheme = useDarkTheme,
                                viewModel = viewModel,
                                onExitGuestMode = {
                                    scope.launch {
                                        dataStore.setGuestMode(false)
                                    }
                                }
                            )
                        }
                    }
                }
                guestModeState == false && onboardingCompletedState != null && currentLocalState != null -> {
                    val authDarkTheme = when (currentLocalState.themePreference) {
                        ThemePreference.SYSTEM -> systemDark
                        ThemePreference.DARK -> true
                        ThemePreference.LIGHT -> false
                    }
                    val isReturningUser = OnboardingSlideCatalog.isReturningSignedOutUser(
                        onboardingCompleted = onboardingCompletedState == true,
                        hasLocalProgress = currentLocalState.projects.isNotEmpty() ||
                            currentLocalState.totalXp > 0 ||
                            currentLocalState.quizAttempts.isNotEmpty()
                    )
                    EdgeToEdgeThemeEffect(useDarkTheme = authDarkTheme)
                    BAQuestTheme(darkTheme = authDarkTheme) {
                        AuthScreen(
                            initialOnboardingCompleted = isReturningUser,
                            onOnboardingCompleted = {
                                scope.launch {
                                    dataStore.setOnboardingCompleted(true)
                                }
                            },
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                            },
                            onContinueAsGuest = {
                                scope.launch {
                                    dataStore.setGuestMode(true)
                                }
                            }
                        )
                    }
                }
                else -> {
                    EdgeToEdgeThemeEffect(useDarkTheme = systemDark)
                    BAQuestTheme(darkTheme = systemDark) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun EdgeToEdgeThemeEffect(useDarkTheme: Boolean) {
        DisposableEffect(useDarkTheme) {
            enableEdgeToEdge(
                statusBarStyle = if (useDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                },
                navigationBarStyle = if (useDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
            )
            onDispose {}
        }
    }
}
