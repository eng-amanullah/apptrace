package com.apptrace.sample

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.apptrace.AppTrace
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.sample.data.SampleDataGenerator
import com.apptrace.sample.ui.SampleAppContent
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.Locale

class MainActivity : FragmentActivity() {
    private val demoClient by lazy {
        SampleDataGenerator.createDemoOkHttpClient()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AppTrace.init(context = this)
        SampleDataGenerator.seedDemoDatabases()

        setContent {
            var themeMode by remember { mutableStateOf(AppTraceThemeMode.SYSTEM) }

            AppTraceTheme(themeMode = themeMode) {
                val palette = LocalAppTracePalette.current
                SampleAppContent(
                    palette = palette,
                    onOpenInspector = { AppTrace.openInspector(context = this@MainActivity) },
                    onToggleTheme = {
                        themeMode = if (palette.isDark) AppTraceThemeMode.LIGHT else AppTraceThemeMode.DARK
                    },
                    onRunNetworkRequest = { _, url, method ->
                        val req = when (method.uppercase(Locale.US)) {
                            "POST" -> Request.Builder()
                                .url(url)
                                .post("""{"action":"checkout","amount":499}""".toRequestBody(SampleDataGenerator.jsonMediaType))
                                .build()
                            else -> Request.Builder().url(url).get().build()
                        }
                        demoClient.newCall(req).enqueue(object : Callback {
                            override fun onFailure(call: Call, e: IOException) {}
                            override fun onResponse(call: Call, response: Response) { response.close() }
                        })
                    },
                )
            }
        }
    }
}
