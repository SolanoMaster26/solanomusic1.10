// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.data.stats

import android.content.Context
import com.music.solanomusic.auth.EncryptedPrefs
import com.music.solanomusic.data.listentogether.ListenTogether
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class SharedStreakMember(val nickname: String, val checkedInToday: Boolean, val source: String = "")
@Serializable
data class SharedStreak(val code: String, val petName: String, val members: List<SharedStreakMember>, val sharedDays: Int, val currentStreak: Int, val petLevel: Int, val checkedInToday: Boolean)
@Serializable
data class SharedStreakCredential(val code: String, val token: String, val nickname: String, val petName: String)
@Serializable
private data class CreateStreakBody(val memberId: String, val nickname: String, val petName: String, val timezone: String)
@Serializable
private data class JoinStreakBody(val memberId: String, val nickname: String)
@Serializable
private data class CheckinBody(val source: String)
@Serializable
private data class StreakAuthResponse(val code: String, val token: String, val streak: SharedStreak)

/** Shared streak secrets stay in Android's encrypted preferences. */
object SharedStreaks {
    private const val PREFS = "sol_shared_streaks_secure"
    private const val KEY_MEMBER = "member_id"
    private const val KEY_CREDENTIALS = "credentials"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val client by lazy { OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build() }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    fun saved(context: Context): List<SharedStreakCredential> = runCatching {
        val prefs = prefs(context) ?: return emptyList()
        json.decodeFromString(ListSerializer(SharedStreakCredential.serializer()), prefs.getString(KEY_CREDENTIALS, "[]") ?: "[]")
    }.getOrDefault(emptyList())

    suspend fun create(context: Context, nickname: String, petName: String): SharedStreak = withContext(Dispatchers.IO) {
        val prefs = prefs(context) ?: error("No se pudo abrir el almacenamiento cifrado del teléfono.")
        val saved = saved(context)
        require(saved.size < 3) { "Puedes tener hasta 3 rachas compartidas." }
        val member = prefs.getString(KEY_MEMBER, null) ?: UUID.randomUUID().toString().also { prefs.edit().putString(KEY_MEMBER, it).commit() }
        val body = CreateStreakBody(member, nickname.trim(), petName.trim(), TimeZone.getDefault().id)
        val response = request(context, "POST", "/api/streaks", json.encodeToString(CreateStreakBody.serializer(), body))
        val auth = json.decodeFromString(StreakAuthResponse.serializer(), response)
        save(context, saved + SharedStreakCredential(auth.code, auth.token, nickname.trim(), petName.trim()))
        auth.streak
    }

    suspend fun join(context: Context, code: String, nickname: String): SharedStreak = withContext(Dispatchers.IO) {
        val prefs = prefs(context) ?: error("No se pudo abrir el almacenamiento cifrado del teléfono.")
        val saved = saved(context)
        require(saved.size < 3) { "Puedes tener hasta 3 rachas compartidas." }
        val member = prefs.getString(KEY_MEMBER, null) ?: UUID.randomUUID().toString().also { prefs.edit().putString(KEY_MEMBER, it).commit() }
        val body = JoinStreakBody(member, nickname.trim())
        val response = request(context, "POST", "/api/streaks/${code.trim().uppercase()}/join", json.encodeToString(JoinStreakBody.serializer(), body))
        val auth = json.decodeFromString(StreakAuthResponse.serializer(), response)
        save(context, saved + SharedStreakCredential(auth.code, auth.token, nickname.trim(), auth.streak.petName))
        auth.streak
    }

    suspend fun refresh(context: Context, credential: SharedStreakCredential): SharedStreak = withContext(Dispatchers.IO) {
        json.decodeFromString(SharedStreak.serializer(), request(context, "GET", "/api/streaks/${credential.code}", token = credential.token))
    }

    suspend fun checkin(context: Context, credential: SharedStreakCredential, source: String): SharedStreak = withContext(Dispatchers.IO) {
        val body = CheckinBody(source)
        json.decodeFromString(SharedStreak.serializer(), request(context, "POST", "/api/streaks/${credential.code}/checkin", json.encodeToString(CheckinBody.serializer(), body), credential.token))
    }

    private fun prefs(context: Context) = EncryptedPrefs.openSecure(context.applicationContext, PREFS)
    private fun save(context: Context, credentials: List<SharedStreakCredential>) {
        val prefs = prefs(context) ?: error("No se pudo guardar el acceso cifrado a la racha.")
        check(prefs.edit().putString(KEY_CREDENTIALS, json.encodeToString(ListSerializer(SharedStreakCredential.serializer()), credentials)).commit()) { "No se pudo guardar la racha en este teléfono." }
    }

    private fun request(context: Context, method: String, path: String, body: String? = null, token: String? = null): String {
        val base = ListenTogether.effectiveIdleServerBase().trimEnd('/')
        check(base.startsWith("https://") || base.startsWith("http://10.") || base.startsWith("http://192.168.")) { "Configura el servidor de rachas en Listen Together." }
        val builder = Request.Builder().url(base + path).header("Accept", "application/json")
        if (token != null) builder.header("Authorization", "Bearer $token")
        when (method) {
            "GET" -> builder.get()
            else -> builder.method(method, (body ?: "{}").toRequestBody(mediaType))
        }
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching { json.parseToJsonElement(text).jsonObject["message"]?.jsonPrimitive?.content }.getOrNull()
                throw IllegalStateException(message ?: "Error del servidor (${response.code}).")
            }
            return text
        }
    }
}
