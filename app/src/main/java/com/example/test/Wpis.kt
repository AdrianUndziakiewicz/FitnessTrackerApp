package com.example.test

data class Wpis(
    val wpisid: Int,
    val nazwaskladnika: String?, // Może być null, jeśli to był przepis
    val nazwaprzepisu: String?,  // Może być null, jeśli to był składnik
    val ilosc: Float,
    val kalorie_na_100: Float?
)

