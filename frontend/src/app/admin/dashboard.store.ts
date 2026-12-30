import { httpResource } from '@angular/common/http';
import { Injectable } from '@angular/core';

import { AdminDashboard } from '../core/models';

/** Indicateurs partagés entre le menu et la vue d'ensemble ; rechargés après chaque décision. */
@Injectable()
export class DashboardStore {
  readonly dashboard = httpResource<AdminDashboard>(() => '/api/v1/admin/dashboard');
}
