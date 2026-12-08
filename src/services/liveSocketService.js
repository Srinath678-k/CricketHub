import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { API_BASE_URL, IS_BACKEND_CONFIGURED, getBearerToken } from './apiClient';

const MAX_RECONNECT_ATTEMPTS = 5;
let activeUserNotifCleanup = null;

function createStompSubscription({ topic, onMessage, onConnectionChange, headers = {} }) {
  if (!IS_BACKEND_CONFIGURED || !API_BASE_URL) {
    onConnectionChange?.('unconfigured');
    return () => {};
  }

  const wsBase = API_BASE_URL.replace(/\/api\/?$/, '');
  const socketUrl = `${wsBase}/ws`;
  let subscription = null;
  let failedAttempts = 0;
  let disposed = false;

  const client = new Client({
    webSocketFactory: () => new SockJS(socketUrl),
    connectHeaders: headers,
    reconnectDelay: 5000,
    onConnect: () => {
      failedAttempts = 0;
      onConnectionChange?.('connected');
      if (subscription) {
        try {
          subscription.unsubscribe();
        } catch {
          // Ignore stale subscription cleanup
        }
        subscription = null;
      }
      subscription = client.subscribe(topic, (message) => {
        try {
          const payload = JSON.parse(message.body);
          onMessage(payload);
        } catch {
          // Ignore malformed frame
        }
      });
    },
    onWebSocketClose: () => {
      if (disposed) return;
      failedAttempts += 1;
      if (failedAttempts >= MAX_RECONNECT_ATTEMPTS) {
        onConnectionChange?.('disconnected');
        client.deactivate();
      } else {
        onConnectionChange?.('reconnecting');
      }
    },
    onDisconnect: () => {
      onConnectionChange?.('disconnected');
    },
    onStompError: () => {
      onConnectionChange?.('error');
    },
  });

  client.activate();

  return () => {
    disposed = true;
    if (subscription) {
      try {
        subscription.unsubscribe();
      } catch {
        // Ignore cleanup errors
      }
      subscription = null;
    }
    client.deactivate();
  };
}

/**
 * Connects to Spring Boot STOMP WebSocket (/ws) and subscribes to
 * /topic/matches/{matchId}/live-score with bounded automatic reconnection.
 */
export function subscribeToLiveScore(matchId, onScoreUpdate, onConnectionChange) {
  return createStompSubscription({
    topic: `/topic/matches/${matchId}/live-score`,
    onMessage: onScoreUpdate,
    onConnectionChange,
  });
}

/**
 * Disconnects any active private user notification STOMP subscription.
 */
export function disconnectUserNotifications() {
  if (activeUserNotifCleanup) {
    const cleanup = activeUserNotifCleanup;
    activeUserNotifCleanup = null;
    cleanup();
  }
}

/**
 * Connects to Spring Boot STOMP WebSocket (/ws) with JWT credentials (in-memory Bearer
 * or HttpOnly cookie on SockJS handshake) and maintains a single active subscription to
 * private user notifications (/user/queue/notifications).
 */
export function subscribeToUserNotifications(onNotification, onConnectionChange) {
  disconnectUserNotifications();
  const token = getBearerToken();
  const cleanup = createStompSubscription({
    topic: '/user/queue/notifications',
    onMessage: onNotification,
    onConnectionChange,
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  activeUserNotifCleanup = cleanup;
  return () => {
    if (activeUserNotifCleanup === cleanup) {
      activeUserNotifCleanup = null;
    }
    cleanup();
  };
}

/**
 * Subscribes to real-time tournament points table & standings updates
 * at /topic/tournaments/{tournamentId}/standings.
 */
export function subscribeToTournamentStandings(tournamentId, onStandingsUpdate, onConnectionChange) {
  return createStompSubscription({
    topic: `/topic/tournaments/${tournamentId}/standings`,
    onMessage: onStandingsUpdate,
    onConnectionChange,
  });
}
