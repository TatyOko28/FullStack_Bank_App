import { api, get, session } from '/assets/api.js';
import {
  amountInput, ask, date, dateTime, field, form, h, iban, input, label, money, requireRole, run, select, shell, table, tag, toast,
} from '/assets/ui.js';

let ui;
const isAdmin = session.get()?.role === 'ADMIN';
const filters = {};
const pages = {};

const act = (action, message) => event => run(event.currentTarget, async () => {
  await action();
  toast(message);
  ui.render();
});

/** Filtre + pagination partagés par toutes les listes. */
function listing(id, options, page, content) {
  return [
    options && h('p', { style: 'max-width:240px' }, field('Afficher', select('filter', options, {
      onchange: event => { filters[id] = event.target.value; pages[id] = 0; ui.render(); },
    }))),
    h('section.panel', content, page.totalPages > 1 && h('div.actions', { style: 'margin-top:1rem' },
      h('button.sm', { disabled: page.page === 0, onclick: () => { pages[id] = page.page - 1; ui.render(); } }, 'Précédent'),
      h('span.small.muted', `Page ${page.page + 1} sur ${page.totalPages}`),
      h('button.sm', { disabled: page.page + 1 >= page.totalPages, onclick: () => { pages[id] = page.page + 1; ui.render(); } }, 'Suivant'))),
  ];
}
const query = (id, initial) => {
  filters[id] ??= initial;
  return `page=${pages[id] ?? 0}${filters[id] ? `&status=${filters[id]}` : ''}`;
};
const ordered = (id, options) => [...options].sort((a, b) => (b[0] === filters[id]) - (a[0] === filters[id]));

