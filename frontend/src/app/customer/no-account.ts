import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-no-account',
  imports: [RouterLink],
  template: `
    <div class="notice">
      Il vous faut un compte actif pour cette opération. <a routerLink="/app/accueil">Ouvrir un compte</a>
    </div>
  `,
})
export class NoAccount {}
