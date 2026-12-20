FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npx ng build --configuration production

FROM nginx:1.29-alpine
# nginx renders the template at start-up with these values (docker compose: backend:9000 on port 80;
# Azure Container Apps: API_UPSTREAM=portfolio-api).
ENV API_UPSTREAM=backend:9000 PORT=80
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
