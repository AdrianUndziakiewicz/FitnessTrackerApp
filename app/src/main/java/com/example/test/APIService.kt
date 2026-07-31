package com.example.test

data class WartosciMakro(
    val kcal: Float,
    val b: Float,
    val w: Float,
    val t: Float
)

data class SkladnikWPrzepisieDetale(
    val skladnikid: Int,
    val nazwa: String,
    val jednostka: String,
    val kalorie_na_100: Float,
    val bialko: Float,
    val weglowodany: Float,
    val tluszcze: Float,
    val ilosc: Float,
    val wyliczone: WartosciMakro
)

data class PrzepisSzczegoly(
    val przepis: PrzepisResponse,
    val skladniki: List<SkladnikWPrzepisieDetale>,
    val podsumowanie: WartosciMakro
)

data class SkladnikWPrzepisieRequest(
    val skladnik_id: Int,
    val ilosc: Float
)

data class NowyPrzepisZSkladnikamiRequest(
    val nazwa: String,
    val opis: String = "",
    val skladniki: List<SkladnikWPrzepisieRequest>
)
