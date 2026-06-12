package com.securestorage.keystore

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import com.securestorage.SecureStorageErrorCodes
import com.securestorage.SecureStorageException
import com.securestorage.constants.SecureStorageConstants
import com.securestorage.model.KeyBacking
import com.securestorage.security.HardwareSecurityProbe
import com.securestorage.security.KeyInfoInspector
import com.securestorage.storage.KeyBackingMetadataStore
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class KeystoreKeyManager(
  private val hardwareSecurityProbe: HardwareSecurityProbe,
  private val keyBackingMetadataStore: KeyBackingMetadataStore,
  private val allowSoftwareFallback: Boolean,
) {

  fun hasStorageKey(): Boolean {
    val keyStore = loadKeyStore()
    return keyStore.containsAlias(SecureStorageConstants.STORAGE_KEY_ALIAS)
  }

  fun getOrCreateStorageKey(): SecretKey {
    val keyStore = loadKeyStore()
    if (keyStore.containsAlias(SecureStorageConstants.STORAGE_KEY_ALIAS)) {
      val entry = keyStore.getEntry(
        SecureStorageConstants.STORAGE_KEY_ALIAS,
        null,
      ) as KeyStore.SecretKeyEntry
      return entry.secretKey
    }

    return createStorageKey()
  }

  fun getStorageKeyOrNull(): SecretKey? {
    val keyStore = loadKeyStore()
    if (!keyStore.containsAlias(SecureStorageConstants.STORAGE_KEY_ALIAS)) {
      return null
    }

    val entry = keyStore.getEntry(
      SecureStorageConstants.STORAGE_KEY_ALIAS,
      null,
    ) as KeyStore.SecretKeyEntry
    return entry.secretKey
  }

  fun getActiveKeyBacking(): KeyBacking {
    val secretKey = getStorageKeyOrNull() ?: return KeyBacking.NONE

    return hardwareSecurityProbe.resolveKeyBacking(
      secretKey = secretKey,
      storedBacking = keyBackingMetadataStore.read(),
    )
  }

  fun deleteStorageKey() {
    val keyStore = loadKeyStore()
    if (keyStore.containsAlias(SecureStorageConstants.STORAGE_KEY_ALIAS)) {
      keyStore.deleteEntry(SecureStorageConstants.STORAGE_KEY_ALIAS)
    }
    keyBackingMetadataStore.clear()
  }

  private fun createStorageKey(): SecretKey {
    if (hardwareSecurityProbe.isStrongBoxApiSupported() &&
      hardwareSecurityProbe.isStrongBoxFeatureDeclared()
    ) {
      try {
        val key = generateKey(useStrongBox = true)
        persistBacking(KeyBacking.STRONGBOX, key)
        return key
      } catch (_: StrongBoxUnavailableException) {
        // Fall through to TEE.
      } catch (exception: Exception) {
        if (!isRecoverableKeyGenerationFailure(exception)) {
          throw SecureStorageException(
            SecureStorageErrorCodes.STRONGBOX_UNAVAILABLE,
            "StrongBox key generation failed: ${exception.message}",
            exception,
          )
        }
      }
    }

    try {
      val key = generateKey(useStrongBox = false)
      return resolveCreatedKey(key, intendedBacking = KeyBacking.TEE)
    } catch (exception: SecureStorageException) {
      throw exception
    } catch (exception: Exception) {
      if (allowSoftwareFallback) {
        return createSoftwareFallbackKey()
      }

      throw SecureStorageException(
        SecureStorageErrorCodes.HARDWARE_SECURITY_UNAVAILABLE,
        "Hardware-backed key generation failed: ${exception.message}",
        exception,
      )
    }
  }

  private fun resolveCreatedKey(
    secretKey: SecretKey,
    intendedBacking: KeyBacking,
  ): SecretKey {
    val resolvedBacking = KeyInfoInspector.inspectOrNull(secretKey) ?: intendedBacking

    when (resolvedBacking) {
      KeyBacking.STRONGBOX,
      KeyBacking.TEE,
      -> {
        persistBacking(resolvedBacking, secretKey)
        return secretKey
      }

      KeyBacking.SOFTWARE -> {
        if (allowSoftwareFallback) {
          persistBacking(KeyBacking.SOFTWARE, secretKey)
          return secretKey
        }

        deleteStorageKey()
        throw SecureStorageException(
          SecureStorageErrorCodes.HARDWARE_SECURITY_UNAVAILABLE,
          "Only software-backed secure storage is available on this device.",
        )
      }

      KeyBacking.NONE -> {
        deleteStorageKey()
        throw SecureStorageException(
          SecureStorageErrorCodes.HARDWARE_SECURITY_UNAVAILABLE,
          "Unable to determine secure storage backing for the generated key.",
        )
      }
    }
  }

  private fun createSoftwareFallbackKey(): SecretKey {
    getStorageKeyOrNull()?.let { return it }

    val key = generateKey(useStrongBox = false)
    persistBacking(KeyBacking.SOFTWARE, key)
    return key
  }

  private fun persistBacking(backing: KeyBacking, secretKey: SecretKey) {
    val verifiedBacking = KeyInfoInspector.inspectOrNull(secretKey) ?: backing
    keyBackingMetadataStore.save(verifiedBacking)
  }

  private fun generateKey(useStrongBox: Boolean): SecretKey {
    val keyGenerator = KeyGenerator.getInstance(
      KeyProperties.KEY_ALGORITHM_AES,
      SecureStorageConstants.KEYSTORE_PROVIDER,
    )

    val builder = KeyGenParameterSpec.Builder(
      SecureStorageConstants.STORAGE_KEY_ALIAS,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(SecureStorageConstants.AES_KEY_SIZE_BITS)
      .setRandomizedEncryptionRequired(true)

    if (useStrongBox && Build.VERSION.SDK_INT >= SecureStorageConstants.MIN_STRONGBOX_API_LEVEL) {
      builder.setIsStrongBoxBacked(true)
    }

    keyGenerator.init(builder.build())
    return keyGenerator.generateKey()
  }

  private fun isRecoverableKeyGenerationFailure(exception: Exception): Boolean =
    exception is StrongBoxUnavailableException

  private fun loadKeyStore(): KeyStore {
    val keyStore = KeyStore.getInstance(SecureStorageConstants.KEYSTORE_PROVIDER)
    keyStore.load(null)
    return keyStore
  }
}
