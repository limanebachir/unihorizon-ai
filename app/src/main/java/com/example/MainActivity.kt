package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isFirebaseReady = try {
            FirebaseApp.getApps(this).isNotEmpty() || FirebaseApp.initializeApp(this) != null
        } catch (_: Exception) {
            false
        }

        if (isFirebaseReady) {
            try {
                configureAppCheck(this, intent)
            } catch (_: Exception) {
            }
        }

        enableEdgeToEdge()

        setContent {
            if (isFirebaseReady) {
                UniHorizonRoot()
            } else {
                MissingFirebaseScreen()
            }
        }
    }
}

@Composable
private fun MissingFirebaseScreen() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "UniHorizon AI",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "التطبيق اشتغل بنجاح!\nلكن ملف google-services.json غير مضاف بعد في مجلد app/ لتفعيل Firebase.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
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
