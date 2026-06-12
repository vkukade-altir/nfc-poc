package com.wallet.model

enum class CardNetwork(val jsValue: String) {
  VISA("VISA"),
  MASTERCARD("MASTERCARD");

  companion object {
    fun fromJsValue(value: String): CardNetwork =
      entries.firstOrNull { it.jsValue.equals(value, ignoreCase = true) }
        ?: throw IllegalArgumentException("Unsupported card network: $value")

    fun fromJsValueOrNull(value: String?): CardNetwork? =
      entries.firstOrNull { it.jsValue.equals(value, ignoreCase = true) }
  }
}
