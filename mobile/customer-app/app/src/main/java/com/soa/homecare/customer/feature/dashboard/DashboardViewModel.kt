package com.soa.homecare.customer.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.customer.core.model.CategoryDto
import com.soa.homecare.customer.core.network.CareApiService
import com.soa.homecare.customer.core.network.NetworkErrorMapper
import com.soa.homecare.customer.core.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val careApiService: CareApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<CategoryDto>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<CategoryDto>>> = _uiState.asStateFlow()

    init {
        loadCategories()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val response = careApiService.getCategories()
                if (response.success == true) {
                    val items = response.data.orEmpty().filter { it.isActive }
                    _uiState.value = UiState.Success(items)
                } else {
                    _uiState.value = UiState.Error(
                        response.message ?: "Không thể tải danh mục dịch vụ."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(NetworkErrorMapper.toMessage(e))
            }
        }
    }
}