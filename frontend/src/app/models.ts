export type PersonType = 'PHYSICAL' | 'LEGAL';
export type TransferType = 'NORMAL' | 'INSTANT';
export type Status = 'PENDING' | 'EXECUTED' | 'REJECTED' | 'CANCELED';
export type TransferAction = 'execute' | 'reject' | 'cancel';

export interface BeneficiaryDraft {
  firstName: string;
  lastName: string;
  rib: string;
  personType: PersonType;
}
export interface Beneficiary extends BeneficiaryDraft { id: string; }

export interface TransferDraft {
  beneficiaryId: string;
  sourceAccountRib: string;
  amount: number | null;
  description: string;
  date: string;
  transferType: TransferType;
}
export interface Transfer extends TransferDraft {
  id: string;
  amount: number;
  status: Status;
}

export interface Accepted { id: string; }
export interface ChatAnswer { answer: string; tools: string[]; }

export const statusLabels: Record<Status, string> = {
  PENDING: 'En attente',
  EXECUTED: 'Exécuté',
  REJECTED: 'Rejeté',
  CANCELED: 'Annulé',
};

export const personLabels: Record<PersonType, string> = {
  PHYSICAL: 'Personne physique',
  LEGAL: 'Personne morale',
};
