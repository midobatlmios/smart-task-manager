# ═══════════════════════════════════════════════════════════════
#  Smart Task Manager — Frontend Dockerfile
#  Stack : Angular 21 · Node.js 22 · SSR (Express)
# ═══════════════════════════════════════════════════════════════

# ── Stage 1 : Build ────────────────────────────────────────────
FROM node:22-alpine AS builder

WORKDIR /app

# Copy package files first to leverage Docker cache
COPY package*.json ./

# Install dependencies using the exact lockfile if present
RUN npm ci

# Copy the rest of the Angular source code
COPY . .

# Build the application for production (generates dist/frontend)
RUN npm run build

# ── Stage 2 : Runtime ──────────────────────────────────────────
FROM node:22-alpine

WORKDIR /app

# Create a non-root user for security
RUN addgroup -S smarttask && adduser -S smarttask -G smarttask

# Copy only the production build artifacts from the builder stage
COPY --from=builder /app/dist/frontend ./dist

# Switch to non-root user
USER smarttask

# Expose the SSR server port (default Angular SSR port)
ENV PORT=4000
EXPOSE 4000

# Start the Angular SSR server
CMD ["node", "dist/server/server.mjs"]
