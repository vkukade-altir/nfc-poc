package com.wallet

import android.content.Context
import com.securestorage.cipher.AesGcmCipherEngine
import com.securestorage.security.HardwareSecurityProbe
import com.wallet.database.entity.CardEntity
import com.wallet.database.repository.CardRepository
import com.wallet.keystore.WalletKeystoreKeyManager
import com.wallet.model.CardMetadata
import com.wallet.model.CardNetwork
import com.wallet.model.CardStatus
import com.wallet.provisioning.ProvisioningPayloadFactory
import com.wallet.provisioning.TokenProvisioningFileStore
import com.wallet.storage.WalletKeyBackingMetadataStore
import kotlinx.coroutines.runBlocking

data class ProvisionCardInput(
  val cardNumber: String,
  val cvv: String,
  val expiryMonth: String,
  val expiryYear: String,
  val network: CardNetwork,
  val bankName: String,
)

class WalletService(
  context: Context,
  allowSoftwareFallback: Boolean,
) {
  private val appContext = context.applicationContext
  private val hardwareSecurityProbe = HardwareSecurityProbe(appContext)
  private val cipherEngine = AesGcmCipherEngine()
  private val provisioningFileStore = TokenProvisioningFileStore(appContext, cipherEngine)
  private val cardRepository = CardRepository(appContext, provisioningFileStore)
  private val keystoreKeyManager = WalletKeystoreKeyManager(
    hardwareSecurityProbe = hardwareSecurityProbe,
    keyBackingMetadataStore = WalletKeyBackingMetadataStore(appContext),
    allowSoftwareFallback = allowSoftwareFallback,
  )

  fun provisionCard(input: ProvisionCardInput): CardMetadata = runBlocking {
    validateProvisionInput(input)

    val sanitizedCardNumber = input.cardNumber.filter { it.isDigit() }
    val tokenRefId = ProvisioningPayloadFactory.createTokenRefId()
    val last4Digits = sanitizedCardNumber.takeLast(4)
    val now = System.currentTimeMillis()
    val isFirstCard = cardRepository.getCardCount() == 0

    val provisioningJson = ProvisioningPayloadFactory.buildProvisioningPayloadJson(
      tokenRefId = tokenRefId,
      network = input.network,
      bankName = input.bankName.trim(),
      expiryMonth = input.expiryMonth,
      expiryYear = input.expiryYear,
    )

    val secretKey = keystoreKeyManager.getOrCreateStorageKey()
    provisioningFileStore.writeEncryptedPayload(
      tokenRefId = tokenRefId,
      plaintextPayload = provisioningJson,
      secretKey = secretKey,
    )

    val entity = CardEntity(
      tokenRefId = tokenRefId,
      bankName = input.bankName.trim(),
      network = input.network.jsValue,
      last4Digits = last4Digits,
      status = CardStatus.ACTIVE.jsValue,
      isDefault = isFirstCard,
      createdAtEpochMs = now,
      updatedAtEpochMs = now,
    )

    cardRepository.insertCard(entity)

    CardMetadata(
      tokenRefId = tokenRefId,
      bankName = entity.bankName,
      network = input.network,
      last4Digits = last4Digits,
      status = CardStatus.ACTIVE,
      isDefault = isFirstCard,
      createdAtEpochMs = now,
      updatedAtEpochMs = now,
      hasProvisioningFile = true,
    )
  }

  fun getAllCards(): List<CardMetadata> = runBlocking {
    cardRepository.getAllCards()
  }

  fun getDefaultCard(): CardMetadata? = runBlocking {
    cardRepository.getDefaultCard()
  }

  fun getCardById(tokenRefId: String): CardMetadata = runBlocking {
    cardRepository.getCardById(tokenRefId)
  }

  fun setDefaultCard(tokenRefId: String): CardMetadata = runBlocking {
    val card = cardRepository.getCardById(tokenRefId)
    if (card.status != CardStatus.ACTIVE) {
      throw WalletException(
        WalletErrorCodes.INVALID_CARD_STATUS,
        "Only ACTIVE cards can be set as default.",
      )
    }

    cardRepository.setDefaultCard(tokenRefId)
    cardRepository.getCardById(tokenRefId)
  }

  fun removeCard(tokenRefId: String) = runBlocking {
    val existing = cardRepository.getCardById(tokenRefId)
    val wasDefault = existing.isDefault

    cardRepository.deleteCard(tokenRefId)
    provisioningFileStore.deleteProvisioningFile(tokenRefId)

    if (wasDefault) {
      val remainingCards = cardRepository.getAllCards()
      val nextDefault = remainingCards.firstOrNull()
      if (nextDefault != null) {
        cardRepository.setDefaultCard(nextDefault.tokenRefId)
      }
    }
  }

  fun suspendCard(tokenRefId: String): CardMetadata = runBlocking {
    val card = cardRepository.getCardById(tokenRefId)
    if (card.status == CardStatus.SUSPENDED) {
      return@runBlocking card
    }

    cardRepository.updateCardStatus(tokenRefId, CardStatus.SUSPENDED)
    cardRepository.getCardById(tokenRefId)
  }

  fun resumeCard(tokenRefId: String): CardMetadata = runBlocking {
    val card = cardRepository.getCardById(tokenRefId)
    if (card.status != CardStatus.SUSPENDED) {
      throw WalletException(
        WalletErrorCodes.INVALID_CARD_STATUS,
        "Only SUSPENDED cards can be resumed.",
      )
    }

    cardRepository.updateCardStatus(tokenRefId, CardStatus.ACTIVE)
    cardRepository.getCardById(tokenRefId)
  }

  fun getProvisioningFilePath(tokenRefId: String): String =
    provisioningFileStore.getAbsolutePath(tokenRefId)

  private fun validateProvisionInput(input: ProvisionCardInput) {
    val cardNumber = input.cardNumber.filter { it.isDigit() }
    val cvv = input.cvv.filter { it.isDigit() }
    val expiryMonth = input.expiryMonth.filter { it.isDigit() }
    val expiryYear = input.expiryYear.filter { it.isDigit() }

    if (cardNumber.length !in 13..19) {
      throw WalletException(
        WalletErrorCodes.INVALID_INPUT,
        "Card number must contain 13 to 19 digits.",
      )
    }

    if (cvv.length !in 3..4) {
      throw WalletException(
        WalletErrorCodes.INVALID_INPUT,
        "CVV must contain 3 or 4 digits.",
      )
    }

    if (expiryMonth.length != 2 || expiryMonth.toInt() !in 1..12) {
      throw WalletException(
        WalletErrorCodes.INVALID_INPUT,
        "Expiry month must be a valid two-digit month (01-12).",
      )
    }

    if (expiryYear.length != 2) {
      throw WalletException(
        WalletErrorCodes.INVALID_INPUT,
        "Expiry year must be two digits.",
      )
    }

    if (input.bankName.isBlank()) {
      throw WalletException(
        WalletErrorCodes.INVALID_INPUT,
        "Bank name is required.",
      )
    }
  }
}
