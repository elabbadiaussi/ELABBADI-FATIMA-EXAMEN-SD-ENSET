export type PersonType = 'PHYSIQUE' | 'MORALE';
export type TransferType = 'NORMAL' | 'INSTANTANE';
export type TransferStatus = 'PENDING' | 'EXECUTED' | 'REJECTED' | 'CANCELED';

export interface Beneficiary {
  id: string;
  nom: string;
  prenom: string | null;
  rib: string;
  type: PersonType;
}

export interface BeneficiaryRequest {
  nom: string;
  prenom: string;
  rib: string;
  type: PersonType;
}

export interface Transfer {
  id: string;
  beneficiaryId: string;
  sourceRib: string;
  amount: number;
  description: string;
  date: string;
  type: TransferType;
  status: TransferStatus;
  lastStatusReason: string | null;
}

export interface TransferRequest {
  beneficiaryId: string;
  sourceRib: string;
  amount: number | null;
  description: string;
  type: TransferType;
}

export interface ChatAnswer {
  question: string;
  answer: string;
}
