import { Component, input, model } from '@angular/core';

@Component({
  selector: 'app-pager',
  template: `
    @if (totalPages() > 1) {
      <div class="actions spaced">
        <button type="button" class="sm" [disabled]="page() === 0" (click)="page.set(page() - 1)">Précédent</button>
        <span class="small muted">Page {{ page() + 1 }} sur {{ totalPages() }}</span>
        <button type="button" class="sm" [disabled]="page() + 1 >= totalPages()" (click)="page.set(page() + 1)">Suivant</button>
      </div>
    }
  `,
})
export class Pager {
  readonly page = model.required<number>();
  readonly totalPages = input.required<number>();
}
