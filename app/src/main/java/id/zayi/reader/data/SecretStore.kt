package id.zayi.reader.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Server address and login token live here and nowhere else.
 * With no saved address, the usual address is used (see
 * ServerAddress.kt), so sign-in needs an ID and password only.
 * A saved different address is kept and used as is.
 * The token is encrypted with an Android Keystore AES-GCM key.
 * The plain value never touches disk.
 */
class SecretStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("zayi_secrets", Context.MODE_PRIVATE)

    var serverUrl: String
        get() = resolveServerUrl(prefs.getString(KEY_SERVER, ""))
        set(value) { prefs.edit().putString(KEY_SERVER, value.trim().trimEnd('/')).apply() }

    /** The saved address as stored, before the usual one fills in. */
    val savedServerUrl: String
        get() = prefs.getString(KEY_SERVER, "") ?: ""

    var token: String
        get() = prefs.getString(KEY_TOKEN, null)?.let { decrypt(it) } ?: ""
        set(value) {
            if (value.isBlank()) prefs.edit().remove(KEY_TOKEN).apply()
            else prefs.edit().putString(KEY_TOKEN, encrypt(value.trim())).apply()
        }

    /**
     * Signed-in ID from an ID and password login. Empty for a token
     * login. An ID is not a secret, so it is stored plain for Settings.
     * The password is never stored anywhere.
     */
    var username: String
        get() = prefs.getString(KEY_USERNAME, "") ?: ""
        set(value) {
            if (value.isBlank()) prefs.edit().remove(KEY_USERNAME).apply()
            else prefs.edit().putString(KEY_USERNAME, value.trim()).apply()
        }

    /** Stable per-install id, sent with progress writes. Not a secret. */
    val deviceId: String
        get() = prefs.getString(KEY_DEVICE, null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString(KEY_DEVICE, it).apply()
        }

    val isLoggedIn: Boolean get() = serverUrl.isNotBlank() && token.isNotBlank()

    /**
     * Sign out on this device. The saved server address stays, so a
     * different address set under Advanced is not lost.
     */
    fun clearLogin() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_USERNAME).apply()
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + body, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String = try {
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = raw.copyOfRange(0, 12)
        val body = raw.copyOfRange(12, raw.size)
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(body), Charsets.UTF_8)
    } catch (e: Exception) {
        "" // Key lost or data corrupt: force a fresh login, never crash.
    }

    private companion object {
        const val KEY_SERVER = "server_url"
        const val KEY_TOKEN = "token_enc"
        const val KEY_USERNAME = "username"
        const val KEY_DEVICE = "device_id"
        const val KEY_ALIAS = "zayi_token_key"
        const val TRANSFORM = "AES/GCM/NoPadding"
    }
}
