package com.wallet.provisioning

import com.wallet.model.CardNetwork
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.random.Random

object ProvisioningPayloadFactory {
  fun createTokenRefId(): String = UUID.randomUUID().toString().replace("-", "")

  fun buildProvisioningPayloadJson(
    tokenRefId: String,
    network: CardNetwork,
    bankName: String,
    expiryMonth: String,
    expiryYear: String,
  ): String {
    val dpan = generateFakeDpan(network)
    val luk = generateFakeLuk()
    val tokenExpiry = "$expiryMonth/$expiryYear"

    val payload = JSONObject()
    payload.put("tokenRefId", tokenRefId)
    payload.put("dpan", dpan)
    payload.put("tokenExpiry", tokenExpiry)
    payload.put(
      "tokenMetadata",
      JSONObject()
        .put("bankName", bankName)
        .put("network", network.jsValue)
        .put("tokenServiceProvider", "DEMO_TSP")
        .put("tokenAssuranceLevel", "SOFTWARE_SIMULATED"),
    )
    payload.put(
      "luk",
      JSONObject()
        .put("keyId", "luk_${tokenRefId.takeLast(8)}")
        .put("limitedUseKey", luk)
        .put("counter", 0),
    )
    payload.put(
      "certificates",
      JSONArray()
        .put(
          JSONObject()
            .put("type", "ICC_PUBLIC_KEY")
            .put("value", generateHex(128)),
        )
        .put(
          JSONObject()
            .put("type", "TOKEN_PUBLIC_KEY")
            .put("value", generateHex(128)),
        ),
    )
    payload.put(
      "counters",
      JSONObject()
        .put("atc", 0)
        .put("transactionCounter", 0),
    )

    return payload.toString()
  }

  private fun generateFakeDpan(network: CardNetwork): String {
    val prefix = when (network) {
      CardNetwork.VISA -> "4"
      CardNetwork.MASTERCARD -> "5"
    }
    val body = (1..14).joinToString("") { Random.nextInt(0, 10).toString() }
    return prefix + body
  }

  private fun generateFakeLuk(): String = generateHex(32)

  private fun generateHex(byteCount: Int): String {
    val chars = "0123456789abcdef"
    return (1..byteCount * 2).map { chars[Random.nextInt(chars.length)] }.joinToString("")
  }
}
