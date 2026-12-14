package com.nero.musicinterface.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * Portadas de la cola. YT Music solo da su dirección (https://yt3.googleusercontent.com/…), así
 * que se descargan. Para que esto no sea una puerta a internet:
 * - solo HTTPS y solo los servidores de imágenes de Google (lista cerrada de dominios);
 * - sin seguir redirecciones (podrían llevar a otro sitio), sin cookies ni cabeceras propias;
 * - como mucho 512 KB por imagen y tiempos de espera cortos;
 * - se guardan solo en memoria (LRU de ~4 MB), nunca en disco.
 * El TLS lo negocia el sistema (TLS 1.3 en Android 17; el intercambio poscuántico, si el sistema lo tiene).
 */
internal object RemoteArt {
  private val allowedHosts = listOf(".googleusercontent.com", ".ggpht.com", ".ytimg.com")
  private const val MAX_BYTES = 512 * 1024
  private const val SIZE_PX = 144

  private val cache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
  }
  private val failed = HashSet<String>()
  private val permits = Semaphore(3)

  fun cached(uri: Uri): Bitmap? = cache.get(uri.toString())

  /** Comprueba que la dirección es una imagen de Google por HTTPS. */
  fun isAllowed(uri: Uri): Boolean {
    if (uri.scheme != "https") return false
    if (uri.userInfo != null) return false
    if (uri.port != -1 && uri.port != 443) return false
    val host = uri.host?.lowercase() ?: return false
    return allowedHosts.any { host.endsWith(it) && host.length > it.length }
  }

  /** Pide la miniatura un poco más grande (=w60-h60 → =w144-h144) para que no se vea borrosa. */
  private fun sized(url: String): String =
    url.replace(Regex("=w\\d+-h\\d+"), "=w$SIZE_PX-h$SIZE_PX")

  suspend fun load(uri: Uri): Bitmap? {
    val key = uri.toString()
    cache.get(key)?.let { return it }
    if (!isAllowed(uri) || synchronized(failed) { key in failed }) return null
    return permits.withPermit {
      cache.get(key) ?: withContext(Dispatchers.IO) { fetch(sized(key)) }?.also { cache.put(key, it) }
        ?: run { synchronized(failed) { failed += key }; null }
    }
  }

  private fun fetch(url: String): Bitmap? = runCatching {
    val conn = URL(url).openConnection() as? HttpsURLConnection ?: return null
    try {
      conn.instanceFollowRedirects = false
      conn.useCaches = false
      conn.connectTimeout = 5_000
      conn.readTimeout = 5_000
      if (conn.responseCode != 200) return null
      if (conn.contentType?.startsWith("image/") != true) return null
      if (conn.contentLengthLong > MAX_BYTES) return null
      val out = ByteArrayOutputStream()
      conn.inputStream.use { input ->
        val buf = ByteArray(16 * 1024)
        while (true) {
          val n = input.read(buf)
          if (n < 0) break
          out.write(buf, 0, n)
          if (out.size() > MAX_BYTES) return null
        }
      }
      val bytes = out.toByteArray()
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
      var sample = 1
      while (bounds.outWidth / (sample * 2) >= SIZE_PX && bounds.outHeight / (sample * 2) >= SIZE_PX) sample *= 2
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    } finally {
      conn.disconnect()
    }
  }.getOrNull()
}

/** La portada de un elemento de la cola: la que trae YT Music o, si no, la descargada. */
@Composable
internal fun rememberQueueArt(bitmap: Bitmap?, uri: Uri?): ImageBitmap? {
  var art by remember(bitmap, uri) {
    mutableStateOf((bitmap ?: uri?.let(RemoteArt::cached))?.asImageBitmap())
  }
  LaunchedEffect(bitmap, uri) {
    if (art == null && uri != null) RemoteArt.load(uri)?.let { art = it.asImageBitmap() }
  }
  return art
}
