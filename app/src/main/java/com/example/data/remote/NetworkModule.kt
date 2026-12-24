package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {
    const val USER_AGENT = "AhxanMusic/1.0 (https://ahxanmusic.app; contact@ahxanmusic.app)"

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val okHttpClient: OkHttpClient by lazy {
        val uaInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .build()
            chain.proceed(request)
        }
        OkHttpClient.Builder()
            .addInterceptor(uaInterceptor)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val audiusApi: AudiusApiService by lazy { retrofit("https://api.audius.co/").create(AudiusApiService::class.java) }
    val iTunesApi: ITunesApiService by lazy { retrofit("https://itunes.apple.com/").create(ITunesApiService::class.java) }
    val deezerApi: DeezerApiService by lazy { retrofit("https://api.deezer.com/").create(DeezerApiService::class.java) }
    val radioApi: RadioBrowserApiService by lazy { retrofit("https://de1.api.radio-browser.info/").create(RadioBrowserApiService::class.java) }
    val lrclibApi: LrclibApiService by lazy { retrofit("https://lrclib.net/").create(LrclibApiService::class.java) }
    val simpLyricsApi: SimpMusicLyricsApiService by lazy { retrofit("https://api-lyrics.simpmusic.org/").create(SimpMusicLyricsApiService::class.java) }
    val youtubeApi: YouTubeDataApiService by lazy { retrofit("https://www.googleapis.com/youtube/v3/").create(YouTubeDataApiService::class.java) }
}
