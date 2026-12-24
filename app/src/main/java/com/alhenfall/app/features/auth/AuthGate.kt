package com.alhenfall.app.features.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alhenfall.app.core.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import com.alhenfall.app.data.isConfigured
import io.github.jan.supabase.auth.status.SessionStatus

@Composable
fun AuthGate(content: @Composable (signOut: () -> Unit) -> Unit) {
    if (!isConfigured) {
        Centered { Text("Supabase is not configured. See README.") }
        return
    }
    val vm: AuthViewModel = viewModel()
    val session by vm.session.collectAsState()
    when (session) {
        is SessionStatus.Authenticated -> content { vm.signOut() }
        is SessionStatus.Initializing -> Centered { CircularProgressIndicator() }
        else -> LoginForm(vm)
    }
}

@Composable
private fun LoginForm(vm: AuthViewModel) = Centered {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Box(Modifier.size(88.dp).background(Accent, CircleShape), contentAlignment = Alignment.Center) {
        Text("A", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold)
    }
    Text("Alhenfall", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
    Text("Your community, your stories", color = Muted)
    Column(Modifier.fillMaxWidth().card().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true)
        OutlinedTextField(
            password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        GradientButton("Log in", Modifier.fillMaxWidth(), !vm.busy) { vm.submit(email, password, false) }
        TextButton(onClick = { vm.submit(email, password, true) }, Modifier.fillMaxWidth(), enabled = !vm.busy) { Text("Create account") }
    }
    vm.message?.let { Text(it) }
}

@Composable
private fun Centered(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = androidx.compose.ui.graphics.Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize().background(CosmicBackground)) {
        Column(
            Modifier.safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}
