import { Routes } from '@angular/router';

import { anonymousGuard, roleGuard } from './core/guards';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'connexion' },
  {
    path: 'connexion',
    title: 'Se connecter',
    canActivate: [anonymousGuard],
    loadComponent: () => import('./auth/login-page').then((m) => m.LoginPage),
  },
  {
    path: 'inscription',
    title: 'Devenir client',
    canActivate: [anonymousGuard],
    loadComponent: () => import('./auth/register-page').then((m) => m.RegisterPage),
  },
  {
    path: 'app',
    canActivate: [roleGuard('CUSTOMER')],
    loadChildren: () => import('./customer/customer.routes').then((m) => m.customerRoutes),
  },
  {
    path: 'admin',
    canActivate: [roleGuard('EMPLOYEE', 'ADMIN')],
    loadChildren: () => import('./admin/admin.routes').then((m) => m.adminRoutes),
  },
  { path: '**', redirectTo: 'connexion' },
];
