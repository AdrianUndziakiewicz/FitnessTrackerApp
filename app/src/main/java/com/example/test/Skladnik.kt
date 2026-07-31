package com.example.test

data class Skladnik(
    val skladnikid: Int? = null,
    val nazwa: String,
    val jednostka: String,
    val kalorie_na_100: Float,
    val bialko: Float? = 0f,
    val weglowodany: Float? = 0f,
    val tluszcze: Float? = 0f
)
