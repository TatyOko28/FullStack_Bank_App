import { httpResource } from '@angular/common/http';
import { Component, computed, inject, OnDestroy } from '@angular/core';

import { Customer } from '../core/models';
import { NotificationService } from '../core/notification.service';
import { NavItem, Shell } from '../shared/shell';

@Component({
  selector: 'app-customer-shell',
  imports: [Shell],
  template: `<app-shell brand="Digital Bank" [items]="items()" [identity]="identity()" />`,
})
export class CustomerShell implements OnDestroy {
  private readonly notifications = inject(NotificationService);
  private readonly customer = httpResource<Customer>(() => '/api/v1/customers/me');

  protected readonly identity = computed(() =>
    this.customer.hasValue() ? `${this.customer.value().firstName} ${this.customer.value().lastName}` : '');
  protected readonly items = computed<NavItem[]>(() => [
    { path: 'accueil', title: 'Mes comptes' },
    { path: 'virement', title: 'Virement' },
    { path: 'prets', title: 'Prêts' },
    { path: 'cartes', title: 'Cartes' },
    { path: 'notifications', title: 'Notifications', count: this.notifications.unread() },
    { path: 'profil', title: 'Profil' },
  ]);

  constructor() {
    this.notifications.start();
  }

  ngOnDestroy(): void {
    this.notifications.stop();
  }
}
