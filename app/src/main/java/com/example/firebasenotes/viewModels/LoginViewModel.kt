package com.example.firebasenotes.viewModels

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext // <--- IMPORTANTE

class LoginViewModel : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth
    private val firestore = Firebase.firestore

    var showAlert by mutableStateOf(false)
        private set

    // Función Login Corregida
    fun login(email: String, pass: String, onSuccess: () -> Unit) {
        if (email.isBlank() || pass.isBlank()) {
            showAlert = true
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                auth.signInWithEmailAndPassword(email, pass).await()
                // Volvemos al Hilo Principal para navegar
                withContext(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                Log.d("LOGIN ERROR", "Error: ${e.message}")
                // Volvemos al Main para mostrar la alerta visual
                withContext(Dispatchers.Main) {
                    showAlert = true
                }
            }
        }
    }

    // Función Registro Corregida
    fun register(email: String, pass: String, userName: String, onSuccess: () -> Unit) {
        if (email.isBlank() || pass.isBlank() || userName.isBlank()) {
            showAlert = true
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = auth.createUserWithEmailAndPassword(email, pass).await()
                if (result.user != null) {
                    val userMap = hashMapOf(
                        "userId" to result.user!!.uid,
                        "email" to email,
                        "username" to userName
                    )
                    firestore.collection("Users")
                        .document(result.user!!.uid)
                        .set(userMap)
                        .await()

                    withContext(Dispatchers.Main) {
                        onSuccess()
                    }
                }
            } catch (e: Exception) {
                Log.d("REGISTER ERROR", "Error: ${e.message}")
                withContext(Dispatchers.Main) {
                    showAlert = true
                }
            }
        }
    }

    fun resetPassword(email: String, onSuccess: () -> Unit, onError: () -> Unit) {
        if (email.isBlank()) {
            onError()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                auth.sendPasswordResetEmail(email)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            onSuccess()
                        } else {
                            onError()
                        }
                    }
            } catch (e: Exception) {
                onError()
            }
        }
    }

    fun closeAlert() {
        showAlert = false
    }
}