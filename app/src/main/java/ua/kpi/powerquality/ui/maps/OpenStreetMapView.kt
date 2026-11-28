package ua.kpi.powerquality.ui.maps

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.gson.Gson
import ua.kpi.powerquality.data.energy.EnergyObject

private data class MapObjectPayload(
    val id: Long,
    val name: String,
    val type: String,
    val description: String,
    val nominalVoltageKv: Double,
    val activePowerKw: Double,
    val thdPercent: Double,
    val qualityStatus: String,
    val statusTitle: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * OpenStreetMap відображається через Leaflet у локальному HTML-файлі WebView.
 * Маркери та поточна GPS-позиція передаються у JavaScript як JSON.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OpenStreetMapView(
    objects: List<EnergyObject>,
    selectedObjectId: Long?,
    userLatitude: Double?,
    userLongitude: Double?,
    focusUserRequest: Int,
    onObjectSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val currentOnObjectSelected by rememberUpdatedState(onObjectSelected)
    val pageLoaded = remember { mutableStateOf(false) }
    val gson = remember { Gson() }
    val objectJson = remember(objects) {
        gson.toJson(objects.map { item ->
            MapObjectPayload(
                id = item.id,
                name = item.name,
                type = item.type.title,
                description = item.description,
                nominalVoltageKv = item.nominalVoltageKv,
                activePowerKw = item.activePowerKw,
                thdPercent = item.thdPercent,
                qualityStatus = item.qualityStatus,
                statusTitle = item.statusTitle,
                latitude = item.latitude,
                longitude = item.longitude
            )
        })
    }

    val bridge = remember {
        MapJavascriptBridge { selectedId -> currentOnObjectSelected(selectedId) }
    }

    val webView = remember(context) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            addJavascriptInterface(bridge, "AndroidBridge")
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    pageLoaded.value = true
                }

                // Залишаємо WebView на локальній сторінці карти; зовнішні переходи не відкриваємо всередині застосунку.
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest): Boolean {
                    return request.url.scheme != "file"
                }
            }
            loadUrl("file:///android_asset/power_quality_map.html")
        }
    }

    LaunchedEffect(
        pageLoaded.value,
        objectJson,
        selectedObjectId,
        userLatitude,
        userLongitude,
        focusUserRequest
    ) {
        if (pageLoaded.value) {
            val selectedJs = selectedObjectId?.toString() ?: "null"
            val latitudeJs = userLatitude?.toString() ?: "null"
            val longitudeJs = userLongitude?.toString() ?: "null"
            val script = "window.updateMapState($objectJson, $selectedJs, $latitudeJs, $longitudeJs, $focusUserRequest);"
            webView.evaluateJavascript(script, null)
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier
    )

    DisposableEffect(webView) {
        webView.onResume()
        onDispose {
            pageLoaded.value = false
            webView.onPause()
            webView.stopLoading()
            webView.removeJavascriptInterface("AndroidBridge")
            webView.destroy()
        }
    }
}

class MapJavascriptBridge(
    private val onObjectSelected: (Long) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onAssetSelected(id: String) {
        val parsedId = id.toLongOrNull() ?: return
        mainHandler.post { onObjectSelected(parsedId) }
    }
}
