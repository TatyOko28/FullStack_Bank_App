import { Component, computed, input } from '@angular/core';

import { labelOf, toneOf } from './labels';

@Component({
  selector: 'app-tag',
  template: `<span class="tag" [class]="tone()">{{ text() }}</span>`,
})
export class Tag {
  readonly value = input.required<string>();
  protected readonly text = computed(() => labelOf(this.value()));
  protected readonly tone = computed(() => toneOf(this.value()));
}
