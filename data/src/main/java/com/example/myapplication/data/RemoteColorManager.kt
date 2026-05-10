package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class RemoteColorConfig(
    val version: Int = 0,
    val light: Map<String, String> = emptyMap(),
    val dark: Map<String, String> = emptyMap(),
)

/**
 * 从远程 PHP 服务器获取颜色配置，缓存到本地 SharedPreferences。
 * 启动时先加载缓存，再异步拉取最新版本（version 更高时才更新）。
 */
object RemoteColorManager {

    private const val PREFS_NAME = "remote_color_prefs"
    private const val KEY_CACHE = "color_cache"

    /** 将此改为你自己的服务器地址 */
    var serverUrl: String = "https://your-server.com/colors.php"

    private lateinit var prefs: SharedPreferences
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _config = MutableStateFlow(RemoteColorConfig())
    val config: StateFlow<RemoteColorConfig> = _config.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadCache()
        scope.launch { fetch() }
    }

    /** 从 SharedPreferences 加载缓存的颜色 */
    private fun loadCache() {
        val json = prefs.getString(KEY_CACHE, null) ?: return
        try {
            _config.value = parseJson(json)
        } catch (_: Exception) {
            // 解析失败则用默认值
        }
    }

    /** 从服务器拉取最新颜色 */
    suspend fun fetch() {
        try {
            val url = URL(serverUrl)
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 5000
            conn.readTimeout = 5000

            val reader = BufferedReader(InputStreamReader(conn.inputStream))
            val json = reader.readText()
            reader.close()

            val parsed = parseJson(json)
            if (parsed.version > _config.value.version) {
                _config.value = parsed
                prefs.edit().putString(KEY_CACHE, json).apply()
            }
        } catch (_: Exception) {
            // 网络失败则继续用缓存
        }
    }

    /** 解析 JSON → RemoteColorConfig */
    private fun parseJson(json: String): RemoteColorConfig {
        val root = JSONObject(json)
        val version = root.optInt("version", 0)
        return RemoteColorConfig(
            version = version,
            light = parseColorMap(root.optJSONObject("light")),
            dark = parseColorMap(root.optJSONObject("dark")),
        )
    }

    private fun parseColorMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val map = LinkedHashMap<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key] = obj.getString(key)
        }
        return map
    }
}
