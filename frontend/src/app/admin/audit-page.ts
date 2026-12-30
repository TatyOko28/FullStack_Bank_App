import { DatePipe } from '@angular/common';
import { Component } from '@angular/core';

import { AuditEntry } from '../core/models';
import { Pager } from '../shared/pager';
import { ResourceState } from '../shared/resource-state';
import { pagedList } from './paged-list';

@Component({
  selector: 'app-audit-page',
  imports: [DatePipe, Pager, ResourceState],
  template: `
    <h1>Journal d’audit</h1>
    <app-resource-state [resource]="list.resource" />
    @if (list.resource.hasValue()) {
      <section class="panel">
        <div class="scroll">
          <table>
            <thead><tr><th scope="col">Date</th><th scope="col">Événement</th><th scope="col">Détails</th></tr></thead>
            <tbody>
              @for (entry of list.resource.value().content; track entry.id) {
                <tr>
                  <td class="num">{{ entry.occurredAt | date: 'dd/MM/yyyy HH:mm:ss' }}</td>
                  <td>{{ entry.type }}</td>
                  <td class="mono">{{ details(entry) }}</td>
                </tr>
              } @empty {
                <tr><td colspan="3" class="muted">Aucun événement.</td></tr>
              }
            </tbody>
          </table>
        </div>
        <app-pager [(page)]="list.page" [totalPages]="list.resource.value().totalPages" />
      </section>
    }
  `,
})
export class AuditPage {
  protected readonly list = pagedList<AuditEntry>('/api/v1/admin/audit');

  protected details(entry: AuditEntry): string {
    return Object.entries(JSON.parse(entry.payload) as Record<string, string>)
      .map(([key, value]) => `${key}: ${value}`).join(' · ');
  }
}
