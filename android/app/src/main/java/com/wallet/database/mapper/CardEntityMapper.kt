package com.wallet.database.mapper

import com.wallet.database.entity.CardEntity
import com.wallet.model.CardMetadata
import com.wallet.model.CardNetwork
import com.wallet.model.CardStatus

object CardEntityMapper {
  fun toMetadata(
    entity: CardEntity,
    hasProvisioningFile: Boolean,
  ): CardMetadata {
    return CardMetadata(
      tokenRefId = entity.tokenRefId,
      bankName = entity.bankName,
      network = CardNetwork.fromJsValue(entity.network),
      last4Digits = entity.last4Digits,
      status = CardStatus.fromJsValue(entity.status),
      isDefault = entity.isDefault,
      createdAtEpochMs = entity.createdAtEpochMs,
      updatedAtEpochMs = entity.updatedAtEpochMs,
      hasProvisioningFile = hasProvisioningFile,
    )
  }

  fun toEntity(metadata: CardMetadata): CardEntity {
    return CardEntity(
      tokenRefId = metadata.tokenRefId,
      bankName = metadata.bankName,
      network = metadata.network.jsValue,
      last4Digits = metadata.last4Digits,
      status = metadata.status.jsValue,
      isDefault = metadata.isDefault,
      createdAtEpochMs = metadata.createdAtEpochMs,
      updatedAtEpochMs = metadata.updatedAtEpochMs,
    )
  }
}
