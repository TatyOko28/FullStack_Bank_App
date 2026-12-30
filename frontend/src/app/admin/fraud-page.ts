import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';

import { DialogService } from '../core/dialog.service';
import { FraudCase } from '../core/models';
import { Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { IbanPipe } from '../shared/labels';
import { Pager } from '../shared/pager';
import { ResourceState } from '../shared/resource-state';
import { Tag } from '../shared/tag';
import { DashboardStore } from './dashboard.store';
import { pagedList } from './paged-list';
import { StatusFilter } from './status-filter';

@Component({
  selector: 'app-fraud-page',
  imports: [CurrencyPipe, DatePipe, IbanPipe, Pager, ResourceState, StatusFilter, Tag],
  templateUrl: './fraud-page.html',
})
export class FraudPage {
  private readonly http = inject(HttpClient);
  private readonly dialogs = inject(DialogService);
  private readonly toasts = inject(ToastService);
  private readonly dashboard = inject(DashboardStore).dashboard;

  protected readonly list = pagedList<FraudCase>('/api/v1/admin/fraud/cases', 'OPEN');
  protected readonly filters = [
    { value: 'OPEN', label: 'À traiter' },
    { value: 'APPROVED', label: 'Autorisés' },
    { value: 'REJECTED', label: 'Refusés' },
    { value: 'AUTO_BLOCKED', label: 'Bloqués d’office' },
    { value: '', label: 'Tous' },
  ];
  protected readonly submission = new Submission();

  protected async decide(fraudCase: FraudCase, action: 'approve' | 'reject'): Promise<void> {
    const confirm = action === 'approve' ? 'Autoriser' : 'Refuser';
    const comment = await this.dialogs.ask({
      title: `${confirm} ce virement ?`, confirm, prompt: 'Commentaire (facultatif)',
    });
    if (comment === null) return;
    void this.submission.run([fraudCase.id, action, comment],
      () => this.http.post(`/api/v1/admin/fraud/cases/${fraudCase.id}/${action}`, { comment }), () => {
        this.toasts.success('Décision enregistrée');
        this.list.resource.reload();
        this.dashboard.reload();
      });
  }
}
