package com.wallet.model

data class CardMetadata(
  val tokenRefId: String,
  val bankName: String,
  val network: CardNetwork,
  val last4Digits: String,
  val status: CardStatus,
  val isDefault: Boolean,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
  val hasProvisioningFile: Boolean,
)
