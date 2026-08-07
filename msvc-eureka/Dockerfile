# ---------- STAGE 1: build ----------
# Se usa el agregador (pom raíz) como contexto: construir desde la raíz del repo
#   docker build -f msvc-eureka/Dockerfile -t fishcontrol/msvc-eureka .
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml .
COPY msvc-eureka msvc-eureka

# La raíz declara todos los módulos en <modules>; se copian sus poms para que el reactor los resuelva
COPY msvc-user/pom.xml msvc-user/pom.xml
COPY msvc-supplies/pom.xml msvc-supplies/pom.xml
COPY msvc-batches/pom.xml msvc-batches/pom.xml
COPY msvc-ponds/pom.xml msvc-ponds/pom.xml
COPY pond_register/pom.xml pond_register/pom.xml

RUN mvn -q -pl msvc-eureka -DskipTests package

# ---------- STAGE 2: runtime ----------
FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /workspace/msvc-eureka/target/*.jar app.jar

EXPOSE 8761

ENV JAVA_OPTS=""

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
