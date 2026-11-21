// src/environments/environment.ts
// Environnement de développement
// Angular utilise ce fichier quand vous faites : ng serve

export const environment = {
  production: false,
  // Grâce au proxy.conf.json, /api est redirigé vers http://localhost:8080
  // Donc en dev on utilise juste '/api' sans le domaine
  apiUrl: '/api'
};
