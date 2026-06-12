package com.wallet.keystore

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import com.securestorage.model.KeyBacking
import com.securestorage.security.HardwareSecurityProbe
import com.securestorage.security.KeyInfoInspector
import com.wallet.WalletErrorCodes
import com.wallet.WalletException
import com.wallet.constants.WalletConstants
import com.wallet.storage.WalletKeyBackingMetadataStore
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class WalletKeystoreKeyManager(
  private val hardwareSecurityProbe: HardwareSecurityProbe,
  private val keyBackingMetadataStore: WalletKeyBackingMetadataStore,
  private val allowSoftwareFallback: Boolean,
) {
  fun getOrCreateStorageKey(): SecretKey {
    val keyStore = loadKeyStore()
    if (keyStore.containsAlias(WalletConstants.WALLET_KEY_ALIAS)) {
      val entry = keyStore.getEntry(
        WalletConstants.WALLET_KEY_ALIAS,
        null,
      ) as KeyStore.SecretKeyEntry
      return entry.secretKey
    }

    return createStorageKey()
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
      }
    }

    try {
      val key = generateKey(useStrongBox = false)
      return resolveCreatedKey(key, intendedBacking = KeyBacking.TEE)
    } catch (exception: WalletException) {
      throw exception
    } catch (exception: Exception) {
      if (allowSoftwareFallback) {
        return generateKey(useStrongBox = false).also {
          persistBacking(KeyBacking.SOFTWARE, it)
        }
      }

      throw WalletException(
        WalletErrorCodes.PROVISIONING_FAILED,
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

        throw WalletException(
          WalletErrorCodes.PROVISIONING_FAILED,
          "Only software-backed secure storage is available on this device.",
        )
      }

      KeyBacking.NONE -> {
        throw WalletException(
          WalletErrorCodes.PROVISIONING_FAILED,
          "Unable to determine secure storage backing for the generated key.",
        )
      }
    }
  }

  private fun persistBacking(backing: KeyBacking, secretKey: SecretKey) {
    val verifiedBacking = KeyInfoInspector.inspectOrNull(secretKey) ?: backing
    keyBackingMetadataStore.save(verifiedBacking)
  }

  private fun generateKey(useStrongBox: Boolean): SecretKey {
    val keyGenerator = KeyGenerator.getInstance(
      KeyProperties.KEY_ALGORITHM_AES,
      WalletConstants.KEYSTORE_PROVIDER,
    )

    val builder = KeyGenParameterSpec.Builder(
      WalletConstants.WALLET_KEY_ALIAS,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .setRandomizedEncryptionRequired(true)

    if (useStrongBox && Build.VERSION.SDK_INT >= WalletConstants.MIN_STRONGBOX_API_LEVEL) {
      builder.setIsStrongBoxBacked(true)
    }

    keyGenerator.init(builder.build())
    return keyGenerator.generateKey()
  }

  private fun loadKeyStore(): KeyStore {
    val keyStore = KeyStore.getInstance(WalletConstants.KEYSTORE_PROVIDER)
    keyStore.load(null)
    return keyStore
  }
}
