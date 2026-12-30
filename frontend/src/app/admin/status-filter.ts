import { Component, input, model } from '@angular/core';

export interface FilterOption {
  value: string;
  label: string;
}

@Component({
  selector: 'app-status-filter',
  template: `
    <p class="filter">
      <label>
        Afficher
        <select #box [value]="value()" (change)="value.set(box.value)">
          @for (option of options(); track option.value) {
            <option [value]="option.value" [selected]="option.value === value()">{{ option.label }}</option>
          }
        </select>
      </label>
    </p>
  `,
})
export class StatusFilter {
  readonly value = model.required<string>();
  readonly options = input.required<FilterOption[]>();
}
