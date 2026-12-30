import { CurrencyPipe, DatePipe, DecimalPipe, formatCurrency } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';

import { DialogService } from '../core/dialog.service';
import { Loan } from '../core/models';
import { Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { LabelPipe } from '../shared/labels';
import { Pager } from '../shared/pager';
import { ResourceState } from '../shared/resource-state';
import { Tag } from '../shared/tag';
import { DashboardStore } from './dashboard.store';
import { pagedList } from './paged-list';
import { StatusFilter } from './status-filter';

@Component({
  selector: 'app-loan-requests-page',
  imports: [CurrencyPipe, DatePipe, DecimalPipe, LabelPipe, Pager, ResourceState, StatusFilter, Tag],
  templateUrl: './loan-requests-page.html',
})
export class LoanRequestsPage {
  private readonly http = inject(HttpClient);
  private readonly dialogs = inject(DialogService);
  private readonly toasts = inject(ToastService);
  private readonly dashboard = inject(DashboardStore).dashboard;

  protected readonly list = pagedList<Loan>('/api/v1/admin/loans', 'PENDING');
  protected readonly filters = [
    { value: 'PENDING', label: 'À étudier' },
    { value: 'ACTIVE', label: 'En cours' },
    { value: 'PAID_OFF', label: 'Soldés' },
    { value: 'REJECTED', label: 'Refusés' },
    { value: '', label: 'Tous' },
  ];
  protected readonly submission = new Submission();

  protected async approve(loan: Loan): Promise<void> {
    const answer = await this.dialogs.ask({
      title: 'Accorder ce prêt ?',
      message: `${formatCurrency(loan.principal, 'fr', loan.currency)} seront versés immédiatement.`,
      confirm: 'Accorder et verser',
    });
    if (answer !== null) this.decide(loan, 'approve', null, 'Prêt accordé, fonds versés');
  }

  protected async reject(loan: Loan): Promise<void> {
    const reason = await this.dialogs.ask({
      title: 'Refuser cette demande ?', message: 'Le motif sera visible par le client.', confirm: 'Refuser',
      prompt: 'Motif', required: true,
    });
    if (reason) this.decide(loan, 'reject', { reason }, 'Demande refusée');
  }

  private decide(loan: Loan, action: string, body: object | null, message: string): void {
    void this.submission.run([loan.id, action, body],
      () => this.http.post(`/api/v1/admin/loans/${loan.id}/${action}`, body), () => {
        this.toasts.success(message);
        this.list.resource.reload();
        this.dashboard.reload();
      });
  }
}
