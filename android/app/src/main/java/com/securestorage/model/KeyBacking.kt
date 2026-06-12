package com.securestorage.model

enum class KeyBacking(val jsValue: String) {
  STRONGBOX("STRONGBOX"),
  TEE("TEE"),
  SOFTWARE("SOFTWARE"),
  NONE("NONE");

  companion object {
    fun fromJsValue(value: String?): KeyBacking =
      entries.firstOrNull { it.jsValue == value } ?: NONE
  }
}
