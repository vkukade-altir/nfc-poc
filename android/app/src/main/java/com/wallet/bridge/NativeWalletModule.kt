package com.wallet.bridge

import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.WritableNativeArray
import com.facebook.react.bridge.WritableNativeMap
import com.nfcpoc.BuildConfig
import com.nfcpoc.nativemodules.NativeWalletSpec
import com.wallet.ProvisionCardInput
import com.wallet.WalletException
import com.wallet.WalletService
import com.wallet.model.CardMetadata
import com.wallet.model.CardNetwork

class NativeWalletModule(
  reactContext: ReactApplicationContext,
) : NativeWalletSpec(reactContext) {

  private val walletService = WalletService(
    context = reactContext,
    allowSoftwareFallback = BuildConfig.DEBUG,
  )

  override fun getName(): String = NAME

  override fun provisionCard(
    cardNumber: String,
    cvv: String,
    expiryMonth: String,
    expiryYear: String,
    network: String,
    bankName: String,
    promise: Promise,
  ) {
    runCatching {
      val result = walletService.provisionCard(
        ProvisionCardInput(
          cardNumber = cardNumber,
          cvv = cvv,
          expiryMonth = expiryMonth,
          expiryYear = expiryYear,
          network = CardNetwork.fromJsValue(network),
          bankName = bankName,
        ),
      )
      promise.resolve(result.toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun getAllCards(promise: Promise) {
    runCatching {
      val cards = walletService.getAllCards()
      val array = WritableNativeArray()
      cards.forEach { card ->
        array.pushMap(card.toWritableMap())
      }
      promise.resolve(array)
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun getDefaultCard(promise: Promise) {
    runCatching {
      val card = walletService.getDefaultCard()
      promise.resolve(card?.toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun getCardById(tokenRefId: String, promise: Promise) {
    runCatching {
      promise.resolve(walletService.getCardById(tokenRefId).toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun setDefaultCard(tokenRefId: String, promise: Promise) {
    runCatching {
      promise.resolve(walletService.setDefaultCard(tokenRefId).toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun removeCard(tokenRefId: String, promise: Promise) {
    runCatching {
      walletService.removeCard(tokenRefId)
      promise.resolve(null)
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun suspendCard(tokenRefId: String, promise: Promise) {
    runCatching {
      promise.resolve(walletService.suspendCard(tokenRefId).toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun resumeCard(tokenRefId: String, promise: Promise) {
    runCatching {
      promise.resolve(walletService.resumeCard(tokenRefId).toWritableMap())
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  override fun getProvisioningFilePath(tokenRefId: String, promise: Promise) {
    runCatching {
      promise.resolve(walletService.getProvisioningFilePath(tokenRefId))
    }.onFailure { error ->
      promise.rejectFrom(error)
    }
  }

  private fun Promise.rejectFrom(error: Throwable) {
    when (error) {
      is WalletException -> reject(error.errorCode, error.message, error)
      else -> reject(WalletException::class.java.simpleName, error.message, error)
    }
  }

  private fun CardMetadata.toWritableMap(): WritableNativeMap {
    val map = WritableNativeMap()
    map.putString("tokenRefId", tokenRefId)
    map.putString("bankName", bankName)
    map.putString("network", network.jsValue)
    map.putString("last4Digits", last4Digits)
    map.putString("status", status.jsValue)
    map.putBoolean("isDefault", isDefault)
    map.putDouble("createdAtEpochMs", createdAtEpochMs.toDouble())
    map.putDouble("updatedAtEpochMs", updatedAtEpochMs.toDouble())
    map.putBoolean("hasProvisioningFile", hasProvisioningFile)
    return map
  }

  companion object {
    const val NAME: String = "NativeWallet"
  }
}
