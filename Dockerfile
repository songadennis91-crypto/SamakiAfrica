# ===================================================================
# 🇰🇪 Kenya Electoral Integrity & Secure Voting Platform
# Multi-stage Cloud & Container Deployment (Docker / Cloud Run / ECS)
# ===================================================================

FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app
COPY backend ./backend
COPY frontend ./frontend

RUN mkdir -p bin && \
    javac -d bin \
      backend/src/main/java/org/kenya/electoral/model/*.java \
      backend/src/main/java/org/kenya/electoral/util/*.java \
      backend/src/main/java/org/kenya/electoral/security/*.java \
      backend/src/main/java/org/kenya/electoral/repository/*.java \
      backend/src/main/java/org/kenya/electoral/service/*.java \
      backend/src/main/java/org/kenya/electoral/server/KenyaPlatformServer.java

# Final lean runtime image
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
COPY --from=builder /app/bin ./bin
COPY --from=builder /app/frontend ./frontend
COPY admin_settings.properties ./admin_settings.properties

ENV PORT=8080
EXPOSE 8080

ENTRYPOINT ["java", "-Xms128m", "-Xmx512m", "-cp", "bin", "org.kenya.electoral.server.KenyaPlatformServer"]
