// FinTrack Android SQLCipher integration (A5-002). Owner: A5. Crypto implementation review: A9.
// Random 256-bit database key at install; SQLCipher receives the key, Android Keystore wraps it at rest.
// No custom primitives, no passphrase logging, no network.
package fintrack.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.datetime.Clock
import net.sqlcipher.database.SQLiteDatabase
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SqlCipherKeyStore(private val context: Context) {
    private val prefs by lazy { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    private val random = SecureRandom()

    fun getOrCreateDatabasePassphrase(): String {
        val wrapped = prefs.getString(KEY_WRAPPED, null)
        val iv = prefs.getString(KEY_IV, null)
        val keyBytes = if (wrapped == null || iv == null) {
            ByteArray(DB_KEY_BYTES).also(random::nextBytes).also { storeWrapped(it) }
        } else {
            unwrap(Base64.decode(wrapped, Base64.NO_WRAP), Base64.decode(iv, Base64.NO_WRAP))
        }
        return keyBytes.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }

    fun wipeLocalKeyState() {
        prefs.edit().clear().apply()
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        keyStore.deleteEntry(WRAP_KEY_ALIAS)
    }

    private fun storeWrapped(keyBytes: ByteArray) {
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateWrapKey())
        val wrapped = cipher.doFinal(keyBytes)
        prefs.edit()
            .putString(KEY_WRAPPED, Base64.encodeToString(wrapped, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    private fun unwrap(wrapped: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateWrapKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(wrapped)
    }

    private fun getOrCreateWrapKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(WRAP_KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(WRAP_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "fintrack_secure_prefs"
        const val KEY_WRAPPED = "db_key_wrapped"
        const val KEY_IV = "db_key_iv"
        const val WRAP_KEY_ALIAS = "fintrack_db_wrap_key_v1"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val AES_GCM = "AES/GCM/NoPadding"
        const val DB_KEY_BYTES = 32
    }
}

class SqlCipherDatabase(private val context: Context) {
    private val keyStore = SqlCipherKeyStore(context)

    fun open(): SQLiteDatabase {
        val file = context.getDatabasePath(DB_NAME)
        file.parentFile?.mkdirs()
        val passphrase = keyStore.getOrCreateDatabasePassphrase()
        val database = SQLiteDatabase.openOrCreateDatabase(file.absolutePath, passphrase, null)
        initialize(database)
        return database
    }

    fun wipeLocalDatabaseAndKeys() {
        keyStore.wipeLocalKeyState()
        context.deleteDatabase(DB_NAME)
        listOf("$DB_NAME-journal", "$DB_NAME-wal", "$DB_NAME-shm").forEach { context.getDatabasePath(it).delete() }
    }

    private fun initialize(database: SQLiteDatabase) {
        database.execSQL("PRAGMA foreign_keys = ON")
        database.execSQL("PRAGMA cipher_memory_security = ON")
        DatabaseSchema.createStatements.forEach(database::execSQL)
        DatabaseSchema.indexStatements.forEach(database::execSQL)
        val version = try {
            database.rawQuery("SELECT version FROM schema_meta ORDER BY rowid LIMIT 1", emptyArray()).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else null
            }
        } catch (exception: IllegalStateException) {
            throw IllegalStateException("FinTrack database metadata is unreadable", exception)
        }
        when {
            version == null -> database.execSQL("INSERT INTO schema_meta(version, applied_at) VALUES (${DatabaseSchema.SCHEMA_VERSION}, '${Clock.System.now()}')")
            version > DatabaseSchema.SCHEMA_VERSION -> throw IllegalStateException("FinTrack database was created by a newer app version")
            version < DatabaseSchema.SCHEMA_VERSION -> throw IllegalStateException("FinTrack database migration $version to ${DatabaseSchema.SCHEMA_VERSION} is not wired yet (A5-004)")
        }
    }

    private companion object {
        const val DB_NAME = "fintrack.db"
    }
}
