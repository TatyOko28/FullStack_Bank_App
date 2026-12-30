import { Routes } from '@angular/router';

import { roleGuard } from '../core/guards';

const adminOnly = [roleGuard('ADMIN')];

export const adminRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./admin-shell').then((m) => m.AdminShell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'synthese' },
      { path: 'synthese', title: 'Vue d’ensemble', loadComponent: () => import('./overview-page').then((m) => m.OverviewPage) },
      { path: 'clients', title: 'Clients', loadComponent: () => import('./customers-page').then((m) => m.CustomersPage) },
      { path: 'guichet', title: 'Guichet', loadComponent: () => import('./cash-desk-page').then((m) => m.CashDeskPage) },
      { path: 'prets', title: 'Demandes de prêt', loadComponent: () => import('./loan-requests-page').then((m) => m.LoanRequestsPage) },
      { path: 'fraude', title: 'Contrôle de fraude', loadComponent: () => import('./fraud-page').then((m) => m.FraudPage) },
      { path: 'comptabilite', title: 'Comptabilité', canActivate: adminOnly, loadComponent: () => import('./ledger-page').then((m) => m.LedgerPage) },
      { path: 'utilisateurs', title: 'Utilisateurs', canActivate: adminOnly, loadComponent: () => import('./users-page').then((m) => m.UsersPage) },
      { path: 'audit', title: 'Journal d’audit', canActivate: adminOnly, loadComponent: () => import('./audit-page').then((m) => m.AuditPage) },
      { path: '**', redirectTo: 'synthese' },
    ],
  },
];
