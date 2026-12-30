import { Component, computed, inject } from '@angular/core';

import { SessionService } from '../core/session.service';
import { labelOf } from '../shared/labels';
import { NavItem, Shell } from '../shared/shell';
import { DashboardStore } from './dashboard.store';

@Component({
  selector: 'app-admin-shell',
  imports: [Shell],
  providers: [DashboardStore],
  template: `<app-shell brand="Administration" [items]="items()" [identity]="identity()" />`,
})
export class AdminShell {
  private readonly role = inject(SessionService).role;
  private readonly dashboard = inject(DashboardStore).dashboard;

  protected readonly identity = computed(() => labelOf(this.role() ?? ''));
  protected readonly items = computed<NavItem[]>(() => {
    const counts = this.dashboard.hasValue() ? this.dashboard.value() : null;
    const items: NavItem[] = [
      { path: 'synthese', title: 'Vue d’ensemble' },
      { path: 'clients', title: 'Clients', count: counts?.pendingKyc },
      { path: 'guichet', title: 'Guichet' },
      { path: 'prets', title: 'Demandes de prêt', count: counts?.pendingLoans },
      { path: 'fraude', title: 'Contrôle de fraude', count: counts?.openFraudCases },
    ];
    if (this.role() === 'ADMIN') {
      items.push({ path: 'comptabilite', title: 'Comptabilité' }, { path: 'utilisateurs', title: 'Utilisateurs' },
        { path: 'audit', title: 'Journal d’audit' });
    }
    return items;
  });
}
