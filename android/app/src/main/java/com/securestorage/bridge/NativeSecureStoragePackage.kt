package com.securestorage.bridge

import com.facebook.react.BaseReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.model.ReactModuleInfo
import com.facebook.react.module.model.ReactModuleInfoProvider

class NativeSecureStoragePackage : BaseReactPackage() {

  override fun getModule(
    name: String,
    reactContext: ReactApplicationContext,
  ): NativeModule? {
    if (name == NativeSecureStorageModule.NAME) {
      return NativeSecureStorageModule(reactContext)
    }
    return null
  }

  override fun getReactModuleInfoProvider(): ReactModuleInfoProvider {
    return ReactModuleInfoProvider {
      mapOf(
        NativeSecureStorageModule.NAME to ReactModuleInfo(
          NativeSecureStorageModule.NAME,
          NativeSecureStorageModule.NAME,
          false,
          false,
          false,
          true,
        ),
      )
    }
  }
}
