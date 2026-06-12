package com.securestorage.storage

import android.content.Context
import com.securestorage.SecureStorageErrorCodes
import com.securestorage.SecureStorageException
import com.securestorage.constants.SecureStorageConstants
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class FileStorageEvidence(
  val storageType: String,
  val filesDirectory: String,
  val absolutePath: String,
  val fileName: String,
  val fileExists: Boolean,
  val fileSizeBytes: Long,
  val lastModifiedEpochMs: Long,
  val payloadFormat: String,
  val ivLengthBytes: Int,
  val encryptedPreviewHex: String?,
)

class EncryptedFileStore(private val context: Context) {

  fun hasStoredPayload(): Boolean = payloadFile().exists() && payloadFile().length() > 0L

  fun getEvidence(): FileStorageEvidence {
    val file = payloadFile()
    val exists = file.exists() && file.length() > 0L

    return FileStorageEvidence(
      storageType = SecureStorageConstants.INTERNAL_STORAGE_TYPE,
      filesDirectory = context.filesDir.absolutePath,
      absolutePath = file.absolutePath,
      fileName = SecureStorageConstants.ENCRYPTED_PAYLOAD_FILE_NAME,
      fileExists = exists,
      fileSizeBytes = if (exists) file.length() else 0L,
      lastModifiedEpochMs = if (exists) file.lastModified() else 0L,
      payloadFormat = SecureStorageConstants.ENCRYPTED_PAYLOAD_FORMAT,
      ivLengthBytes = SecureStorageConstants.GCM_IV_LENGTH_BYTES,
      encryptedPreviewHex = if (exists) readEncryptedPreviewHex(file) else null,
    )
  }

  fun write(encryptedPayload: ByteArray) {
    val file = payloadFile()
    val parent = file.parentFile
    if (parent != null && !parent.exists() && !parent.mkdirs()) {
      throw SecureStorageException(
        SecureStorageErrorCodes.ENCRYPTION_FAILED,
        "Unable to create internal storage directory.",
      )
    }

    try {
      FileOutputStream(file).use { output ->
        output.write(encryptedPayload)
        output.flush()
      }
    } catch (exception: Exception) {
      throw SecureStorageException(
        SecureStorageErrorCodes.ENCRYPTION_FAILED,
        "Failed to write encrypted payload to internal storage.",
        exception,
      )
    }
  }

  fun read(): ByteArray {
    if (!hasStoredPayload()) {
      throw SecureStorageException(
        SecureStorageErrorCodes.NO_STORED_DATA,
        "No encrypted payload is stored on this device.",
      )
    }

    return try {
      FileInputStream(payloadFile()).use { input ->
        input.readBytes()
      }
    } catch (exception: Exception) {
      throw SecureStorageException(
        SecureStorageErrorCodes.DECRYPTION_FAILED,
        "Failed to read encrypted payload from internal storage.",
        exception,
      )
    }
  }

  fun delete() {
    val file = payloadFile()
    if (file.exists() && !file.delete()) {
      throw SecureStorageException(
        SecureStorageErrorCodes.ENCRYPTION_FAILED,
        "Failed to delete encrypted payload from internal storage.",
      )
    }
  }

  private fun readEncryptedPreviewHex(file: File): String? {
    val previewBuffer = ByteArray(SecureStorageConstants.ENCRYPTED_PREVIEW_BYTES)

    return try {
      FileInputStream(file).use { input ->
        val bytesRead = input.read(previewBuffer)
        if (bytesRead <= 0) {
          return null
        }

        previewBuffer.copyOf(bytesRead)
          .joinToString(separator = "") { byte -> "%02x".format(byte) }
      }
    } catch (_: Exception) {
      null
    } finally {
      previewBuffer.fill(0)
    }
  }

  private fun payloadFile(): File =
    File(context.filesDir, SecureStorageConstants.ENCRYPTED_PAYLOAD_FILE_NAME)
}
