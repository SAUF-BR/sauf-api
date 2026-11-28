# Imagem de produção da sauf-api (D-110). Usada pelo Railway; serve para qualquer host com Docker.
# Build: docker build -t sauf-api .
# Rodar: docker run --env-file .env -p 8080:8080 sauf-api

# 1) Compila o jar (os testes rodam no CI, não aqui)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package && cp target/sauf-api-*.jar /app/app.jar

# 2) Só o JRE e o jar
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 sauf
COPY --from=build /app/app.jar app.jar
USER sauf

# Memória: o Railway Trial dá até 1 GB por serviço. Heap de 512 MB deixa folga para o resto
# da JVM; SerialGC e pilha menor economizam memória numa CPU pequena. Se faltar memória, a
# JVM sai e o Railway reinicia o container (em vez de ficar travada). Ajuste pelo JAVA_OPTS.
ENV JAVA_OPTS="-Xmx512m -Xss512k -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError"

# O Railway passa a porta em PORT (application.yml: server.port=${PORT:8080})
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
