import { Injectable, signal } from '@angular/core';

export interface Toast {
  id: number;
  title: string;
  message: string;
  bad: boolean;
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  private nextId = 0;
  readonly toasts = signal<Toast[]>([]);

  success(title: string, message = ''): void {
    this.show(title, message, false);
  }

  error(title: string, message = ''): void {
    this.show(title, message, true);
  }

  private show(title: string, message: string, bad: boolean): void {
    const id = this.nextId++;
    this.toasts.update((all) => [...all, { id, title, message, bad }]);
    setTimeout(() => this.toasts.update((all) => all.filter((toast) => toast.id !== id)), 6000);
  }
}
