package com.example.util

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import java.security.MessageDigest

object CryptoUtils {
    private const val ALGORITHM = "AES/CBC/PKCS5Padding"
    private const val FIXED_SALT = "WearOSCloudSyncSecureSalt"

    // Derive a 256-bit AES key from the PIN code or session passphrase
    private fun deriveKey(passphrase: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
        val saltedPhrase = passphrase + FIXED_SALT
        val keyBytes = digest.digest(saltedPhrase.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    /**
     * Encrypts the plaintext using AES-256 CBC.
     */
    fun encrypt(plainText: String, keyPhrase: String): String {
        if (keyPhrase.isEmpty()) return plainText
        return try {
            val keySpec = deriveKey(keyPhrase)
            val cipher = Cipher.getInstance(ALGORITHM)
            // A simple static IV for the demo to keep decryption consistent
            val iv = ByteArray(16) { 0 }
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, IvParameterSpec(iv))
            val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            "ERROR_ENCRIPTACION[${e.localizedMessage}]"
        }
    }

    /**
     * Decrypts the cipher text using AES-256 CBC.
     */
    fun decrypt(encryptedText: String, keyPhrase: String): String {
        if (keyPhrase.isEmpty()) return encryptedText
        return try {
            val keySpec = deriveKey(keyPhrase)
            val cipher = Cipher.getInstance(ALGORITHM)
            val iv = ByteArray(16) { 0 }
            cipher.init(Cipher.DECRYPT_MODE, keySpec, IvParameterSpec(iv))
            val decodedBytes = Base64.decode(encryptedText, Base64.NO_WRAP)
            val decryptedBytes = cipher.doFinal(decodedBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            "ERROR_DECIFRADO"
        }
    }
}
