import { CurrencyPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, computed } from '@angular/core';

import { Reconciliation, TrialBalanceLine } from '../core/models';
import { LabelPipe } from '../shared/labels';
import { ResourceState } from '../shared/resource-state';

@Component({
  selector: 'app-ledger-page',
  imports: [CurrencyPipe, LabelPipe, ResourceState],
  templateUrl: './ledger-page.html',
})
export class LedgerPage {
  protected readonly report = httpResource<Reconciliation>(() => '/api/v1/admin/ledger/reconciliation');
  protected readonly balance = httpResource<TrialBalanceLine[]>(() => '/api/v1/admin/ledger/trial-balance');
  protected readonly lines = computed(() =>
    this.balance.hasValue() ? this.balance.value().filter((line) => line.debit || line.credit) : []);
}
