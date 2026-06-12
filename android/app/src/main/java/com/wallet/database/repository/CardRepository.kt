package com.wallet.database.repository

import android.content.Context
import com.wallet.WalletErrorCodes
import com.wallet.WalletException
import com.wallet.database.WalletDatabase
import com.wallet.database.entity.CardEntity
import com.wallet.database.mapper.CardEntityMapper
import com.wallet.model.CardMetadata
import com.wallet.model.CardStatus
import com.wallet.provisioning.TokenProvisioningFileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CardRepository(
  context: Context,
  private val provisioningFileStore: TokenProvisioningFileStore,
) {
  private val cardDao = WalletDatabase.getInstance(context).cardDao()

  suspend fun getAllCards(): List<CardMetadata> = withContext(Dispatchers.IO) {
    cardDao.getAllCards().map { entity ->
      CardEntityMapper.toMetadata(
        entity = entity,
        hasProvisioningFile = provisioningFileStore.hasProvisioningFile(entity.tokenRefId),
      )
    }
  }

  suspend fun getCardById(tokenRefId: String): CardMetadata = withContext(Dispatchers.IO) {
    val entity = cardDao.getCardById(tokenRefId)
      ?: throw WalletException(
        WalletErrorCodes.CARD_NOT_FOUND,
        "No card found for tokenRefId=$tokenRefId",
      )

    CardEntityMapper.toMetadata(
      entity = entity,
      hasProvisioningFile = provisioningFileStore.hasProvisioningFile(tokenRefId),
    )
  }

  suspend fun getDefaultCard(): CardMetadata? = withContext(Dispatchers.IO) {
    val entity = cardDao.getDefaultCard() ?: return@withContext null
    CardEntityMapper.toMetadata(
      entity = entity,
      hasProvisioningFile = provisioningFileStore.hasProvisioningFile(entity.tokenRefId),
    )
  }

  suspend fun getDefaultActiveCard(): CardMetadata? = withContext(Dispatchers.IO) {
    val entity = cardDao.getDefaultActiveCard() ?: return@withContext null
    CardEntityMapper.toMetadata(
      entity = entity,
      hasProvisioningFile = provisioningFileStore.hasProvisioningFile(entity.tokenRefId),
    )
  }

  suspend fun insertCard(entity: CardEntity) = withContext(Dispatchers.IO) {
    try {
      cardDao.insertCard(entity)
    } catch (exception: Exception) {
      throw WalletException(
        WalletErrorCodes.DATABASE_ERROR,
        "Failed to insert card metadata.",
        exception,
      )
    }
  }

  suspend fun getCardCount(): Int = withContext(Dispatchers.IO) {
    cardDao.getCardCount()
  }

  suspend fun setDefaultCard(tokenRefId: String) = withContext(Dispatchers.IO) {
    cardDao.getCardById(tokenRefId)
      ?: throw WalletException(
        WalletErrorCodes.CARD_NOT_FOUND,
        "No card found for tokenRefId=$tokenRefId",
      )

    cardDao.setDefaultCard(tokenRefId, System.currentTimeMillis())
  }

  suspend fun updateCardStatus(tokenRefId: String, status: CardStatus) =
    withContext(Dispatchers.IO) {
      val existing = cardDao.getCardById(tokenRefId)
        ?: throw WalletException(
          WalletErrorCodes.CARD_NOT_FOUND,
          "No card found for tokenRefId=$tokenRefId",
        )

      cardDao.updateCardStatus(
        tokenRefId = tokenRefId,
        status = status.jsValue,
        updatedAtEpochMs = System.currentTimeMillis(),
      )
    }

  suspend fun deleteCard(tokenRefId: String) = withContext(Dispatchers.IO) {
    val deletedRows = cardDao.deleteCardById(tokenRefId)
    if (deletedRows == 0) {
      throw WalletException(
        WalletErrorCodes.CARD_NOT_FOUND,
        "No card found for tokenRefId=$tokenRefId",
      )
    }
  }
}
