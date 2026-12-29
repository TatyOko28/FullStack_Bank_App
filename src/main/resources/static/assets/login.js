import { api, session } from './api.js';
import { field, form, h, input } from './ui.js';

const home = role => (role === 'CUSTOMER' ? '/app/index.html' : '/admin/index.html');

async function open(path, body) {
  const result = await api('POST', path, body);
  session.set(result);
  location.href = home(result.role);
}

const box = h('div.box');

function login() {
  box.replaceChildren(h('h1', 'Se connecter'),
    form([
      field('Adresse e-mail', input('email', { type: 'email', autocomplete: 'username' })),
      field('Mot de passe', input('password', { type: 'password', autocomplete: 'current-password' })),
    ], 'Se connecter', data => { session.clear(); return open('/auth/login', data); }),
    h('p', { style: 'margin-top:1.5rem' }, 'Pas encore client ? ', h('button.link', { onclick: register }, 'Ouvrir un compte')));
}

function register() {
  box.replaceChildren(h('h1', 'Devenir client'),
    form([
      h('div.row', field('Prénom', input('firstName', { autocomplete: 'given-name', maxlength: 80 })),
        field('Nom', input('lastName', { autocomplete: 'family-name', maxlength: 80 }))),
      field('Adresse e-mail', input('email', { type: 'email', autocomplete: 'email' })),
      field('Mot de passe', input('password', { type: 'password', autocomplete: 'new-password', minlength: 12, maxlength: 72 })),
      h('p.small.muted', '12 caractères minimum, avec majuscule, minuscule, chiffre et symbole.'),
      h('div.row', field('Téléphone', input('phone', { type: 'tel', autocomplete: 'tel' })),
        field('Date de naissance', input('birthDate', { type: 'date', autocomplete: 'bday' }))),
      field('Adresse', input('address', { autocomplete: 'street-address', maxlength: 200 })),
      h('div.row', field('Ville', input('city', { autocomplete: 'address-level2', maxlength: 100 })),
        field('Pays (code, ex. FR)', input('country', { maxlength: 2, pattern: '[A-Za-z]{2}', value: 'FR' }))),
    ], 'Créer mon compte', data => {
      session.clear();
      return open('/auth/register', { ...data, country: data.country.toUpperCase() });
    }),
    h('p', { style: 'margin-top:1.5rem' }, 'Déjà client ? ', h('button.link', { onclick: login }, 'Se connecter')));
}

if (session.get()) {
  location.replace(home(session.get().role));
} else {
  document.body.replaceChildren(h('div.auth',
    h('div.hero', h('div.brand', h('img', { src: '/favicon.svg', alt: '' }), 'Digital Bank'),
      h('p.lead', 'Vos comptes, vos virements, vos projets.'),
      h('p.small', 'Nous ne demandons jamais votre mot de passe par e-mail ou téléphone.')), box));
  login();
}
