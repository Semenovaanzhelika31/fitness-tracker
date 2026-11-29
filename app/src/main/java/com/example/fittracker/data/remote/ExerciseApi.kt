package com.example.fittracker.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/** Открытый REST API каталога упражнений wger (https://wger.de/api/v2/). */
interface ExerciseApi {
    @GET("exerciseinfo/")
    suspend fun getExercises(
        @Query("language") language: Int = LANGUAGE_ENGLISH,
        @Query("limit") limit: Int = 30
    ): ExerciseInfoResponse

    /** Список языков сервера: нужен, чтобы узнать id русского языка. */
    @GET("language/")
    suspend fun getLanguages(@Query("limit") limit: Int = 50): LanguageResponse

    companion object {
        const val LANGUAGE_ENGLISH = 2

        /** Запасное значение, если список языков получить не удалось. */
        const val LANGUAGE_RUSSIAN_DEFAULT = 5
    }
}

data class LanguageResponse(val results: List<LanguageDto>?)

data class LanguageDto(
    val id: Int?,
    @SerializedName("short_name") val shortName: String?
)

// Все поля nullable: Gson не использует значения по умолчанию Kotlin,
// а сервер может не прислать часть данных.
data class ExerciseInfoResponse(val results: List<ExerciseInfoDto>?)

data class ExerciseInfoDto(
    val id: Long?,
    val category: CategoryDto?,
    val muscles: List<MuscleDto>?,
    val images: List<ImageDto>?,
    val videos: List<VideoDto>?,
    val translations: List<TranslationDto>?
)

data class CategoryDto(val name: String?)

data class MuscleDto(
    val name: String?,
    @SerializedName("name_en") val nameEn: String?
)

data class ImageDto(
    val image: String?,
    @SerializedName("is_main") val isMain: Boolean?
)

data class VideoDto(val video: String?)

data class TranslationDto(
    val name: String?,
    val description: String?,
    val language: Int?
)

object ApiClient {
    private const val BASE_URL = "https://wger.de/api/v2/"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val exerciseApi: ExerciseApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExerciseApi::class.java)
    }
}
