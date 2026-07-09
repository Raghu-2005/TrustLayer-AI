# Phase 1 uses Vite's dev server inside the container for fast local iteration.
# A production image (multi-stage build -> static files served by nginx) is a
# straightforward follow-up once there's a real deployment target — see
# docs/07-DEPLOYMENT-ARCHITECTURE.md.
FROM node:20-alpine
WORKDIR /app
COPY package.json package-lock.json* ./
RUN npm install
COPY . .
EXPOSE 5173
CMD ["npm", "run", "dev", "--", "--host"]
