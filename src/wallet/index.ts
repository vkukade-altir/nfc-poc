import NativeWallet from '../native/specs/NativeWallet';
import type {
  CardMetadata,
  CardNetwork,
  CardStatus,
  ProvisionCardInput,
  WalletErrorCode,
} from './types';
import {WalletError} from './types';

export type {
  CardMetadata,
  CardNetwork,
  CardStatus,
  ProvisionCardInput,
  WalletErrorCode,
};

export {WalletError};

function toWalletError(error: unknown): WalletError {
  if (error instanceof WalletError) {
    return error;
  }

  const nativeError = error as {code?: string; message?: string};
  const code = (nativeError?.code ?? 'PROVISIONING_FAILED') as WalletErrorCode;
  const message =
    nativeError?.message ?? 'An unexpected wallet error occurred.';

  return new WalletError(code, message);
}

async function provisionCard(input: ProvisionCardInput): Promise<CardMetadata> {
  try {
    return await NativeWallet.provisionCard(
      input.cardNumber,
      input.cvv,
      input.expiryMonth,
      input.expiryYear,
      input.network,
      input.bankName,
    );
  } catch (error) {
    throw toWalletError(error);
  }
}

async function getAllCards(): Promise<CardMetadata[]> {
  try {
    return await NativeWallet.getAllCards();
  } catch (error) {
    throw toWalletError(error);
  }
}

async function getDefaultCard(): Promise<CardMetadata | null> {
  try {
    return await NativeWallet.getDefaultCard();
  } catch (error) {
    throw toWalletError(error);
  }
}

async function getCardById(tokenRefId: string): Promise<CardMetadata> {
  try {
    return await NativeWallet.getCardById(tokenRefId);
  } catch (error) {
    throw toWalletError(error);
  }
}

async function setDefaultCard(tokenRefId: string): Promise<CardMetadata> {
  try {
    return await NativeWallet.setDefaultCard(tokenRefId);
  } catch (error) {
    throw toWalletError(error);
  }
}

async function removeCard(tokenRefId: string): Promise<void> {
  try {
    await NativeWallet.removeCard(tokenRefId);
  } catch (error) {
    throw toWalletError(error);
  }
}

async function suspendCard(tokenRefId: string): Promise<CardMetadata> {
  try {
    return await NativeWallet.suspendCard(tokenRefId);
  } catch (error) {
    throw toWalletError(error);
  }
}

async function resumeCard(tokenRefId: string): Promise<CardMetadata> {
  try {
    return await NativeWallet.resumeCard(tokenRefId);
  } catch (error) {
    throw toWalletError(error);
  }
}

async function getProvisioningFilePath(tokenRefId: string): Promise<string> {
  try {
    return await NativeWallet.getProvisioningFilePath(tokenRefId);
  } catch (error) {
    throw toWalletError(error);
  }
}

export const Wallet = {
  provisionCard,
  getAllCards,
  getDefaultCard,
  getCardById,
  setDefaultCard,
  removeCard,
  suspendCard,
  resumeCard,
  getProvisioningFilePath,
};
