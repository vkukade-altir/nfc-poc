export type KeyBackingLevel = 'STRONGBOX' | 'TEE' | 'SOFTWARE' | 'NONE';

export type SecureStorageErrorCode =
  | 'HARDWARE_SECURITY_UNAVAILABLE'
  | 'STRONGBOX_UNAVAILABLE'
  | 'ENCRYPTION_FAILED'
  | 'DECRYPTION_FAILED'
  | 'NO_STORED_DATA'
  | 'NO_KEY_FOUND'
  | 'INVALID_INPUT';

export type DeviceSecurityInfo = {
  strongBoxAvailable: boolean;
  teeAvailable: boolean;
  strongBoxFeatureDeclared: boolean;
  androidApiLevel: number;
  activeKeyBacking: KeyBackingLevel;
  hasStoredKey: boolean;
  hasStoredData: boolean;
  softwareFallbackActive: boolean;
};

export type EncryptResult = {
  success: boolean;
  keyBacking: KeyBackingLevel;
  encryptedPayloadSizeBytes: number;
};

export type DecryptResult = {
  plaintext: string;
  keyBacking: KeyBackingLevel;
};

export type BackingProofSource = 'KEY_INFO' | 'METADATA' | 'INFERRED' | 'NONE';

export type KeystoreEvidence = {
  keyAlias: string;
  keyExists: boolean;
  keystoreProvider: string;
  keyAlgorithm: string;
  keyExportable: boolean;
  keyBacking: KeyBackingLevel;
  backingProofSource: BackingProofSource;
  securityLevel: string;
  hardwareBacked: boolean;
};

export type FileStorageEvidence = {
  storageType: string;
  filesDirectory: string;
  absolutePath: string;
  fileName: string;
  fileExists: boolean;
  fileSizeBytes: number;
  lastModifiedEpochMs: number;
  payloadFormat: string;
  ivLengthBytes: number;
  encryptedPreviewHex: string | null;
};

export type StorageEvidence = {
  keystore: KeystoreEvidence;
  fileStorage: FileStorageEvidence;
};

export class SecureStorageError extends Error {
  readonly code: SecureStorageErrorCode;

  constructor(code: SecureStorageErrorCode, message: string) {
    super(message);
    this.name = 'SecureStorageError';
    this.code = code;
  }
}
