package com.securestorage.cipher

import com.securestorage.SecureStorageErrorCodes
import com.securestorage.SecureStorageException
import com.securestorage.constants.SecureStorageConstants
import java.nio.charset.StandardCharsets
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AesGcmCipherEngine {

  fun encrypt(plaintext: String, secretKey: SecretKey): ByteArray {
    val plainBytes = plaintext.toByteArray(StandardCharsets.UTF_8)

    return try {
      val cipher = Cipher.getInstance(SecureStorageConstants.CIPHER_TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, secretKey)

      val iv = cipher.iv
      val cipherText = cipher.doFinal(plainBytes)

      wipe(plainBytes)

      if (iv.size != SecureStorageConstants.GCM_IV_LENGTH_BYTES) {
        throw SecureStorageException(
          SecureStorageErrorCodes.ENCRYPTION_FAILED,
          "Generated IV length is invalid for AES-GCM.",
        )
      }

      iv + cipherText
    } catch (exception: SecureStorageException) {
      wipe(plainBytes)
      throw exception
    } catch (exception: Exception) {
      wipe(plainBytes)
      throw SecureStorageException(
        SecureStorageErrorCodes.ENCRYPTION_FAILED,
        "AES-GCM encryption failed: ${exception.message}",
        exception,
      )
    }
  }

  fun decrypt(encryptedPayload: ByteArray, secretKey: SecretKey): String {
    if (encryptedPayload.size <= SecureStorageConstants.GCM_IV_LENGTH_BYTES) {
      throw SecureStorageException(
        SecureStorageErrorCodes.DECRYPTION_FAILED,
        "Encrypted payload is too short to contain a valid IV and ciphertext.",
      )
    }

    val iv = encryptedPayload.copyOfRange(0, SecureStorageConstants.GCM_IV_LENGTH_BYTES)
    val cipherText = encryptedPayload.copyOfRange(
      SecureStorageConstants.GCM_IV_LENGTH_BYTES,
      encryptedPayload.size,
    )

    return try {
      val cipher = Cipher.getInstance(SecureStorageConstants.CIPHER_TRANSFORMATION)
      val gcmSpec = GCMParameterSpec(
        SecureStorageConstants.GCM_TAG_LENGTH_BITS,
        iv,
      )
      cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

      val plainBytes = cipher.doFinal(cipherText)
      val plaintext = String(plainBytes, StandardCharsets.UTF_8)
      wipe(plainBytes)
      plaintext
    } catch (exception: SecureStorageException) {
      throw exception
    } catch (exception: Exception) {
      throw SecureStorageException(
        SecureStorageErrorCodes.DECRYPTION_FAILED,
        "AES-GCM decryption failed. Data may be corrupted or tampered with.",
        exception,
      )
    } finally {
      wipe(iv)
      wipe(cipherText)
    }
  }

  private fun wipe(buffer: ByteArray) {
    buffer.fill(0)
  }
}
