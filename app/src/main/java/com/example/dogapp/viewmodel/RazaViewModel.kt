// ViewModel que gestiona la lista de razas y la consulta de imágenes mediante RazaRepository.
package com.example.dogapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dogapp.repository.RazaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class RazaViewModel @Inject constructor() : ViewModel() {
    private val repository = RazaRepository()
    private val _razas = MutableLiveData<List<String>>()
    val razas: LiveData<List<String>> get() = _razas

    init {
        viewModelScope.launch {
            _razas.value = repository.obtenerRazas()
        }
    }

    suspend fun obtenerImagenPorRaza(raza: String): String =
        repository.obtenerImagenPorRaza(raza)
}
