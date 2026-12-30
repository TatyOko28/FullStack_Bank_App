import { Component, inject } from '@angular/core';

import { ToastService } from '../core/toast.service';

@Component({
  selector: 'app-toast-host',
  template: `
    <div id="toasts" role="status" aria-live="polite">
      @for (toast of toasts(); track toast.id) {
        <div class="toast" [class.bad]="toast.bad"><strong>{{ toast.title }}</strong>{{ toast.message }}</div>
      }
    </div>
  `,
})
export class ToastHost {
  protected readonly toasts = inject(ToastService).toasts;
}
