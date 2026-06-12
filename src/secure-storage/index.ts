import NativeSecureStorage from '../native/specs/NativeSecureStorage';
import type {
  DecryptResult,
  DeviceSecurityInfo,
  EncryptResult,
  SecureStorageErrorCode,
  StorageEvidence,
} from './types';
import {SecureStorageError} from './types';

export type {
  BackingProofSource,
  DecryptResult,
  DeviceSecurityInfo,
  EncryptResult,
  FileStorageEvidence,
  KeystoreEvidence,
  KeyBackingLevel,
  SecureStorageErrorCode,
  StorageEvidence,
} from './types';

export {SecureStorageError};

function toSecureStorageError(error: unknown): SecureStorageError {
  if (error instanceof SecureStorageError) {
    return error;
  }

  const nativeError = error as {code?: string; message?: string};
  const code = (nativeError?.code ??
    'ENCRYPTION_FAILED') as SecureStorageErrorCode;
  const message =
    nativeError?.message ?? 'An unexpected secure storage error occurred.';

  return new SecureStorageError(code, message);
}

async function getDeviceSecurityInfo(): Promise<DeviceSecurityInfo> {
  try {
    return await NativeSecureStorage.getDeviceSecurityInfo();
  } catch (error) {
    throw toSecureStorageError(error);
  }
}

async function getStorageEvidence(): Promise<StorageEvidence> {
  try {
    return await NativeSecureStorage.getStorageEvidence();
  } catch (error) {
    throw toSecureStorageError(error);
  }
}

async function encrypt(plaintext: string): Promise<EncryptResult> {
  try {
    return await NativeSecureStorage.encrypt(plaintext);
  } catch (error) {
    throw toSecureStorageError(error);
  }
}

async function decrypt(): Promise<DecryptResult> {
  try {
    return await NativeSecureStorage.decrypt();
  } catch (error) {
    throw toSecureStorageError(error);
  }
}

async function clear(): Promise<void> {
  try {
    await NativeSecureStorage.clear();
  } catch (error) {
    throw toSecureStorageError(error);
  }
}

export const SecureStorage = {
  getDeviceSecurityInfo,
  getStorageEvidence,
  encrypt,
  decrypt,
  clear,
};
