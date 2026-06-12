package com.wallet.provisioning

import android.content.Context
import com.securestorage.cipher.AesGcmCipherEngine
import com.wallet.WalletErrorCodes
import com.wallet.WalletException
import com.wallet.constants.WalletConstants
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.crypto.SecretKey

class TokenProvisioningFileStore(
  context: Context,
  private val cipherEngine: AesGcmCipherEngine,
) {
  private val appContext = context.applicationContext

  fun hasProvisioningFile(tokenRefId: String): Boolean =
    provisioningFile(tokenRefId).exists() && provisioningFile(tokenRefId).length() > 0L

  fun getAbsolutePath(tokenRefId: String): String =
    provisioningFile(tokenRefId).absolutePath

  fun writeEncryptedPayload(
    tokenRefId: String,
    plaintextPayload: String,
    secretKey: SecretKey,
  ) {
    val encryptedPayload = cipherEngine.encrypt(plaintextPayload, secretKey)
    val file = provisioningFile(tokenRefId)
    val parent = file.parentFile

    if (parent != null && !parent.exists() && !parent.mkdirs()) {
      wipe(encryptedPayload)
      throw WalletException(
        WalletErrorCodes.PROVISIONING_FAILED,
        "Unable to create provisioning storage directory.",
      )
    }

    try {
      FileOutputStream(file).use { output ->
        output.write(encryptedPayload)
        output.flush()
      }
    } catch (exception: Exception) {
      throw WalletException(
        WalletErrorCodes.PROVISIONING_FAILED,
        "Failed to write encrypted provisioning payload.",
        exception,
      )
    } finally {
      wipe(encryptedPayload)
    }
  }

  fun deleteProvisioningFile(tokenRefId: String) {
    val file = provisioningFile(tokenRefId)
    if (file.exists() && !file.delete()) {
      throw WalletException(
        WalletErrorCodes.PROVISIONING_FAILED,
        "Failed to delete encrypted provisioning file.",
      )
    }
  }

  fun readEncryptedPayload(tokenRefId: String): ByteArray {
    if (!hasProvisioningFile(tokenRefId)) {
      throw WalletException(
        WalletErrorCodes.PROVISIONING_FAILED,
        "No encrypted provisioning payload exists for tokenRefId=$tokenRefId",
      )
    }

    return try {
      FileInputStream(provisioningFile(tokenRefId)).use { input ->
        input.readBytes()
      }
    } catch (exception: Exception) {
      throw WalletException(
        WalletErrorCodes.PROVISIONING_FAILED,
        "Failed to read encrypted provisioning payload.",
        exception,
      )
    }
  }

  private fun provisioningFile(tokenRefId: String): File {
    val directory = File(appContext.filesDir, WalletConstants.PROVISIONING_DIRECTORY_NAME)
    val fileName =
      "${WalletConstants.PROVISIONING_FILE_PREFIX}$tokenRefId${WalletConstants.PROVISIONING_FILE_EXTENSION}"
    return File(directory, fileName)
  }

  private fun wipe(buffer: ByteArray) {
    buffer.fill(0)
  }
}
