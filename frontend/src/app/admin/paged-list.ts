import { httpResource } from '@angular/common/http';
import { linkedSignal, signal } from '@angular/core';

import { Page } from '../core/models';

/** Liste paginée et filtrable par statut ; changer de filtre ramène à la première page. */
export function pagedList<T>(url: string, initialStatus = '') {
  const status = signal(initialStatus);
  const page = linkedSignal({ source: status, computation: () => 0 });
  const resource = httpResource<Page<T>>(() => ({
    url,
    params: { page: page(), ...(status() && { status: status() }) },
  }));
  return { status, page, resource };
}
