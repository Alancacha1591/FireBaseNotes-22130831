package com.example.firebasenotes.viewModels

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firebasenotes.model.NotesState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class NotesViewModel : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth
    private val firestore = Firebase.firestore

    var state by mutableStateOf(NotesState())
        private set

    // --- BLOQUE DE BÚSQUEDA Y FILTRADO ---
    private val _notesData = MutableStateFlow<List<NotesState>>(emptyList())
    private val _searchText = MutableStateFlow("")
    private val _filterCategory = MutableStateFlow("Todas")

    val searchText = _searchText.asStateFlow()
    val filterCategory = _filterCategory.asStateFlow()

    val notesData = combine(_notesData, _searchText, _filterCategory) { notes, text, category ->
        val filteredByText = if (text.isBlank()) {
            notes
        } else {
            notes.filter { note ->
                note.title.contains(text, ignoreCase = true) ||
                        note.note.contains(text, ignoreCase = true)
            }
        }

        if (category == "Todas") {
            filteredByText
        } else {
            filteredByText.filter { it.category == category }
        }

    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSearchTextChange(text: String) {
        _searchText.value = text
    }

    fun onFilterChange(category: String) {
        _filterCategory.value = category
    }

    fun fetchNotes() {
        val email = auth.currentUser?.email
        firestore.collection("Notes")
            .whereEqualTo("emailUser", email.toString())
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                if (snapshot != null) {
                    val list = mutableListOf<NotesState>()
                    for (document in snapshot) {
                        val myNote = document.toObject(NotesState::class.java).copy(idDoc = document.id)
                        list.add(myNote)
                    }
                    _notesData.value = list
                }
            }
    }

    fun onValue(value: String, field: String) {
        when (field) {
            "title" -> state = state.copy(title = value)
            "note" -> state = state.copy(note = value)
            "category" -> state = state.copy(category = value)
            "dueDate" -> state = state.copy(dueDate = value)
        }
    }

    fun saveNewNote(
        title: String,
        note: String,
        category: String,
        dueDate: String,
        onSuccess: () -> Unit
    ) {
        val email = auth.currentUser?.email
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val newNote = hashMapOf(
                    "title" to title,
                    "note" to note,
                    "date" to formatDate(),
                    "emailUser" to email.toString(),
                    "category" to category,
                    "dueDate" to dueDate
                )
                firestore.collection("Notes").add(newNote)
                    .addOnSuccessListener { onSuccess() }
            } catch (e: Exception) {
                Log.d("ERROR SAVE", "Error al guardar ${e.localizedMessage} ")
            }
        }
    }

    fun updateNote(
        idDoc: String,
        title: String,
        note: String,
        category: String,
        dueDate: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val editNote = hashMapOf(
                    "title" to title,
                    "note" to note,
                    "category" to category,
                    "dueDate" to dueDate
                )
                firestore.collection("Notes").document(idDoc)
                    .update(editNote as Map<String, Any>)
                    .addOnSuccessListener { onSuccess() }
            } catch (e: Exception) {
                Log.d("ERROR EDIT", "Error al editar ${e.localizedMessage} ")
            }
        }
    }

    fun deleteNote(idDoc: String, onSuccess: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                firestore.collection("Notes").document(idDoc)
                    .delete()
                    .addOnSuccessListener { onSuccess() }
            } catch (e: Exception) {
                Log.d("ERROR DELETE", "Error al eliminar ${e.localizedMessage} ")
            }
        }
    }

    fun getNoteById(documentId: String) {
        firestore.collection("Notes").document(documentId).addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val note = snapshot.toObject(NotesState::class.java)
                state = state.copy(
                    title = note?.title ?: "",
                    note = note?.note ?: "",
                    idDoc = snapshot.id,
                    category = note?.category ?: "General",
                    dueDate = note?.dueDate ?: ""
                )
            }
        }
    }

    private fun formatDate(): String {
        val currentDate = Calendar.getInstance().time
        val res = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return res.format(currentDate)
    }

    fun signOut() {
        auth.signOut()
    }
}