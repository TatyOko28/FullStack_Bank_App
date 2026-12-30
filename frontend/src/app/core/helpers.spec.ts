import { FormControl } from '@angular/forms';

import { parseBody, stompFrame } from './notification.service';
import { amountValidators, strongPassword } from './validators';

describe('validateurs', () => {
  it.each([[50, true], [0.01, true], [10.55, true], [0, false], [-5, false], [10.555, false], [null, false]])(
    'montant %s -> %s', (value, valid) => {
      expect(new FormControl(value, amountValidators()).valid).toBe(valid);
    });

  it.each([['Password123!', true], ['motdepasse123!', false], ['Password1234', false], ['Court1!', false]])(
    'mot de passe %s -> %s', (value, valid) => {
      expect(new FormControl(value, strongPassword).valid).toBe(valid);
    });
});

describe('trames STOMP', () => {
  it('construit et lit une trame', () => {
    expect(stompFrame('CONNECT', { host: 'x' })).toBe('CONNECT\nhost:x\n\n\0');
    expect(parseBody<{ title: string }>('MESSAGE\nid:1\n\n{"title":"Virement"}\0').title).toBe('Virement');
  });
});
