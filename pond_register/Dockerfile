# ---------- STAGE 1: build ----------
# Se usa el agregador (pom raíz) como contexto: construir desde la raíz del repo
#   docker build -f pond_register/Dockerfile -t fishcontrol/msvc-pondRegister .
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml .
COPY pond_register pond_register

# La raíz declara todos los módulos en <modules>; se copian sus poms para que el reactor los resuelva
COPY msvc-eureka/pom.xml msvc-eureka/pom.xml
COPY msvc-user/pom.xml msvc-user/pom.xml
COPY msvc-supplies/pom.xml msvc-supplies/pom.xml
COPY msvc-batches/pom.xml msvc-batches/pom.xml
COPY msvc-ponds/pom.xml msvc-ponds/pom.xml

RUN mvn -q -pl pond_register -DskipTests package

# ---------- STAGE 2: runtime ----------
FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /workspace/pond_register/target/*.jar app.jar

EXPOSE 8009

ENV JAVA_OPTS=""

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
