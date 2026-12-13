package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.eclipseVaultDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "eclipse_core_vault"
)

data class VaultSnapshot(
    val hasPin: Boolean,
    val hasToken: Boolean,
    val tokenMasked: String,
    val repoSettings: GitHubRepoSettings
)

/**
 * Local-only encrypted credential vault backed by Android Keystore AES-256-GCM + DataStore.
 * Stores salted SHA-256 hash of the 4-digit developer PIN and encrypted GitHub PAT.
 */
class CredentialVault(private val context: Context) {

    private object Keys {
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val ENCRYPTED_PAT = stringPreferencesKey("encrypted_pat")
        val PAT_IV = stringPreferencesKey("pat_iv")
        val PAT_HINT = stringPreferencesKey("pat_hint")
        val GH_OWNER = stringPreferencesKey("gh_owner")
        val GH_CONTROL_REPO = stringPreferencesKey("gh_control_repo")
        val GH_CONFIG_PATH = stringPreferencesKey("gh_config_path")
        val GH_BRANCH = stringPreferencesKey("gh_branch")
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "eclipse_core_pat_aes_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }

    suspend fun getSnapshot(): VaultSnapshot {
        val prefs = context.eclipseVaultDataStore.data.first()
        val hasPin = !prefs[Keys.PIN_HASH].isNullOrBlank()
        val hasToken = !prefs[Keys.ENCRYPTED_PAT].isNullOrBlank()
        val hint = prefs[Keys.PAT_HINT].orEmpty()
        val defaults = GitHubRepoSettings()
        val repoSettings = GitHubRepoSettings(
            owner = prefs[Keys.GH_OWNER]?.ifBlank { defaults.owner } ?: defaults.owner,
            controlRepo = prefs[Keys.GH_CONTROL_REPO]?.ifBlank { defaults.controlRepo } ?: defaults.controlRepo,
            configPath = prefs[Keys.GH_CONFIG_PATH]?.ifBlank { defaults.configPath } ?: defaults.configPath,
            branch = prefs[Keys.GH_BRANCH]?.ifBlank { defaults.branch } ?: defaults.branch
        )
        return VaultSnapshot(
            hasPin = hasPin,
            hasToken = hasToken,
            tokenMasked = hint,
            repoSettings = repoSettings
        )
    }

    suspend fun savePin(pin: String) {
        require(pin.length == 4 && pin.all { it.isDigit() }) {
            "PIN must be exactly 4 digits."
        }
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltBase64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashPin(pin, saltBase64)
        context.eclipseVaultDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = saltBase64
            prefs[Keys.PIN_HASH] = hash
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.eclipseVaultDataStore.data.first()
        val storedHash = prefs[Keys.PIN_HASH] ?: return false
        val storedSalt = prefs[Keys.PIN_SALT] ?: return false
        val candidateHash = hashPin(pin, storedSalt)
        return MessageDigest.isEqual(
            storedHash.toByteArray(Charsets.UTF_8),
            candidateHash.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun saveGitHubToken(rawToken: String) {
        val clean = rawToken.trim()
        if (clean.isEmpty()) {
            clearGitHubToken()
            return
        }
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val ciphertext = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv

        val hint = buildMaskedHint(clean)
        context.eclipseVaultDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_PAT] = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
            prefs[Keys.PAT_IV] = Base64.encodeToString(iv, Base64.NO_WRAP)
            prefs[Keys.PAT_HINT] = hint
        }
    }

    suspend fun readGitHubToken(): String? {
        val prefs = context.eclipseVaultDataStore.data.first()
        val encBase64 = prefs[Keys.ENCRYPTED_PAT] ?: return null
        val ivBase64 = prefs[Keys.PAT_IV] ?: return null
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ciphertext = Base64.decode(encBase64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    suspend fun clearGitHubToken() {
        context.eclipseVaultDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_PAT)
            prefs.remove(Keys.PAT_IV)
            prefs.remove(Keys.PAT_HINT)
        }
    }

    suspend fun saveRepoSettings(settings: GitHubRepoSettings) {
        context.eclipseVaultDataStore.edit { prefs ->
            prefs[Keys.GH_OWNER] = settings.owner.trim()
            prefs[Keys.GH_CONTROL_REPO] = settings.controlRepo.trim()
            prefs[Keys.GH_CONFIG_PATH] = settings.configPath.trim().trimStart('/')
            prefs[Keys.GH_BRANCH] = settings.branch.trim()
        }
    }

    suspend fun resetVault() {
        context.eclipseVaultDataStore.edit { it.clear() }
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
