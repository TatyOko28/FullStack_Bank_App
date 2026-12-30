import { CurrencyPipe } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import { afterNextRender, Component, ElementRef, inject, input, output, viewChild } from '@angular/core';

import { Account, AccountStatus, Customer } from '../core/models';
import { Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { IbanPipe, LabelPipe } from '../shared/labels';
import { ResourceState } from '../shared/resource-state';
import { Tag } from '../shared/tag';

@Component({
  selector: 'app-customer-accounts',
  imports: [CurrencyPipe, IbanPipe, LabelPipe, ResourceState, Tag],
  template: `
    <dialog #box (close)="closed.emit()" aria-labelledby="accounts-title">
      <h2 id="accounts-title">Comptes de {{ customer().firstName }} {{ customer().lastName }}</h2>
      <app-resource-state [resource]="accounts" />
      @if (accounts.hasValue()) {
        <div class="list">
          @for (a of accounts.value(); track a.id) {
            <div>
              <div class="actions">
                <strong>{{ a.type | label }}</strong><app-tag [value]="a.status" />
                <span class="num">{{ a.balance | currency: a.currency }}</span>
              </div>
              <div class="mono muted">{{ a.iban | iban }}</div>
              @if (a.status === 'ACTIVE') {
                <button type="button" class="sm" [disabled]="submission.pending()" (click)="change(a, 'FROZEN')">Geler</button>
              } @else if (a.status === 'FROZEN') {
                <button type="button" class="sm" [disabled]="submission.pending()" (click)="change(a, 'ACTIVE')">Réactiver</button>
              }
            </div>
          } @empty {
            <p class="muted">Aucun compte ouvert.</p>
          }
        </div>
      }
      <div class="actions spaced"><button type="button" (click)="box.close()">Fermer</button></div>
    </dialog>
  `,
})
export class CustomerAccounts {
  readonly customer = input.required<Customer>();
  readonly closed = output<void>();

  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('box');
  protected readonly submission = new Submission();
  protected readonly accounts = httpResource<Account[]>(() => `/api/v1/admin/customers/${this.customer().id}/accounts`);

  constructor() {
    afterNextRender(() => this.dialog().nativeElement.showModal());
  }

  protected change(account: Account, status: AccountStatus): void {
    void this.submission.run([account.id, status],
      () => this.http.patch(`/api/v1/admin/accounts/${account.id}/status`, { status }), () => {
        this.toasts.success('Statut modifié');
        this.accounts.reload();
      });
  }
}
