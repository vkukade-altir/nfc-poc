package com.wallet.storage

import android.content.Context
import com.wallet.constants.WalletConstants
import com.securestorage.model.KeyBacking

class WalletKeyBackingMetadataStore(context: Context) {
  private val preferences =
    context.applicationContext.getSharedPreferences(
      WalletConstants.WALLET_KEY_BACKING_PREFS_NAME,
      Context.MODE_PRIVATE,
    )

  fun save(backing: KeyBacking) {
    preferences.edit()
      .putString(WalletConstants.WALLET_KEY_BACKING_METADATA_KEY, backing.jsValue)
      .apply()
  }

  fun read(): KeyBacking? {
    val value = preferences.getString(WalletConstants.WALLET_KEY_BACKING_METADATA_KEY, null)
      ?: return null
    return KeyBacking.fromJsValue(value)
  }

  fun clear() {
    preferences.edit()
      .remove(WalletConstants.WALLET_KEY_BACKING_METADATA_KEY)
      .apply()
  }
}
