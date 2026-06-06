package com.bangtx1.navigationr.data.tiles

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.bangtx1.navigationr.domain.model.TileId
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap

class OkHttpTileRepository(
    private val client: OkHttpClient,
    private val source: TileSource,
    private val cache: TileCache,
    private val onTileReady: (() -> Unit)? = null, // notify renderer to redraw
) : TileRepository {

    // Repository coroutine scope (IO for networking/decoding)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Prevent duplicate downloads
    private val inFlight = ConcurrentHashMap<String, Job>()

    private fun key(t: TileId) = "${t.z}/${t.x}/${t.y}"

    override fun getCachedTile(tile: TileId): Bitmap? = cache.get(tile)

    override fun prefetch(tiles: List<TileId>) {
        for (t in tiles) {
            if (cache.get(t) != null) continue
            val k = key(t)
            if (inFlight.containsKey(k)) continue

            val job = scope.launch {
                try {
                    val bmp = downloadAndDecode(t)
                    if (bmp != null) {
                        cache.put(t, bmp)
                        Log.i("TileRepo", "PUT ${t.z}/${t.x}/${t.y} cacheNow=${cache.get(t) != null}")
                        withContext(Dispatchers.Main.immediate) {
                            onTileReady?.invoke()
                        }
                    }
                } catch (t: Throwable) {
//                    Log.e("TileRepo", "prefetch failed for ${t.z}/${t.x}/${t.y}", t)
                } finally {
                    inFlight.remove(k)
                }
            }
            inFlight[k] = job
        }
    }

    /** Optional: call when app stops to cancel in-flight downloads */
    fun close() {
        scope.cancel("OkHttpTileRepository closed")
    }

    private fun downloadAndDecode(tile: TileId): Bitmap? {
        val url = source.url(tile)
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "NavigationR-AAOS/1.0 (com.bangtx1.navigationr)")
            .build()

        client.newCall(req).execute().use { resp ->
            val code = resp.code
            if (!resp.isSuccessful) {
                Log.w("TileRepo", "HTTP $code for tile=${tile.z}/${tile.x}/${tile.y} url=$url")
                return null
            }
            val bytes = resp.body?.bytes() ?: return null

            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            if (bmp != null) {
                Log.i("TileRepo", "OK tile=${tile.z}/${tile.x}/${tile.y} bytes=${bytes.size} bmp=${bmp.width}x${bmp.height}")
            }
            return bmp
        }
    }
}