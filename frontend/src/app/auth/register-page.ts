import { Component, inject } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { from } from 'rxjs';

import { SessionService } from '../core/session.service';
import { Submission } from '../core/submission';
import { strongPassword } from '../core/validators';
import { Field } from '../shared/field';
import { AuthLayout } from './auth-layout';

@Component({
  selector: 'app-register-page',
  imports: [AuthLayout, Field, ReactiveFormsModule, RouterLink],
  templateUrl: './register-page.html',
})
export class RegisterPage {
  private readonly session = inject(SessionService);
  protected readonly submission = new Submission();
  protected readonly form = inject(NonNullableFormBuilder).group({
    firstName: ['', [Validators.required, Validators.maxLength(80)]],
    lastName: ['', [Validators.required, Validators.maxLength(80)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, strongPassword]],
    phone: ['', [Validators.required, Validators.pattern(/^\+?[0-9 ]{6,20}$/)]],
    birthDate: ['', Validators.required],
    address: ['', [Validators.required, Validators.maxLength(200)]],
    city: ['', [Validators.required, Validators.maxLength(100)]],
    country: ['FR', [Validators.required, Validators.pattern(/^[A-Za-z]{2}$/)]],
  });

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    const value = this.form.getRawValue();
    const body = { ...value, country: value.country.toUpperCase() };
    void this.submission.run(body, () => from(this.session.open('register', body)));
  }
}
