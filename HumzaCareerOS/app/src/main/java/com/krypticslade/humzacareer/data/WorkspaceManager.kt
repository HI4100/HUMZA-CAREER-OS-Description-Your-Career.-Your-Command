package com.krypticslade.humzacareer.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class CareerWorkspace(
    val id: String,
    val name: String,
    val pinProtected: Boolean
)

/**
 * Local workspace registry. Each workspace receives its own SQLite database,
 * SharedPreferences namespace and Android Keystore alias. PINs are salted and
 * PBKDF2-hashed; the PIN itself is never persisted.
 *
 * This is on-device separation, not a cloud account or remote administrator system.
 */
class WorkspaceManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "hco_workspace_registry",
        Context.MODE_PRIVATE
    )

    init {
        if (!prefs.contains(KEY_IDS)) {
            prefs.edit()
                .putStringSet(KEY_IDS, setOf(DEFAULT_ID))
                .putString(KEY_NAME_PREFIX + DEFAULT_ID, "My Workspace")
                .putString(KEY_ACTIVE, DEFAULT_ID)
                .apply()
        }
        if (DEFAULT_ID !in (prefs.getStringSet(KEY_IDS, emptySet()) ?: emptySet())) {
            val ids = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toMutableSet()
            ids += DEFAULT_ID
            prefs.edit().putStringSet(KEY_IDS, ids).apply()
        }
    }

    @Synchronized
    fun list(): List<CareerWorkspace> {
        val ids = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toList().sorted()
        return ids.map { id ->
            CareerWorkspace(
                id = id,
                name = prefs.getString(KEY_NAME_PREFIX + id, "Workspace") ?: "Workspace",
                pinProtected = prefs.contains(KEY_SALT_PREFIX + id) && prefs.contains(KEY_HASH_PREFIX + id)
            )
        }
    }

    fun activeId(): String {
        val active = prefs.getString(KEY_ACTIVE, DEFAULT_ID) ?: DEFAULT_ID
        return if (list().any { it.id == active }) active else DEFAULT_ID
    }

    @Synchronized
    fun setActive(id: String) {
        require(list().any { it.id == id }) { "Workspace not found." }
        prefs.edit().putString(KEY_ACTIVE, id).apply()
    }

    @Synchronized
    fun create(name: String, pin: String): CareerWorkspace {
        val cleanName = name.trim()
        require(cleanName.length in 2..40) { "Enter a workspace name between 2 and 40 characters." }
        require(pin.matches(Regex("\\d{6,12}"))) { "Workspace PIN must contain 6 to 12 digits." }
        val id = UUID.randomUUID().toString().replace("-", "")
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(pin, salt)
        val ids = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toMutableSet()
        ids += id
        prefs.edit()
            .putStringSet(KEY_IDS, ids)
            .putString(KEY_NAME_PREFIX + id, cleanName)
            .putString(KEY_SALT_PREFIX + id, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH_PREFIX + id, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
        return CareerWorkspace(id, cleanName, true)
    }

    fun requiresPin(id: String): Boolean =
        list().firstOrNull { it.id == id }?.pinProtected == true

    fun verifyPin(id: String, pin: String): Boolean {
        if (id == DEFAULT_ID) return true
        val saltText = prefs.getString(KEY_SALT_PREFIX + id, null) ?: return false
        val hashText = prefs.getString(KEY_HASH_PREFIX + id, null) ?: return false
        return runCatching {
            val salt = Base64.decode(saltText, Base64.NO_WRAP)
            val expected = Base64.decode(hashText, Base64.NO_WRAP)
            MessageDigest.isEqual(expected, derive(pin, salt))
        }.getOrDefault(false)
    }

    @Synchronized
    fun rename(id: String, name: String) {
        require(list().any { it.id == id }) { "Workspace not found." }
        val cleanName = name.trim()
        require(cleanName.length in 2..40) { "Enter a workspace name between 2 and 40 characters." }
        prefs.edit().putString(KEY_NAME_PREFIX + id, cleanName).apply()
    }

    @Synchronized
    fun delete(id: String, pin: String): Boolean {
        require(id != DEFAULT_ID) { "The primary workspace cannot be deleted." }
        if (!verifyPin(id, pin)) return false
        val ids = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toMutableSet()
        if (!ids.remove(id)) return false
        prefs.edit()
            .putStringSet(KEY_IDS, ids)
            .remove(KEY_NAME_PREFIX + id)
            .remove(KEY_SALT_PREFIX + id)
            .remove(KEY_HASH_PREFIX + id)
            .putString(KEY_ACTIVE, DEFAULT_ID)
            .apply()
        return true
    }

    fun preferencesName(id: String): String =
        if (id == DEFAULT_ID) "humza_settings" else "humza_settings_$id"

    fun databaseName(id: String): String =
        if (id == DEFAULT_ID) "humza_career_os.db" else "hco_$id.db"

    fun secretPreferencesName(id: String): String =
        if (id == DEFAULT_ID) "secure_settings" else "secure_settings_$id"

    fun secretKeyAlias(id: String): String =
        if (id == DEFAULT_ID) "humza_career_ai_key_v1" else "hco_ai_key_$id"

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private companion object {
        const val DEFAULT_ID = "owner"
        const val KEY_IDS = "workspace_ids"
        const val KEY_ACTIVE = "active_workspace_id"
        const val KEY_NAME_PREFIX = "name_"
        const val KEY_SALT_PREFIX = "pin_salt_"
        const val KEY_HASH_PREFIX = "pin_hash_"
        const val ITERATIONS = 120_000
        const val KEY_BITS = 256
    }
}
