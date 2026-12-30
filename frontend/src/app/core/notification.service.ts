import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { AppNotification } from './models';
import { SessionService } from './session.service';
import { ToastService } from './toast.service';

const DESTINATION = '/user/queue/notifications';

/** Notifications en temps réel : STOMP minimal au-dessus de WebSocket, avec reconnexion automatique. */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly session = inject(SessionService);
  private readonly toasts = inject(ToastService);
  private socket: WebSocket | null = null;
  private retryTimer: ReturnType<typeof setTimeout> | undefined;
  private delay = 1000;
  private active = false;

  readonly unread = signal(0);
  /** Augmente à chaque notification reçue : les pages l'observent pour se rafraîchir. */
  readonly received = signal(0);

  start(): void {
    if (this.active) return;
    this.active = true;
    void this.refreshUnread();
    this.connect();
  }

  stop(): void {
    this.active = false;
    clearTimeout(this.retryTimer);
    this.socket?.close();
    this.socket = null;
    this.unread.set(0);
  }

  async refreshUnread(): Promise<void> {
    try {
      const { unread } = await firstValueFrom(
        this.http.get<{ unread: number }>('/api/v1/notifications/unread-count'));
      this.unread.set(unread);
    } catch {
      // Indicateur facultatif : son échec ne gêne pas l'utilisateur.
    }
  }

  private connect(): void {
    const scheme = location.protocol === 'https:' ? 'wss' : 'ws';
    const socket = new WebSocket(`${scheme}://${location.host}/ws`, ['v12.stomp']);
    this.socket = socket;
    socket.onopen = () => socket.send(stompFrame('CONNECT', {
      'accept-version': '1.2',
      host: location.hostname,
      'heart-beat': '0,0',
      Authorization: `Bearer ${this.session.accessToken()}`,
    }));
    socket.onmessage = ({ data }) => this.onFrame(socket, String(data));
    socket.onclose = () => this.retry(socket);
  }

  private onFrame(socket: WebSocket, frame: string): void {
    if (frame.startsWith('CONNECTED')) {
      this.delay = 1000;
      socket.send(stompFrame('SUBSCRIBE', { id: 'notifications', destination: DESTINATION }));
    } else if (frame.startsWith('MESSAGE')) {
      const notification = parseBody<AppNotification>(frame);
      this.toasts.success(notification.title, notification.message);
      this.received.update((count) => count + 1);
      void this.refreshUnread();
    }
  }

  private retry(socket: WebSocket): void {
    if (!this.active || socket !== this.socket) return;
    this.retryTimer = setTimeout(async () => {
      await this.refreshUnread(); // renouvelle aussi le jeton s'il a expiré
      if (this.active) this.connect();
    }, this.delay);
    this.delay = Math.min(this.delay * 2, 30_000);
  }
}

export function stompFrame(command: string, headers: Record<string, string>): string {
  const lines = Object.entries(headers).map(([name, value]) => `${name}:${value}`);
  return `${command}\n${lines.join('\n')}\n\n\0`;
}

export function parseBody<T>(frame: string): T {
  return JSON.parse(frame.slice(frame.indexOf('\n\n') + 2).replace(/\0$/, ''));
}
