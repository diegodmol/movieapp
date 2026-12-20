package com.movieapp.di

import android.util.Log
import com.movieapp.BuildConfig
import com.movieapp.data.remote.api.TmdbApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

private const val TMDB_LANGUAGE = "pt-BR"
private const val TIMEOUT_SECONDS = 15L

/** Esconde o valor da api_key em qualquer linha de log ("api_key=abc" -> "api_key=***"). */
private val API_KEY_IN_LOG = Regex("(api_key=)[^&\\s]+")

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /**
     * Adiciona a api_key e o idioma em todas as requisições (DRY: não se repete em cada endpoint).
     */
    @Provides
    @Singleton
    fun provideTmdbInterceptor(): Interceptor = Interceptor { chain ->
        val original = chain.request()
        val url = original.url.newBuilder()
            .addQueryParameter("api_key", BuildConfig.TMDB_API_KEY)
            .addQueryParameter("language", TMDB_LANGUAGE)
            .build()
        chain.proceed(original.newBuilder().url(url).build())
    }

    /**
     * Log de rede só em debug e sem vazar a api_key no Logcat.
     * Em release o nível é NONE, então nada é registrado.
     */
    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor { message ->
            Log.d("OkHttp", message.replace(API_KEY_IN_LOG, "$1***"))
        }.apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        tmdbInterceptor: Interceptor,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .addInterceptor(tmdbInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideTmdbApiService(okHttpClient: OkHttpClient): TmdbApiService =
        Retrofit.Builder()
            .baseUrl(BuildConfig.TMDB_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TmdbApiService::class.java)
}
