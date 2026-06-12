package com.wallet

class WalletException(
  val errorCode: String,
  override val message: String,
  cause: Throwable? = null,
) : Exception(message, cause)

object WalletErrorCodes {
  const val INVALID_INPUT = "INVALID_INPUT"
  const val CARD_NOT_FOUND = "CARD_NOT_FOUND"
  const val CARD_ALREADY_EXISTS = "CARD_ALREADY_EXISTS"
  const val PROVISIONING_FAILED = "PROVISIONING_FAILED"
  const val DATABASE_ERROR = "DATABASE_ERROR"
  const val INVALID_CARD_STATUS = "INVALID_CARD_STATUS"
}
