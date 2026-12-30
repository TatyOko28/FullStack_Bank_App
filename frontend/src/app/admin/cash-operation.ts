import { formatCurrency } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, input, OnInit } from '@angular/core';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { Transaction } from '../core/models';
import { idempotent, Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { amountValidators } from '../core/validators';
import { Field } from '../shared/field';

@Component({
  selector: 'app-cash-operation',
  imports: [Field, ReactiveFormsModule],
  template: `
    <section class="panel">
      <h2>{{ title() }}</h2>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <app-field label="IBAN du client" [control]="form.controls.iban"><input formControlName="iban" autocomplete="off"></app-field>
        <app-field label="Montant" [control]="form.controls.amount">
          <input type="number" formControlName="amount" min="0.01" step="0.01" inputmode="decimal">
        </app-field>
        <app-field label="Libellé" [control]="form.controls.description"><input formControlName="description"></app-field>
        <button type="submit" class="primary" [disabled]="submission.pending()">{{ title() }}</button>
      </form>
    </section>
  `,
})
export class CashOperation implements OnInit {
  readonly title = input.required<string>();
  readonly path = input.required<'deposits' | 'withdrawals'>();

  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);
  protected readonly submission = new Submission();
  protected readonly form = inject(NonNullableFormBuilder).group({
    iban: ['', [Validators.required, Validators.maxLength(42)]],
    amount: new FormControl<number | null>(null, amountValidators()),
    description: ['', [Validators.required, Validators.maxLength(200)]],
  });

  ngOnInit(): void {
    this.reset();
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    const body = this.form.getRawValue();
    void this.submission.run(body,
      (key) => this.http.post<Transaction>(`/api/v1/admin/cash/${this.path()}`, body, idempotent(key)), (t) => {
        this.toasts.success(`${this.title()} enregistré`,
          `${formatCurrency(t.amount, 'fr', t.currency)}, référence ${t.reference}`);
        this.reset();
      });
  }

  private reset(): void {
    this.form.reset({ description: `${this.title()} au guichet` });
  }
}
