package com.example.test
import com.google.gson.annotations.SerializedName

// Składnik (z bazy danych)
data class Skladnik(
    @SerializedName("skladnikid") val skladnikid: Int? = null,
    @SerializedName("nazwa") val nazwa: String,
    @SerializedName("jednostka") val jednostka: String,
    @SerializedName("kalorie_na_100") val kalorie_na_100: Float,
    @SerializedName("bialko") val bialko: Float? = 0f,
    @SerializedName("weglowodany") val weglowodany: Float? = 0f,
    @SerializedName("tluszcze") val tluszcze: Float? = 0f
)