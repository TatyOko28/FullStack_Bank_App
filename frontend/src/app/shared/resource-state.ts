import { Component, computed, input, Resource } from '@angular/core';

import { errorMessage } from '../core/errors';

/** Chargement ou erreur d'une ressource, avec bouton pour réessayer. */
@Component({
  selector: 'app-resource-state',
  template: `
    @if (resource().error()) {
      <div class="notice bad" role="alert">
        {{ message() }}
        <button type="button" class="sm" (click)="retry()">Réessayer</button>
      </div>
    } @else if (!resource().hasValue() && resource().isLoading()) {
      <p class="muted" aria-live="polite">Chargement…</p>
    }
  `,
})
export class ResourceState {
  readonly resource = input.required<Resource<unknown> & { reload(): boolean }>();
  protected readonly message = computed(() => errorMessage(this.resource().error()));

  protected retry(): void {
    this.resource().reload();
  }
}
