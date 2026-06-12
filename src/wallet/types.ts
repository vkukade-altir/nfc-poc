export type CardNetwork = 'VISA' | 'MASTERCARD';

export type CardStatus = 'ACTIVE' | 'SUSPENDED' | 'EXPIRED';

export type CardMetadata = {
  tokenRefId: string;
  bankName: string;
  network: CardNetwork;
  last4Digits: string;
  status: CardStatus;
  isDefault: boolean;
  createdAtEpochMs: number;
  updatedAtEpochMs: number;
  hasProvisioningFile: boolean;
};

export type ProvisionCardInput = {
  cardNumber: string;
  cvv: string;
  expiryMonth: string;
  expiryYear: string;
  network: CardNetwork;
  bankName: string;
};

export type WalletErrorCode =
  | 'INVALID_INPUT'
  | 'CARD_NOT_FOUND'
  | 'CARD_ALREADY_EXISTS'
  | 'PROVISIONING_FAILED'
  | 'DATABASE_ERROR'
  | 'INVALID_CARD_STATUS';

export class WalletError extends Error {
  readonly code: WalletErrorCode;

  constructor(code: WalletErrorCode, message: string) {
    super(message);
    this.name = 'WalletError';
    this.code = code;
  }
}
