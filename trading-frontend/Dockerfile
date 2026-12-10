#syntax=docker/dockerfile:1

###################################################
# Build
###################################################

FROM node:24-alpine AS build

WORKDIR /app

COPY package*.json ./

RUN --mount=type=cache,target=/root/.npm \
    npm ci

COPY . .

ARG BUILD_MODE=staging
RUN npm run build -- --mode ${BUILD_MODE}

###################################################
# Runtime
###################################################

FROM nginx:alpine AS runtime

COPY nginx.conf /etc/nginx/conf.d/default.conf

COPY --from=build /app/dist/ /usr/share/nginx/html/

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]