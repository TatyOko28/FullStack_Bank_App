import { Component, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl } from '@angular/forms';
import { map, startWith, switchMap } from 'rxjs';

import { validationMessage } from '../core/validators';

/** Libellé + champ projeté + message d'erreur dès que le champ a été touché. */
@Component({
  selector: 'app-field',
  template: `
    <label>
      {{ label() }}
      <ng-content />
      @if (error()) {
        <span class="error">{{ error() }}</span>
      }
    </label>
  `,
})
export class Field {
  readonly label = input.required<string>();
  readonly control = input.required<AbstractControl>();

  protected readonly error = toSignal(
    toObservable(this.control).pipe(
      switchMap((control) => control.events.pipe(
        startWith(null),
        map(() => (control.touched ? validationMessage(control.errors) : '')),
      )),
    ),
    { initialValue: '' },
  );
}
