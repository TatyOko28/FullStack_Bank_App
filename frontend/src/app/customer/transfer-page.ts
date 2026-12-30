import { formatCurrency } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import { Component, effect, inject } from '@angular/core';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { Account, Transaction } from '../core/models';
import { idempotent, Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { amountValidators } from '../core/validators';
import { Field } from '../shared/field';
import { AccountLabelPipe } from '../shared/labels';
import { ResourceState } from '../shared/resource-state';
import { activeAccounts } from './active-accounts';
import { NoAccount } from './no-account';

@Component({
  selector: 'app-transfer-page',
  imports: [AccountLabelPipe, Field, NoAccount, ReactiveFormsModule, ResourceState],
  templateUrl: './transfer-page.html',
})
export class TransferPage {
  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);

  protected readonly accounts = httpResource<Account[]>(() => '/api/v1/accounts');
  protected readonly active = activeAccounts(this.accounts);
  protected readonly submission = new Submission();
  protected readonly form = inject(NonNullableFormBuilder).group({
    sourceAccountId: ['', Validators.required],
    destinationIban: ['', [Validators.required, Validators.maxLength(42)]],
    amount: new FormControl<number | null>(null, amountValidators()),
    description: ['', [Validators.required, Validators.maxLength(200)]],
  });

  constructor() {
    const source = this.form.controls.sourceAccountId;
    effect(() => {
      if (!source.value && this.active().length) source.setValue(this.active()[0].id);
    });
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    const body = this.form.getRawValue();
    void this.submission.run(body,
      (key) => this.http.post<Transaction>('/api/v1/transfers', body, idempotent(key)),
      (transfer) => this.onResult(transfer));
  }

  private onResult(transfer: Transaction): void {
    if (transfer.status === 'REJECTED') {
      this.toasts.error('Virement refusé', transfer.failureReason ?? '');
      return;
    }
    if (transfer.status === 'PENDING_REVIEW') {
      this.toasts.success('Virement en vérification', 'Les fonds sont réservés. Vous serez prévenu de la décision.');
    } else {
      const amount = formatCurrency(transfer.amount, 'fr', transfer.currency);
      this.toasts.success('Virement envoyé', `${amount}, référence ${transfer.reference}`);
    }
    this.form.reset({ sourceAccountId: this.form.controls.sourceAccountId.value });
    this.accounts.reload();
  }
}
