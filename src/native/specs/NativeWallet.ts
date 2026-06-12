import type {TurboModule} from 'react-native';
import {TurboModuleRegistry} from 'react-native';

import type {CardMetadata} from '../../wallet/types';

export interface Spec extends TurboModule {
  provisionCard(
    cardNumber: string,
    cvv: string,
    expiryMonth: string,
    expiryYear: string,
    network: string,
    bankName: string,
  ): Promise<CardMetadata>;
  getAllCards(): Promise<CardMetadata[]>;
  getDefaultCard(): Promise<CardMetadata | null>;
  getCardById(tokenRefId: string): Promise<CardMetadata>;
  setDefaultCard(tokenRefId: string): Promise<CardMetadata>;
  removeCard(tokenRefId: string): Promise<void>;
  suspendCard(tokenRefId: string): Promise<CardMetadata>;
  resumeCard(tokenRefId: string): Promise<CardMetadata>;
  getProvisioningFilePath(tokenRefId: string): Promise<string>;
}

export default TurboModuleRegistry.getEnforcing<Spec>('NativeWallet');
