import { CurrencyPipe, formatCurrency } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, input, output } from '@angular/core';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { DialogService } from '../core/dialog.service';
import { Card, Currency, Transaction } from '../core/models';
import { idempotent, Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { amountValidators } from '../core/validators';
import { Field } from '../shared/field';
import { LabelPipe } from '../shared/labels';
import { Tag } from '../shared/tag';

@Component({
  selector: 'app-bank-card',
  imports: [CurrencyPipe, Field, LabelPipe, ReactiveFormsModule, Tag],
  templateUrl: './bank-card.html',
})
export class BankCard {
  readonly card = input.required<Card>();
  readonly currency = input<Currency>('EUR');
  readonly changed = output<void>();

  private readonly http = inject(HttpClient);
  private readonly dialogs = inject(DialogService);
  private readonly toasts = inject(ToastService);
  protected readonly submission = new Submission();
  protected readonly payment = inject(NonNullableFormBuilder).group({
    merchant: ['', [Validators.required, Validators.maxLength(200)]],
    amount: new FormControl<number | null>(null, amountValidators()),
  });

  protected change(action: 'freeze' | 'unfreeze' | 'block', message: string): void {
    const url = `/api/v1/cards/${this.card().id}/${action}`;
    void this.submission.run(url, () => this.http.post(url, null), () => this.done(message));
  }

  protected async block(): Promise<void> {
    const answer = await this.dialogs.ask({
      title: 'Mettre la carte en opposition ?',
      message: 'C’est définitif : elle ne pourra plus jamais servir.',
      confirm: 'Mettre en opposition',
    });
    if (answer !== null) this.change('block', 'Carte en opposition');
  }

  protected async changeLimit(): Promise<void> {
    const answer = await this.dialogs.ask({
      title: 'Modifier le plafond', prompt: 'Nouveau plafond quotidien', required: true,
    });
    if (answer === null) return;
    const dailyLimit = Number(answer.replace(/\s/g, '').replace(',', '.'));
    if (!(dailyLimit > 0)) {
      this.toasts.error('Montant invalide', 'Saisissez un nombre, par exemple 800.');
      return;
    }
    void this.submission.run({ dailyLimit },
      () => this.http.patch(`/api/v1/cards/${this.card().id}/limit`, { dailyLimit }),
      () => this.done('Plafond modifié'));
  }

  protected pay(): void {
    this.payment.markAllAsTouched();
    if (this.payment.invalid) return;
    const body = this.payment.getRawValue();
    void this.submission.run(body,
      (key) => this.http.post<Transaction>(`/api/v1/cards/${this.card().id}/payments`, body, idempotent(key)),
      (t) => {
        this.payment.reset();
        this.done('Paiement accepté', `${formatCurrency(t.amount, 'fr', t.currency)} chez ${t.description}`);
      });
  }

  private done(title: string, message = ''): void {
    this.toasts.success(title, message);
    this.changed.emit();
  }
}
