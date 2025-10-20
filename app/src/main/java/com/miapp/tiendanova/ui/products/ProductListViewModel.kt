package com.miapp.tiendanova.ui.products

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonObject
import com.miapp.tiendanova.data.StoreRepository
import kotlinx.coroutines.launch

class ProductListViewModel(
    private val repo: StoreRepository = StoreRepository()
) : ViewModel() {
    private val _products = MutableLiveData<List<JsonObject>>()
    val products: LiveData<List<JsonObject>> = _products

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>(null)
    val error: LiveData<String?> = _error

    private var lastLoadAt: Long = 0L
    private var isLoadingNow: Boolean = false

    fun loadProducts() {
        // Evitar llamadas duplicadas: si ya está cargando o llamada reciente (<2s), ignorar
        if (isLoadingNow) return
        val now = System.currentTimeMillis()
        if (lastLoadAt != 0L && (now - lastLoadAt) < 2000L) return
        lastLoadAt = now
    
        _loading.value = true
        isLoadingNow = true
        _error.value = null
        viewModelScope.launch {
            val result = repo.listProducts()
            _loading.value = false
            isLoadingNow = false
            result.onSuccess {
                _products.value = it
            }.onFailure {
                _error.value = it.message ?: "Error cargando productos"
            }
        }
    }
}