import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { User } from '../core/models';
import { Submission } from '../core/submission';
import { ToastService } from '../core/toast.service';
import { strongPassword } from '../core/validators';
import { Field } from '../shared/field';
import { LabelPipe } from '../shared/labels';
import { Pager } from '../shared/pager';
import { ResourceState } from '../shared/resource-state';
import { pagedList } from './paged-list';

@Component({
  selector: 'app-users-page',
  imports: [DatePipe, Field, LabelPipe, Pager, ReactiveFormsModule, ResourceState],
  templateUrl: './users-page.html',
})
export class UsersPage {
  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);

  protected readonly list = pagedList<User>('/api/v1/admin/users');
  protected readonly submission = new Submission();
  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, strongPassword]],
    role: ['EMPLOYEE'],
  });

  protected toggle(user: User): void {
    const params = { value: !user.enabled };
    void this.submission.run([user.id, params],
      () => this.http.patch(`/api/v1/admin/users/${user.id}/enabled`, null, { params }), () => {
        this.toasts.success('Accès modifié');
        this.list.resource.reload();
      });
  }

  protected create(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    const body = this.form.getRawValue();
    void this.submission.run(body, () => this.http.post('/api/v1/admin/users', body), () => {
      this.toasts.success('Utilisateur créé');
      this.form.reset();
      this.list.resource.reload();
    });
  }
}
