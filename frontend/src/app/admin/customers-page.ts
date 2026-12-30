import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';

import { DialogService } from '../core/dialog.service';
import { Customer } from '../core/models';
import { Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { Pager } from '../shared/pager';
import { ResourceState } from '../shared/resource-state';
import { Tag } from '../shared/tag';
import { CustomerAccounts } from './customer-accounts';
import { DashboardStore } from './dashboard.store';
import { pagedList } from './paged-list';
import { StatusFilter } from './status-filter';

@Component({
  selector: 'app-customers-page',
  imports: [CustomerAccounts, DatePipe, Pager, ResourceState, StatusFilter, Tag],
  templateUrl: './customers-page.html',
})
export class CustomersPage {
  private readonly http = inject(HttpClient);
  private readonly dialogs = inject(DialogService);
  private readonly toasts = inject(ToastService);
  private readonly dashboard = inject(DashboardStore).dashboard;

  protected readonly list = pagedList<Customer>('/api/v1/admin/customers', 'PENDING');
  protected readonly filters = [
    { value: 'PENDING', label: 'À vérifier' },
    { value: 'VERIFIED', label: 'Vérifiés' },
    { value: 'REJECTED', label: 'Refusés' },
    { value: '', label: 'Tous' },
  ];
  protected readonly submission = new Submission();
  protected readonly accountsOf = signal<Customer | null>(null);

  protected approve(customer: Customer): void {
    this.review(customer, { approved: true }, 'Identité validée');
  }

  protected async reject(customer: Customer): Promise<void> {
    const comment = await this.dialogs.ask({
      title: 'Refuser ce dossier ?', message: 'Le motif sera communiqué au client.', confirm: 'Refuser',
      prompt: 'Motif', required: true,
    });
    if (comment) this.review(customer, { approved: false, comment }, 'Dossier refusé');
  }

  private review(customer: Customer, decision: object, message: string): void {
    void this.submission.run([customer.id, decision],
      () => this.http.patch(`/api/v1/admin/customers/${customer.id}/kyc`, decision), () => {
        this.toasts.success(message);
        this.list.resource.reload();
        this.dashboard.reload();
      });
  }
}
