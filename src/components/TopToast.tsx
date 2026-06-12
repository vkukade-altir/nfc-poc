import React, {useEffect} from 'react';
import {Pressable, StyleSheet, Text, View} from 'react-native';
import {useSafeAreaInsets} from 'react-native-safe-area-context';

export type ToastTone = 'success' | 'error' | 'info';

export type TopToastProps = {
  message: string | null;
  tone: ToastTone;
  onDismiss: () => void;
  durationMs?: number;
};

function TopToast({
  message,
  tone,
  onDismiss,
  durationMs = 3500,
}: TopToastProps): React.JSX.Element | null {
  const insets = useSafeAreaInsets();

  useEffect(() => {
    if (!message) {
      return undefined;
    }

    const timeoutId = setTimeout(onDismiss, durationMs);
    return () => clearTimeout(timeoutId);
  }, [message, durationMs, onDismiss]);

  if (!message) {
    return null;
  }

  return (
    <View
      style={[styles.container, {paddingTop: insets.top + 8}]}
      pointerEvents="box-none">
      <Pressable
        onPress={onDismiss}
        style={[
          styles.toast,
          tone === 'success' && styles.success,
          tone === 'error' && styles.error,
          tone === 'info' && styles.info,
        ]}>
        <Text style={styles.text}>{message}</Text>
      </Pressable>
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    zIndex: 10,
    paddingHorizontal: 16,
  },
  toast: {
    borderRadius: 10,
    paddingHorizontal: 14,
    paddingVertical: 12,
    borderWidth: 1,
    shadowColor: '#000000',
    shadowOffset: {width: 0, height: 2},
    shadowOpacity: 0.12,
    shadowRadius: 6,
    elevation: 4,
  },
  success: {
    backgroundColor: '#ECFDF5',
    borderColor: '#6EE7B7',
  },
  error: {
    backgroundColor: '#FEF2F2',
    borderColor: '#FCA5A5',
  },
  info: {
    backgroundColor: '#EFF6FF',
    borderColor: '#93C5FD',
  },
  text: {
    fontSize: 14,
    color: '#111827',
    lineHeight: 20,
  },
});

export default TopToast;