const views = {
  synthese: {
    title: 'Vue d’ensemble',
    async render() {
      const d = await get('/admin/dashboard');
      ui?.badge('clients', d.pendingKyc);
      ui?.badge('prets', d.pendingLoans);
      ui?.badge('fraude', d.openFraudCases);
      const stat = (title, value, alert, href) => h(`div.panel.stat${alert ? '.alert' : ''}`, { style: 'margin:0' },
        h('div.muted', title), h('div.value.num', String(value)), alert && href && h('a', { href }, 'Traiter'));
      const max = Math.max(1, ...d.dailyVolumes.map(v => v.count));
      const totals = list => list.length ? list.map(t => h('div.value.num', money(t.amount, t.currency))) : h('div.value', '0');
      return [
        h('div.grid', stat('Identités à vérifier', d.pendingKyc, d.pendingKyc > 0, '#/clients'),
          stat('Prêts à étudier', d.pendingLoans, d.pendingLoans > 0, '#/prets'),
          stat('Alertes de fraude', d.openFraudCases, d.openFraudCases > 0, '#/fraude'),
          stat('Échéances impayées', d.overdueInstallments, d.overdueInstallments > 0)),
        h('div.grid', stat('Clients', d.customers), stat('Comptes ouverts', d.openAccounts),
          h('div.panel.stat', { style: 'margin:0' }, h('div.muted', 'Dépôts de la clientèle'), totals(d.deposits)),
          h('div.panel.stat', { style: 'margin:0' }, h('div.muted', 'Encours de prêts'), totals(d.outstandingLoans))),
        h('section.panel', h('h2', 'Opérations exécutées sur 14 jours'),
          h('div.bars', { role: 'img', 'aria-label': d.dailyVolumes.map(v => `${date(v.day)} : ${v.count}`).join(', ') },
            d.dailyVolumes.map(v => h('div', h('span', v.count ? String(v.count) : ''),
              h('i', { style: `height:${(v.count / max) * 75}%` }), h('span', v.day.slice(8)))))),
      ];
    },
  },

  clients: {
    title: 'Clients',
    async render() {
      const page = await get(`/admin/customers?${query('clients', 'PENDING')}`);
      return listing('clients', ordered('clients', [['PENDING', 'À vérifier'], ['VERIFIED', 'Vérifiés'], ['REJECTED', 'Refusés'], ['', 'Tous']]), page,
        table(['Client', 'Contact', 'Naissance', 'Identité', ''], page.content.map(c => [
          [h('strong', `${c.firstName} ${c.lastName}`), h('div.small.muted', `Inscrit le ${date(c.createdAt)}`)],
          [h('div', c.email), h('div.small.muted', `${c.phone} · ${c.address}, ${c.city} (${c.country})`)],
          date(c.birthDate), tag(c.kycStatus),
          h('div.actions', c.kycStatus !== 'VERIFIED' && h('button.sm.primary', {
            onclick: act(() => api('PATCH', `/admin/customers/${c.id}/kyc`, { approved: true }), 'Identité validée') }, 'Valider'),
          c.kycStatus === 'PENDING' && h('button.sm.danger', { onclick: async () => {
            const comment = await ask('Refuser ce dossier ?', 'Le motif sera communiqué au client.', { confirm: 'Refuser', prompt: 'Motif', required: true });
            if (comment) run(null, async () => { await api('PATCH', `/admin/customers/${c.id}/kyc`, { approved: false, comment }); ui.render(); });
          } }, 'Refuser'),
          h('button.sm', { onclick: event => run(event.currentTarget, () => showAccounts(c)) }, 'Comptes')),
        ]), 'Aucun client dans cette catégorie.'));
    },
  },

  guichet: {
    title: 'Guichet',
    render() {
      const operation = (title, path, done) => h('section.panel', h('h2', title), form([
        field('IBAN du client', input('iban', { maxlength: 42, autocomplete: 'off' })),
        field('Montant', amountInput()),
        field('Libellé', input('description', { maxlength: 200, value: `${title} au guichet` })),
      ], title, async (data, key, element) => {
        const t = await api('POST', `/admin/cash/${path}`, data, key);
        toast(done, `${money(t.amount, t.currency)}, référence ${t.reference}`);
        element.reset();
      }));
      return h('div.two', operation('Dépôt', 'deposits', 'Dépôt enregistré'), operation('Retrait', 'withdrawals', 'Retrait enregistré'));
    },
  },

  prets: {
    title: 'Demandes de prêt',
    async render() {
      const page = await get(`/admin/loans?${query('prets', 'PENDING')}`);
      return listing('prets', ordered('prets', [['PENDING', 'À étudier'], ['ACTIVE', 'En cours'], ['PAID_OFF', 'Soldés'], ['REJECTED', 'Refusés'], ['', 'Tous']]), page,
        table(['Demande', 'Projet', '>Montant', '>Mensualité', 'Statut', ''], page.content.map(l => [
          [h('span.mono', l.reference), h('div.small.muted', dateTime(l.createdAt))],
          [h('div', l.purpose), h('div.small.muted', `${label(l.product)} · ${l.termMonths} mois à ${l.annualRate.toLocaleString('fr-FR')} %`)],
          money(l.principal, l.currency), money(l.monthlyPayment, l.currency), tag(l.status),
          l.status === 'PENDING' && h('div.actions',
            h('button.sm.primary', { onclick: async () => {
              if (await ask('Accorder ce prêt ?', `${money(l.principal, l.currency)} seront versés immédiatement.`, { confirm: 'Accorder et verser' }) !== null) {
                run(null, async () => { await api('POST', `/admin/loans/${l.id}/approve`); toast('Prêt accordé, fonds versés'); ui.render(); });
              }
            } }, 'Accorder'),
            h('button.sm.danger', { onclick: async () => {
              const reason = await ask('Refuser cette demande ?', 'Le motif sera visible par le client.', { confirm: 'Refuser', prompt: 'Motif', required: true });
              if (reason) run(null, async () => { await api('POST', `/admin/loans/${l.id}/reject`, { reason }); toast('Demande refusée'); ui.render(); });
            } }, 'Refuser')),
        ]), 'Aucune demande dans cette catégorie.'));
    },
  },

  fraude: {
    title: 'Contrôle de fraude',
    async render() {
      const page = await get(`/admin/fraud/cases?${query('fraude', 'OPEN')}`);
      const decide = (c, path, title, confirm) => async () => {
        const comment = await ask(title, null, { confirm, prompt: 'Commentaire (facultatif)' });
        if (comment !== null) run(null, async () => { await api('POST', `/admin/fraud/cases/${c.id}/${path}`, { comment }); toast('Décision enregistrée'); ui.render(); });
      };
      return listing('fraude', ordered('fraude', [['OPEN', 'À traiter'], ['APPROVED', 'Autorisés'], ['REJECTED', 'Refusés'], ['AUTO_BLOCKED', 'Bloqués d’office'], ['', 'Tous']]), page,
        table(['Virement', 'Signaux', '>Montant', '>Score', 'Statut', ''], page.content.map(c => [
          [h('div', c.transaction.description), h('div.small.mono.muted', `${iban(c.transaction.sourceIban)} → ${iban(c.transaction.destinationIban)}`),
            h('div.small.muted', dateTime(c.createdAt))],
          c.reasons, money(c.transaction.amount, c.transaction.currency), String(c.score), tag(c.status),
          c.status === 'OPEN' && h('div.actions',
            h('button.sm.primary', { onclick: decide(c, 'approve', 'Autoriser ce virement ?', 'Autoriser') }, 'Autoriser'),
            h('button.sm.danger', { onclick: decide(c, 'reject', 'Refuser ce virement ?', 'Refuser') }, 'Refuser')),
        ]), 'Aucune alerte dans cette catégorie.'));
    },
  },

  ...(isAdmin && {
    comptabilite: {
      title: 'Comptabilité',
      async render() {
        const [lines, report] = await Promise.all([get('/admin/ledger/trial-balance'), get('/admin/ledger/reconciliation')]);
        const used = lines.filter(l => l.debit || l.credit);
        return [
          h(`div.notice.${report.consistent ? 'ok' : 'bad'}`, report.consistent
            ? 'Les soldes des clients correspondent au journal comptable.'
            : `${report.mismatches.length} compte(s) et ${report.unbalancedEntries.length} écriture(s) en écart. Suspendez les opérations et vérifiez.`),
          h('section.panel', h('h2', 'Balance générale'), table(['Compte', 'Nature', '>Débit', '>Crédit', '>Solde'], used.map(l => [
            [h('div', l.name), h('div.small.mono.muted', l.code)],
            { ASSET: 'Actif', LIABILITY: 'Passif', INCOME: 'Produit', EXPENSE: 'Charge', EQUITY: 'Capitaux' }[l.type],
            money(l.debit, l.currency), money(l.credit, l.currency), money(l.balance, l.currency)]))),
        ];
      },
    },
    utilisateurs: {
      title: 'Utilisateurs',
      async render() {
        const page = await get(`/admin/users?page=${pages.utilisateurs ?? 0}`);
        return [
          ...listing('utilisateurs', null, page, table(['E-mail', 'Rôle', 'Créé le', 'Accès', ''], page.content.map(u => [
            u.email, label(u.role), date(u.createdAt), h(`span.tag.${u.enabled ? 'ok' : 'bad'}`, u.enabled ? 'Ouvert' : 'Désactivé'),
            h('button.sm', { onclick: act(() => api('PATCH', `/admin/users/${u.id}/enabled?value=${!u.enabled}`), 'Accès modifié') },
              u.enabled ? 'Désactiver' : 'Réactiver')]))),
          h('section.panel', { style: 'max-width:560px' }, h('h2', 'Ajouter un membre du personnel'), form([
            field('Adresse e-mail', input('email', { type: 'email', autocomplete: 'off' })),
            field('Mot de passe provisoire', input('password', { type: 'password', autocomplete: 'new-password', minlength: 12 })),
            field('Rôle', select('role', [['EMPLOYEE', 'Conseiller'], ['ADMIN', 'Administrateur']])),
          ], 'Créer l’utilisateur', async data => { await api('POST', '/admin/users', data); toast('Utilisateur créé'); ui.render(); })),
        ];
      },
    },
    audit: {
      title: 'Journal d’audit',
      async render() {
        const page = await get(`/admin/audit?page=${pages.audit ?? 0}`);
        return listing('audit', null, page, table(['Date', 'Événement', 'Détails'], page.content.map(a =>
          [dateTime(a.occurredAt), a.type, h('span.mono', Object.entries(JSON.parse(a.payload)).map(([k, v]) => `${k}: ${v}`).join(' · '))])));
      },
    },
  }),
};

