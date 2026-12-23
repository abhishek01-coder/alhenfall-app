package com.alhenfall.app.features.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alhenfall.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {
    val session = supabase.auth.sessionStatus
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun submit(mail: String, pass: String, register: Boolean) {
        if (busy) return
        if ('@' !in mail || pass.length < 8) {
            message = "Enter a valid email and a password of at least 8 characters."
            return
        }
        run {
            if (register) {
                supabase.auth.signUpWith(Email) { email = mail.trim(); password = pass }
                message = "Check your email to confirm your account, then log in."
            } else {
                supabase.auth.signInWith(Email) { email = mail.trim(); password = pass }
            }
        }
    }

    fun signOut() = run { supabase.auth.signOut() }

    private fun run(block: suspend () -> Unit) {
        viewModelScope.launch {
            busy = true
            message = null
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "Request failed. Check your details and connection."
            }
            busy = false
        }
    }
}
