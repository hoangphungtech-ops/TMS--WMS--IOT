import { TOKEN_KEY } from './api';

export type WsStatus = 'connecting' | 'connected' | 'reconnecting' | 'disconnected';

interface Subscription {
  destination: string;
  onMessage: (body: any) => void;
}

export function connectStomp(
  subscriptions: Subscription[],
  onStatus: (status: WsStatus) => void,
): () => void {
  let closedByCaller = false;
  let ws: WebSocket | null = null;
  let retryTimer: number | null = null;
  let attempt = 0;

  const buildWsUrl = () => {
    const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    return `${proto}//${window.location.host}/ws`;
  };

  const open = () => {
    if (closedByCaller) return;
    const token = localStorage.getItem(TOKEN_KEY);
    if (!token) {
      onStatus('disconnected');
      return;
    }
    onStatus(attempt === 0 ? 'connecting' : 'reconnecting');

    let buffer = '';
    ws = new WebSocket(buildWsUrl());

    ws.onopen = () => {
      ws?.send(
        `CONNECT\naccept-version:1.2\nheart-beat:0,0\nAuthorization:Bearer ${token}\n\n\0`,
      );
    };

    ws.onmessage = (event) => {
      if (typeof event.data !== 'string') return;
      buffer += event.data;
      let nullIdx: number;
      while ((nullIdx = buffer.indexOf('\0')) !== -1) {
        const rawFrame = buffer.slice(0, nullIdx).replace(/^\n+/, '');
        buffer = buffer.slice(nullIdx + 1);
        if (!rawFrame) continue;

        const sepIdx = rawFrame.indexOf('\n\n');
        const headerBlock = sepIdx === -1 ? rawFrame : rawFrame.slice(0, sepIdx);
        const body = sepIdx === -1 ? '' : rawFrame.slice(sepIdx + 2);
        const lines = headerBlock.split('\n');
        const command = lines[0]?.trim();

        if (command === 'CONNECTED') {
          attempt = 0;
          onStatus('connected');
          subscriptions.forEach((sub, i) => {
            ws?.send(`SUBSCRIBE\nid:sub-${i}\ndestination:${sub.destination}\n\n\0`);
          });
        } else if (command === 'MESSAGE') {
          const headers: Record<string, string> = {};
          for (let i = 1; i < lines.length; i++) {
            const colon = lines[i].indexOf(':');
            if (colon > 0) {
              headers[lines[i].slice(0, colon).trim()] = lines[i].slice(colon + 1).trim();
            }
          }
          const dest = headers['destination'];
          const match = subscriptions.find((s) => s.destination === dest);
          if (match && body) {
            try {
              match.onMessage(JSON.parse(body));
            } catch {
              match.onMessage(body);
            }
          }
        }
      }
    };

    ws.onclose = () => {
      if (closedByCaller) {
        onStatus('disconnected');
        return;
      }
      attempt += 1;
      const delay = Math.min(15000, 2000 * Math.pow(1.5, Math.min(attempt - 1, 5)));
      onStatus('reconnecting');
      retryTimer = window.setTimeout(open, delay);
    };

    ws.onerror = () => {
      ws?.close();
    };
  };

  open();

  return () => {
    closedByCaller = true;
    if (retryTimer !== null) window.clearTimeout(retryTimer);
    ws?.close();
  };
}
