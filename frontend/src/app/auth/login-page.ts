import { Component, inject } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { from } from 'rxjs';

import { SessionService } from '../core/session.service';
import { Submission } from '../core/submission';
import { Field } from '../shared/field';
import { AuthLayout } from './auth-layout';

@Component({
  selector: 'app-login-page',
  imports: [AuthLayout, Field, ReactiveFormsModule, RouterLink],
  template: `
    <app-auth-layout>
      <h1>Se connecter</h1>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <app-field label="Adresse e-mail" [control]="form.controls.email">
          <input type="email" formControlName="email" autocomplete="username">
        </app-field>
        <app-field label="Mot de passe" [control]="form.controls.password">
          <input type="password" formControlName="password" autocomplete="current-password">
        </app-field>
        <button type="submit" class="primary" [disabled]="submission.pending()">Se connecter</button>
      </form>
      <p class="switch">Pas encore client ? <a routerLink="/inscription">Ouvrir un compte</a></p>
    </app-auth-layout>
  `,
})
export class LoginPage {
  private readonly session = inject(SessionService);
  protected readonly submission = new Submission();
  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    const credentials = this.form.getRawValue();
    void this.submission.run(credentials, () => from(this.session.open('login', credentials)));
  }
}
