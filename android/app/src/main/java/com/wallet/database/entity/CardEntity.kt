package com.wallet.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "cards",
  indices = [
    Index(value = ["isDefault"]),
    Index(value = ["status"]),
  ],
)
data class CardEntity(
  @PrimaryKey
  val tokenRefId: String,
  val bankName: String,
  val network: String,
  val last4Digits: String,
  val status: String,
  val isDefault: Boolean,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)
