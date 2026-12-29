// Client d'API commun aux deux tableaux de bord.
const KEY = 'bank.session';

export const session = {
  // sessionStorage : la session disparaît à la fermeture de l'onglet.
  get: () => JSON.parse(sessionStorage.getItem(KEY) || 'null'),
  set: value => sessionStorage.setItem(KEY, JSON.stringify(value)),
  clear: () => sessionStorage.removeItem(KEY),
};

export class ApiError extends Error {
  constructor(status, problem) {
    const fields = problem?.fields ? Object.values(problem.fields).join(' ; ') : null;
    super(fields || problem?.detail || `Erreur ${status}`);
    this.status = status;
    this.code = problem?.code;
  }
}

let refreshing = null;

async function refresh() {
  const response = await fetch('/api/v1/auth/refresh', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken: session.get()?.refreshToken || '-' }),
  });
  if (!response.ok) return false;
  session.set(await response.json());
  return true;
}

export async function api(method, path, body, idempotencyKey, retried = false) {
  const headers = {};
  const token = session.get()?.accessToken;
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (idempotencyKey) headers['Idempotency-Key'] = idempotencyKey;
  const response = await fetch(`/api/v1${path}`, {
    method, headers, body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (response.status === 401 && token && !retried) {
    refreshing ??= refresh().finally(() => { refreshing = null; });
    if (await refreshing) return api(method, path, body, idempotencyKey, true);
    session.clear();
    location.href = '/';
  }
  if (response.status === 204) return null;
  const data = await response.json().catch(() => null);
  if (!response.ok) throw new ApiError(response.status, data);
  return data;
}

export const get = path => api('GET', path);

export async function logout() {
  const refreshToken = session.get()?.refreshToken;
  try { if (refreshToken) await api('POST', '/auth/logout', { refreshToken }); } catch { /* session locale effacée quand même */ }
  session.clear();
  location.href = '/';
}

/** Notifications en temps réel : STOMP minimal au-dessus de WebSocket, reconnexion automatique. */
export function listenNotifications(onMessage) {
  let delay = 1000;
  const connect = () => {
    if (!session.get()) return;
    const socket = new WebSocket(`${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`, ['v12.stomp']);
    const frame = (command, headers) =>
      socket.send(`${command}\n${Object.entries(headers).map(([k, v]) => `${k}:${v}`).join('\n')}\n\n\0`);
    socket.onopen = () => frame('CONNECT', {
      'accept-version': '1.2', host: location.hostname, 'heart-beat': '0,0', Authorization: `Bearer ${session.get()?.accessToken}`,
    });
    socket.onmessage = ({ data }) => {
      if (data.startsWith('CONNECTED')) {
        delay = 1000;
        frame('SUBSCRIBE', { id: 'notifications', destination: '/user/queue/notifications' });
      } else if (data.startsWith('MESSAGE')) {
        onMessage(JSON.parse(data.slice(data.indexOf('\n\n') + 2).replace(/\0$/, '')));
      }
    };
    socket.onclose = () => {
      setTimeout(async () => {
        try { await get('/notifications/unread-count'); } catch { /* renouvelle le jeton si besoin */ }
        connect();
      }, delay);
      delay = Math.min(delay * 2, 30000);
    };
  };
  connect();
}
