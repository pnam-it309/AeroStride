# Stage 1: Base/Build stage
FROM node:22-alpine AS build
WORKDIR /app

# Copy package files first to leverage Docker layer caching
COPY FE/package*.json ./

# Use BuildKit cache mount for npm cache to speed up installations
# This avoids re-downloading packages even when package.json changes slightly
RUN --mount=type=cache,target=/root/.npm \
    npm ci --ignore-scripts

# Copy source code
COPY FE/ .

# Development stage (for hot-reloading)
FROM build AS development

ARG FE_DEV_PORT
EXPOSE ${FE_DEV_PORT}

# Use polling for hot-reload on Windows hosts
ENV CHOKIDAR_USEPOLLING=true
ENV WATCHPACK_POLLING=true
CMD ["sh", "-c", "npm run dev -- --host 0.0.0.0 --port ${FE_DEV_PORT}"]

# Stage 2: Builder stage (Production)
FROM build AS builder
ARG VITE_API_URL
ARG VITE_WS_URL
# VITE_APP_URL is substituted into index.html's JSON-LD block as %VITE_APP_URL%.
# Vite leaves the literal placeholder in the markup when it is undefined, so an
# absent value ships broken canonical/logo URLs to search engines.
ARG VITE_APP_URL
ARG VITE_GOOGLE_CLIENT_ID
ARG VITE_FACEBOOK_APP_ID
ENV VITE_API_URL=${VITE_API_URL:-/api/v1}
ENV VITE_WS_URL=${VITE_WS_URL:-/ws}
ENV VITE_APP_URL=${VITE_APP_URL:-https://aerostride.me}
ENV VITE_GOOGLE_CLIENT_ID=${VITE_GOOGLE_CLIENT_ID:-165274553322-qnrdfe6veno65rhsimgrupor69rm9sg.apps.googleusercontent.com}
ENV VITE_FACEBOOK_APP_ID=${VITE_FACEBOOK_APP_ID:-}
ENV NODE_OPTIONS=--max-old-space-size=4096
RUN npm run build

# Stage 3: Runtime stage (Production, non-root)
FROM nginxinc/nginx-unprivileged:alpine AS production
WORKDIR /usr/share/nginx/html

# Copy the built assets from the builder stage (read-only for non-root nginx user)
COPY --from=builder /app/dist .

# Copy custom nginx configuration for SPA routing (read-only template)
COPY docker/nginx.conf /etc/nginx/templates/default.conf.template
ENV NGINX_ROOT=/usr/share/nginx/html

# Unprivileged port (default 8080; override via NGINX_PORT >= 1024)
ARG NGINX_PORT=8080
ENV NGINX_PORT=${NGINX_PORT}
EXPOSE ${NGINX_PORT}

USER nginx

# Healthcheck for Nginx (uses NGINX_PORT env var)
HEALTHCHECK --interval=30s --timeout=10s --start-period=5s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:${NGINX_PORT}/ || exit 1

CMD ["nginx", "-g", "daemon off;"]
