package com.securestorage.evidence

import com.securestorage.constants.SecureStorageConstants
import com.securestorage.keystore.KeystoreKeyManager
import com.securestorage.model.BackingProofSource
import com.securestorage.model.KeyBacking
import com.securestorage.security.KeyInfoInspector
import com.securestorage.storage.EncryptedFileStore
import com.securestorage.storage.KeyBackingMetadataStore

data class KeystoreEvidence(
  val keyAlias: String,
  val keyExists: Boolean,
  val keystoreProvider: String,
  val keyAlgorithm: String,
  val keyExportable: Boolean,
  val keyBacking: KeyBacking,
  val backingProofSource: BackingProofSource,
  val securityLevel: String,
  val hardwareBacked: Boolean,
)

data class StorageEvidenceResult(
  val keystore: KeystoreEvidence,
  val fileStorage: com.securestorage.storage.FileStorageEvidence,
)

class StorageEvidenceCollector(
  private val keystoreKeyManager: KeystoreKeyManager,
  private val keyBackingMetadataStore: KeyBackingMetadataStore,
  private val encryptedFileStore: EncryptedFileStore,
) {

  fun collect(): StorageEvidenceResult {
    return StorageEvidenceResult(
      keystore = collectKeystoreEvidence(),
      fileStorage = encryptedFileStore.getEvidence(),
    )
  }

  private fun collectKeystoreEvidence(): KeystoreEvidence {
    val secretKey = keystoreKeyManager.getStorageKeyOrNull()

    if (secretKey == null) {
      return KeystoreEvidence(
        keyAlias = SecureStorageConstants.STORAGE_KEY_ALIAS,
        keyExists = false,
        keystoreProvider = SecureStorageConstants.KEYSTORE_PROVIDER,
        keyAlgorithm = "N/A",
        keyExportable = false,
        keyBacking = KeyBacking.NONE,
        backingProofSource = BackingProofSource.NONE,
        securityLevel = "UNAVAILABLE",
        hardwareBacked = false,
      )
    }

    val keyInfoDetails = KeyInfoInspector.inspectDetailsOrNull(secretKey)
    val metadataBacking = keyBackingMetadataStore.read()
    val backingResolution = resolveBacking(keyInfoDetails, metadataBacking)

    return KeystoreEvidence(
      keyAlias = SecureStorageConstants.STORAGE_KEY_ALIAS,
      keyExists = true,
      keystoreProvider = SecureStorageConstants.KEYSTORE_PROVIDER,
      keyAlgorithm = secretKey.algorithm,
      keyExportable = false,
      keyBacking = backingResolution.backing,
      backingProofSource = backingResolution.proofSource,
      securityLevel = keyInfoDetails?.securityLevelLabel ?: "UNAVAILABLE",
      hardwareBacked = keyInfoDetails?.hardwareBacked ?: backingResolution.backing != KeyBacking.SOFTWARE,
    )
  }

  private fun resolveBacking(
    keyInfoDetails: com.securestorage.security.KeyInfoDetails?,
    metadataBacking: KeyBacking?,
  ): BackingResolution {
    if (keyInfoDetails != null) {
      return BackingResolution(
        backing = keyInfoDetails.backing,
        proofSource = BackingProofSource.KEY_INFO,
      )
    }

    if (metadataBacking != null) {
      return BackingResolution(
        backing = metadataBacking,
        proofSource = BackingProofSource.METADATA,
      )
    }

    return BackingResolution(
      backing = KeyBacking.TEE,
      proofSource = BackingProofSource.INFERRED,
    )
  }

  private data class BackingResolution(
    val backing: KeyBacking,
    val proofSource: BackingProofSource,
  )
}
