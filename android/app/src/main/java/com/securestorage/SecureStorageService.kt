package com.securestorage

import android.content.Context
import android.os.Build
import com.securestorage.cipher.AesGcmCipherEngine
import com.securestorage.keystore.KeystoreKeyManager
import com.securestorage.model.KeyBacking
import com.securestorage.security.HardwareSecurityProbe
import com.securestorage.evidence.StorageEvidenceCollector
import com.securestorage.evidence.StorageEvidenceResult
import com.securestorage.storage.EncryptedFileStore
import com.securestorage.storage.KeyBackingMetadataStore

data class DeviceSecurityInfoResult(
  val strongBoxAvailable: Boolean,
  val teeAvailable: Boolean,
  val strongBoxFeatureDeclared: Boolean,
  val androidApiLevel: Int,
  val activeKeyBacking: KeyBacking,
  val hasStoredKey: Boolean,
  val hasStoredData: Boolean,
  val softwareFallbackActive: Boolean,
)

data class EncryptResult(
  val success: Boolean,
  val keyBacking: KeyBacking,
  val encryptedPayloadSizeBytes: Int,
)

data class DecryptResult(
  val plaintext: String,
  val keyBacking: KeyBacking,
)

class SecureStorageService(
  context: Context,
  allowSoftwareFallback: Boolean,
) {
  private val hardwareSecurityProbe = HardwareSecurityProbe(context.applicationContext)
  private val keyBackingMetadataStore = KeyBackingMetadataStore(context.applicationContext)
  private val keystoreKeyManager = KeystoreKeyManager(
    hardwareSecurityProbe = hardwareSecurityProbe,
    keyBackingMetadataStore = keyBackingMetadataStore,
    allowSoftwareFallback = allowSoftwareFallback,
  )
  private val cipherEngine = AesGcmCipherEngine()
  private val encryptedFileStore = EncryptedFileStore(context.applicationContext)
  private val storageEvidenceCollector = StorageEvidenceCollector(
    keystoreKeyManager = keystoreKeyManager,
    keyBackingMetadataStore = keyBackingMetadataStore,
    encryptedFileStore = encryptedFileStore,
  )

  fun getDeviceSecurityInfo(): DeviceSecurityInfoResult {
    val activeBacking = keystoreKeyManager.getActiveKeyBacking()
    val strongBoxFeatureDeclared = hardwareSecurityProbe.isStrongBoxFeatureDeclared()
    val strongBoxAvailable =
      hardwareSecurityProbe.isStrongBoxApiSupported() && strongBoxFeatureDeclared

    return DeviceSecurityInfoResult(
      strongBoxAvailable = strongBoxAvailable,
      teeAvailable = hardwareSecurityProbe.isTeeCapabilityAvailable(),
      strongBoxFeatureDeclared = strongBoxFeatureDeclared,
      androidApiLevel = Build.VERSION.SDK_INT,
      activeKeyBacking = activeBacking,
      hasStoredKey = keystoreKeyManager.hasStorageKey(),
      hasStoredData = encryptedFileStore.hasStoredPayload(),
      softwareFallbackActive = activeBacking == KeyBacking.SOFTWARE,
    )
  }

  fun getStorageEvidence(): StorageEvidenceResult =
    storageEvidenceCollector.collect()

  fun encrypt(plaintext: String): EncryptResult {
    if (plaintext.isBlank()) {
      throw SecureStorageException(
        SecureStorageErrorCodes.INVALID_INPUT,
        "Plaintext must not be empty.",
      )
    }

    val secretKey = keystoreKeyManager.getOrCreateStorageKey()
    val encryptedPayload = cipherEngine.encrypt(plaintext, secretKey)
    val payloadSizeBytes = encryptedPayload.size

    try {
      encryptedFileStore.write(encryptedPayload)
    } finally {
      wipe(encryptedPayload)
    }

    return EncryptResult(
      success = true,
      keyBacking = keystoreKeyManager.getActiveKeyBacking(),
      encryptedPayloadSizeBytes = payloadSizeBytes,
    )
  }

  fun decrypt(): DecryptResult {
    val secretKey = keystoreKeyManager.getStorageKeyOrNull()
      ?: throw SecureStorageException(
        SecureStorageErrorCodes.NO_KEY_FOUND,
        "No secure storage key exists on this device.",
      )

    val encryptedPayload = encryptedFileStore.read()

    return try {
      val plaintext = cipherEngine.decrypt(encryptedPayload, secretKey)
      DecryptResult(
        plaintext = plaintext,
        keyBacking = keystoreKeyManager.getActiveKeyBacking(),
      )
    } finally {
      wipe(encryptedPayload)
    }
  }

  fun clear() {
    encryptedFileStore.delete()
    keystoreKeyManager.deleteStorageKey()
    keyBackingMetadataStore.clear()
    hardwareSecurityProbe.invalidateCache()
  }

  private fun wipe(buffer: ByteArray) {
    buffer.fill(0)
  }
}
