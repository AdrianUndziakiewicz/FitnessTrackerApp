package com.example.test

data class SkladnikSzczegoly(
    val skladnikid: Int,
    val nazwa: String,
    val jednostka: String,
    val kalorie_na_100: Float? = null,
    val bialko: Float? = null,
    val weglowodany: Float? = null,
    val tluszcze: Float? = null,
    val ilosc: Float,
    val wyliczone: Makroskładniki
)

data class Makroskładniki(
    val kcal: Float,
    val b: Float,
    val w: Float,
    val t: Float
)

data class SkladnikWPrzepisie(
    val skladnikid: Int,
    val nazwa: String,
    val jednostka: String,
    val kalorie_na_100: Float,
    val bialko: Float,
    val tluszcze: Float,
    val weglowodany: Float,
    val ilosc: Float,
    val wyliczone: WartosciOdzywnce
)

data class PodsumowanieMakro(
    val kcal: Float,
    val bialko: Float,
    val weglowodany: Float,
    val tluszcze: Float
)

data class WartosciOdzywnce(
    val kcal: Float,
    val b: Float,
    val t: Float,
    val w: Float
)

data class PodsumowanieDzienne(
    val data: String,
    val podsumowanie: PodsumowanieMakro
)

data class CeleDzienne(
    val cel_kcal: Float,
    val cel_bialko: Float,
    val cel_weglowodany: Float,
    val cel_tluszcze: Float
)

data class NowyWpisDziennika(
    val user_id: Int,
    val ilosc: Float,
    val skladnik_id: Int? = null,
    val przepis_id: Int? = null
)

data class WpisDziennika(
    val wpisid: Int,
    val data: String,
    val czas: String,
    val typ: String,
    val nazwa: String,
    val ilosc: Float,
    val jednostka: String,
    val skladnik_id: Int?,
    val przepis_id: Int?,
    val makro: WartosciOdzywnce
)
