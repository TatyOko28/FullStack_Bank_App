import { Injectable, signal } from '@angular/core';

export interface DialogOptions {
  title: string;
  message?: string;
  confirm?: string;
  /** Affiche un champ de saisie avec ce libellé. */
  prompt?: string;
  required?: boolean;
}

export interface OpenDialog extends DialogOptions {
  answer: (value: string | null) => void;
}

@Injectable({ providedIn: 'root' })
export class DialogService {
  readonly current = signal<OpenDialog | null>(null);

  /** Renvoie la saisie (chaîne vide sans champ), ou null si l'utilisateur annule. */
  ask(options: DialogOptions): Promise<string | null> {
    this.current()?.answer(null);
    return new Promise((resolve) => {
      this.current.set({
        ...options,
        answer: (value) => {
          this.current.set(null);
          resolve(value);
        },
      });
    });
  }
}
