// Petits outils d'interface. Le texte passe toujours par textContent : aucune injection HTML possible.
import { logout, session } from './api.js';

/** h('div.panel', { onclick }, enfants...) */
export function h(tag, props, ...children) {
  if (props instanceof Node || Array.isArray(props) || typeof props !== 'object' || props === null) {
    children.unshift(props);
    props = {};
  }
  const [name, ...classes] = tag.split('.');
  const element = document.createElement(name);
  if (classes.length) element.className = classes.join(' ');
  for (const [key, value] of Object.entries(props)) {
    if (key.startsWith('on')) element.addEventListener(key.slice(2), value);
    else if (value === true) element.setAttribute(key, '');
    else if (value !== false && value != null) element.setAttribute(key, value);
  }
  element.append(...children.flat(3).filter(child => child != null && child !== false));
  return element;
}

export const money = (amount, currency = 'EUR') =>
  new Intl.NumberFormat('fr-FR', { style: 'currency', currency }).format(amount);
export const date = value => new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium' }).format(new Date(value));
export const dateTime = value =>
  new Intl.DateTimeFormat('fr-FR', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(value));
export const iban = value => value?.replace(/(.{4})/g, '$1 ').trim() ?? '';

const LABELS = {
  ACTIVE: ['Actif', 'ok'], FROZEN: ['Gelé', 'warn'], CLOSED: ['Clôturé', ''], BLOCKED: ['Opposition', 'bad'],
  PENDING: ['En attente', 'warn'], VERIFIED: ['Vérifié', 'ok'], REJECTED: ['Refusé', 'bad'], PAID_OFF: ['Soldé', 'ok'],
  PAID: ['Payée', 'ok'], OVERDUE: ['Impayée', 'bad'], COMPLETED: ['Exécuté', 'ok'], PENDING_REVIEW: ['En vérification', 'warn'],
  OPEN: ['À traiter', 'warn'], APPROVED: ['Autorisé', 'ok'], AUTO_BLOCKED: ['Bloqué', 'bad'],
  CHECKING: ['Compte courant'], SAVINGS: ['Compte épargne'], VIRTUAL: ['Virtuelle'], PHYSICAL: ['Physique'],
  PERSONAL: ['Personnel'], AUTO: ['Auto'], MORTGAGE: ['Immobilier'],
  DEPOSIT: ['Dépôt'], WITHDRAWAL: ['Retrait'], TRANSFER: ['Virement'], LOAN_DISBURSEMENT: ['Prêt versé'],
  LOAN_REPAYMENT: ['Échéance de prêt'], CARD_PAYMENT: ['Paiement carte'],
  CUSTOMER: ['Client'], EMPLOYEE: ['Conseiller'], ADMIN: ['Administrateur'],
};
export const label = value => LABELS[value]?.[0] ?? value;
export const tag = value => h(`span.tag${LABELS[value]?.[1] ? '.' + LABELS[value][1] : ''}`, label(value));

export function toast(title, message, bad = false) {
  const box = document.getElementById('toasts') ?? document.body.appendChild(h('div', { id: 'toasts', role: 'status', 'aria-live': 'polite' }));
  const item = h(`div.toast${bad ? '.bad' : ''}`, h('strong', title), message ?? '');
  box.append(item);
  setTimeout(() => item.remove(), 6000);
}

export function table(headers, rows, empty = 'Rien à afficher pour le moment.') {
  if (!rows.length) return h('p.muted', empty);
  return h('div.scroll', h('table',
    h('thead', h('tr', headers.map(header => h(header.startsWith('>') ? 'th.right' : 'th', { scope: 'col' }, header.replace('>', ''))))),
    h('tbody', rows.map(cells => h('tr', cells.map((cell, i) =>
      cell instanceof HTMLTableCellElement ? cell : h(headers[i].startsWith('>') ? 'td.right.num' : 'td', cell)))))));
}

export const field = (text, input) => h('label', text, input);
export const input = (name, props = {}) => h('input', { name, required: true, ...props });
export const select = (name, options, props = {}) =>
  h('select', { name, ...props }, options.map(([value, text]) => h('option', { value }, text)));
