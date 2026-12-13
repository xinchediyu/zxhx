# 前端镜像（02 D13：node 构建静态产物 + Nginx 统一入口）
# 构建上下文 = web/（deploy/docker-compose.yml 中 context: ../web）
# 依赖锁定见 deploy/DEPENDENCIES.md §3（Node 24 / vite 5.4，锁文件 package-lock.json）

FROM node:24 AS build
WORKDIR /build
# 先拷锁文件装依赖（层缓存：依赖不变不重装）
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:1.27-alpine
ENV TZ=Asia/Shanghai
COPY --from=build /build/dist /usr/share/nginx/html
EXPOSE 80
# 反代配置不入镜像：由 compose configs 挂载 deploy/nginx/default.conf（02 §5.1）
