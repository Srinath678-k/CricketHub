import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { API_BASE_URL, getBearerToken } from './apiClient';

/**
 * Connects to Spring Boot STOMP WebSocket (/ws) and subscribes to
 * /topic/matches/{matchId}/live-score with automatic reconnection.
 */
export function subscribeToLiveScore(matchId, onScoreUpdate, onConnectionChange) {
  const wsBase = API_BASE_URL.replace(/\/api\/?$/, '');
  const socketUrl = `${wsBase}/ws`;

  const client = new Client({
    webSocketFactory: () => new SockJS(socketUrl),
    reconnectDelay: 5000,
    onConnect: () => {
      onConnectionChange?.('connected');
      client.subscribe(`/topic/matches/${matchId}/live-score`, (message) => {
        try {
          const payload = JSON.parse(message.body);
          onScoreUpdate(payload);
        } catch {
          // Ignore malformed frame
        }
      });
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
    client.deactivate();
  };
}

/**
 * Connects to Spring Boot STOMP WebSocket (/ws) with JWT credentials and
 * subscribes to private user notifications (/user/queue/notifications).
 */
export function subscribeToUserNotifications(onNotification, onConnectionChange) {
  const wsBase = API_BASE_URL.replace(/\/api\/?$/, '');
  const socketUrl = `${wsBase}/ws`;
  const token = getBearerToken();

  const client = new Client({
    webSocketFactory: () => new SockJS(socketUrl),
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 5000,
    onConnect: () => {
      onConnectionChange?.('connected');
      client.subscribe('/user/queue/notifications', (message) => {
        try {
          const payload = JSON.parse(message.body);
          onNotification(payload);
        } catch {
          // Ignore malformed frame
        }
      });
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
    client.deactivate();
  };
}

/**
 * Subscribes to real-time tournament points table & standings updates
 * at /topic/tournaments/{tournamentId}/standings.
 */
export function subscribeToTournamentStandings(tournamentId, onStandingsUpdate, onConnectionChange) {
  const wsBase = API_BASE_URL.replace(/\/api\/?$/, '');
  const socketUrl = `${wsBase}/ws`;

  const client = new Client({
    webSocketFactory: () => new SockJS(socketUrl),
    reconnectDelay: 5000,
    onConnect: () => {
      onConnectionChange?.('connected');
      client.subscribe(`/topic/tournaments/${tournamentId}/standings`, (message) => {
        try {
          const payload = JSON.parse(message.body);
          onStandingsUpdate(payload);
        } catch {
          // Ignore malformed frame
        }
      });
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
    client.deactivate();
  };
}
