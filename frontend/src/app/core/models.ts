/** Contrat de l'API, identique aux DTO Java. */
export type Role = 'CUSTOMER' | 'EMPLOYEE' | 'ADMIN';
export type Currency = 'EUR' | 'USD' | 'GBP';
export type KycStatus = 'PENDING' | 'VERIFIED' | 'REJECTED';
export type AccountStatus = 'ACTIVE' | 'FROZEN' | 'CLOSED';
export type LoanStatus = 'PENDING' | 'ACTIVE' | 'REJECTED' | 'PAID_OFF';
export type CardStatus = 'ACTIVE' | 'FROZEN' | 'BLOCKED';
export type FraudCaseStatus = 'OPEN' | 'APPROVED' | 'REJECTED' | 'AUTO_BLOCKED';
export type TransactionStatus = 'PENDING_REVIEW' | 'COMPLETED' | 'REJECTED';

export interface Session {
  accessToken: string;
  refreshToken: string;
  role: Role;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Customer {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  birthDate: string;
  address: string;
  city: string;
  country: string;
  kycStatus: KycStatus;
  kycComment: string | null;
  createdAt: string;
}

export interface Account {
  id: string;
  iban: string;
  type: 'CHECKING' | 'SAVINGS';
  currency: Currency;
  status: AccountStatus;
  balance: number;
  available: number;
  createdAt: string;
}

export interface Transaction {
  id: string;
  reference: string;
  type: string;
  status: TransactionStatus;
  sourceIban: string | null;
  destinationIban: string | null;
  amount: number;
  currency: Currency;
  description: string;
  failureReason: string | null;
  createdAt: string;
  completedAt: string | null;
}

export interface Loan {
  id: string;
  reference: string;
  accountId: string;
  product: 'PERSONAL' | 'AUTO' | 'MORTGAGE';
  principal: number;
  currency: Currency;
  annualRate: number;
  termMonths: number;
  monthlyPayment: number;
  outstandingPrincipal: number;
  status: LoanStatus;
  purpose: string;
  rejectionReason: string | null;
  createdAt: string;
}

export interface Installment {
  number: number;
  dueDate: string;
  principal: number;
  interest: number;
  total: number;
  status: 'PENDING' | 'OVERDUE' | 'PAID';
}

export interface LoanDetail {
  loan: Loan;
  installments: Installment[];
}

export interface LoanSimulation {
  annualRate: number;
  monthlyPayment: number;
  totalInterest: number;
  totalCost: number;
}

export interface Card {
  id: string;
  accountId: string;
  type: 'VIRTUAL' | 'PHYSICAL';
  holderName: string;
  maskedNumber: string;
  expiry: string;
  dailyLimit: number;
  status: CardStatus;
}

export interface IssuedCard {
  card: Card;
  number: string;
  cvv: string;
}

export interface AppNotification {
  id: string;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
}

export interface FraudCase {
  id: string;
  score: number;
  reasons: string;
  status: FraudCaseStatus;
  createdAt: string;
  transaction: Transaction;
}

export interface CurrencyTotal {
  currency: Currency;
  amount: number;
}

export interface AdminDashboard {
  customers: number;
  pendingKyc: number;
  openAccounts: number;
  pendingLoans: number;
  openFraudCases: number;
  overdueInstallments: number;
  deposits: CurrencyTotal[];
  outstandingLoans: CurrencyTotal[];
  dailyVolumes: { day: string; count: number }[];
}

export interface TrialBalanceLine {
  code: string;
  name: string;
  type: 'ASSET' | 'LIABILITY' | 'EQUITY' | 'INCOME' | 'EXPENSE';
  currency: Currency;
  debit: number;
  credit: number;
  balance: number;
}

export interface Reconciliation {
  consistent: boolean;
  mismatches: unknown[];
  unbalancedEntries: string[];
}

export interface User {
  id: string;
  email: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

export interface AuditEntry {
  id: string;
  type: string;
  payload: string;
  occurredAt: string;
}
