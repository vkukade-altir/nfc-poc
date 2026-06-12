package com.wallet.bridge

import com.facebook.react.BaseReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.model.ReactModuleInfo
import com.facebook.react.module.model.ReactModuleInfoProvider

class NativeWalletPackage : BaseReactPackage() {

  override fun getModule(
    name: String,
    reactContext: ReactApplicationContext,
  ): NativeModule? {
    if (name == NativeWalletModule.NAME) {
      return NativeWalletModule(reactContext)
    }
    return null
  }

  override fun getReactModuleInfoProvider(): ReactModuleInfoProvider {
    return ReactModuleInfoProvider {
      mapOf(
        NativeWalletModule.NAME to ReactModuleInfo(
          NativeWalletModule.NAME,
          NativeWalletModule.NAME,
          false,
          false,
          false,
          true,
        ),
      )
    }
  }
}
