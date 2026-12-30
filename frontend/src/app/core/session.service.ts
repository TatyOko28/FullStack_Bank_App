import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import { Role, Session } from './models';

const STORAGE_KEY = 'bank.session';

export const homeOf = (role: Role): string => (role === 'CUSTOMER' ? '/app' : '/admin');

@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly session = signal<Session | null>(read());
  private refreshing: Promise<boolean> | null = null;

  readonly role = computed(() => this.session()?.role ?? null);

  accessToken(): string | null {
    return this.session()?.accessToken ?? null;
  }

  /** Connexion ou inscription : l'API renvoie la même réponse. */
  async open(path: 'login' | 'register', body: object): Promise<void> {
    const session = await firstValueFrom(this.http.post<Session>(`/api/v1/auth/${path}`, body));
    this.store(session);
    await this.router.navigateByUrl(homeOf(session.role));
  }

  /** Un seul renouvellement à la fois : un jeton de rafraîchissement ne sert qu'une fois. */
  refresh(): Promise<boolean> {
    this.refreshing ??= this.doRefresh().finally(() => (this.refreshing = null));
    return this.refreshing;
  }

  async logout(): Promise<void> {
    const refreshToken = this.session()?.refreshToken;
    if (refreshToken) {
      // La session locale est effacée même si le serveur ne répond pas.
      await firstValueFrom(this.http.post('/api/v1/auth/logout', { refreshToken })).catch(() => null);
    }
    this.expire();
  }

  expire(): void {
    this.store(null);
    void this.router.navigateByUrl('/connexion');
  }

  private async doRefresh(): Promise<boolean> {
    const refreshToken = this.session()?.refreshToken;
    if (!refreshToken) return false;
    try {
      this.store(await firstValueFrom(this.http.post<Session>('/api/v1/auth/refresh', { refreshToken })));
      return true;
    } catch {
      return false;
    }
  }

  private store(session: Session | null): void {
    this.session.set(session);
    // sessionStorage : la session disparaît à la fermeture de l'onglet.
    if (session) sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    else sessionStorage.removeItem(STORAGE_KEY);
  }
}

function read(): Session | null {
  try {
    return JSON.parse(sessionStorage.getItem(STORAGE_KEY) ?? 'null');
  } catch {
    return null;
  }
}
