package com.example.test // Upewnij się, że pakiet jest zgodny z Twoim projektem

// To jest odpowiednik Twojej klasy Pythonowej "WpisDziennika"
data class WpisDziennikaRequest(
    val user_id: Int,
    val ilosc: Float,
    val skladnik_id: Int?,  // Znak zapytania oznacza, że może być null (None w Pythonie)
    val przepis_id: Int?
)