package com.example.test

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

// --- MODELE DANYCH ---


// Składnik w przepisie (do wysyłania)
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
    @SerializedName("skladnik_id") val skladnik_id: Int,
    @SerializedName("ilosc") val ilosc: Float
)
data class NowyPrzepisZSkladnikamiRequest(
    val nazwa: String,
    val opis: String = "",
    val skladniki: List<SkladnikWPrzepisieRequest>
)
// --- INTERFEJS API ---
interface ApiService {

    // SKŁADNIKI
    @GET("skladniki")
    fun pobierzSkladniki(): Call<List<Skladnik>>
    @POST("dziennik")
    fun dodajWpisDoDziennika(@Body wpis: NowyWpisDziennika): Call<BackendIdResponse>
    @POST("skladniki")
    // ZMIANA: Zamiast Call<Any> musi być Call<BackendIdResponse>
    fun dodajSkladnik(@Body skladnik: Skladnik): Call<BackendIdResponse>

    // PRZEPISY
    @GET("przepisy")
    fun pobierzPrzepisy(): Call<List<PrzepisResponse>>

    @POST("przepisy")
    fun stworzPrzepisZSkladnikami(@Body przepis: NowyPrzepisZSkladnikamiRequest): Call<BackendIdResponse>

    @GET("przepisy/{id}")
    // ZMIANA: Zamiast Call<Any> musi być Call<PrzepisSzczegoly>
    fun pobierzPrzepisSzczegoly(@Path("id") przepisId: Int): Call<PrzepisSzczegoly>

    @PUT("przepisy/{id}")
    fun aktualizujPrzepis(@Path("id") id: Int, @Body request: NowyPrzepisZSkladnikamiRequest): Call<BackendIdResponse>

    @DELETE("przepisy/{id}")
    fun usunPrzepis(@Path("id") id: Int): Call<BackendIdResponse>

    @GET("dziennik/{user_id}/dzis")
    fun pobierzPodsumowanieDzis(@Path("user_id") userId: Int): Call<PodsumowanieDzienne>

    @GET("dziennik/{user_id}/cele")
    fun pobierzCeleDzienne(@Path("user_id") userId: Int): Call<CeleDzienne>

    @PUT("uzytkownicy/{user_id}/cele")
    fun aktualizujCeleDzienne(
        @Path("user_id") userId: Int,
        @Body cele: CeleDzienne
    ): Call<BackendIdResponse>

    @GET("dziennik/{user_id}")
    fun pobierzDziennik(
        @Path("user_id") userId: Int,
        @Query("dni") dni: Int = 30
    ): Call<List<WpisDziennika>>


    @PUT("dziennik/{wpis_id}")
    fun aktualizujWpisDziennika(
        @Path("wpis_id") wpisId: Int,
        @Body wpis: NowyWpisDziennika
    ): Call<BackendIdResponse>

    @DELETE("dziennik/{wpis_id}")
    fun usunWpisDziennika(@Path("wpis_id") wpisId: Int): Call<BackendIdResponse>

}




// --- RETROFIT CLIENT ---

