package com.securestorage.model

enum class BackingProofSource(val jsValue: String) {
  KEY_INFO("KEY_INFO"),
  METADATA("METADATA"),
  INFERRED("INFERRED"),
  NONE("NONE");

  companion object {
    fun fromJsValue(value: String?): BackingProofSource =
      entries.firstOrNull { it.jsValue == value } ?: NONE
  }
}
