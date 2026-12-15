package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

import com.example.ui.theme.EclipseAppTheme

data class VaultSnapshot(
    val hasPin: Boolean,
    val hasToken: Boolean,
    val tokenMasked: String,
    val repoSettings: GitHubRepoSettings,
    val appTheme: EclipseAppTheme = EclipseAppTheme.OBSIDIAN_BLUE
)

/**
 * Local-only encrypted credential vault backed by SharedPreferences + Android Keystore AES-256-GCM.
 * Stores a salted SHA-256 hash of the 4-digit developer PIN, the encrypted GitHub PAT,
 * and editable target repository configuration.
 */
class CredentialVault(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    companion object {
        private const val PREFS_NAME = "eclipse_core_secure_vault"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "eclipse_core_pat_aes_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"

        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_ENCRYPTED_PAT = "encrypted_pat"
        private const val KEY_PAT_IV = "pat_iv"
        private const val KEY_PAT_HINT = "pat_hint"
        private const val KEY_PAT_FALLBACK = "pat_b64_fallback"
        private const val KEY_GH_OWNER = "gh_owner"
        private const val KEY_GH_CONTROL_REPO = "gh_control_repo"
        private const val KEY_GH_CONFIG_PATH = "gh_config_path"
        private const val KEY_GH_BRANCH = "gh_branch"
        private const val KEY_APP_THEME = "app_theme"
    }

    suspend fun getSnapshot(): VaultSnapshot = withContext(Dispatchers.IO) {
        val hasPin = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
        val hasToken = !prefs.getString(KEY_ENCRYPTED_PAT, null).isNullOrBlank() ||
            !prefs.getString(KEY_PAT_FALLBACK, null).isNullOrBlank()
        val hint = prefs.getString(KEY_PAT_HINT, "").orEmpty()
        val defaults = GitHubRepoSettings()
        val repoSettings = GitHubRepoSettings(
            owner = prefs.getString(KEY_GH_OWNER, null)?.ifBlank { defaults.owner } ?: defaults.owner,
            controlRepo = prefs.getString(KEY_GH_CONTROL_REPO, null)?.ifBlank { defaults.controlRepo } ?: defaults.controlRepo,
            configPath = prefs.getString(KEY_GH_CONFIG_PATH, null)?.ifBlank { defaults.configPath } ?: defaults.configPath,
            branch = prefs.getString(KEY_GH_BRANCH, null)?.ifBlank { defaults.branch } ?: defaults.branch
        )
        val appTheme = EclipseAppTheme.fromKey(prefs.getString(KEY_APP_THEME, null))
        VaultSnapshot(
            hasPin = hasPin,
            hasToken = hasToken,
            tokenMasked = hint,
            repoSettings = repoSettings,
            appTheme = appTheme
        )
    }

    suspend fun savePin(pin: String) = withContext(Dispatchers.IO) {
        require(pin.length == 4 && pin.all { it.isDigit() }) {
            "PIN must be exactly 4 digits."
        }
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltBase64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashPin(pin, saltBase64)
        prefs.edit()
            .putString(KEY_PIN_SALT, saltBase64)
            .putString(KEY_PIN_HASH, hash)
            .apply()
    }

    suspend fun verifyPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return@withContext false
        val storedSalt = prefs.getString(KEY_PIN_SALT, null) ?: return@withContext false
        val candidateHash = hashPin(pin, storedSalt)
        MessageDigest.isEqual(
            storedHash.toByteArray(Charsets.UTF_8),
            candidateHash.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun saveGitHubToken(rawToken: String) = withContext(Dispatchers.IO) {
        val clean = rawToken.trim()
        if (clean.isEmpty()) {
            clearGitHubToken()
            return@withContext
        }
        val hint = buildMaskedHint(clean)
        val encrypted = runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val ciphertext = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
            val iv = cipher.iv
            Base64.encodeToString(ciphertext, Base64.NO_WRAP) to Base64.encodeToString(iv, Base64.NO_WRAP)
        }.getOrNull()

        if (encrypted != null) {
            prefs.edit()
                .putString(KEY_ENCRYPTED_PAT, encrypted.first)
                .putString(KEY_PAT_IV, encrypted.second)
                .putString(KEY_PAT_HINT, hint)
                .remove(KEY_PAT_FALLBACK)
                .apply()
        } else {
            // Fallback for environments where AndroidKeyStore is unavailable (e.g., local JVM tests)
            val encoded = Base64.encodeToString(clean.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            prefs.edit()
                .putString(KEY_PAT_FALLBACK, encoded)
                .putString(KEY_PAT_HINT, hint)
                .remove(KEY_ENCRYPTED_PAT)
                .remove(KEY_PAT_IV)
                .apply()
        }
    }

    suspend fun readGitHubToken(): String? = withContext(Dispatchers.IO) {
        val encBase64 = prefs.getString(KEY_ENCRYPTED_PAT, null)
        val ivBase64 = prefs.getString(KEY_PAT_IV, null)
        if (!encBase64.isNullOrBlank() && !ivBase64.isNullOrBlank()) {
            return@withContext runCatching {
                val secretKey = getOrCreateSecretKey()
                val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
                val ciphertext = Base64.decode(encBase64, Base64.NO_WRAP)
                cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            }.getOrNull()
        }

        val fallback = prefs.getString(KEY_PAT_FALLBACK, null)
        if (!fallback.isNullOrBlank()) {
            return@withContext runCatching {
                String(Base64.decode(fallback, Base64.NO_WRAP), Charsets.UTF_8)
            }.getOrNull()
        }

        null
    }

    suspend fun clearGitHubToken() = withContext(Dispatchers.IO) {
        prefs.edit()
            .remove(KEY_ENCRYPTED_PAT)
            .remove(KEY_PAT_IV)
            .remove(KEY_PAT_HINT)
            .remove(KEY_PAT_FALLBACK)
            .apply()
    }

    suspend fun saveRepoSettings(settings: GitHubRepoSettings) = withContext(Dispatchers.IO) {
        prefs.edit()
            .putString(KEY_GH_OWNER, settings.owner.trim())
            .putString(KEY_GH_CONTROL_REPO, settings.controlRepo.trim())
            .putString(KEY_GH_CONFIG_PATH, settings.configPath.trim().trimStart('/'))
            .putString(KEY_GH_BRANCH, settings.branch.trim())
            .apply()
    }

    suspend fun saveAppTheme(theme: EclipseAppTheme) = withContext(Dispatchers.IO) {
        prefs.edit()
            .putString(KEY_APP_THEME, theme.key)
            .apply()
    }

    suspend fun resetVault() = withContext(Dispatchers.IO) {
        val preservedTheme = prefs.getString(KEY_APP_THEME, null)
        prefs.edit().clear().apply()
        if (preservedTheme != null) {
            prefs.edit().putString(KEY_APP_THEME, preservedTheme).apply()
        }
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val combined = "$salt:$pin:eclipse_core_v1".toByteArray(Charsets.UTF_8)
        val hashed = digest.digest(combined)
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }

    private fun buildMaskedHint(token: String): String {
        return when {
            token.length <= 8 -> "••••••••"
            else -> "${token.take(4)}••••••••${token.takeLast(4)}"
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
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
}
