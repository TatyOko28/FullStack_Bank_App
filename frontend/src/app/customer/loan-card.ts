import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import { Component, inject, input, output, signal } from '@angular/core';

import { Loan, LoanDetail } from '../core/models';
import { idempotent, Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { LabelPipe } from '../shared/labels';
import { ResourceState } from '../shared/resource-state';
import { Tag } from '../shared/tag';

@Component({
  selector: 'app-loan-card',
  imports: [CurrencyPipe, DatePipe, DecimalPipe, LabelPipe, ResourceState, Tag],
  templateUrl: './loan-card.html',
})
export class LoanCard {
  readonly loan = input.required<Loan>();
  readonly paid = output<void>();

  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);
  protected readonly submission = new Submission();
  protected readonly showSchedule = signal(false);
  protected readonly detail = httpResource<LoanDetail>(() =>
    this.showSchedule() ? `/api/v1/loans/${this.loan().id}` : undefined);

  protected payNext(): void {
    const { id } = this.loan();
    void this.submission.run(id,
      (key) => this.http.post(`/api/v1/loans/${id}/repayments`, null, idempotent(key)),
      () => {
        this.toasts.success('Échéance réglée');
        this.detail.reload();
        this.paid.emit();
      });
  }
}
