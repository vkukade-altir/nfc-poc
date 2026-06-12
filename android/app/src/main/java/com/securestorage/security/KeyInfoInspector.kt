package com.securestorage.security

import android.os.Build
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import com.securestorage.constants.SecureStorageConstants
import com.securestorage.model.KeyBacking
import java.security.KeyFactory
import java.security.NoSuchAlgorithmException
import javax.crypto.SecretKey

data class KeyInfoDetails(
  val backing: KeyBacking,
  val securityLevelLabel: String,
  val hardwareBacked: Boolean,
)

object KeyInfoInspector {

  fun inspectDetailsOrNull(secretKey: SecretKey): KeyInfoDetails? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
      return null
    }

    return try {
      val keyInfo = loadKeyInfo(secretKey) ?: return null
      KeyInfoDetails(
        backing = mapKeyInfo(keyInfo),
        securityLevelLabel = mapSecurityLevelLabel(keyInfo),
        hardwareBacked = isHardwareBacked(keyInfo),
      )
    } catch (_: NoSuchAlgorithmException) {
      null
    } catch (_: Exception) {
      null
    }
  }

  fun inspectOrNull(secretKey: SecretKey): KeyBacking? =
    inspectDetailsOrNull(secretKey)?.backing

  private fun loadKeyInfo(secretKey: SecretKey): KeyInfo? {
    return try {
      val factory = KeyFactory.getInstance(
        KeyProperties.KEY_ALGORITHM_AES,
        SecureStorageConstants.KEYSTORE_PROVIDER,
      )
      factory.getKeySpec(secretKey, KeyInfo::class.java)
    } catch (_: Exception) {
      null
    }
  }

  private fun mapKeyInfo(keyInfo: KeyInfo): KeyBacking {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      return when (keyInfo.securityLevel) {
        KeyProperties.SECURITY_LEVEL_STRONGBOX -> KeyBacking.STRONGBOX
        KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> KeyBacking.TEE
        KeyProperties.SECURITY_LEVEL_SOFTWARE,
        KeyProperties.SECURITY_LEVEL_UNKNOWN,
        -> KeyBacking.SOFTWARE
        else -> KeyBacking.SOFTWARE
      }
    }

    return if (keyInfo.isInsideSecureHardware) {
      KeyBacking.TEE
    } else {
      KeyBacking.SOFTWARE
    }
  }

  private fun mapSecurityLevelLabel(keyInfo: KeyInfo): String {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      return when (keyInfo.securityLevel) {
        KeyProperties.SECURITY_LEVEL_STRONGBOX -> "SECURITY_LEVEL_STRONGBOX"
        KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT ->
          "SECURITY_LEVEL_TRUSTED_ENVIRONMENT"
        KeyProperties.SECURITY_LEVEL_SOFTWARE -> "SECURITY_LEVEL_SOFTWARE"
        KeyProperties.SECURITY_LEVEL_UNKNOWN -> "SECURITY_LEVEL_UNKNOWN"
        else -> "SECURITY_LEVEL_UNKNOWN"
      }
    }

    return if (keyInfo.isInsideSecureHardware) {
      "INSIDE_SECURE_HARDWARE"
    } else {
      "NOT_INSIDE_SECURE_HARDWARE"
    }
  }

  private fun isHardwareBacked(keyInfo: KeyInfo): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      return keyInfo.securityLevel == KeyProperties.SECURITY_LEVEL_STRONGBOX ||
        keyInfo.securityLevel == KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT
    }

    return keyInfo.isInsideSecureHardware
  }
}
