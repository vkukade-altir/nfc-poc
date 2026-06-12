import React, {useCallback, useState} from 'react';
import {Platform, Pressable, StatusBar, StyleSheet, Text, View} from 'react-native';
import {SafeAreaView} from 'react-native-safe-area-context';

import TopToast, {type ToastTone} from './src/components/TopToast';
import {
  SCREENSHOT_RESTRICTED_MESSAGE,
  useDemoScreenCaptureProtection,
} from './src/capture-protection';
import SecureStorageScreen from './src/screens/SecureStorageScreen';
import WalletScreen from './src/screens/WalletScreen';

type TabKey = 'wallet' | 'secureStorage';

type StatusMessage = {
  tone: ToastTone;
  message: string;
};

function App(): React.JSX.Element {
  const [activeTab, setActiveTab] = useState<TabKey>('wallet');
  const [status, setStatus] = useState<StatusMessage | null>(null);

  const showScreenshotRestrictedToast = useCallback(() => {
    setStatus({
      tone: 'info',
      message: SCREENSHOT_RESTRICTED_MESSAGE,
    });
  }, []);

  useDemoScreenCaptureProtection({
    enabled: Platform.OS !== 'android',
    onCaptureAttempt: showScreenshotRestrictedToast,
  });

  if (Platform.OS !== 'android') {
    return (
      <SafeAreaView style={styles.unsupportedContainer} edges={['top', 'bottom']}>
        <StatusBar barStyle="dark-content" />
        <TopToast
          message={status?.message ?? null}
          tone={status?.tone ?? 'info'}
          onDismiss={() => setStatus(null)}
        />
        <Text style={styles.unsupportedTitle}>Wallet POC</Text>
        <Text style={styles.unsupportedMessage}>
          Android-only demo. Screenshot protection is active on this screen.
        </Text>
      </SafeAreaView>
    );
  }

  return (
    <View style={styles.androidContainer}>
      <StatusBar barStyle="dark-content" />
      <SafeAreaView style={styles.content} edges={['top']}>
        {activeTab === 'wallet' ? <WalletScreen /> : <SecureStorageScreen />}
      </SafeAreaView>
      <SafeAreaView style={styles.tabBar} edges={['bottom']}>
        <TabButton
          label="Wallet"
          active={activeTab === 'wallet'}
          onPress={() => setActiveTab('wallet')}
        />
        <TabButton
          label="Secure Storage"
          active={activeTab === 'secureStorage'}
          onPress={() => setActiveTab('secureStorage')}
        />
      </SafeAreaView>
    </View>
  );
}

type TabButtonProps = {
  label: string;
  active: boolean;
  onPress: () => void;
};

function TabButton({label, active, onPress}: TabButtonProps): React.JSX.Element {
  return (
    <Pressable
      style={[styles.tabButton, active && styles.tabButtonActive]}
      onPress={onPress}>
      <Text style={[styles.tabButtonText, active && styles.tabButtonTextActive]}>
        {label}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  androidContainer: {
    flex: 1,
    backgroundColor: '#F1F5F9',
  },
  content: {
    flex: 1,
  },
  tabBar: {
    flexDirection: 'row',
    borderTopWidth: 1,
    borderTopColor: '#E2E8F0',
    backgroundColor: '#FFFFFF',
    paddingHorizontal: 12,
    paddingVertical: 10,
    gap: 8,
  },
  tabButton: {
    flex: 1,
    paddingVertical: 12,
    borderRadius: 12,
    alignItems: 'center',
    backgroundColor: '#F8FAFC',
  },
  tabButtonActive: {
    backgroundColor: '#1D4ED8',
  },
  tabButtonText: {
    fontSize: 14,
    fontWeight: '600',
    color: '#475569',
  },
  tabButtonTextActive: {
    color: '#FFFFFF',
  },
  unsupportedContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    padding: 24,
    backgroundColor: '#FFFFFF',
  },
  unsupportedTitle: {
    fontSize: 24,
    fontWeight: '600',
    marginBottom: 8,
    color: '#111827',
  },
  unsupportedMessage: {
    fontSize: 16,
    color: '#4B5563',
    textAlign: 'center',
  },
});

export default App;
