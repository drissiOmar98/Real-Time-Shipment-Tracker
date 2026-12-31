# syntax=docker/dockerfile:1

############################################
# Stage 1: build the Angular app
############################################
FROM node:24-alpine AS build
WORKDIR /app

# No analytics prompt, non-interactive output in CI
ENV NG_CLI_ANALYTICS=false CI=true

# Dependencies first (cached until package*.json changes)
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci

COPY . .
# "ng build" is the production build by default
RUN npm run build

############################################
# Stage 2: serve with nginx (non-root, ~50 MB)
############################################
FROM nginxinc/nginx-unprivileged:stable-alpine AS runtime

COPY nginx.conf /etc/nginx/conf.d/default.conf
# Output folder is dist/<project-name>/browser (check angular.json if your project name differs)
COPY --from=build /app/dist/shipment-ui/browser /usr/share/nginx/html

EXPOSE 8080
CMD ["nginx", "-g", "daemon off;"]
