import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';

import { Account, Customer, Page, Transaction } from '../core/models';
import { NotificationService } from '../core/notification.service';
import { Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { Field } from '../shared/field';
import { IbanPipe, LabelPipe } from '../shared/labels';
import { Pager } from '../shared/pager';
import { ResourceState } from '../shared/resource-state';
import { Tag } from '../shared/tag';

@Component({
  selector: 'app-accounts-page',
  imports: [CurrencyPipe, DatePipe, Field, IbanPipe, LabelPipe, Pager, ReactiveFormsModule, ResourceState, Tag],
  templateUrl: './accounts-page.html',
})
export class AccountsPage {
  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);
  private readonly notifications = inject(NotificationService);
  private readonly selectedId = signal<string | null>(null);

  protected readonly page = signal(0);
  protected readonly customer = httpResource<Customer>(() => '/api/v1/customers/me');
  protected readonly accounts = httpResource<Account[]>(() => '/api/v1/accounts');
  protected readonly selected = computed(() => {
    const all = this.accounts.hasValue() ? this.accounts.value() : [];
    return all.find((account) => account.id === this.selectedId()) ?? all[0];
  });
  private readonly historyUrl = computed(() => {
    const id = this.selected()?.id;
    return id && `/api/v1/accounts/${id}/transactions?size=20&page=${this.page()}`;
  });
  protected readonly history = httpResource<Page<Transaction>>(() => this.historyUrl());

  protected readonly submission = new Submission();
  protected readonly form = inject(NonNullableFormBuilder).group({ type: 'CHECKING', currency: 'EUR' });

  constructor() {
    let first = true;
    effect(() => {
      this.notifications.received();
      if (first) first = false;
      else untracked(() => this.reload());
    });
  }

  protected select(account: Account): void {
    this.selectedId.set(account.id);
    this.page.set(0);
  }

  protected isIncoming(transaction: Transaction): boolean {
    return transaction.destinationIban === this.selected()?.iban;
  }

  protected open(): void {
    const body = this.form.getRawValue();
    void this.submission.run(body, () => this.http.post<Account>('/api/v1/accounts', body), (account) => {
      this.toasts.success('Compte ouvert');
      this.select(account);
      this.accounts.reload();
    });
  }

  private reload(): void {
    this.customer.reload();
    this.accounts.reload();
    this.history.reload();
  }
}
