package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiVaultRepository
import com.example.data.PreferencesRepository
import com.example.data.UniversitySyncRepository
import com.example.data.UserDataRepository
import com.example.ui.AuthScreen
import com.example.ui.MainScaffold
import com.example.ui.theme.UniHorizonTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.PreferencesViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            UniHorizonRoot()
        }
    }
}

@Composable
private fun UniHorizonRoot() {
    val prefsViewModel: PreferencesViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                PreferencesViewModel(PreferencesRepository(app))
            }
        }
    )
    val prefs by prefsViewModel.prefs.collectAsStateWithLifecycle()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    UniHorizonTheme(
        themeMode = prefs.themeMode,
        language = prefs.language
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                currentLanguage = prefs.language,
                currentTheme = prefs.themeMode,
                onSelectLanguage = prefsViewModel::setLanguage,
                onSelectTheme = prefsViewModel::setThemeMode,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            val uid = user.uid
            key(uid) {
                val mainViewModel: MainViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            val prefsRepo = PreferencesRepository(app)
                            MainViewModel(
                                userDataRepository = UserDataRepository(db),
                                syncRepository = UniversitySyncRepository(prefsRepo),
                                preferencesRepository = prefsRepo,
                                aiVaultRepository = AiVaultRepository(),
                                currentUserId = uid
                            )
                        }
                    }
                )
                MainScaffold(
                    viewModel = mainViewModel,
                    prefs = prefs,
                    userEmail = user.email,
                    userDisplayName = user.displayName,
                    onSelectLanguage = prefsViewModel::setLanguage,
                    onSelectTheme = prefsViewModel::setThemeMode,
                    onSaveGithubUrl = prefsViewModel::setGithubUrl
                )
            }
        }
    }
}
