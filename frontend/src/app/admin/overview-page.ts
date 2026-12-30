import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { ResourceState } from '../shared/resource-state';
import { DashboardStore } from './dashboard.store';

@Component({
  selector: 'app-overview-page',
  imports: [CurrencyPipe, DatePipe, ResourceState, RouterLink],
  templateUrl: './overview-page.html',
})
export class OverviewPage {
  protected readonly dashboard = inject(DashboardStore).dashboard;
  protected readonly todo = computed(() => {
    if (!this.dashboard.hasValue()) return [];
    const d = this.dashboard.value();
    return [
      { title: 'Identités à vérifier', value: d.pendingKyc, link: '../clients' },
      { title: 'Prêts à étudier', value: d.pendingLoans, link: '../prets' },
      { title: 'Alertes de fraude', value: d.openFraudCases, link: '../fraude' },
      { title: 'Échéances impayées', value: d.overdueInstallments, link: null },
    ];
  });
  protected readonly bars = computed(() => {
    if (!this.dashboard.hasValue()) return [];
    const volumes = this.dashboard.value().dailyVolumes;
    const max = Math.max(1, ...volumes.map((v) => v.count));
    return volumes.map((v) => ({ ...v, height: (v.count / max) * 75 }));
  });
  protected readonly chartSummary = computed(() => this.bars().map((b) => `${b.day} : ${b.count}`).join(', '));

  constructor() {
    this.dashboard.reload();
  }
}
