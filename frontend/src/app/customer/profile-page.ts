import { DatePipe } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import { Component, effect, inject } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { Customer } from '../core/models';
import { Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { Field } from '../shared/field';
import { ResourceState } from '../shared/resource-state';
import { Tag } from '../shared/tag';

@Component({
  selector: 'app-profile-page',
  imports: [DatePipe, Field, ReactiveFormsModule, ResourceState, Tag],
  template: `
    <h1>Profil</h1>
    <app-resource-state [resource]="customer" />
    @if (customer.hasValue()) {
      <section class="panel narrow">
        <p><strong>{{ customer.value().firstName }} {{ customer.value().lastName }}</strong> <app-tag [value]="customer.value().kycStatus" /></p>
        <p class="muted">{{ customer.value().email }} · né(e) le {{ customer.value().birthDate | date: 'longDate' }}</p>
        <form [formGroup]="form" (ngSubmit)="save()">
          <app-field label="Téléphone" [control]="form.controls.phone"><input type="tel" formControlName="phone"></app-field>
          <app-field label="Adresse" [control]="form.controls.address"><input formControlName="address"></app-field>
          <div class="row">
            <app-field label="Ville" [control]="form.controls.city"><input formControlName="city"></app-field>
            <app-field label="Pays" [control]="form.controls.country"><input formControlName="country" maxlength="2"></app-field>
          </div>
          <button type="submit" class="primary" [disabled]="submission.pending()">Enregistrer</button>
        </form>
      </section>
    }
  `,
})
export class ProfilePage {
  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);
  protected readonly customer = httpResource<Customer>(() => '/api/v1/customers/me');
  protected readonly submission = new Submission();
  protected readonly form = inject(NonNullableFormBuilder).group({
    phone: ['', [Validators.required, Validators.pattern(/^\+?[0-9 ]{6,20}$/)]],
    address: ['', [Validators.required, Validators.maxLength(200)]],
    city: ['', [Validators.required, Validators.maxLength(100)]],
    country: ['', [Validators.required, Validators.pattern(/^[A-Z]{2}$/)]],
  });

  constructor() {
    effect(() => {
      if (this.customer.hasValue()) this.form.patchValue(this.customer.value());
    });
  }

  protected save(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    const body = this.form.getRawValue();
    void this.submission.run(body, () => this.http.put('/api/v1/customers/me', body),
      () => this.toasts.success('Profil mis à jour'));
  }
}
