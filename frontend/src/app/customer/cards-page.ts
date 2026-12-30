import { HttpClient, httpResource } from '@angular/common/http';
import { Component, effect, ElementRef, inject, signal, viewChild } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { Account, Card, Currency, IssuedCard } from '../core/models';
import { Submission } from '../core/submission';
import { Field } from '../shared/field';
import { AccountLabelPipe, IbanPipe } from '../shared/labels';
import { ResourceState } from '../shared/resource-state';
import { activeAccounts } from './active-accounts';
import { BankCard } from './bank-card';
import { NoAccount } from './no-account';

@Component({
  selector: 'app-cards-page',
  imports: [AccountLabelPipe, BankCard, Field, IbanPipe, NoAccount, ReactiveFormsModule, ResourceState],
  templateUrl: './cards-page.html',
})
export class CardsPage {
  private readonly http = inject(HttpClient);
  private readonly issuedDialog = viewChild<ElementRef<HTMLDialogElement>>('issuedDialog');

  protected readonly cards = httpResource<Card[]>(() => '/api/v1/cards');
  protected readonly accounts = httpResource<Account[]>(() => '/api/v1/accounts');
  protected readonly active = activeAccounts(this.accounts);
  /** Numéro et cryptogramme : en mémoire seulement, effacés à la fermeture. */
  protected readonly issued = signal<IssuedCard | null>(null);
  protected readonly submission = new Submission();
  protected readonly form = inject(NonNullableFormBuilder).group({
    accountId: ['', Validators.required],
    type: ['VIRTUAL'],
  });

  constructor() {
    const account = this.form.controls.accountId;
    effect(() => {
      if (!account.value && this.active().length) account.setValue(this.active()[0].id);
    });
    effect(() => this.issuedDialog()?.nativeElement.showModal());
  }

  protected currencyOf(card: Card): Currency {
    const accounts = this.accounts.hasValue() ? this.accounts.value() : [];
    return accounts.find((account) => account.id === card.accountId)?.currency ?? 'EUR';
  }

  protected issue(): void {
    const body = this.form.getRawValue();
    void this.submission.run(body, () => this.http.post<IssuedCard>('/api/v1/cards', body), (issued) => {
      this.issued.set(issued);
      this.cards.reload();
    });
  }
}
