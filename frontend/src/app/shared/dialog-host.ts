import { Component, effect, ElementRef, inject, viewChild } from '@angular/core';

import { DialogService } from '../core/dialog.service';

@Component({
  selector: 'app-dialog-host',
  template: `
    @if (dialogs.current(); as dialog) {
      <dialog #box (cancel)="$event.preventDefault(); dialog.answer(null)" aria-labelledby="dialog-title">
        <form method="dialog" (submit)="$event.preventDefault(); dialog.answer(text.value)">
          <h2 id="dialog-title">{{ dialog.title }}</h2>
          @if (dialog.message) {
            <p>{{ dialog.message }}</p>
          }
          <label [hidden]="!dialog.prompt">
            {{ dialog.prompt }}
            <input #text maxlength="300" [required]="!!dialog.prompt && !!dialog.required">
          </label>
          <div class="actions">
            <button type="submit" class="primary">{{ dialog.confirm ?? 'Confirmer' }}</button>
            <button type="button" (click)="dialog.answer(null)">Annuler</button>
          </div>
        </form>
      </dialog>
    }
  `,
})
export class DialogHost {
  protected readonly dialogs = inject(DialogService);
  private readonly box = viewChild<ElementRef<HTMLDialogElement>>('box');

  constructor() {
    effect(() => {
      const element = this.box()?.nativeElement;
      if (element && !element.open) element.showModal();
    });
  }
}
