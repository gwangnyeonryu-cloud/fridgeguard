package com.fridgeguard.app

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** 바코드 번호로 제품 이름을 찾아요: 식품안전나라(키가 있을 때) → Open Food Facts */
object ProductLookup {

    fun find(ctx: Context, code: String): String? {
        if (code.isEmpty() || !code.all { it.isDigit() }) return null

        val key = Store.prefs(ctx).getString(Store.KEY_API, "")?.trim().orEmpty()
        if (key.isNotEmpty()) {
            try {
                val k = URLEncoder.encode(key, "UTF-8")
                val json = JSONObject(get("http://openapi.foodsafetykorea.go.kr/api/$k/C005/json/1/1/BAR_CD=$code"))
                val row = json.optJSONObject("C005")?.optJSONArray("row")?.optJSONObject(0)
                val name = clean(row?.optString("PRDLST_NM"))
                if (name != null) return name
            } catch (_: Exception) {
            }
        }

        try {
            val json = JSONObject(
                get("https://world.openfoodfacts.org/api/v2/product/$code.json?fields=product_name,product_name_ko,brands")
            )
            val p = json.optJSONObject("product") ?: return null
            val name = clean(p.optString("product_name_ko")) ?: clean(p.optString("product_name")) ?: return null
            val brand = clean(p.optString("brands")?.split(",")?.firstOrNull())
            return if (brand != null && !name.contains(brand)) "$brand $name" else name
        } catch (_: Exception) {
        }
        return null
    }

    private fun clean(s: String?): String? {
        val t = s?.trim() ?: return null
        return if (t.isEmpty() || t == "null") null else t
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 7000
        c.readTimeout = 7000
        c.setRequestProperty("User-Agent", "FridgeGuard/1.0 (Android)")
        try {
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
