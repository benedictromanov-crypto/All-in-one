package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class VaultEntry(
    val id: String,
    val serviceName: String,
    val username: String,
    val password: String,
    val url: String = "",
    val category: String = "Geral",
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
private data class VaultStoreBlob(
    val entries: List<VaultEntry> = emptyList(),
    val pinHash: String? = null,
    val pinSalt: String? = null
)

@Serializable
private data class EncryptedBackupPayload(
    val version: Int = 1,
    val saltBase64: String,
    val ivBase64: String,
    val cipherBase64: String
)

class VaultCrypto(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val keyAlias = "central_vault_aes256_v1"
    private val gcmTagBits = 128

    private fun vaultFile(uid: String): File {
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(context.filesDir, "vault_${safeUid}.enc")
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptWithKeystore(plainBytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainBytes)
        return byteArrayOf(iv.size.toByte()) + iv + encrypted
    }

    private fun decryptWithKeystore(blob: ByteArray): ByteArray {
        if (blob.size < 2) return ByteArray(0)
        val ivLen = blob[0].toInt() and 0xFF
        if (blob.size < 1 + ivLen + 16) return ByteArray(0)
        val iv = blob.copyOfRange(1, 1 + ivLen)
        val cipherText = blob.copyOfRange(1 + ivLen, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(), GCMParameterSpec(gcmTagBits, iv))
        return cipher.doFinal(cipherText)
    }

    // Falha de leitura NÃO pode virar cofre vazio, senão a próxima gravação apaga as senhas
    private fun loadBlob(uid: String): VaultStoreBlob {
        val file = vaultFile(uid)
        if (!file.exists()) return VaultStoreBlob()
        return try {
            json.decodeFromString<VaultStoreBlob>(decryptWithKeystore(file.readBytes()).decodeToString())
        } catch (e: Exception) {
            throw IllegalStateException("Não foi possível ler o cofre. O arquivo foi preservado.", e)
        }
    }

    private fun saveBlob(uid: String, blob: VaultStoreBlob) {
        val raw = json.encodeToString(blob).encodeToByteArray()
        val target = vaultFile(uid)
        val temp = File(target.parentFile, target.name + ".tmp")
        temp.writeBytes(encryptWithKeystore(raw))
        check(temp.renameTo(target)) { "Não foi possível salvar o cofre." }
    }

    fun hasMasterPin(uid: String): Boolean = try {
        val blob = loadBlob(uid)
        !blob.pinHash.isNullOrBlank() && !blob.pinSalt.isNullOrBlank()
    } catch (_: IllegalStateException) {
        true // existe um cofre; não oferecer "criar PIN" por cima dele
    }

    fun setMasterPin(uid: String, pin: String) {
        require(pin.length >= 4) { "O PIN mestre deve ter pelo menos 4 caracteres." }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPin(pin, salt)
        val current = loadBlob(uid)
        saveBlob(
            uid,
            current.copy(
                pinHash = Base64.encodeToString(hash, Base64.NO_WRAP),
                pinSalt = Base64.encodeToString(salt, Base64.NO_WRAP)
            )
        )
    }

    fun verifyMasterPin(uid: String, pin: String): Boolean {
        val blob = loadBlob(uid)
        val storedHash = blob.pinHash ?: return false
        val storedSalt = blob.pinSalt ?: return false
        val salt = Base64.decode(storedSalt, Base64.NO_WRAP)
        val expected = Base64.decode(storedHash, Base64.NO_WRAP)
        val candidate = hashPin(pin, salt)
        return MessageDigest.isEqual(expected, candidate)
    }

    fun getEntries(uid: String): List<VaultEntry> = loadBlob(uid).entries

    fun saveEntries(uid: String, entries: List<VaultEntry>) {
        val current = loadBlob(uid)
        saveBlob(uid, current.copy(entries = entries))
    }

    fun exportEncryptedBackup(uid: String, passphrase: String): String {
        require(passphrase.length >= 6) { "Use uma frase-chave de pelo menos 6 caracteres." }
        val entries = getEntries(uid)
        val plain = json.encodeToString(entries).encodeToByteArray()
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val key = derivePassphraseKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plain)
        return json.encodeToString(
            EncryptedBackupPayload(
                saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
                ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
                cipherBase64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            )
        )
    }

    fun importEncryptedBackup(uid: String, backupJson: String, passphrase: String): Int {
        val payload = json.decodeFromString<EncryptedBackupPayload>(backupJson)
        val salt = Base64.decode(payload.saltBase64, Base64.NO_WRAP)
        val iv = Base64.decode(payload.ivBase64, Base64.NO_WRAP)
        val cipherBytes = Base64.decode(payload.cipherBase64, Base64.NO_WRAP)
        val key = derivePassphraseKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(gcmTagBits, iv))
        val plain = cipher.doFinal(cipherBytes).decodeToString()
        val imported = json.decodeFromString<List<VaultEntry>>(plain)
        val existing = getEntries(uid).associateBy { it.id }.toMutableMap()
        imported.forEach { existing[it.id] = it }
        saveEntries(uid, existing.values.sortedByDescending { it.updatedAtMillis })
        return imported.size
    }

    fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticateBiometric(
        activity: FragmentActivity,
        title: String = "Desbloquear Cofre Central",
        subtitle: String = "Confirme sua identidade para acessar suas credenciais",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(promptInfo)
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(pin.toCharArray(), salt, 65_536, 256)
        return factory.generateSecret(spec).encoded
    }

    private fun derivePassphraseKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65_536, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }
}
