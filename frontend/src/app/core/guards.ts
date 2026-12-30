import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { Role } from './models';
import { homeOf, SessionService } from './session.service';

/** Confort de navigation : les droits réels sont vérifiés par le serveur à chaque requête. */
export function roleGuard(...allowed: Role[]): CanActivateFn {
  return () => {
    const role = inject(SessionService).role();
    if (role && allowed.includes(role)) return true;
    return inject(Router).parseUrl(role ? homeOf(role) : '/connexion');
  };
}

export const anonymousGuard: CanActivateFn = () => {
  const role = inject(SessionService).role();
  return role ? inject(Router).parseUrl(homeOf(role)) : true;
};
