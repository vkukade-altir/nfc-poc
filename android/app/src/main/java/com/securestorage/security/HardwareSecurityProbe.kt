package com.securestorage.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.securestorage.constants.SecureStorageConstants
import com.securestorage.model.KeyBacking
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class HardwareSecurityProbe(private val context: Context) {

  private var cachedTeeCapability: Boolean? = null

  fun isStrongBoxFeatureDeclared(): Boolean {
    if (Build.VERSION.SDK_INT < SecureStorageConstants.MIN_STRONGBOX_API_LEVEL) {
      return false
    }

    return context.packageManager.hasSystemFeature(
      PackageManager.FEATURE_STRONGBOX_KEYSTORE,
    )
  }

  fun isStrongBoxApiSupported(): Boolean =
    Build.VERSION.SDK_INT >= SecureStorageConstants.MIN_STRONGBOX_API_LEVEL

  fun isTeeCapabilityAvailable(): Boolean {
    cachedTeeCapability?.let { return it }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
      cachedTeeCapability = false
      return false
    }

    val teeAvailable = probeTeeCapability()
    cachedTeeCapability = teeAvailable
    return teeAvailable
  }

  fun resolveKeyBacking(
    secretKey: SecretKey,
    storedBacking: KeyBacking?,
  ): KeyBacking {
    storedBacking?.let { return it }

    return KeyInfoInspector.inspectOrNull(secretKey) ?: KeyBacking.TEE
  }

  private fun probeTeeCapability(): Boolean {
    val probeAlias = SecureStorageConstants.TEE_PROBE_KEY_ALIAS

    return try {
      deleteProbeKeyIfPresent(probeAlias)

      val keyGenerator = KeyGenerator.getInstance(
        KeyProperties.KEY_ALGORITHM_AES,
        SecureStorageConstants.KEYSTORE_PROVIDER,
      )

      val parameterSpec = KeyGenParameterSpec.Builder(
        probeAlias,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(SecureStorageConstants.AES_KEY_SIZE_BITS)
        .setRandomizedEncryptionRequired(true)
        .build()

      keyGenerator.init(parameterSpec)
      keyGenerator.generateKey()

      true
    } catch (_: Exception) {
      false
    } finally {
      deleteProbeKeyIfPresent(probeAlias)
    }
  }

  private fun deleteProbeKeyIfPresent(alias: String) {
    val keyStore = KeyStore.getInstance(SecureStorageConstants.KEYSTORE_PROVIDER)
    keyStore.load(null)
    if (keyStore.containsAlias(alias)) {
      keyStore.deleteEntry(alias)
    }
  }

  fun invalidateCache() {
    cachedTeeCapability = null
  }
}
