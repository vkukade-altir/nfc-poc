package com.wallet.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.wallet.constants.WalletConstants
import com.wallet.database.dao.CardDao
import com.wallet.database.entity.CardEntity

@Database(
  entities = [CardEntity::class],
  version = WalletConstants.DATABASE_VERSION,
  exportSchema = false,
)
abstract class WalletDatabase : RoomDatabase() {
  abstract fun cardDao(): CardDao

  companion object {
    @Volatile
    private var instance: WalletDatabase? = null

    fun getInstance(context: Context): WalletDatabase {
      return instance ?: synchronized(this) {
        instance ?: buildDatabase(context.applicationContext).also { instance = it }
      }
    }

    private fun buildDatabase(context: Context): WalletDatabase {
      return Room.databaseBuilder(
        context,
        WalletDatabase::class.java,
        WalletConstants.DATABASE_NAME,
      )
        .fallbackToDestructiveMigration()
        .build()
    }
  }
}
