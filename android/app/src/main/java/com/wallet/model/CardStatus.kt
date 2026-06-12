package com.wallet.model

enum class CardStatus(val jsValue: String) {
  ACTIVE("ACTIVE"),
  SUSPENDED("SUSPENDED"),
  EXPIRED("EXPIRED");

  companion object {
    fun fromJsValue(value: String): CardStatus =
      entries.firstOrNull { it.jsValue.equals(value, ignoreCase = true) }
        ?: throw IllegalArgumentException("Unsupported card status: $value")
  }
}
