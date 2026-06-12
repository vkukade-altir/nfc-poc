import React, {useCallback, useEffect, useState} from 'react';
import {
  ActivityIndicator,
  Button,
  Pressable,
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
import {Wallet, WalletError, type CardMetadata, type CardNetwork} from '../wallet';

type StatusMessage = {
  tone: ToastTone;
  message: string;
};

type NetworkOption = CardNetwork;

const NETWORK_OPTIONS: NetworkOption[] = ['VISA', 'MASTERCARD'];

function WalletScreen(): React.JSX.Element {
  const [cards, setCards] = useState<CardMetadata[]>([]);
  const [defaultCard, setDefaultCard] = useState<CardMetadata | null>(null);
  const [selectedCard, setSelectedCard] = useState<CardMetadata | null>(null);
  const [provisioningPath, setProvisioningPath] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [status, setStatus] = useState<StatusMessage | null>(null);
  const [showAddForm, setShowAddForm] = useState(true);

  const [cardNumber, setCardNumber] = useState('');
  const [cvv, setCvv] = useState('');
  const [expiryMonth, setExpiryMonth] = useState('');
  const [expiryYear, setExpiryYear] = useState('');
  const [bankName, setBankName] = useState('');
  const [network, setNetwork] = useState<NetworkOption>('VISA');

  const showScreenshotRestrictedToast = useCallback(() => {
    setStatus({
      tone: 'info',
      message: SCREENSHOT_RESTRICTED_MESSAGE,
    });
  }, []);

  useDemoScreenCaptureProtection({
    onCaptureAttempt: showScreenshotRestrictedToast,
  });

  const refreshWallet = useCallback(async () => {
    const [allCards, currentDefault] = await Promise.all([
      Wallet.getAllCards(),
      Wallet.getDefaultCard(),
    ]);
    setCards(allCards);
    setDefaultCard(currentDefault);
    return {allCards, currentDefault};
  }, []);

  useEffect(() => {
    let isMounted = true;

    const load = async () => {
      setIsLoading(true);
      try {
        await refreshWallet();
        if (isMounted) {
          setStatus({
            tone: 'info',
            message: 'Wallet loaded from native Room database.',
          });
        }
      } catch (error) {
        if (isMounted) {
          setStatus({tone: 'error', message: getErrorMessage(error)});
        }
      } finally {
        if (isMounted) {
          setIsLoading(false);
        }
      }
    };

    load();
    return () => {
      isMounted = false;
    };
  }, [refreshWallet]);

  const handleProvisionCard = async () => {
    setIsLoading(true);
    setStatus(null);

    try {
      const card = await Wallet.provisionCard({
        cardNumber,
        cvv,
        expiryMonth,
        expiryYear,
        network,
        bankName,
      });

      setCardNumber('');
      setCvv('');
      setExpiryMonth('');
      setExpiryYear('');
      setBankName('');
      setShowAddForm(false);
      setSelectedCard(card);
      await refreshWallet();

      setStatus({
        tone: 'success',
        message: `Card provisioned. Metadata in Room DB, credentials in ${card.hasProvisioningFile ? 'encrypted file' : 'storage'}.`,
      });
    } catch (error) {
      setStatus({tone: 'error', message: getErrorMessage(error)});
    } finally {
      setIsLoading(false);
    }
  };

  const runCardAction = async (
    action: () => Promise<void>,
    successMessage: string,
  ) => {
    setIsLoading(true);
    setStatus(null);

    try {
      await action();
      await refreshWallet();
      if (selectedCard) {
        const updated = await Wallet.getCardById(selectedCard.tokenRefId);
        setSelectedCard(updated);
        const path = await Wallet.getProvisioningFilePath(updated.tokenRefId);
        setProvisioningPath(path);
      }
      setStatus({tone: 'success', message: successMessage});
    } catch (error) {
      setStatus({tone: 'error', message: getErrorMessage(error)});
    } finally {
      setIsLoading(false);
    }
  };

  const openCardDetails = async (card: CardMetadata) => {
    setIsLoading(true);
    try {
      const details = await Wallet.getCardById(card.tokenRefId);
      const path = await Wallet.getProvisioningFilePath(card.tokenRefId);
      setSelectedCard(details);
      setProvisioningPath(path);
    } catch (error) {
      setStatus({tone: 'error', message: getErrorMessage(error)});
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <View style={styles.screen}>
      <TopToast
        message={status?.message ?? null}
        tone={status?.tone ?? 'info'}
        onDismiss={() => setStatus(null)}
      />

      <ScrollView contentContainerStyle={styles.container}>
        <Text style={styles.title}>Digital Wallet</Text>
        <Text style={styles.subtitle}>
          Layer 1: Room metadata · Layer 2: encrypted provisioning per token
        </Text>

        <View style={styles.card}>
          <View style={styles.rowBetween}>
            <Text style={styles.cardTitle}>Add Card</Text>
            <Pressable onPress={() => setShowAddForm(current => !current)}>
              <Text style={styles.linkText}>
                {showAddForm ? 'Hide form' : 'Show form'}
              </Text>
            </Pressable>
          </View>

          {showAddForm ? (
            <>
              <Text style={styles.note}>
                Demo provisioning only. PAN/CVV are used to derive last4 and
                generate fake DPAN/LUK payload — never stored in Room.
              </Text>
              <TextInput
                style={styles.input}
                placeholder="Card number"
                keyboardType="number-pad"
                value={cardNumber}
                onChangeText={setCardNumber}
                editable={!isLoading}
              />
              <View style={styles.row}>
                <TextInput
                  style={[styles.input, styles.halfInput]}
                  placeholder="MM"
                  keyboardType="number-pad"
                  maxLength={2}
                  value={expiryMonth}
                  onChangeText={setExpiryMonth}
                  editable={!isLoading}
                />
                <TextInput
                  style={[styles.input, styles.halfInput]}
                  placeholder="YY"
                  keyboardType="number-pad"
                  maxLength={2}
                  value={expiryYear}
                  onChangeText={setExpiryYear}
                  editable={!isLoading}
                />
                <TextInput
                  style={[styles.input, styles.halfInput]}
                  placeholder="CVV"
                  keyboardType="number-pad"
                  maxLength={4}
                  secureTextEntry
                  value={cvv}
                  onChangeText={setCvv}
                  editable={!isLoading}
                />
              </View>
              <TextInput
                style={styles.input}
                placeholder="Bank name"
                value={bankName}
                onChangeText={setBankName}
                editable={!isLoading}
              />
              <View style={styles.networkRow}>
                {NETWORK_OPTIONS.map(option => (
                  <Pressable
                    key={option}
                    style={[
                      styles.networkChip,
                      network === option && styles.networkChipSelected,
                    ]}
                    onPress={() => setNetwork(option)}>
                    <Text
                      style={[
                        styles.networkChipText,
                        network === option && styles.networkChipTextSelected,
                      ]}>
                      {option}
                    </Text>
                  </Pressable>
                ))}
              </View>
              <Button
                title="Provision Card"
                onPress={handleProvisionCard}
                disabled={isLoading}
              />
            </>
          ) : null}
        </View>

        <View style={styles.card}>
          <Text style={styles.cardTitle}>Default Card</Text>
          {defaultCard ? (
            <CardSummary card={defaultCard} highlightDefault />
          ) : (
            <Text style={styles.placeholder}>No default card selected.</Text>
          )}
        </View>

        <View style={styles.card}>
          <Text style={styles.cardTitle}>All Cards ({cards.length})</Text>
          {cards.length === 0 ? (
            <Text style={styles.placeholder}>
              No cards yet. Provision a card to populate Room DB and encrypted
              storage.
            </Text>
          ) : (
            cards.map(card => (
              <Pressable
                key={card.tokenRefId}
                style={[
                  styles.listItem,
                  selectedCard?.tokenRefId === card.tokenRefId &&
                    styles.listItemSelected,
                ]}
                onPress={() => openCardDetails(card)}>
                <CardSummary card={card} compact />
              </Pressable>
            ))
          )}
        </View>

        {selectedCard ? (
          <View style={styles.card}>
            <Text style={styles.cardTitle}>Card Details</Text>
            <InfoRow label="Token ref ID" value={selectedCard.tokenRefId} />
            <InfoRow label="Bank" value={selectedCard.bankName} />
            <InfoRow label="Network" value={selectedCard.network} />
            <InfoRow label="Last 4" value={`•••• ${selectedCard.last4Digits}`} />
            <InfoRow label="Status" value={selectedCard.status} />
            <InfoRow
              label="Default"
              value={selectedCard.isDefault ? 'Yes' : 'No'}
            />
            <InfoRow
              label="Provisioning file"
              value={selectedCard.hasProvisioningFile ? 'Present' : 'Missing'}
            />
            {provisioningPath ? (
              <InfoRow label="Encrypted file path" value={provisioningPath} />
            ) : null}

            <View style={styles.actionsGrid}>
              {!selectedCard.isDefault && selectedCard.status === 'ACTIVE' ? (
                <ActionButton
                  label="Set Default"
                  onPress={() =>
                    runCardAction(async () => {
                      await Wallet.setDefaultCard(selectedCard.tokenRefId);
                    }, 'Default card updated in Room DB.')
                  }
                  disabled={isLoading}
                />
              ) : null}

              {selectedCard.status === 'ACTIVE' ? (
                <ActionButton
                  label="Suspend"
                  onPress={() =>
                    runCardAction(async () => {
                      await Wallet.suspendCard(selectedCard.tokenRefId);
                    }, 'Card suspended locally.')
                  }
                  disabled={isLoading}
                />
              ) : null}

              {selectedCard.status === 'SUSPENDED' ? (
                <ActionButton
                  label="Resume"
                  onPress={() =>
                    runCardAction(async () => {
                      await Wallet.resumeCard(selectedCard.tokenRefId);
                    }, 'Card resumed locally.')
                  }
                  disabled={isLoading}
                />
              ) : null}

              <ActionButton
                label="Remove"
                destructive
                onPress={() =>
                  runCardAction(async () => {
                    await Wallet.removeCard(selectedCard.tokenRefId);
                    setSelectedCard(null);
                    setProvisioningPath(null);
                  }, 'Card removed from Room DB and encrypted file deleted.')
                }
                disabled={isLoading}
              />
            </View>
          </View>
        ) : null}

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

type CardSummaryProps = {
  card: CardMetadata;
  highlightDefault?: boolean;
  compact?: boolean;
};

function CardSummary({
  card,
  highlightDefault = false,
  compact = false,
}: CardSummaryProps): React.JSX.Element {
  return (
    <View style={[styles.cardSummary, compact && styles.cardSummaryCompact]}>
      <View style={styles.cardArtPlaceholder}>
        <Text style={styles.cardArtNetwork}>{card.network}</Text>
      </View>
      <View style={styles.cardSummaryContent}>
        <Text style={styles.cardBank}>{card.bankName}</Text>
        <Text style={styles.cardNumber}>•••• •••• •••• {card.last4Digits}</Text>
        <View style={styles.badgeRow}>
          <Badge label={card.status} />
          {card.isDefault || highlightDefault ? (
            <Badge label="DEFAULT" accent />
          ) : null}
          {card.hasProvisioningFile ? (
            <Badge label="ENCRYPTED" accent />
          ) : null}
        </View>
      </View>
    </View>
  );
}

type BadgeProps = {
  label: string;
  accent?: boolean;
};

function Badge({label, accent = false}: BadgeProps): React.JSX.Element {
  return (
    <View style={[styles.badge, accent && styles.badgeAccent]}>
      <Text style={[styles.badgeText, accent && styles.badgeTextAccent]}>
        {label}
      </Text>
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

type ActionButtonProps = {
  label: string;
  onPress: () => void;
  disabled?: boolean;
  destructive?: boolean;
};

function ActionButton({
  label,
  onPress,
  disabled = false,
  destructive = false,
}: ActionButtonProps): React.JSX.Element {
  return (
    <Pressable
      style={[
        styles.actionButton,
        destructive && styles.actionButtonDestructive,
        disabled && styles.actionButtonDisabled,
      ]}
      onPress={onPress}
      disabled={disabled}>
      <Text
        style={[
          styles.actionButtonText,
          destructive && styles.actionButtonTextDestructive,
        ]}>
        {label}
      </Text>
    </Pressable>
  );
}

function getErrorMessage(error: unknown): string {
  if (error instanceof WalletError) {
    return `${error.code}: ${error.message}`;
  }

  if (error instanceof Error) {
    return error.message;
  }

  return 'An unexpected error occurred.';
}

const styles = StyleSheet.create({
  screen: {flex: 1},
  container: {padding: 20, gap: 16, paddingBottom: 40},
  title: {fontSize: 28, fontWeight: '700', color: '#0F172A'},
  subtitle: {fontSize: 15, color: '#475569', lineHeight: 22},
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    padding: 16,
    gap: 12,
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },
  cardTitle: {fontSize: 18, fontWeight: '600', color: '#0F172A'},
  rowBetween: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  linkText: {color: '#2563EB', fontWeight: '600'},
  note: {fontSize: 13, color: '#64748B', lineHeight: 20},
  input: {
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 12,
    fontSize: 16,
    color: '#0F172A',
    backgroundColor: '#FFFFFF',
  },
  row: {flexDirection: 'row', gap: 8},
  halfInput: {flex: 1},
  networkRow: {flexDirection: 'row', gap: 8},
  networkChip: {
    paddingHorizontal: 14,
    paddingVertical: 10,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: '#CBD5E1',
    backgroundColor: '#F8FAFC',
  },
  networkChipSelected: {
    backgroundColor: '#1D4ED8',
    borderColor: '#1D4ED8',
  },
  networkChipText: {color: '#334155', fontWeight: '600'},
  networkChipTextSelected: {color: '#FFFFFF'},
  placeholder: {fontSize: 14, color: '#64748B'},
  listItem: {
    borderWidth: 1,
    borderColor: '#E2E8F0',
    borderRadius: 12,
    padding: 12,
    backgroundColor: '#F8FAFC',
  },
  listItemSelected: {
    borderColor: '#2563EB',
    backgroundColor: '#EFF6FF',
  },
  cardSummary: {
    flexDirection: 'row',
    gap: 12,
    alignItems: 'center',
  },
  cardSummaryCompact: {gap: 10},
  cardArtPlaceholder: {
    width: 72,
    height: 48,
    borderRadius: 10,
    backgroundColor: '#1E293B',
    justifyContent: 'center',
    alignItems: 'center',
  },
  cardArtNetwork: {
    color: '#FFFFFF',
    fontWeight: '700',
    fontSize: 12,
  },
  cardSummaryContent: {flex: 1, gap: 4},
  cardBank: {fontSize: 16, fontWeight: '600', color: '#0F172A'},
  cardNumber: {fontSize: 14, color: '#475569', letterSpacing: 1},
  badgeRow: {flexDirection: 'row', flexWrap: 'wrap', gap: 6, marginTop: 4},
  badge: {
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: 999,
    backgroundColor: '#E2E8F0',
  },
  badgeAccent: {backgroundColor: '#DBEAFE'},
  badgeText: {fontSize: 11, fontWeight: '700', color: '#475569'},
  badgeTextAccent: {color: '#1D4ED8'},
  infoRow: {gap: 4},
  infoLabel: {fontSize: 13, color: '#64748B'},
  infoValue: {fontSize: 14, color: '#0F172A', fontWeight: '500'},
  actionsGrid: {flexDirection: 'row', flexWrap: 'wrap', gap: 8, marginTop: 8},
  actionButton: {
    paddingHorizontal: 14,
    paddingVertical: 10,
    borderRadius: 10,
    backgroundColor: '#EFF6FF',
    borderWidth: 1,
    borderColor: '#BFDBFE',
  },
  actionButtonDestructive: {
    backgroundColor: '#FEF2F2',
    borderColor: '#FECACA',
  },
  actionButtonDisabled: {opacity: 0.5},
  actionButtonText: {color: '#1D4ED8', fontWeight: '600'},
  actionButtonTextDestructive: {color: '#B91C1C'},
  loadingRow: {flexDirection: 'row', alignItems: 'center', gap: 8},
  loadingText: {fontSize: 14, color: '#475569'},
});

export default WalletScreen;
