import { computed, Signal } from '@angular/core';
import { HttpResourceRef } from '@angular/common/http';

import { Account } from '../core/models';

/** Comptes utilisables pour une opération ; liste vide tant que rien n'est chargé. */
export const activeAccounts = (accounts: HttpResourceRef<Account[] | undefined>): Signal<Account[]> =>
  computed(() => (accounts.hasValue() ? accounts.value().filter((account) => account.status === 'ACTIVE') : []));
