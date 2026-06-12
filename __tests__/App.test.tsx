/**
 * @format
 */

import React from 'react';
import ReactTestRenderer from 'react-test-renderer';

import App from '../App';

jest.mock('../src/secure-storage', () => ({
  SecureStorage: {
    getDeviceSecurityInfo: jest.fn().mockResolvedValue({
      strongBoxAvailable: false,
      teeAvailable: true,
      strongBoxFeatureDeclared: false,
      androidApiLevel: 34,
      activeKeyBacking: 'NONE',
      hasStoredKey: false,
      hasStoredData: false,
      softwareFallbackActive: false,
    }),
    getStorageEvidence: jest.fn().mockResolvedValue({
      keystore: {
        keyAlias: 'secure_storage_aes_key',
        keyExists: false,
        keystoreProvider: 'AndroidKeyStore',
        keyAlgorithm: 'N/A',
        keyExportable: false,
        keyBacking: 'NONE',
        backingProofSource: 'NONE',
        securityLevel: 'UNAVAILABLE',
        hardwareBacked: false,
      },
      fileStorage: {
        storageType: 'internal',
        filesDirectory: '/data/user/0/com.nfcpoc/files',
        absolutePath: '/data/user/0/com.nfcpoc/files/secure_payload.enc',
        fileName: 'secure_payload.enc',
        fileExists: false,
        fileSizeBytes: 0,
        lastModifiedEpochMs: 0,
        payloadFormat: 'IV(12 bytes) || ciphertext || GCM auth tag',
        ivLengthBytes: 12,
        encryptedPreviewHex: null,
      },
    }),
    encrypt: jest.fn(),
    decrypt: jest.fn(),
    clear: jest.fn(),
  },
  SecureStorageError: class SecureStorageError extends Error {},
}));

jest.mock('react-native-safe-area-context', () => {
  const inset = {top: 0, right: 0, bottom: 0, left: 0};
  const React = require('react');

  return {
    SafeAreaProvider: ({children}: {children: React.ReactNode}) => children,
    SafeAreaView: ({children}: {children: React.ReactNode}) => children,
    useSafeAreaInsets: () => inset,
  };
});

jest.mock('../src/wallet', () => ({
  Wallet: {
    getAllCards: jest.fn().mockResolvedValue([]),
    getDefaultCard: jest.fn().mockResolvedValue(null),
    provisionCard: jest.fn(),
    getCardById: jest.fn(),
    setDefaultCard: jest.fn(),
    removeCard: jest.fn(),
    suspendCard: jest.fn(),
    resumeCard: jest.fn(),
    getProvisioningFilePath: jest.fn(),
  },
  WalletError: class WalletError extends Error {},
}));

test('renders correctly', async () => {
  await ReactTestRenderer.act(() => {
    ReactTestRenderer.create(<App />);
  });
});
