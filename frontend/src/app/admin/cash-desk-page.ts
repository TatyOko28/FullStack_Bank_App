import { Component } from '@angular/core';

import { CashOperation } from './cash-operation';

@Component({
  selector: 'app-cash-desk-page',
  imports: [CashOperation],
  template: `
    <h1>Guichet</h1>
    <div class="two">
      <app-cash-operation title="Dépôt" path="deposits" />
      <app-cash-operation title="Retrait" path="withdrawals" />
    </div>
  `,
})
export class CashDeskPage {}
