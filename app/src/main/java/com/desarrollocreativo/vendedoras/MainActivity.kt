package com.desarrollocreativo.vendedoras

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.desarrollocreativo.vendedoras.core.NetworkMonitor
import com.desarrollocreativo.vendedoras.core.SessionStore
import com.desarrollocreativo.vendedoras.core.UnauthorizedNotifier
import com.desarrollocreativo.vendedoras.data.AuthRepository
import com.desarrollocreativo.vendedoras.ui.OfflineScreen
import com.desarrollocreativo.vendedoras.ui.auth.LoginScreen
import com.desarrollocreativo.vendedoras.ui.home.HomeScreen
import com.desarrollocreativo.vendedoras.ui.theme.VendedorasTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VendedorasTheme {
                AppRoot()
            }
        }
    }
}

@HiltViewModel
class AppViewModel @Inject constructor(
    sessionStore: SessionStore,
    private val networkMonitor: NetworkMonitor,
    unauthorized: UnauthorizedNotifier,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _ready = MutableStateFlow(false)
    val ready = _ready.asStateFlow()

    val session = sessionStore.session
        .onEach { _ready.value = true }
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, null)

    private val connectionChecks = MutableStateFlow(0)
    val online = combine(networkMonitor.online, connectionChecks) { _, _ ->
        networkMonitor.isOnline()
    }.stateIn(
        viewModelScope,
        kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
        networkMonitor.isOnline(),
    )

    init {
        viewModelScope.launch {
            unauthorized.events.collect { authRepository.logout() }
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }

    fun retryConnection() {
        connectionChecks.value += 1
    }
}

@Composable
private fun AppRoot(viewModel: AppViewModel = hiltViewModel()) {
    val online by viewModel.online.collectAsStateWithLifecycle()
    val ready by viewModel.ready.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    if (!online) {
        OfflineScreen("Sin internet no se puede vender ni guardar cambios.") { viewModel.retryConnection() }
        return
    }
    if (!ready) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val current = session
    if (current == null) {
        LoginScreen()
    } else {
        HomeScreen(session = current, onLogout = viewModel::logout)
    }
}
