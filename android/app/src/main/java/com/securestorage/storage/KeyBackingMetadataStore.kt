package com.securestorage.storage

import android.content.Context
import com.securestorage.constants.SecureStorageConstants
import com.securestorage.model.KeyBacking

class KeyBackingMetadataStore(context: Context) {

  private val preferences =
    context.applicationContext.getSharedPreferences(
      SecureStorageConstants.KEY_BACKING_PREFS_NAME,
      Context.MODE_PRIVATE,
    )

  fun save(backing: KeyBacking) {
    preferences.edit()
      .putString(SecureStorageConstants.KEY_BACKING_METADATA_KEY, backing.jsValue)
      .apply()
  }

  fun read(): KeyBacking? {
    val value = preferences.getString(SecureStorageConstants.KEY_BACKING_METADATA_KEY, null)
      ?: return null
    return KeyBacking.fromJsValue(value)
  }

  fun clear() {
    preferences.edit()
      .remove(SecureStorageConstants.KEY_BACKING_METADATA_KEY)
      .apply()
  }
}
