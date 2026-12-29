import { api, get, listenNotifications } from '/assets/api.js';
import {
  amountInput, ask, date, dateTime, field, form, h, iban, input, label, money, requireRole, run, select, shell, table, tag, toast,
} from '/assets/ui.js';

let ui;
let selected = null; // compte affiché sur l'accueil

const active = accounts => accounts.filter(account => account.status === 'ACTIVE');
const accountOptions = accounts => active(accounts)
  .map(a => [a.id, `${label(a.type)} ${a.currency} · …${a.iban.slice(-4)} · ${money(a.available, a.currency)} disponibles`]);
const noAccount = () => h('div.notice', 'Il vous faut un compte actif pour cette opération. ', h('a', { href: '#/accueil' }, 'Ouvrir un compte'));

function transactionRows(transactions, account) {
  return transactions.map(t => {
    const incoming = t.destinationIban === account.iban;
    const other = t.type === 'TRANSFER' ? iban(incoming ? t.sourceIban : t.destinationIban) : label(t.type);
    return [[h('div', t.description), h('div.small.muted', `${dateTime(t.createdAt)} · ${other}`)],
      h(`td.right.num${incoming ? '.credit' : ''}`, `${incoming ? '+' : '−'}${money(t.amount, t.currency)}`), tag(t.status)];
  });
}

