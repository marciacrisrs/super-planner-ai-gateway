FROM gradle:8.14-jdk21 AS build
WORKDIR /workspace
COPY . .
RUN gradle installDist --no-daemon

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN apk upgrade --no-cache
RUN addgroup -S app && adduser -S -G app app
COPY --from=build --chown=app:app /workspace/build/install/super-planner-ai-gateway/ ./
USER app
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["./bin/super-planner-ai-gateway"]
