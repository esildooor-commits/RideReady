package com.example.rideready.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rideready.model.ForecastResponse
import com.example.rideready.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class WeatherState {
    object Loading : WeatherState()
    data class Success(val data: ForecastResponse) : WeatherState()
    data class Error(val message: String) : WeatherState()
}

class WeatherViewModel : ViewModel() {
    private val repository = WeatherRepository()
    private val _uiState = MutableStateFlow<WeatherState>(WeatherState.Loading)
    val uiState: StateFlow<WeatherState> = _uiState

    fun fetchWeather(city: String, apiKey: String) {
        viewModelScope.launch {
            _uiState.value = WeatherState.Loading
            try {
                val response = repository.getForecast(city, apiKey)
                _uiState.value = WeatherState.Success(response)
            } catch (e: Exception) {
                _uiState.value = WeatherState.Error(e.message ?: "Unknown Error")
            }
        }
    }
}
