package com.wallet.constants

object WalletConstants {
  const val DATABASE_NAME = "wallet_cards.db"
  const val DATABASE_VERSION = 1

  const val PROVISIONING_DIRECTORY_NAME = "provisioning"
  const val PROVISIONING_FILE_PREFIX = "token_"
  const val PROVISIONING_FILE_EXTENSION = ".enc"

  const val KEYSTORE_PROVIDER = "AndroidKeyStore"
  const val WALLET_KEY_ALIAS = "wallet_provisioning_aes_key"
  const val WALLET_KEY_BACKING_PREFS_NAME = "wallet_secure_storage_prefs"
  const val WALLET_KEY_BACKING_METADATA_KEY = "wallet_active_key_backing"

  const val MIN_STRONGBOX_API_LEVEL = 28
}
