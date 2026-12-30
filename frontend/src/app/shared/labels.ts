import { inject, LOCALE_ID, Pipe, PipeTransform } from '@angular/core';
import { formatCurrency, getCurrencySymbol } from '@angular/common';

import { Account } from '../core/models';

type Tone = 'ok' | 'warn' | 'bad' | '';

const LABELS: Record<string, [text: string, tone?: Tone]> = {
  ACTIVE: ['Actif', 'ok'], FROZEN: ['Gelé', 'warn'], CLOSED: ['Clôturé'], BLOCKED: ['Opposition', 'bad'],
  PENDING: ['En attente', 'warn'], VERIFIED: ['Vérifié', 'ok'], REJECTED: ['Refusé', 'bad'], PAID_OFF: ['Soldé', 'ok'],
  PAID: ['Payée', 'ok'], OVERDUE: ['Impayée', 'bad'], COMPLETED: ['Exécuté', 'ok'],
  PENDING_REVIEW: ['En vérification', 'warn'], OPEN: ['À traiter', 'warn'], APPROVED: ['Autorisé', 'ok'],
  AUTO_BLOCKED: ['Bloqué', 'bad'], CHECKING: ['Compte courant'], SAVINGS: ['Compte épargne'], VIRTUAL: ['Virtuelle'],
  PHYSICAL: ['Physique'], PERSONAL: ['Personnel'], AUTO: ['Auto'], MORTGAGE: ['Immobilier'], DEPOSIT: ['Dépôt'],
  WITHDRAWAL: ['Retrait'], TRANSFER: ['Virement'], LOAN_DISBURSEMENT: ['Prêt versé'],
  LOAN_REPAYMENT: ['Échéance de prêt'], CARD_PAYMENT: ['Paiement carte'], CUSTOMER: ['Client'],
  EMPLOYEE: ['Conseiller'], ADMIN: ['Administrateur'], ASSET: ['Actif'], LIABILITY: ['Passif'], INCOME: ['Produit'],
  EXPENSE: ['Charge'], EQUITY: ['Capitaux'],
};

export const labelOf = (code: string): string => LABELS[code]?.[0] ?? code;
export const toneOf = (code: string): Tone => LABELS[code]?.[1] ?? '';

@Pipe({ name: 'label' })
export class LabelPipe implements PipeTransform {
  transform = labelOf;
}

@Pipe({ name: 'iban' })
export class IbanPipe implements PipeTransform {
  transform(value: string | null): string {
    return value?.replace(/(.{4})/g, '$1 ').trim() ?? '';
  }
}

/** Texte d'une option de compte : type, fin d'IBAN et disponible. */
@Pipe({ name: 'accountLabel' })
export class AccountLabelPipe implements PipeTransform {
  private readonly locale = inject(LOCALE_ID);

  transform(a: Account): string {
    const available = formatCurrency(a.available, this.locale, getCurrencySymbol(a.currency, 'narrow'), a.currency);
    return `${labelOf(a.type)} ${a.currency} · …${a.iban.slice(-4)} · ${available} disponibles`;
  }
}
