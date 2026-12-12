# Um contêiner só: a API (Spring Boot) entrega também o site (React compilado).
# Segredos não entram aqui. Na hospedagem eles são variáveis: ver docs/hospedagem.md.

# 1. Compila o site.
FROM node:22-alpine AS site
WORKDIR /site
COPY cliente/package.json cliente/package-lock.json ./
RUN npm ci
COPY cliente/ ./
RUN npm run build

# 2. Compila a API com o site dentro do .jar. Os testes rodam antes, na máquina (precisam de Docker).
FROM maven:3.9-eclipse-temurin-21 AS api
WORKDIR /api
COPY api/pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY api/src ./src
COPY --from=site /site/dist ./src/main/resources/static
RUN mvn -q -B package -DskipTests && mv target/api-*.jar app.jar

# 3. Só o necessário para rodar, sem Node nem Maven, e sem usuário administrador.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --home /app app && mkdir cache-wikidata && chown app cache-wikidata
COPY --from=api /api/app.jar ./
COPY servidor/acervo-inicial.json ./servidor/
ENV AUDITORIA_CACHE=/app/cache-wikidata \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC"
USER app
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
