import type {TurboModule} from 'react-native';
import {TurboModuleRegistry} from 'react-native';

import type {
  DecryptResult,
  DeviceSecurityInfo,
  EncryptResult,
  StorageEvidence,
} from '../../secure-storage/types';

export interface Spec extends TurboModule {
  getDeviceSecurityInfo(): Promise<DeviceSecurityInfo>;
  getStorageEvidence(): Promise<StorageEvidence>;
  encrypt(plaintext: string): Promise<EncryptResult>;
  decrypt(): Promise<DecryptResult>;
  clear(): Promise<void>;
}

export default TurboModuleRegistry.getEnforcing<Spec>('NativeSecureStorage');
