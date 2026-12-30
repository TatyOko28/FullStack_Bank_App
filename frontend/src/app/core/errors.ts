import { HttpErrorResponse } from '@angular/common/http';

/** Message lisible à partir du format d'erreur de l'API (RFC 9457). */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse && error.status > 0) {
    const fields = error.error?.fields as Record<string, string> | undefined;
    if (fields) return Object.values(fields).join(' ; ');
    return error.error?.detail ?? `Erreur ${error.status}`;
  }
  return 'Connexion au serveur interrompue. Réessayez.';
}

/** Vrai si l'on ignore si l'opération a eu lieu : coupure réseau, erreur serveur ou conflit temporaire. */
export function isUncertain(error: unknown): boolean {
  return !(error instanceof HttpErrorResponse) || error.status === 0 || error.status >= 500
    || error.error?.code === 'CONCURRENT_UPDATE';
}
