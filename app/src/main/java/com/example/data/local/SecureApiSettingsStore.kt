package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AuthType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.apiSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "secure_api_settings"
)

data class SecureApiSettings(
    val customBaseUrl: String = "",
    val apiKey: String = "",
    val authType: AuthType = AuthType.BEARER,
    val apiKeyHeaderName: String = "X-API-Key",
    val autoSyncActiveEnv: Boolean = true,
    val hasSavedCredentials: Boolean = false
)

class SecureApiSettingsStore(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("custom_base_url")
        val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_api_key")
        val AUTH_TYPE = stringPreferencesKey("auth_type")
        val API_KEY_HEADER = stringPreferencesKey("api_key_header")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync_active_env")
    }

    val settingsFlow: Flow<SecureApiSettings> = context.apiSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val encrypted = prefs[Keys.ENCRYPTED_API_KEY].orEmpty()
            val decryptedKey = if (encrypted.isNotBlank()) decrypt(encrypted) else ""
            val baseUrl = prefs[Keys.BASE_URL].orEmpty()
            SecureApiSettings(
                customBaseUrl = baseUrl,
                apiKey = decryptedKey,
                authType = AuthType.fromString(prefs[Keys.AUTH_TYPE] ?: AuthType.BEARER.name),
                apiKeyHeaderName = prefs[Keys.API_KEY_HEADER].orEmpty().ifBlank { "X-API-Key" },
                autoSyncActiveEnv = prefs[Keys.AUTO_SYNC] ?: true,
                hasSavedCredentials = baseUrl.isNotBlank() || decryptedKey.isNotBlank()
            )
        }

    suspend fun saveSettings(
        baseUrl: String,
        apiKey: String,
        authType: AuthType,
        apiKeyHeaderName: String,
        autoSyncActiveEnv: Boolean
    ) {
        val cleanUrl = baseUrl.trim()
        val cleanKey = apiKey.trim()
        val encryptedKey = if (cleanKey.isNotEmpty()) encrypt(cleanKey) else ""

        context.apiSettingsDataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = cleanUrl
            prefs[Keys.ENCRYPTED_API_KEY] = encryptedKey
            prefs[Keys.AUTH_TYPE] = authType.name
            prefs[Keys.API_KEY_HEADER] = apiKeyHeaderName.trim().ifBlank { "X-API-Key" }
            prefs[Keys.AUTO_SYNC] = autoSyncActiveEnv
        }
    }

    suspend fun clearApiKey() {
        context.apiSettingsDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_API_KEY)
        }
    }

    suspend fun clearAll() {
        context.apiSettingsDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + cipherBytes.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
    }

    private fun decrypt(encoded: String): String {
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 2) return ""
            val ivLen = combined[0].toInt() and 0xFF
            if (combined.size <= 1 + ivLen) return ""
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(128, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "api_pulse_keystore_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
