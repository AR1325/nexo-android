package app.nexo.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Local-only encrypted storage. The AES-256 key lives in Android Keystore and is never
 * exported with the encrypted vault file. Account credentials are only serialized
 * inside the authenticated AES-GCM ciphertext.
 */
class VaultRepository(context: Context) {
    private val vaultFile = File(context.filesDir, "nexo-vault.bin")
    private val temporaryFile = File(context.filesDir, "nexo-vault.tmp")

    @Synchronized
    fun load(): Vault {
        if (!vaultFile.exists()) return Vault.initial().also(::save)
        val bytes = vaultFile.readBytes()
        require(bytes.size > HEADER.size + IV_LENGTH + 16) { "La bóveda está incompleta." }
        require(bytes.copyOfRange(0, HEADER.size).contentEquals(HEADER)) { "Formato de bóveda no reconocido." }
        val iv = bytes.copyOfRange(HEADER.size, HEADER.size + IV_LENGTH)
        val encrypted = bytes.copyOfRange(HEADER.size + IV_LENGTH, bytes.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        return Vault.fromJson(String(cipher.doFinal(encrypted), Charsets.UTF_8))
    }

    @Synchronized
    fun save(vault: Vault) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(vault.toJson().toByteArray(Charsets.UTF_8))
        val payload = HEADER + cipher.iv + encrypted
        FileOutputStream(temporaryFile).use { stream ->
            stream.write(payload)
            stream.fd.sync()
        }
        try {
            Files.move(
                temporaryFile.toPath(),
                vaultFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: Exception) {
            Files.move(temporaryFile.toPath(), vaultFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "nexo.vault.aes256.v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
        const val TAG_LENGTH_BITS = 128
        val HEADER = byteArrayOf('N'.code.toByte(), 'X'.code.toByte(), 'O'.code.toByte(), '1'.code.toByte())
    }
}
