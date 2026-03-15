package com.example.test

import retrofit2.Retrofit
import retrofit2.http.Query
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    // UWAGA: To jest adres, który wskazuje na Twój komputer z perspektywy Emulatora
    private const val BASE_URL = "http://10.0.2.2:8000/"

    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create()) // To zamienia JSON na obiekty
            .build()
            .create(ApiService::class.java)
    }
}