const views = {
  accueil: {
    title: 'Mes comptes',
    async render() {
      const [customer, accounts] = await Promise.all([get('/customers/me'), get('/accounts')]);
      if (customer.kycStatus !== 'VERIFIED') {
        return h('div.notice', customer.kycStatus === 'PENDING'
          ? 'Votre identité est en cours de vérification. Vous pourrez ouvrir un compte dès que ce sera terminé.'
          : `Votre dossier a été refusé. ${customer.kycComment ?? ''}`);
      }
      const account = accounts.find(a => a.id === selected) ?? accounts[0];
      const history = account ? await get(`/accounts/${account.id}/transactions?size=20`) : null;
      return [
        h('div.grid', accounts.map(a => h('button.panel.account', {
          'aria-pressed': String(a === account), style: 'margin:0',
          onclick: () => { selected = a.id; ui.render(); },
        }, h('div.actions', h('strong', label(a.type)), a.status !== 'ACTIVE' && tag(a.status)),
          h('div.stat', h('div.value.num', money(a.balance, a.currency))),
          a.available !== a.balance && h('div.small.muted', `dont ${money(a.available, a.currency)} disponibles`),
          h('div.mono.muted', iban(a.iban))))),
        account && h('section.panel', h('h2', 'Dernières opérations'),
          table(['Opération', '>Montant', 'Statut'], transactionRows(history.content, account),
            'Aucune opération sur ce compte.')),
        h('section.panel', { style: 'max-width:460px' }, h('h2', 'Ouvrir un nouveau compte'),
          form([h('div.row',
            field('Type', select('type', [['CHECKING', 'Compte courant'], ['SAVINGS', 'Compte épargne']])),
            field('Devise', select('currency', [['EUR', 'Euro'], ['USD', 'Dollar'], ['GBP', 'Livre sterling']])))],
          'Ouvrir le compte', async data => { await api('POST', '/accounts', data); toast('Compte ouvert'); ui.render(); })),
      ];
    },
  },

  virement: {
    title: 'Virement',
    async render() {
      const accounts = await get('/accounts');
      if (!active(accounts).length) return noAccount();
      return h('section.panel', { style: 'max-width:560px' }, form([
        field('Depuis', select('sourceAccountId', accountOptions(accounts))),
        field('IBAN du bénéficiaire', input('destinationIban', { maxlength: 42, autocomplete: 'off', placeholder: 'FR76 …' })),
        field('Montant', amountInput()),
        field('Motif', input('description', { maxlength: 200 })),
      ], 'Envoyer le virement', async (data, key, element) => {
        const result = await api('POST', '/transfers', data, key);
        const messages = {
          COMPLETED: ['Virement envoyé', `${money(result.amount, result.currency)}, référence ${result.reference}`],
          PENDING_REVIEW: ['Virement en vérification', 'Les fonds sont réservés. Vous serez prévenu de la décision.'],
          REJECTED: ['Virement refusé', result.failureReason, true],
        };
        toast(...messages[result.status]);
        if (result.status !== 'REJECTED') { element.reset(); ui.render(); }
      }));
    },
  },

  prets: {
    title: 'Prêts',
    async render() {
      const [accounts, loans] = await Promise.all([get('/accounts'), get('/loans')]);
      const result = h('div', { 'aria-live': 'polite' });
      const terms = () => h('div.row',
        field('Projet', select('product', [['PERSONAL', 'Personnel (6,5 %)'], ['AUTO', 'Auto (4,2 %)'], ['MORTGAGE', 'Immobilier (3,4 %)']])),
        field('Montant', amountInput('amount', { min: 500, value: 10000 })),
        field('Durée (mois)', input('termMonths', { type: 'number', min: 6, max: 300, value: 48 })));
      return [
        ...loans.map(loan => h('section.panel',
          h('div.actions', h('h2', { style: 'margin:0' }, `${label(loan.product)} · ${money(loan.principal, loan.currency)}`), tag(loan.status)),
          h('p.muted', { style: 'margin-top:.5rem' }, `${loan.purpose} · ${loan.termMonths} mensualités de ${money(loan.monthlyPayment, loan.currency)} à ${loan.annualRate.toLocaleString('fr-FR')} %`),
          loan.rejectionReason && h('p', `Motif : ${loan.rejectionReason}`),
          loan.status === 'ACTIVE' && h('p', 'Capital restant dû : ', h('strong.num', money(loan.outstandingPrincipal, loan.currency))),
          ['ACTIVE', 'PAID_OFF'].includes(loan.status) && loanActions(loan))),
        h('div.two',
          h('section.panel', h('h2', 'Simuler'), form([terms()], 'Calculer la mensualité', async data => {
            const s = await api('POST', '/loans/simulations', { ...data, termMonths: Number(data.termMonths) });
            result.replaceChildren(h('p', { style: 'margin-top:1rem' }, h('strong.num', money(s.monthlyPayment)), ' par mois'),
              h('p.muted', `Intérêts : ${money(s.totalInterest)} · Total remboursé : ${money(s.totalCost)}`));
          }), result),
          h('section.panel', h('h2', 'Demander un prêt'), active(accounts).length ? form([
            field('Compte à créditer', select('accountId', accountOptions(accounts))), terms(),
            field('Votre projet en quelques mots', input('purpose', { maxlength: 200 })),
          ], 'Envoyer la demande', async (data, key) => {
            await api('POST', '/loans', { ...data, termMonths: Number(data.termMonths) }, key);
            toast('Demande envoyée', 'Un conseiller va l’étudier.');
            ui.render();
          }) : noAccount())),
      ];
    },
  },

  cartes: {
    title: 'Cartes',
    async render() {
      const [accounts, cards] = await Promise.all([get('/accounts'), get('/cards')]);
      const act = (card, path, text) => event => run(event.currentTarget, async () => {
        await api('POST', `/cards/${card.id}/${path}`);
        toast(text);
        ui.render();
      });
      return [
        h('div.two', cards.map(card => h('section.panel',
          h(`div.bankcard${card.status === 'ACTIVE' ? '' : '.off'}`, h('div', h('strong', 'Digital Bank'), h('span', label(card.type))),
            h('span.n', card.maskedNumber), h('div', h('span', card.holderName), h('span.num', card.expiry))),
          h('p', tag(card.status), ` Plafond ${money(card.dailyLimit, accounts.find(a => a.id === card.accountId)?.currency)} par jour`),
          card.status !== 'BLOCKED' && h('div.actions',
            card.status === 'ACTIVE' && h('button.sm', { onclick: act(card, 'freeze', 'Carte suspendue') }, 'Suspendre'),
            card.status === 'FROZEN' && h('button.sm', { onclick: act(card, 'unfreeze', 'Carte réactivée') }, 'Réactiver'),
            h('button.sm', { onclick: async () => {
              const value = await ask('Modifier le plafond', null, { prompt: 'Nouveau plafond quotidien', required: true });
              if (value) run(null, async () => { await api('PATCH', `/cards/${card.id}/limit`, { dailyLimit: value.replace(',', '.') }); ui.render(); });
            } }, 'Plafond'),
            h('button.sm.danger', { onclick: async event => {
              const button = event.currentTarget;
              if (await ask('Mettre la carte en opposition ?', 'C’est définitif : elle ne pourra plus jamais servir.', { confirm: 'Mettre en opposition' }) !== null) {
                act(card, 'block', 'Carte en opposition')({ currentTarget: button });
              }
            } }, 'Opposition')),
          card.status === 'ACTIVE' && h('details', { style: 'margin-top:1rem' }, h('summary', 'Simuler un paiement'), form([
            h('div.row', field('Commerçant', input('merchant', { maxlength: 200 })), field('Montant', amountInput())),
          ], 'Payer', async (data, key) => {
            const payment = await api('POST', `/cards/${card.id}/payments`, data, key);
            toast('Paiement accepté', `${money(payment.amount, payment.currency)} chez ${payment.description}`);
            ui.render();
          }))))),
        h('section.panel', { style: 'max-width:560px;margin-top:1.25rem' }, h('h2', 'Nouvelle carte'), active(accounts).length ? form([
          field('Compte débité', select('accountId', accountOptions(accounts))),
          field('Format', select('type', [['VIRTUAL', 'Virtuelle'], ['PHYSICAL', 'Physique']])),
        ], 'Créer la carte', async data => {
          const issued = await api('POST', '/cards', data);
          const dialog = h('dialog', h('h2', 'Votre nouvelle carte'),
            h('div.bankcard', h('span.n', issued.number.replace(/(.{4})/g, '$1 ')),
              h('div', h('span', `Exp. ${issued.card.expiry}`), h('span', `CVV ${issued.cvv}`))),
            h('p', 'Notez ces informations : elles ne seront plus jamais affichées.'),
            h('button.primary', { onclick: () => dialog.close() }, 'J’ai noté'));
          dialog.addEventListener('close', () => { dialog.remove(); ui.render(); });
          document.body.append(dialog);
          dialog.showModal();
        }) : noAccount()),
      ];
    },
  },

  notifications: {
    title: 'Notifications',
    async render() {
      const page = await get('/notifications?size=50');
      refreshBadge();
      return h('section.panel',
        page.content.some(n => !n.read) && h('button.sm', { onclick: event => run(event.currentTarget, async () => {
          await api('POST', '/notifications/read-all');
          ui.render();
        }) }, 'Tout marquer comme lu'),
        page.content.length ? h('div.list', page.content.map(n => h(`div${n.read ? '' : '.unread'}`,
          h('strong', n.title), h('div', n.message), h('div.small.muted', dateTime(n.createdAt)))))
          : h('p.muted', 'Aucune notification.'));
    },
  },

  profil: {
    title: 'Profil',
    async render() {
      const c = await get('/customers/me');
      return h('section.panel', { style: 'max-width:560px' },
        h('p', h('strong', `${c.firstName} ${c.lastName}`), ' ', tag(c.kycStatus)),
        h('p.muted', `${c.email} · né(e) le ${date(c.birthDate)}`),
        form([
          field('Téléphone', input('phone', { type: 'tel', value: c.phone })),
          field('Adresse', input('address', { value: c.address, maxlength: 200 })),
          h('div.row', field('Ville', input('city', { value: c.city, maxlength: 100 })),
            field('Pays', input('country', { value: c.country, maxlength: 2, pattern: '[A-Z]{2}' }))),
        ], 'Enregistrer', async data => { await api('PUT', '/customers/me', data); toast('Profil mis à jour'); }));
    },
  },
};

