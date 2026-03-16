package com.example.rideready.repository

import com.example.rideready.model.ForecastResponse
import com.example.rideready.network.WeatherApiService
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class WeatherRepository {
    private val apiService: WeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.openweathermap.org/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherApiService::class.java)
    }

    suspend fun getForecast(city: String, apiKey: String): ForecastResponse {
        return apiService.getForecast(city, apiKey = apiKey)
    }
}
