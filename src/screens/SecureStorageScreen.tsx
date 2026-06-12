import React, {useCallback, useEffect, useState} from 'react';
import {
  ActivityIndicator,
  Button,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';

import TopToast, {type ToastTone} from '../components/TopToast';
import {
  SCREENSHOT_RESTRICTED_MESSAGE,
  useDemoScreenCaptureProtection,
} from '../capture-protection';
import {
  SecureStorage,
  SecureStorageError,
  type BackingProofSource,
  type DeviceSecurityInfo,
  type KeyBackingLevel,
  type StorageEvidence,
} from '../secure-storage';

type StatusMessage = {
  tone: ToastTone;
  message: string;
};

const KEY_BACKING_LABELS: Record<KeyBackingLevel, string> = {
  STRONGBOX: 'StrongBox (Secure Element)',
  TEE: 'TEE (Trusted Execution Environment)',
  SOFTWARE: 'Software (debug fallback only)',
  NONE: 'None',
};

const PROOF_SOURCE_LABELS: Record<BackingProofSource, string> = {
  KEY_INFO: 'Android KeyInfo API (hardware attestation)',
  METADATA: 'Recorded at key creation time',
  INFERRED: 'Inferred from AndroidKeyStore provider',
  NONE: 'No key present',
};

function formatBoolean(value: boolean): string {
  return value ? 'Yes' : 'No';
}

function formatKeyBacking(value: KeyBackingLevel): string {
  return KEY_BACKING_LABELS[value];
}

function SecureStorageScreen(): React.JSX.Element {
  const [securityInfo, setSecurityInfo] = useState<DeviceSecurityInfo | null>(
    null,
  );
  const [storageEvidence, setStorageEvidence] =
    useState<StorageEvidence | null>(null);
  const [plaintextInput, setPlaintextInput] = useState('');
  const [decryptedText, setDecryptedText] = useState('');
  const [status, setStatus] = useState<StatusMessage | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  const showScreenshotRestrictedToast = useCallback(() => {
    setStatus({
      tone: 'info',
      message: SCREENSHOT_RESTRICTED_MESSAGE,
    });
  }, []);

  useDemoScreenCaptureProtection({
    onCaptureAttempt: showScreenshotRestrictedToast,
  });

  const refreshSecurityInfo = useCallback(async () => {
    const info = await SecureStorage.getDeviceSecurityInfo();
    setSecurityInfo(info);
    return info;
  }, []);

  const refreshStorageEvidence = useCallback(async () => {
    const evidence = await SecureStorage.getStorageEvidence();
    setStorageEvidence(evidence);
    return evidence;
  }, []);

  const refreshAll = useCallback(async () => {
    const [info, evidence] = await Promise.all([
      SecureStorage.getDeviceSecurityInfo(),
      SecureStorage.getStorageEvidence(),
    ]);
    setSecurityInfo(info);
    setStorageEvidence(evidence);
    return {info, evidence};
  }, []);

  useEffect(() => {
    let isMounted = true;

    const loadSecurityInfo = async () => {
      setIsLoading(true);
      try {
        const {info} = await refreshAll();
        if (isMounted) {
          setStatus({
            tone: 'info',
            message: `Device security checked. Active key backing: ${formatKeyBacking(
              info.activeKeyBacking,
            )}.`,
          });
        }
      } catch (error) {
        if (isMounted) {
          setStatus({
            tone: 'error',
            message: getErrorMessage(error),
          });
        }
      } finally {
        if (isMounted) {
          setIsLoading(false);
        }
      }
    };

    loadSecurityInfo();

    return () => {
      isMounted = false;
    };
  }, [refreshAll]);

  const handleEncrypt = async () => {
    setIsLoading(true);
    setStatus(null);

    try {
      const result = await SecureStorage.encrypt(plaintextInput);
      const {info} = await refreshAll();
      const fallbackNote = info.softwareFallbackActive
        ? ' Software fallback is active because hardware-backed storage was unavailable (debug builds only).'
        : '';

      setDecryptedText('');
      setStatus({
        tone: info.softwareFallbackActive ? 'info' : 'success',
        message: `Encrypted successfully using ${formatKeyBacking(
          result.keyBacking,
        )}. Stored ${
          result.encryptedPayloadSizeBytes
        } bytes in internal file storage.${fallbackNote}`,
      });
    } catch (error) {
      setStatus({
        tone: 'error',
        message: getErrorMessage(error),
      });
    } finally {
      setIsLoading(false);
    }
  };

  const handleDecrypt = async () => {
    setIsLoading(true);
    setStatus(null);

    try {
      const result = await SecureStorage.decrypt();
      setDecryptedText(result.plaintext);
      await refreshAll();
      setStatus({
        tone: 'success',
        message: `Decrypted successfully using ${formatKeyBacking(
          result.keyBacking,
        )}.`,
      });
    } catch (error) {
      setDecryptedText('');
      setStatus({
        tone: 'error',
        message: getErrorMessage(error),
      });
    } finally {
      setIsLoading(false);
    }
  };

  const handleClear = async () => {
    setIsLoading(true);
    setStatus(null);

    try {
      await SecureStorage.clear();
      setPlaintextInput('');
      setDecryptedText('');
      await refreshAll();
      setStatus({
        tone: 'success',
        message: 'Cleared stored encrypted data and deleted the Keystore key.',
      });
    } catch (error) {
      setStatus({
        tone: 'error',
        message: getErrorMessage(error),
      });
    } finally {
      setIsLoading(false);
    }
  };

  //   # Confirm encrypted file exists on internal storage
  // adb shell run-as com.nfcpoc ls -la files/

  // # View hex dump of encrypted bytes (not your plaintext)
  // adb shell run-as com.nfcpoc xxd files/secure_payload.enc | head

  // # Confirm Keystore alias exists (requires debuggable app)
  // adb shell run-as com.nfcpoc ls -la /data/misc/keystore/ 2>/dev/null || echo "Keystore is system-protected; use app evidence instead"

  return (
    <View style={styles.screen}>
      <TopToast
        message={status?.message ?? null}
        tone={status?.tone ?? 'info'}
        onDismiss={() => setStatus(null)}
      />

      <ScrollView contentContainerStyle={styles.container}>
        <Text style={styles.title}>Secure Storage</Text>
        <Text style={styles.subtitle}>
          AES-256-GCM encryption with Android Keystore and internal file
          storage.
        </Text>

        <View style={styles.card}>
          <Text style={styles.cardTitle}>Device Security</Text>
          {securityInfo ? (
            <>
              <InfoRow
                label="Android API level"
                value={String(securityInfo.androidApiLevel)}
              />
              <InfoRow
                label="StrongBox feature declared"
                value={formatBoolean(securityInfo.strongBoxFeatureDeclared)}
              />
              <InfoRow
                label="StrongBox available"
                value={formatBoolean(securityInfo.strongBoxAvailable)}
              />
              <InfoRow
                label="TEE available"
                value={formatBoolean(securityInfo.teeAvailable)}
              />
              <InfoRow
                label="Active key backing"
                value={formatKeyBacking(securityInfo.activeKeyBacking)}
              />
              <InfoRow
                label="Stored key present"
                value={formatBoolean(securityInfo.hasStoredKey)}
              />
              <InfoRow
                label="Stored encrypted data"
                value={formatBoolean(securityInfo.hasStoredData)}
              />
              <InfoRow
                label="Software fallback active"
                value={formatBoolean(securityInfo.softwareFallbackActive)}
              />
            </>
          ) : (
            <Text style={styles.placeholder}>
              Loading device security info...
            </Text>
          )}
        </View>

        <View style={styles.card}>
          <Text style={styles.cardTitle}>Storage Evidence</Text>
          <Text style={styles.note}>
            Native-verified proof of where the key and encrypted payload live on
            this device. You can confirm the file path with adb shell ls.
          </Text>
          {storageEvidence ? (
            <>
              <Text style={styles.evidenceSectionTitle}>Keystore key</Text>
              <InfoRow
                label="Key alias"
                value={storageEvidence.keystore.keyAlias}
              />
              <InfoRow
                label="Key exists in AndroidKeyStore"
                value={formatBoolean(storageEvidence.keystore.keyExists)}
              />
              <InfoRow
                label="Keystore provider"
                value={storageEvidence.keystore.keystoreProvider}
              />
              <InfoRow
                label="Key algorithm"
                value={storageEvidence.keystore.keyAlgorithm}
              />
              <InfoRow
                label="Key exportable"
                value={formatBoolean(storageEvidence.keystore.keyExportable)}
              />
              <InfoRow
                label="Key backing"
                value={formatKeyBacking(storageEvidence.keystore.keyBacking)}
              />
              <InfoRow
                label="Backing proof source"
                value={
                  PROOF_SOURCE_LABELS[
                    storageEvidence.keystore.backingProofSource
                  ]
                }
              />
              <InfoRow
                label="Security level"
                value={storageEvidence.keystore.securityLevel}
              />
              <InfoRow
                label="Hardware-backed"
                value={formatBoolean(storageEvidence.keystore.hardwareBacked)}
              />

              <Text style={styles.evidenceSectionTitle}>Encrypted file</Text>
              <InfoRow
                label="Storage type"
                value={storageEvidence.fileStorage.storageType}
              />
              <InfoRow
                label="Files directory"
                value={storageEvidence.fileStorage.filesDirectory}
              />
              <InfoRow
                label="Absolute file path"
                value={storageEvidence.fileStorage.absolutePath}
              />
              <InfoRow
                label="File exists"
                value={formatBoolean(storageEvidence.fileStorage.fileExists)}
              />
              <InfoRow
                label="File size (bytes)"
                value={String(storageEvidence.fileStorage.fileSizeBytes)}
              />
              <InfoRow
                label="Payload format"
                value={storageEvidence.fileStorage.payloadFormat}
              />
              <InfoRow
                label="Encrypted preview (hex)"
                value={
                  storageEvidence.fileStorage.encryptedPreviewHex ??
                  'Not available'
                }
              />
            </>
          ) : (
            <Text style={styles.placeholder}>Loading storage evidence...</Text>
          )}
          <Button
            title="Refresh Evidence"
            onPress={async () => {
              setIsLoading(true);
              try {
                await refreshStorageEvidence();
                setStatus({
                  tone: 'info',
                  message: 'Storage evidence refreshed from native layer.',
                });
              } catch (error) {
                setStatus({
                  tone: 'error',
                  message: getErrorMessage(error),
                });
              } finally {
                setIsLoading(false);
              }
            }}
            disabled={isLoading}
          />
        </View>

        <View style={styles.card}>
          <Text style={styles.cardTitle}>Encrypt</Text>
          <TextInput
            style={styles.input}
            placeholder="Enter text to encrypt"
            value={plaintextInput}
            onChangeText={setPlaintextInput}
            editable={!isLoading}
          />
          <Button
            title="Encrypt and Store"
            onPress={handleEncrypt}
            disabled={isLoading || plaintextInput.trim().length === 0}
          />
        </View>

        <View style={styles.card}>
          <Text style={styles.cardTitle}>Decrypt</Text>
          <Text style={styles.note}>
            Decrypted plaintext is shown here for learning purposes only. In a
            real HCE payment flow, decryption stays in native code and
            credentials are passed directly to the terminal without exposing
            them to JavaScript.
          </Text>
          <TextInput
            style={[styles.input, styles.readOnlyInput]}
            value={decryptedText}
            placeholder="Decrypted text will appear here"
            editable={false}
            multiline
          />
          <Button
            title="Decrypt Stored Data"
            onPress={handleDecrypt}
            disabled={isLoading}
          />
        </View>

        <View style={styles.card}>
          <Text style={styles.cardTitle}>Clear</Text>
          <Text style={styles.note}>
            Deletes the encrypted file and removes the Keystore key so you can
            run a fresh encrypt/decrypt cycle.
          </Text>
          <Button
            title="Clear Stored Data and Key"
            onPress={handleClear}
            disabled={isLoading}
          />
        </View>

        {isLoading ? (
          <View style={styles.loadingRow}>
            <ActivityIndicator />
            <Text style={styles.loadingText}>Working...</Text>
          </View>
        ) : null}
      </ScrollView>
    </View>
  );
}

type InfoRowProps = {
  label: string;
  value: string;
};

function InfoRow({label, value}: InfoRowProps): React.JSX.Element {
  return (
    <View style={styles.infoRow}>
      <Text style={styles.infoLabel}>{label}</Text>
      <Text style={styles.infoValue}>{value}</Text>
    </View>
  );
}

function getErrorMessage(error: unknown): string {
  if (error instanceof SecureStorageError) {
    return `${error.code}: ${error.message}`;
  }

  if (error instanceof Error) {
    return error.message;
  }

  return 'An unexpected error occurred.';
}

const styles = StyleSheet.create({
  screen: {
    flex: 1,
  },
  container: {
    padding: 20,
    gap: 16,
  },
  title: {
    fontSize: 28,
    fontWeight: '700',
    color: '#111827',
  },
  subtitle: {
    fontSize: 15,
    color: '#4B5563',
    lineHeight: 22,
  },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 12,
    padding: 16,
    gap: 12,
    borderWidth: 1,
    borderColor: '#E5E7EB',
  },
  cardTitle: {
    fontSize: 18,
    fontWeight: '600',
    color: '#111827',
  },
  evidenceSectionTitle: {
    fontSize: 15,
    fontWeight: '600',
    color: '#374151',
    marginTop: 4,
  },
  infoRow: {
    gap: 4,
  },
  infoLabel: {
    fontSize: 13,
    color: '#6B7280',
  },
  infoValue: {
    fontSize: 15,
    color: '#111827',
    fontWeight: '500',
  },
  input: {
    borderWidth: 1,
    borderColor: '#D1D5DB',
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 16,
    color: '#111827',
    backgroundColor: '#FFFFFF',
  },
  readOnlyInput: {
    minHeight: 96,
    textAlignVertical: 'top',
    backgroundColor: '#F9FAFB',
  },
  note: {
    fontSize: 13,
    color: '#4B5563',
    lineHeight: 20,
  },
  placeholder: {
    fontSize: 14,
    color: '#6B7280',
  },
  loadingRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  loadingText: {
    fontSize: 14,
    color: '#4B5563',
  },
});

export default SecureStorageScreen;
