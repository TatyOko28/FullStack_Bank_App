import { CurrencyPipe } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import { Component, effect, inject, signal } from '@angular/core';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { Account, Loan, LoanSimulation } from '../core/models';
import { idempotent, Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { amountValidators } from '../core/validators';
import { Field } from '../shared/field';
import { AccountLabelPipe } from '../shared/labels';
import { ResourceState } from '../shared/resource-state';
import { activeAccounts } from './active-accounts';
import { LoanCard } from './loan-card';
import { NoAccount } from './no-account';

@Component({
  selector: 'app-loans-page',
  imports: [AccountLabelPipe, CurrencyPipe, Field, LoanCard, NoAccount, ReactiveFormsModule, ResourceState],
  templateUrl: './loans-page.html',
})
export class LoansPage {
  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly products = [
    { value: 'PERSONAL', label: 'Personnel (6,5 %)' },
    { value: 'AUTO', label: 'Auto (4,2 %)' },
    { value: 'MORTGAGE', label: 'Immobilier (3,4 %)' },
  ];
  protected readonly loans = httpResource<Loan[]>(() => '/api/v1/loans');
  protected readonly accounts = httpResource<Account[]>(() => '/api/v1/accounts');
  protected readonly active = activeAccounts(this.accounts);
  protected readonly simulation = signal<LoanSimulation | null>(null);

  protected readonly simulating = new Submission();
  protected readonly applying = new Submission();
  protected readonly simulationForm = this.fb.group(this.terms());
  protected readonly applicationForm = this.fb.group({
    accountId: ['', Validators.required],
    ...this.terms(),
    purpose: ['', [Validators.required, Validators.maxLength(200)]],
  });

  constructor() {
    const account = this.applicationForm.controls.accountId;
    effect(() => {
      if (!account.value && this.active().length) account.setValue(this.active()[0].id);
    });
  }

  protected simulate(): void {
    this.simulationForm.markAllAsTouched();
    if (this.simulationForm.invalid) return;
    const body = this.simulationForm.getRawValue();
    void this.simulating.run(body, () => this.http.post<LoanSimulation>('/api/v1/loans/simulations', body),
      (result) => this.simulation.set(result));
  }

  protected apply(): void {
    this.applicationForm.markAllAsTouched();
    if (this.applicationForm.invalid) return;
    const body = this.applicationForm.getRawValue();
    void this.applying.run(body, (key) => this.http.post<Loan>('/api/v1/loans', body, idempotent(key)), () => {
      this.toasts.success('Demande envoyée', 'Un conseiller va l’étudier.');
      this.applicationForm.controls.purpose.reset();
      this.loans.reload();
    });
  }

  private terms() {
    return {
      product: ['PERSONAL'],
      amount: new FormControl<number | null>(10000, amountValidators(500)),
      termMonths: new FormControl<number | null>(48,
        [Validators.required, Validators.min(6), Validators.max(300), Validators.pattern(/^\d+$/)]),
    };
  }
}
