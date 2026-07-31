package com.example.test

data class WpisDziennikaRequest(
    val user_id: Int,
    val ilosc: Float,
    val skladnik_id: Int?,
    val przepis_id: Int?
)
