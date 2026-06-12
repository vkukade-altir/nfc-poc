package com.securestorage.bridge

import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.WritableNativeMap
import com.nfcpoc.nativemodules.NativeSecureStorageSpec
import com.securestorage.SecureStorageException
import com.securestorage.SecureStorageService
import com.nfcpoc.BuildConfig

class NativeSecureStorageModule(
  reactContext: ReactApplicationContext,
) : NativeSecureStorageSpec(reactContext) {

  private val secureStorageService = SecureStorageService(
    context = reactContext,
    allowSoftwareFallback = BuildConfig.DEBUG,
  )

  override fun getName(): String = NAME

  override fun getDeviceSecurityInfo(promise: Promise) {
    runCatching {
      val info = secureStorageService.getDeviceSecurityInfo()
      promise.resolve(info.toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun getStorageEvidence(promise: Promise) {
    runCatching {
      val evidence = secureStorageService.getStorageEvidence()
      promise.resolve(evidence.toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun encrypt(plaintext: String, promise: Promise) {
    runCatching {
      val result = secureStorageService.encrypt(plaintext)
      promise.resolve(result.toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun decrypt(promise: Promise) {
    runCatching {
      val result = secureStorageService.decrypt()
      promise.resolve(result.toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun clear(promise: Promise) {
    runCatching {
      secureStorageService.clear()
      promise.resolve(null)
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  private fun Promise.rejectFrom(error: Throwable) {
    when (error) {
      is SecureStorageException -> reject(error.errorCode, error.message, error)
      else -> reject(
        SecureStorageException::class.java.simpleName,
        error.message,
        error,
      )
    }
  }

  private fun com.securestorage.DeviceSecurityInfoResult.toWritableMap(): WritableNativeMap {
    val map = WritableNativeMap()
    map.putBoolean("strongBoxAvailable", strongBoxAvailable)
    map.putBoolean("teeAvailable", teeAvailable)
    map.putBoolean("strongBoxFeatureDeclared", strongBoxFeatureDeclared)
    map.putInt("androidApiLevel", androidApiLevel)
    map.putString("activeKeyBacking", activeKeyBacking.jsValue)
    map.putBoolean("hasStoredKey", hasStoredKey)
    map.putBoolean("hasStoredData", hasStoredData)
    map.putBoolean("softwareFallbackActive", softwareFallbackActive)
    return map
  }

  private fun com.securestorage.EncryptResult.toWritableMap(): WritableNativeMap {
    val map = WritableNativeMap()
    map.putBoolean("success", success)
    map.putString("keyBacking", keyBacking.jsValue)
    map.putInt("encryptedPayloadSizeBytes", encryptedPayloadSizeBytes)
    return map
  }

  private fun com.securestorage.DecryptResult.toWritableMap(): WritableNativeMap {
    val map = WritableNativeMap()
    map.putString("plaintext", plaintext)
    map.putString("keyBacking", keyBacking.jsValue)
    return map
  }

  private fun com.securestorage.evidence.StorageEvidenceResult.toWritableMap(): WritableNativeMap {
    val map = WritableNativeMap()

    val keystoreMap = WritableNativeMap()
    keystoreMap.putString("keyAlias", keystore.keyAlias)
    keystoreMap.putBoolean("keyExists", keystore.keyExists)
    keystoreMap.putString("keystoreProvider", keystore.keystoreProvider)
    keystoreMap.putString("keyAlgorithm", keystore.keyAlgorithm)
    keystoreMap.putBoolean("keyExportable", keystore.keyExportable)
    keystoreMap.putString("keyBacking", keystore.keyBacking.jsValue)
    keystoreMap.putString("backingProofSource", keystore.backingProofSource.jsValue)
    keystoreMap.putString("securityLevel", keystore.securityLevel)
    keystoreMap.putBoolean("hardwareBacked", keystore.hardwareBacked)

    val fileMap = WritableNativeMap()
    fileMap.putString("storageType", fileStorage.storageType)
    fileMap.putString("filesDirectory", fileStorage.filesDirectory)
    fileMap.putString("absolutePath", fileStorage.absolutePath)
    fileMap.putString("fileName", fileStorage.fileName)
    fileMap.putBoolean("fileExists", fileStorage.fileExists)
    fileMap.putDouble("fileSizeBytes", fileStorage.fileSizeBytes.toDouble())
    fileMap.putDouble("lastModifiedEpochMs", fileStorage.lastModifiedEpochMs.toDouble())
    fileMap.putString("payloadFormat", fileStorage.payloadFormat)
    fileMap.putInt("ivLengthBytes", fileStorage.ivLengthBytes)
    fileMap.putString("encryptedPreviewHex", fileStorage.encryptedPreviewHex)

    map.putMap("keystore", keystoreMap)
    map.putMap("fileStorage", fileMap)
    return map
  }

  companion object {
    const val NAME: String = "NativeSecureStorage"
  }
}
