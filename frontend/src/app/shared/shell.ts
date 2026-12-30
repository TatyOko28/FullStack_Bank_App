import { Component, inject, input } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { SessionService } from '../core/session.service';

export interface NavItem {
  path: string;
  title: string;
  count?: number;
}

/** Cadre commun aux deux espaces : menu, identité et contenu. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="layout">
      <aside class="side">
        <div class="brand"><img src="favicon.svg" alt="">{{ brand() }}</div>
        <nav aria-label="Navigation principale">
          @for (item of items(); track item.path) {
            <a [routerLink]="item.path" routerLinkActive ariaCurrentWhenActive="page">
              <span>{{ item.title }}</span>
              @if (item.count) {
                <span class="count" [attr.aria-label]="item.count + ' éléments'">{{ item.count }}</span>
              }
            </a>
          }
        </nav>
        <footer>
          <span>{{ identity() }}</span>
          <button type="button" class="sm" (click)="session.logout()">Se déconnecter</button>
        </footer>
      </aside>
      <main><router-outlet /></main>
    </div>
  `,
})
export class Shell {
  readonly brand = input.required<string>();
  readonly items = input.required<NavItem[]>();
  readonly identity = input('');
  protected readonly session = inject(SessionService);
}
