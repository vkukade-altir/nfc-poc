package com.securestorage

class SecureStorageException(
  val errorCode: String,
  override val message: String,
  cause: Throwable? = null,
) : Exception(message, cause)

object SecureStorageErrorCodes {
  const val HARDWARE_SECURITY_UNAVAILABLE = "HARDWARE_SECURITY_UNAVAILABLE"
  const val STRONGBOX_UNAVAILABLE = "STRONGBOX_UNAVAILABLE"
  const val ENCRYPTION_FAILED = "ENCRYPTION_FAILED"
  const val DECRYPTION_FAILED = "DECRYPTION_FAILED"
  const val NO_STORED_DATA = "NO_STORED_DATA"
  const val NO_KEY_FOUND = "NO_KEY_FOUND"
  const val INVALID_INPUT = "INVALID_INPUT"
}
