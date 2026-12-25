package com.larrysuarez.sirca.acceso.datos.remotos

import android.os.SystemClock
import com.larrysuarez.sirca.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject

/** Sesión remota en memoria. No se guardan contraseñas ni tokens en preferencias. */
class AutenticacionSupabase {
    private data class Sesion(val token: String, val vence: Long)
    @Volatile private var sesion: Sesion? = null

    fun activa(): Boolean = sesion?.let { SystemClock.elapsedRealtime() < it.vence } == true

    fun cerrar() { sesion = null }

    fun ingresar(email: String, password: String) {
        cerrar()
        val body = JSONObject().put("email", email).put("password", password)
        val respuesta = JSONObject(solicitar("/auth/v1/token?grant_type=password", "POST", body.toString()))
        val token = respuesta.getString("access_token")
        val segundos = respuesta.getLong("expires_in")
        require(token.isNotBlank() && segundos > 30 && segundos <= 86400)
        sesion = Sesion(token, SystemClock.elapsedRealtime() + (segundos - 30) * 1000)
    }

    /** RLS limita las filas al usuario del JWT. La caja y el documento deben coincidir. */
    fun autoriza(dni: String, caja: String): Boolean {
        val actual = sesion ?: return false
        if (!activa()) return false
        val filas = JSONArray(solicitar(
            "/rest/v1/membresias_auth?select=dni,caja&activo=eq.true", "GET", null, actual.token
        ))
        if (sesion !== actual || !activa()) return false
        for (i in 0 until filas.length()) {
            val fila = filas.getJSONObject(i)
            if (fila.getString("dni") == dni.trim() && fila.getString("caja") == caja.trim()) return true
        }
        return false
    }

    private fun solicitar(path: String, method: String, body: String?, token: String? = null): String {
        val base = BuildConfig.SUPABASE_URL.trimEnd('/')
        val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        val uri = java.net.URI.create(base)
        require(uri.scheme == "https" && uri.host != null && uri.userInfo == null &&
            uri.query == null && uri.fragment == null && (uri.path.isNullOrEmpty() || uri.path == "/"))
        require(key.isNotBlank() && !key.startsWith("sb_secret_") && !key.startsWith("sbp_") &&
            !key.contains("service_role", ignoreCase = true))
        val conexion = URL(base + path).openConnection() as HttpURLConnection
        try {
            conexion.instanceFollowRedirects = false
            conexion.requestMethod = method
            conexion.connectTimeout = 15000
            conexion.readTimeout = 15000
            conexion.useCaches = false
            conexion.setRequestProperty("apikey", key)
            conexion.setRequestProperty("Accept", "application/json")
            if (token != null) conexion.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                conexion.doOutput = true
                conexion.setRequestProperty("Content-Type", "application/json")
                conexion.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            check(conexion.responseCode in 200..299) { "No se pudo validar el acceso remoto." }
            return conexion.inputStream.bufferedReader().use { reader ->
                val resultado = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val cantidad = reader.read(buffer)
                    if (cantidad < 0) break
                    check(resultado.length + cantidad <= 1024 * 1024)
                    resultado.append(buffer, 0, cantidad)
                }
                resultado.toString()
            }
        } finally {
            conexion.disconnect()
        }
    }
}
