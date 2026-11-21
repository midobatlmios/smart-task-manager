// src/environments/environment.prod.ts
// Environnement de production
// Angular utilise ce fichier quand vous faites : ng build --configuration production

export const environment = {
  production: true,
  // API calls are proxied by the Angular SSR server to the backend.
  // See src/server.ts for the proxy configuration (API_BASE_URL env var).
  apiUrl: '/api'
};
