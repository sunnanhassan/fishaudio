package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.repository.AuthRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

data class AuthUiState(val isLoading: Boolean = false, val error: String? = null)

class AuthViewModel(private val repo: AuthRepository) {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state

    suspend fun login(email: String, password: String): Boolean =
        when (val r = repo.login(email, password)) {
            is ApiResult.Success -> { _state.value = AuthUiState(); true }
            is ApiResult.Error -> { _state.value = AuthUiState(error = r.message); false }
        }

    suspend fun signUp(email: String, password: String): Boolean =
        when (val r = repo.signUp(email, password)) {
            is ApiResult.Success -> { _state.value = AuthUiState(); true }
            is ApiResult.Error -> { _state.value = AuthUiState(error = r.message); false }
        }
}

@Composable
fun AuthScreen(onAuthed: () -> Unit) {
    val vm = koinInject<AuthViewModel>()
    val state by vm.state.collectAsState()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Welcome back", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            Text(state.error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { scope.launch { if (vm.login(email.trim(), password)) onAuthed() } },
            enabled = !state.isLoading && email.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isLoading) CircularProgressIndicator() else Text("Log in")
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { scope.launch { if (vm.signUp(email.trim(), password)) onAuthed() } },
            enabled = !state.isLoading && email.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Sign up")
        }
    }
}
