package com.example.test
import com.google.gson.annotations.SerializedName

data class PrzepisResponse(
    // JSON: "przepisid" -> Kotlin: przepisid
    @SerializedName("przepisid")
    val przepisid: Int,

    // JSON: "nazwaprzepisu" -> Kotlin: nazwaprzepisu
    @SerializedName("nazwaprzepisu")
    val nazwaprzepisu: String,

    // JSON: "opis" -> Kotlin: opis
    // Uwaga: W Twoim JSON opis jest często null lub pusty,
    // więc w aplikacji może się nie wyświetlać, ale to nie błąd.
    @SerializedName("opis")
    val opis: String?
)