package com.desarrollocreativo.vendedoras.ui.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.desarrollocreativo.vendedoras.BuildConfig
import com.desarrollocreativo.vendedoras.core.ApiException
import com.desarrollocreativo.vendedoras.data.AuthRepository
import com.desarrollocreativo.vendedoras.ui.components.AppTextField
import com.desarrollocreativo.vendedoras.ui.components.FormColumn
import com.desarrollocreativo.vendedoras.ui.components.PrimaryButton
import com.desarrollocreativo.vendedoras.ui.theme.Space
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val tenant: String = BuildConfig.DEFAULT_TENANT,
    val showTenant: Boolean = BuildConfig.SHOW_TENANT_FIELD || BuildConfig.DEFAULT_TENANT.isBlank(),
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val tenantError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state = _state.asStateFlow()

    fun update(tenant: String? = null, email: String? = null, password: String? = null) {
        _state.update {
            it.copy(
                tenant = tenant ?: it.tenant,
                email = email ?: it.email,
                password = password ?: it.password,
                error = null,
                tenantError = if (tenant != null) null else it.tenantError,
                emailError = if (email != null) null else it.emailError,
                passwordError = if (password != null) null else it.passwordError,
            )
        }
    }

    fun submit() {
        val current = _state.value
        val tenant = current.tenant.trim().ifBlank { BuildConfig.DEFAULT_TENANT.trim() }
        val emailError = if (current.email.isBlank()) "Escribe el correo." else null
        val passwordError = if (current.password.isBlank()) "Escribe la contraseña." else null
        val tenantError = if (tenant.isBlank()) "Falta la empresa de esta instalación." else null
        if (emailError != null || passwordError != null || tenantError != null) {
            _state.update {
                it.copy(emailError = emailError, passwordError = passwordError, tenantError = tenantError, error = null)
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                authRepository.login(tenant, current.email, current.password)
            } catch (e: ApiException) {
                _state.update { it.copy(error = e.message) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "No se pudo entrar.") }
            } finally {
                _state.update { it.copy(loading = false) }
            }
        }
    }
}

@Composable
fun LoginScreen(viewModel: LoginViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FormColumn(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(36.dp))
        Text("Vendedoras", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Entra con tu correo para vender.",
            modifier = Modifier.padding(top = Space.tight, bottom = Space.section),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.showTenant) {
            AppTextField(
                value = state.tenant,
                onValueChange = { viewModel.update(tenant = it) },
                label = "Empresa",
                error = state.tenantError,
                supporting = "Identificador de la tienda, por ejemplo demo.",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
        }
        AppTextField(
            value = state.email,
            onValueChange = { viewModel.update(email = it) },
            label = "Correo",
            error = state.emailError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        AppTextField(
            value = state.password,
            onValueChange = { viewModel.update(password = it) },
            label = "Contraseña",
            error = state.passwordError,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        )
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = Space.tight))
        }
        PrimaryButton(
            text = "Entrar",
            onClick = viewModel::submit,
            loading = state.loading,
            modifier = Modifier.fillMaxWidth().padding(top = Space.section, bottom = Space.section),
        )
    }
}