async function showAccounts(customer) {
  const accounts = await get(`/admin/customers/${customer.id}/accounts`);
  const change = (account, status) => event => run(event.currentTarget, async () => {
    await api('PATCH', `/admin/accounts/${account.id}/status`, { status });
    toast('Statut modifié');
    dialog.close();
  });
  const dialog = h('dialog', { style: 'max-width:560px' }, h('h2', `Comptes de ${customer.firstName} ${customer.lastName}`),
    accounts.length ? h('div.list', accounts.map(a => h('div', h('div.actions', h('strong', label(a.type)), tag(a.status), h('span.num', money(a.balance, a.currency))),
      h('div.mono.muted', iban(a.iban)), h('div.actions',
        a.status === 'ACTIVE' && h('button.sm', { onclick: change(a, 'FROZEN') }, 'Geler'),
        a.status === 'FROZEN' && h('button.sm', { onclick: change(a, 'ACTIVE') }, 'Réactiver'))))) : h('p.muted', 'Aucun compte ouvert.'),
    h('div.actions', { style: 'margin-top:1rem' }, h('button', { onclick: () => dialog.close() }, 'Fermer')));
  dialog.addEventListener('close', () => dialog.remove());
  document.body.append(dialog);
  dialog.showModal();
}

if (requireRole('EMPLOYEE', 'ADMIN')) {
  ui = shell('Administration', views, label(session.get().role));
}
