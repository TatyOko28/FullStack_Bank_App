import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, UrlTree } from '@angular/router';

import { anonymousGuard, roleGuard } from './guards';
import { Role } from './models';

describe('gardes', () => {
  const check = (role: Role | null, guard: ReturnType<typeof roleGuard>) => {
    sessionStorage.clear();
    if (role) sessionStorage.setItem('bank.session', JSON.stringify({ accessToken: 'a', refreshToken: 'r', role }));
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient()] });
    const result = TestBed.runInInjectionContext(() => guard({} as never, {} as never));
    return result instanceof UrlTree ? result.toString() : result;
  };

  it('envoie un visiteur à la connexion', () => expect(check(null, roleGuard('CUSTOMER'))).toBe('/connexion'));
  it('renvoie un client vers son espace', () => expect(check('CUSTOMER', roleGuard('ADMIN'))).toBe('/app'));
  it('laisse passer le bon rôle', () => expect(check('ADMIN', roleGuard('ADMIN'))).toBe(true));
  it('évite la page de connexion si une session existe', () => expect(check('EMPLOYEE', anonymousGuard)).toBe('/admin'));
});
