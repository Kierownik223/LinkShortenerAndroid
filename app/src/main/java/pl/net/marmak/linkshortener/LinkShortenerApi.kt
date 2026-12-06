package pl.net.marmak.linkshortener

import android.os.Build
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object LinkShortenerApi {
    private const val DEFAULT_URL = "https://short.marmak.net.pl/api"
    @Volatile
    private var baseUrl = DEFAULT_URL
    @Volatile
    private var service: LinkShortenerService? = null
    private fun createService(): LinkShortenerService {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                    .newBuilder()
                    .removeHeader("User-Agent")
                    .addHeader("User-Agent", "LinkShortener/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE}; ${Build.MANUFACTURER} ${Build.MODEL})")
                    .build()

                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LinkShortenerService::class.java)
    }

    val instance: LinkShortenerService get() = service ?: synchronized(this) {
        service ?: createService().also {
            service = it
        }
    }

    suspend fun initialize(context: android.content.Context) {
        val settings = SettingsDataStore(context.applicationContext)
        val savedUrl = settings.serverUrl.first()

        setBaseUrl(savedUrl)
    }

    fun setBaseUrl(url: String, errorMessage: String = "Invalid server URL!") {
        val normalizedUrl = url.trim().let {
            if (it.endsWith("/")) it else "$it/"
        }

        require(normalizedUrl.startsWith("https://") || normalizedUrl.startsWith("http://")) {
            errorMessage
        }

        synchronized(this) {
            baseUrl = normalizedUrl
            service = createService()
        }
    }
}