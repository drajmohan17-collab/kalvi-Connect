package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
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
import com.example.data.AdminAndAudioRepository
import com.example.data.AppLanguage
import com.example.data.KalviRepository
import com.example.data.authStateFlow
import com.example.ui.MainAppShell
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.KalviConnectTheme
import com.example.util.PushNotificationHelper
import com.example.viewmodel.KalviViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PushNotificationHelper.ensureChannel(this)
        setContent {
            KalviConnectTheme(darkTheme = false) {
                KalviRootApp()
            }
        }
    }
}

@Composable
fun KalviRootApp() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var authLanguage by remember { mutableStateOf(AppLanguage.TAMIL) }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = authLanguage,
            onToggleLanguage = {
                authLanguage = if (authLanguage == AppLanguage.TAMIL) AppLanguage.ENGLISH else AppLanguage.TAMIL
            },
            onAuthSuccess = { /* AuthStateListener emits the signed-in FirebaseUser */ }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: KalviViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        KalviViewModel(
                            repository = KalviRepository(db),
                            adminAudioRepository = AdminAndAudioRepository(db),
                            currentUserId = uid
                        )
                    }
                }
            )
            MainAppShell(
                viewModel = viewModel,
                onSignedOut = { /* AuthStateListener transitions back to AuthScreen */ }
            )
        }
    }
}
