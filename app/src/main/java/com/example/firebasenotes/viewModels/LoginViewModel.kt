package com.example.firebasenotes.viewModels

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore // Importante para guardar el usuario
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await // Importante para las corrutinas

class LoginViewModel : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth
    private val firestore = Firebase.firestore // Instancia de Firestore

    var showAlert by mutableStateOf(false)
        private set

    // Función Login (Mantenemos igual)
    fun login(email: String, pass: String, onSuccess: () -> Unit) {
        if (email.isBlank() || pass.isBlank()) {
            showAlert = true
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                auth.signInWithEmailAndPassword(email, pass).await()
                onSuccess()
            } catch (e: Exception) {
                Log.d("LOGIN ERROR", "Error: ${e.message}")
                showAlert = true
            }
        }
    }

    // --- FUNCIÓN CORREGIDA ---
    // Ahora recibe 'userName' como tercer parámetro
    fun register(email: String, pass: String, userName: String, onSuccess: () -> Unit) {
        if (email.isBlank() || pass.isBlank() || userName.isBlank()) {
            showAlert = true
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Crear usuario en Auth
                val result = auth.createUserWithEmailAndPassword(email, pass).await()

                if (result.user != null) {
                    // 2. Guardar el nombre de usuario en Firestore
                    val userMap = hashMapOf(
                        "userId" to result.user!!.uid,
                        "email" to email,
                        "username" to userName
                    )

                    firestore.collection("Users")
                        .document(result.user!!.uid)
                        .set(userMap)
                        .addOnSuccessListener {
                            onSuccess()
                        }
                        .addOnFailureListener {
                            // Si falla guardar en Firestore, igual permitimos pasar o manejamos el error
                            onSuccess()
                        }
                }
            } catch (e: Exception) {
                Log.d("REGISTER ERROR", "Error: ${e.message}")
                showAlert = true
            }
        }
    }

    // Función Recuperar Contraseña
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