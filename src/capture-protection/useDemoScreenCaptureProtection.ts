import {useEffect} from 'react';
import {Platform} from 'react-native';
import {
  CaptureEventType,
  CaptureProtection,
} from 'react-native-capture-protection';

type UseDemoScreenCaptureProtectionOptions = {
  enabled?: boolean;
  onCaptureAttempt: () => void;
};

export function useDemoScreenCaptureProtection({
  enabled = true,
  onCaptureAttempt,
}: UseDemoScreenCaptureProtectionOptions): void {
  useEffect(() => {
    if (!enabled) {
      return undefined;
    }

    if (Platform.OS !== 'android' && Platform.OS !== 'ios') {
      return undefined;
    }

    const subscription = CaptureProtection.addListener(eventType => {
      if (eventType === CaptureEventType.CAPTURED) {
        onCaptureAttempt();
      }
    });

    const enableProtection = async () => {
      try {
        await CaptureProtection.prevent({
          screenshot: true,
          record: true,
          appSwitcher: true,
        });
      } catch {
        // Prevention is best-effort; listener may still surface capture attempts.
      }
    };

    enableProtection();

    return () => {
      subscription?.remove();
      CaptureProtection.allow().catch(() => undefined);
    };
  }, [enabled, onCaptureAttempt]);
}
