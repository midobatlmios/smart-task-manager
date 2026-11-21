// ═══════════════════════════════════════════════════
// src/app/shared/models/user.model.ts
// ═══════════════════════════════════════════════════

export enum Role {
  USER  = 'USER',
  ADMIN = 'ADMIN'
}

export interface User {
  id:       number;
  fullName: string;
  email:    string;
  role:     Role;
}

// ═══════════════════════════════════════════════════
// Modèles d'authentification
// Correspond aux DTOs Spring Boot AuthController
// ═══════════════════════════════════════════════════

// Corps du POST /api/auth/register
export interface RegisterRequest {
  fullName: string;
  email:    string;
  password: string;
}

// Corps du POST /api/auth/login
export interface LoginRequest {
  email:    string;
  password: string;
}

// Réponse de /api/auth/register et /api/auth/login
export interface AuthResponse {
  token:     string;
  tokenType: string;
  expiresIn: number;
  user:      User;
}
