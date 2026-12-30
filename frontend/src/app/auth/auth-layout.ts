import { Component } from '@angular/core';

@Component({
  selector: 'app-auth-layout',
  template: `
    <div class="auth">
      <div class="hero">
        <div class="brand"><img src="favicon.svg" alt="">Digital Bank</div>
        <p class="lead">Vos comptes, vos virements, vos projets.</p>
        <p class="small">Nous ne demandons jamais votre mot de passe par e-mail ou téléphone.</p>
      </div>
      <main class="box"><ng-content /></main>
    </div>
  `,
})
export class AuthLayout {}