export const amountInput = (name = 'amount', props = {}) =>
  input(name, { type: 'number', min: '0.01', step: '0.01', inputmode: 'decimal', ...props });

export async function run(button, action) {
  if (button) button.disabled = true;
  try {
    return await action();
  } catch (error) {
    toast('Opération impossible', error.status ? error.message : 'Connexion au serveur interrompue. Réessayez.', true);
  } finally {
    if (button) button.disabled = false;
  }
}

/**
 * Formulaire relié à une action. La clé d'idempotence est conservée tant que l'issue est incertaine
 * (coupure réseau, 5xx) : réessayer ne peut donc pas payer deux fois.
 */
export function form(children, submitText, action) {
  let key = null;
  const button = h('button.primary', { type: 'submit' }, submitText);
  const element = h('form', {
    oninput: () => { key = null; },
    onsubmit: event => {
      event.preventDefault();
      key ??= crypto.randomUUID();
      run(button, async () => {
        try {
          await action(Object.fromEntries(new FormData(element)), key, element);
          key = null;
        } catch (error) {
          if (error.status && error.status < 500 && error.code !== 'CONCURRENT_UPDATE') key = null;
          throw error;
        }
      });
    },
  }, children, button);
  return element;
}

/** Confirmation accessible ; renvoie la saisie, une chaîne vide, ou null si annulé. */
export function ask(title, message, { confirm = 'Confirmer', prompt = null, required = false } = {}) {
  return new Promise(resolve => {
    const text = prompt && h('input', { maxlength: 300, required });
    const dialog = h('dialog', h('form', { method: 'dialog', onsubmit: () => { resolve(text ? text.value : ''); } },
      h('h2', title), message && h('p', message), text && field(prompt, text),
      h('div.actions', h('button.primary', { type: 'submit' }, confirm),
        h('button', { type: 'button', onclick: () => dialog.close() }, 'Annuler'))));
    dialog.addEventListener('close', () => { resolve(null); dialog.remove(); });
    document.body.append(dialog);
    dialog.showModal();
  });
}

/** Navigation par ancre (#/vue) et affichage des erreurs de chargement. */
export function shell(title, views, identity) {
  const main = h('main', { id: 'main', tabindex: '-1' });
  const nav = h('nav', { 'aria-label': 'Navigation principale' });
  const links = new Map(Object.entries(views).map(([id, view]) => {
    const link = h('a', { href: `#/${id}` }, h('span', view.title));
    nav.append(link);
    return [id, link];
  }));
  document.body.replaceChildren(h('div.layout',
    h('aside.side', h('div.brand', h('img', { src: '/favicon.svg', alt: '' }), title), nav,
      h('footer', h('span', identity), h('button.sm', { onclick: logout }, 'Se déconnecter'))), main));

  let version = 0;
  async function render() {
    const id = location.hash.slice(2);
    const current = views[id] ? id : Object.keys(views)[0];
    const mine = ++version;
    links.forEach((link, key) => key === current ? link.setAttribute('aria-current', 'page') : link.removeAttribute('aria-current'));
    let content;
    try {
      content = await views[current].render();
    } catch (error) {
      content = h('div.notice.bad', error.status ? error.message : 'Le serveur ne répond pas.', ' ',
        h('button.sm', { onclick: render }, 'Réessayer'));
    }
    if (mine !== version) return; // une navigation plus récente a pris la main
    document.title = `${views[current].title} · ${title}`;
    main.replaceChildren(h('h1', views[current].title), ...[content].flat());
  }
  addEventListener('hashchange', render);
  render();
  return {
    render,
    badge(id, count) {
      links.get(id)?.querySelector('.count')?.remove();
      if (count > 0) links.get(id)?.append(h('span.count', { 'aria-label': `${count} éléments` }, String(count)));
    },
  };
}

export function requireRole(...roles) {
  if (!roles.includes(session.get()?.role)) {
    location.replace('/');
    return false;
  }
  return true;
}