function loanActions(loan) {
  const schedule = h('div');
  return [h('div.actions',
    loan.status === 'ACTIVE' && form([], 'Régler la prochaine échéance', async (data, key) => {
      await api('POST', `/loans/${loan.id}/repayments`, undefined, key);
      toast('Échéance réglée');
      ui.render();
    }),
    h('button', { onclick: event => run(event.currentTarget, async () => {
      if (schedule.childElementCount) return schedule.replaceChildren();
      const { installments } = await get(`/loans/${loan.id}`);
      schedule.replaceChildren(table(['N°', 'Date', '>Capital', '>Intérêts', '>Total', 'Statut'], installments.map(i =>
        [String(i.number), date(i.dueDate), money(i.principal, loan.currency), money(i.interest, loan.currency),
          money(i.total, loan.currency), tag(i.status)])));
    }) }, 'Échéancier')), schedule];
}

async function refreshBadge() {
  try { ui.badge('notifications', (await get('/notifications/unread-count')).unread); } catch { /* indicateur facultatif */ }
}

if (requireRole('CUSTOMER')) {
  get('/customers/me').catch(() => null).then(me => {
    ui = shell('Digital Bank', views, me ? `${me.firstName} ${me.lastName}` : '');
    refreshBadge();
    listenNotifications(notification => {
      toast(notification.title, notification.message);
      refreshBadge();
      // On ne redessine que les vues sans formulaire en cours de saisie.
      const view = location.hash.slice(2) || 'accueil';
      if (['accueil', 'notifications'].includes(view) && !document.querySelector('dialog[open]')) ui.render();
    });
  });
}
