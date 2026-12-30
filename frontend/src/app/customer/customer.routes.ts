import { Routes } from '@angular/router';

export const customerRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./customer-shell').then((m) => m.CustomerShell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'accueil' },
      { path: 'accueil', title: 'Mes comptes', loadComponent: () => import('./accounts-page').then((m) => m.AccountsPage) },
      { path: 'virement', title: 'Virement', loadComponent: () => import('./transfer-page').then((m) => m.TransferPage) },
      { path: 'prets', title: 'Prêts', loadComponent: () => import('./loans-page').then((m) => m.LoansPage) },
      { path: 'cartes', title: 'Cartes', loadComponent: () => import('./cards-page').then((m) => m.CardsPage) },
      { path: 'notifications', title: 'Notifications', loadComponent: () => import('./notifications-page').then((m) => m.NotificationsPage) },
      { path: 'profil', title: 'Profil', loadComponent: () => import('./profile-page').then((m) => m.ProfilePage) },
      { path: '**', redirectTo: 'accueil' },
    ],
  },
];
