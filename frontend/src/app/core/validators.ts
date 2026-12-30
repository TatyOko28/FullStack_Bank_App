import { AbstractControl, ValidationErrors, Validators } from '@angular/forms';

/** Montant positif, deux décimales au plus. */
export const amountValidators = (min = 0.01) => [Validators.required, Validators.min(min), twoDecimals];

function twoDecimals(control: AbstractControl): ValidationErrors | null {
  const value = control.value;
  return value == null || /^\d+(\.\d{1,2})?$/.test(String(value)) ? null : { decimals: true };
}

/** Mêmes règles que le serveur, qui reste seul juge. */
export function strongPassword(control: AbstractControl): ValidationErrors | null {
  const value = String(control.value ?? '');
  const strong = value.length >= 12 && /[a-z]/.test(value) && /[A-Z]/.test(value) && /\d/.test(value)
    && /[^\p{L}\p{N}]/u.test(value);
  return !value || strong ? null : { password: true };
}

const MESSAGES: Record<string, string> = {
  required: 'Ce champ est obligatoire',
  email: 'Adresse e-mail invalide',
  min: 'Montant ou valeur trop faible',
  max: 'Valeur trop élevée',
  decimals: 'Deux décimales au maximum',
  password: '12 caractères minimum, avec majuscule, minuscule, chiffre et symbole',
  pattern: 'Format invalide',
  maxlength: 'Texte trop long',
};

export function validationMessage(errors: ValidationErrors | null): string {
  const [first] = Object.keys(errors ?? {});
  return first ? (MESSAGES[first] ?? 'Valeur invalide') : '';
}
