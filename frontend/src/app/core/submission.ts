import { inject, signal } from '@angular/core';
import { firstValueFrom, Observable } from 'rxjs';

import { errorMessage, isUncertain } from './errors';
import { ToastService } from './toast.service';

/**
 * Envoi d'une opération : bloque le double clic, affiche les erreurs et gère la clé d'idempotence.
 * La clé est conservée tant que l'issue est incertaine et que la saisie ne change pas :
 * réessayer après une coupure ne peut donc pas payer deux fois.
 */
export class Submission {
  private readonly toasts = inject(ToastService);
  private readonly busy = signal(false);
  private key: string | null = null;
  private fingerprint: string | null = null;

  readonly pending = this.busy.asReadonly();

  async run<T>(payload: unknown, send: (idempotencyKey: string) => Observable<T>,
               onSuccess?: (result: T) => void): Promise<void> {
    if (this.busy()) return;
    const fingerprint = JSON.stringify(payload);
    if (!this.key || fingerprint !== this.fingerprint) {
      this.key = crypto.randomUUID();
      this.fingerprint = fingerprint;
    }
    this.busy.set(true);
    try {
      const result = await firstValueFrom(send(this.key));
      this.key = null;
      onSuccess?.(result);
    } catch (error) {
      if (!isUncertain(error)) this.key = null;
      this.toasts.error('Opération impossible', errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}

export const idempotent = (key: string) => ({ headers: { 'Idempotency-Key': key } });
