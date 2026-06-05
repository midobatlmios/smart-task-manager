# Smart Task Manager — Backend Spring Boot

**PFE 2024-2025** · Système de Gestion Intelligente des Tâches avec IA  
Stack : Spring Boot 3 · MySQL 8 · JWT · Angular 17 · Anthropic Claude API

---

## Prérequis

| Outil | Version |
|-------|---------|
| Java  | 21      |
| Maven | 3.9+    |
| MySQL | 8.0+    |

---

## Démarrage Sprint 1

### 1. Créer la base de données MySQL

```sql
CREATE DATABASE smart_task_manager
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

### 2. Configurer application.properties

Modifier `src/main/resources/application.properties` :
```properties
spring.datasource.username=root
spring.datasource.password=VOTRE_MOT_DE_PASSE_MYSQL
```

### 3. Lancer l'application

```bash
cd backend
mvn spring-boot:run
```

Vérifier que le serveur est démarré :
```
╔══════════════════════════════════════════════════════╗
║        Smart Task Manager — Démarré avec succès      ║
║  API    : http://localhost:8080                       ║
║  Swagger: http://localhost:8080/swagger-ui.html       ║
╚══════════════════════════════════════════════════════╝
```

---

## Test avec Postman (Sprint 1)

### Inscription
```
POST http://localhost:8080/api/auth/register
Content-Type: application/json

{
  "fullName": "Votre Nom",
  "email": "votre@email.com",
  "password": "MonPasse1"
}
```

Réponse attendue `201 Created` :
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400,
  "user": {
    "id": 1,
    "fullName": "Votre Nom",
    "email": "votre@email.com",
    "role": "USER"
  }
}
```

### Connexion
```
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "email": "votre@email.com",
  "password": "MonPasse1"
}
```

### Tester un endpoint protégé
```
GET http://localhost:8080/api/tasks
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```
→ `404 Not Found` (endpoint pas encore implémenté) = **JWT validé avec succès ✓**  
→ `401 Unauthorized` = JWT invalide ou absent

---

## Lancer les tests

```bash
mvn test
```

---

## Structure du projet

```
src/main/java/com/smarttask/
├── TaskManagerApplication.java
├── config/
│   ├── SecurityConfig.java       ← CORS + JWT filter + routes
│   └── AppConfig.java            ← UserDetailsService + RestTemplate
├── auth/
│   ├── AuthController.java       ← POST /auth/register & /login
│   ├── AuthService.java          ← logique métier
│   ├── JwtService.java           ← génération/validation tokens
│   ├── JwtAuthFilter.java        ← filtre HTTP
│   ├── RegisterRequest.java
│   ├── LoginRequest.java
│   ├── AuthResponse.java
│   └── RefreshToken.java
├── user/
│   ├── User.java                 ← @Entity
│   ├── Role.java                 ← enum USER/ADMIN
│   └── UserRepository.java
├── task/
│   ├── Task.java                 ← @Entity
│   ├── Tag.java                  ← @Entity
│   ├── TaskStatus.java           ← enum TODO/IN_PROGRESS/DONE
│   └── Priority.java             ← enum LOW/MEDIUM/HIGH/URGENT
└── common/
    ├── GlobalExceptionHandler.java
    ├── ErrorResponse.java
    └── ResourceNotFoundException.java
```

---

## Sprints

| Sprint | Contenu                        | Statut |
|--------|--------------------------------|--------|
| S1     | Setup + JWT Auth               | ✅ En cours |
| S2     | CRUD Tâches + Kanban           | ⏳ À venir |
| S3     | IA Claude + Analytics          | ⏳ À venir |
| S4     | Tests + Docker + Déploiement   | ⏳ À venir |
