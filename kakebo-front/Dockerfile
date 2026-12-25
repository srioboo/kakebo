# syntax=docker/dockerfile:1

# ---- Build: SvelteKit con adapter-node ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json .npmrc ./
RUN npm ci
COPY . .
RUN npm run build && npm prune --omit=dev

# ---- Runtime: servidor Node (`node build`) ----
FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production \
	PORT=3000
COPY --from=build --chown=node:node /app/build ./build
COPY --from=build --chown=node:node /app/node_modules ./node_modules
COPY --from=build --chown=node:node /app/package.json ./
USER node
# Runtime: API_BASE_URL (p. ej. http://kakebo-backend:9090) y ORIGIN
# (URL publica, p. ej. http://kakebo.nombre_maquina.local) para los form actions.
EXPOSE 3000
HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
	CMD wget -qO /dev/null http://127.0.0.1:3000/ || exit 1
CMD ["node", "build"]
