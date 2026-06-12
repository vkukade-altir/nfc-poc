package com.wallet.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.wallet.database.entity.CardEntity
import com.wallet.model.CardStatus

@Dao
interface CardDao {
  @Query("SELECT * FROM cards ORDER BY isDefault DESC, createdAtEpochMs DESC")
  suspend fun getAllCards(): List<CardEntity>

  @Query("SELECT * FROM cards WHERE tokenRefId = :tokenRefId LIMIT 1")
  suspend fun getCardById(tokenRefId: String): CardEntity?

  @Query(
    """
    SELECT * FROM cards
    WHERE isDefault = 1 AND status = :activeStatus
    LIMIT 1
    """,
  )
  suspend fun getDefaultActiveCard(activeStatus: String = CardStatus.ACTIVE.jsValue): CardEntity?

  @Query("SELECT * FROM cards WHERE isDefault = 1 LIMIT 1")
  suspend fun getDefaultCard(): CardEntity?

  @Query("SELECT COUNT(*) FROM cards")
  suspend fun getCardCount(): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertCard(card: CardEntity)

  @Update
  suspend fun updateCard(card: CardEntity)

  @Query("DELETE FROM cards WHERE tokenRefId = :tokenRefId")
  suspend fun deleteCardById(tokenRefId: String): Int

  @Query("UPDATE cards SET isDefault = 0, updatedAtEpochMs = :updatedAtEpochMs WHERE isDefault = 1")
  suspend fun clearDefaultCard(updatedAtEpochMs: Long)

  @Query(
    """
    UPDATE cards
    SET isDefault = 1, updatedAtEpochMs = :updatedAtEpochMs
    WHERE tokenRefId = :tokenRefId
    """,
  )
  suspend fun markCardAsDefault(tokenRefId: String, updatedAtEpochMs: Long)

  @Query(
    """
    UPDATE cards
    SET status = :status, updatedAtEpochMs = :updatedAtEpochMs
    WHERE tokenRefId = :tokenRefId
    """,
  )
  suspend fun updateCardStatus(
    tokenRefId: String,
    status: String,
    updatedAtEpochMs: Long,
  )

  @Transaction
  suspend fun setDefaultCard(tokenRefId: String, updatedAtEpochMs: Long) {
    clearDefaultCard(updatedAtEpochMs)
    markCardAsDefault(tokenRefId, updatedAtEpochMs)
  }
}
