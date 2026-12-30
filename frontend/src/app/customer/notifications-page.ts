import { DatePipe } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';

import { AppNotification, Page } from '../core/models';
import { NotificationService } from '../core/notification.service';
import { Submission } from '../core/submission';
import { Pager } from '../shared/pager';
import { ResourceState } from '../shared/resource-state';

@Component({
  selector: 'app-notifications-page',
  imports: [DatePipe, Pager, ResourceState],
  template: `
    <h1>Notifications</h1>
    <app-resource-state [resource]="list" />
    @if (list.hasValue()) {
      <section class="panel">
        @if (hasUnread()) {
          <button type="button" class="sm" [disabled]="submission.pending()" (click)="readAll()">Tout marquer comme lu</button>
        }
        <div class="list">
          @for (n of list.value().content; track n.id) {
            <div [class.unread]="!n.read">
              <strong>{{ n.title }}</strong>
              <div>{{ n.message }}</div>
              <div class="small muted">{{ n.createdAt | date: 'dd/MM/yyyy HH:mm' }}</div>
            </div>
          } @empty {
            <p class="muted">Aucune notification.</p>
          }
        </div>
        <app-pager [(page)]="page" [totalPages]="list.value().totalPages" />
      </section>
    }
  `,
})
export class NotificationsPage {
  private readonly http = inject(HttpClient);
  private readonly notifications = inject(NotificationService);
  protected readonly page = signal(0);
  protected readonly submission = new Submission();
  /** Dépend aussi du compteur de réception : la liste se recharge à chaque nouvelle notification. */
  protected readonly list = httpResource<Page<AppNotification>>(() => ({
    url: '/api/v1/notifications',
    params: { size: 30, page: this.page(), v: this.notifications.received() },
  }));
  protected readonly hasUnread = computed(() => this.list.hasValue() && this.list.value().content.some((n) => !n.read));

  protected readAll(): void {
    void this.submission.run('read-all', () => this.http.post('/api/v1/notifications/read-all', null), () => {
      this.list.reload();
      void this.notifications.refreshUnread();
    });
  }
}
