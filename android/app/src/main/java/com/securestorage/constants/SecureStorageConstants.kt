package com.securestorage.constants

object SecureStorageConstants {
  const val KEYSTORE_PROVIDER = "AndroidKeyStore"
  const val STORAGE_KEY_ALIAS = "secure_storage_aes_key"
  const val TEE_PROBE_KEY_ALIAS = "secure_storage_tee_probe_key"

  const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
  const val AES_KEY_SIZE_BITS = 256
  const val GCM_IV_LENGTH_BYTES = 12
  const val GCM_TAG_LENGTH_BITS = 128

  const val ENCRYPTED_PAYLOAD_FILE_NAME = "secure_payload.enc"
  const val INTERNAL_STORAGE_TYPE = "internal"
  const val ENCRYPTED_PAYLOAD_FORMAT = "IV(12 bytes) || ciphertext || GCM auth tag"
  const val ENCRYPTED_PREVIEW_BYTES = 16

  const val KEY_BACKING_PREFS_NAME = "secure_storage_prefs"
  const val KEY_BACKING_METADATA_KEY = "active_key_backing"

  const val MIN_STRONGBOX_API_LEVEL = 28
}
