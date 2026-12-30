import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import { authInterceptor } from './auth.interceptor';
import { SessionService } from './session.service';

const tick = () => new Promise((resolve) => setTimeout(resolve));

describe('authInterceptor', () => {
  let http: HttpClient;
  let server: HttpTestingController;

  beforeEach(() => {
    sessionStorage.setItem('bank.session', JSON.stringify({ accessToken: 'A1', refreshToken: 'R1', role: 'CUSTOMER' }));
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: '**', children: [] }]), provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpClient);
    server = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    server.verify();
    sessionStorage.clear();
  });

  it('renouvelle une seule fois pour plusieurs requêtes simultanées, puis les rejoue', async () => {
    const results = Promise.all([firstValueFrom(http.get('/api/a')), firstValueFrom(http.get('/api/b'))]);
    for (const url of ['/api/a', '/api/b']) {
      const request = server.expectOne(url);
      expect(request.request.headers.get('Authorization')).toBe('Bearer A1');
      request.flush(null, { status: 401, statusText: 'Unauthorized' });
    }
    server.expectOne('/api/v1/auth/refresh').flush({ accessToken: 'A2', refreshToken: 'R2', role: 'CUSTOMER' });
    await tick();
    for (const url of ['/api/a', '/api/b']) {
      const request = server.expectOne(url);
      expect(request.request.headers.get('Authorization')).toBe('Bearer A2');
      request.flush(url);
    }
    expect(await results).toEqual(['/api/a', '/api/b']);
  });

  it('ferme la session si le renouvellement échoue', async () => {
    const result = firstValueFrom(http.get('/api/a')).catch((error) => error.status);
    server.expectOne('/api/a').flush(null, { status: 401, statusText: 'Unauthorized' });
    server.expectOne('/api/v1/auth/refresh').flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(await result).toBe(401);
    expect(TestBed.inject(SessionService).role()).toBeNull();
    expect(sessionStorage.getItem('bank.session')).toBeNull();
  });

  it('n’envoie jamais le jeton à la connexion', () => {
    http.post('/api/v1/auth/login', {}).subscribe();
    expect(server.expectOne('/api/v1/auth/login').request.headers.has('Authorization')).toBe(false);
  });
});
