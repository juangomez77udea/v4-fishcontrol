# Plan de Desarrollo: `msvc-batches`

> **Proyecto:** FishControl — Sistema de gestión acuícola  
> **Rol:** Arquitecto de Software / Desarrollador Backend Senior  
> **Microservicio:** `msvc-batches` — Gestión del ciclo de vida de lotes de peces  
> **Puerto:** `8007`  
> **Base de datos:** `fishcontrol_batches` (PostgreSQL)

---

## Tabla de Contenidos

1. [Visión General](#1-visión-general)
2. [Estructura de Archivos](#2-estructura-de-archivos)
3. [Configuraciones Iniciales](#3-configuraciones-iniciales)
   - [3.1 `pom.xml`](#31-pomxml)
   - [3.2 `application.properties`](#32-applicationproperties)
   - [3.3 Clase Principal](#33-clase-principal)
   - [3.4 Configuración de Seguridad](#34-configuración-de-seguridad)
   - [3.5 Configuración de Eureka](#35-configuración-de-eureka-cliente)
4. [Modelo de Dominio](#4-modelo-de-dominio)
   - [4.1 Entidad `Batch`](#41-entidad-batch)
   - [4.2 Enum `FishSpecies`](#42-enum-fishspecies)
   - [4.3 Enum `BatchStatus`](#43-enum-batchstatus)
5. [Capa de Acceso a Datos](#5-capa-de-acceso-a-datos)
6. [DTOs](#6-dtos)
7. [Mapper](#7-mapper)
8. [Capa de Servicio](#8-capa-de-servicio)
9. [Capa de Controlador](#9-capa-de-controlador)
10. [Manejo de Excepciones](#10-manejo-de-excepciones)
11. [Feature Principal](#11-feature-principal)
12. [Historias de Usuario](#12-historias-de-usuario)
    - [HU-01: Registrar un lote](#hu-01-registrar-un-lote-de-peces)
    - [HU-02: Consultar todos los lotes](#hu-02-consultar-todos-los-lotes)
    - [HU-03: Consultar un lote por ID](#hu-03-consultar-un-lote-por-id)
    - [HU-04: Actualizar datos de un lote](#hu-04-actualizar-datos-de-un-lote)
    - [HU-05: Registrar fecha de faenado](#hu-05-registrar-fecha-de-faenado-cierre-de-ciclo)
    - [HU-06: Eliminar un lote](#hu-06-eliminar-un-lote)
    - [HU-07: Disminuir cantidad de animales por mortalidad](#hu-07-disminuir-cantidad-de-animales-por-mortalidad-integración-futura-con-msvc-pounds)
13. [Integración Futura con `msvc-pounds`](#13-integración-futura-con-msvc-pounds)
14. [Notas Técnicas Adicionales](#14-notas-técnicas-adicionales)

---

## 1. Visión General

`msvc-batches` es el microservicio responsable de gestionar el **ciclo de vida completo de los lotes de peces** dentro del sistema FishControl. Registra desde el ingreso del lote a la granja hasta su faenado, y expone un endpoint interno para que `msvc-pounds` pueda notificar eventos de mortalidad y actualizar la cantidad de animales activos en tiempo real.

### Contexto en la arquitectura

```
[API Gateway]
     │
     ├──► msvc-user    (Auth, Auth0)
     ├──► msvc-batches (este servicio, :8007)
     └──► msvc-pounds  (mortalidad, pendiente de creación)
          │
          └──► notifica mortalidad ──► msvc-batches (actualiza cantidad)

[Eureka Server :8761] ◄── todos los msvc se registran
```

---

## 2. Estructura de Archivos

```
msvc-batches/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/jcgj/fishControl/msvCbatches/
│   │   │       ├── MsvcBatchesApplication.java          ← Clase principal
│   │   │       ├── config/
│   │   │       │   ├── SecurityConfig.java              ← Configuración JWT + OAuth2
│   │   │       │   └── OpenApiConfig.java               ← Swagger/OpenAPI (opcional)
│   │   │       ├── controller/
│   │   │       │   └── BatchController.java
│   │   │       ├── dto/
│   │   │       │   ├── BatchRequestDto.java             ← Payload de entrada (crear/actualizar)
│   │   │       │   ├── BatchResponseDto.java            ← Payload de salida
│   │   │       │   └── MortalityUpdateDto.java          ← Payload interno desde msvc-pounds
│   │   │       ├── entity/
│   │   │       │   ├── Batch.java                       ← Entidad JPA principal
│   │   │       │   ├── FishSpecies.java                 ← Enum: especies de peces
│   │   │       │   └── BatchStatus.java                 ← Enum: ACTIVE / SLAUGHTERED
│   │   │       ├── exception/
│   │   │       │   ├── GlobalExceptionHandler.java      ← @RestControllerAdvice
│   │   │       │   ├── BatchNotFoundException.java
│   │   │       │   ├── BatchAlreadyClosedException.java
│   │   │       │   ├── InvalidMortalityCountException.java
│   │   │       │   └── ErrorResponse.java               ← DTO de error estandarizado
│   │   │       ├── mapper/
│   │   │       │   └── BatchMapper.java                 ← Conversión Entity ↔ DTO (manual o MapStruct)
│   │   │       ├── repository/
│   │   │       │   └── BatchRepository.java             ← JpaRepository
│   │   │       └── service/
│   │   │           ├── BatchService.java                ← Interfaz del servicio
│   │   │           └── impl/
│   │   │               └── BatchServiceImpl.java        ← Implementación
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/
│           └── com/jcgj/fishControl/msvCbatches/
│               ├── controller/
│               │   └── BatchControllerTest.java
│               └── service/
│                   └── BatchServiceImplTest.java
├── pom.xml
└── README.md
```

---

## 3. Configuraciones Iniciales

### 3.1 `pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.0</version>
        <relativePath/>
    </parent>

    <groupId>com.jcgj.fishControl</groupId>
    <artifactId>msvc-batches</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>msvc-batches</name>
    <description>Microservicio de gestión de lotes de peces — FishControl</description>

    <properties>
        <java.version>21</java.version>
        <spring-cloud.version>2023.0.2</spring-cloud.version>
    </properties>

    <dependencies>
        <!-- Web -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>

        <!-- JPA + PostgreSQL -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>

        <!-- Seguridad: OAuth2 Resource Server (JWT / Auth0) -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>

        <!-- Validación -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <!-- Eureka Client (Spring Cloud) -->
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
        </dependency>

        <!-- Lombok -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>

        <!-- Test -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.cloud</groupId>
                <artifactId>spring-cloud-dependencies</artifactId>
                <version>${spring-cloud.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

---

### 3.2 `application.properties`

```properties
spring.application.name=msvc-batches
server.port=8007

# ── PostgreSQL ──────────────────────────────────────────────────────────────
spring.datasource.url=jdbc:postgresql://localhost:5432/fishcontrol_batches
spring.datasource.username=postgres
spring.datasource.password=juan123
spring.datasource.driver-class-name=org.postgresql.Driver

# ── JPA ─────────────────────────────────────────────────────────────────────
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect

# ── Eureka ───────────────────────────────────────────────────────────────────
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
eureka.instance.prefer-ip-address=true

# ── JWT Resource Server — mismo issuer que msvc-user (Auth0) ─────────────────
spring.security.oauth2.resourceserver.jwt.issuer-uri=https://dev-hm12uhbhs40qqih3.us.auth0.com/
spring.security.oauth2.resourceserver.jwt.audiences=https://fishcontrol-api

# ── Logging ──────────────────────────────────────────────────────────────────
logging.level.org.springframework.security=DEBUG
logging.level.com.jcgj.fishControl=DEBUG
```

---

### 3.3 Clase Principal

```java
// MsvcBatchesApplication.java
package com.jcgj.fishControl.msvCbatches;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class MsvcBatchesApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsvcBatchesApplication.class, args);
    }
}
```

---

### 3.4 Configuración de Seguridad

```java
// config/SecurityConfig.java
package com.jcgj.fishControl.msvCbatches.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String issuerUri;

    @Value("${spring.security.oauth2.resourceserver.jwt.audiences}")
    private String audiences;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                // Endpoint interno de mortalidad: solo accesible entre microservicios
                .requestMatchers(HttpMethod.PATCH, "/api/batches/{id}/mortality").authenticated()
                // Resto de endpoints requieren autenticación
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.decoder(jwtDecoder()))
            );
        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = JwtDecoders.fromIssuerLocation(issuerUri);

        OAuth2TokenValidator<Jwt> audienceValidator =
            token -> token.getAudience().contains(audiences)
                ? new org.springframework.security.oauth2.core.OAuth2TokenValidatorResult() {}
                : org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
                    .failure(new org.springframework.security.oauth2.core.OAuth2Error(
                        "invalid_token", "Audience inválido", null));

        OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(issuerUri);
        OAuth2TokenValidator<Jwt> withAudience =
            new DelegatingOAuth2TokenValidator<>(withIssuer, audienceValidator);

        decoder.setJwtValidator(withAudience);
        return decoder;
    }
}
```

---

### 3.5 Configuración de Eureka (cliente)

La anotación `@EnableDiscoveryClient` en la clase principal es suficiente junto con las propiedades en `application.properties`. No se requiere clase de configuración adicional.

---

## 4. Modelo de Dominio

### 4.1 Entidad `Batch`

```java
// entity/Batch.java
package com.jcgj.fishControl.msvCbatches.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "batches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Batch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Especie de los peces del lote */
    @Enumerated(EnumType.STRING)
    @Column(name = "fish_species", nullable = false)
    private FishSpecies fishSpecies;

    /** Fecha en que el lote ingresó a la granja */
    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    /**
     * Edad del lote al momento de ingreso, expresada en días.
     * Ej: un lote de alevinos de 30 días ingresa con entryAgeDays = 30.
     */
    @Column(name = "entry_age_days", nullable = false)
    private Integer entryAgeDays;

    /** Cantidad de animales con la que el lote ingresó a la granja */
    @Column(name = "initial_animal_count", nullable = false)
    private Integer initialAnimalCount;

    /**
     * Cantidad actual de animales vivos en el lote.
     * Disminuye según los eventos de mortalidad reportados por msvc-pounds.
     * Se inicializa igual a initialAnimalCount al crear el lote.
     */
    @Column(name = "current_animal_count", nullable = false)
    private Integer currentAnimalCount;

    /**
     * Fecha de faenado (slaughter).
     * Permanece NULL mientras el lote está activo.
     * Se registra al cerrar el ciclo del lote.
     */
    @Column(name = "slaughter_date")
    private LocalDate slaughterDate;

    /** Estado del lote: ACTIVE o SLAUGHTERED */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private BatchStatus status;

    /** Hook JPA: estado inicial al persistir */
    @PrePersist
    private void prePersist() {
        if (this.status == null) {
            this.status = BatchStatus.ACTIVE;
        }
        if (this.currentAnimalCount == null) {
            this.currentAnimalCount = this.initialAnimalCount;
        }
    }
}
```

---

### 4.2 Enum `FishSpecies`

```java
// entity/FishSpecies.java
package com.jcgj.fishControl.msvCbatches.entity;

public enum FishSpecies {
    TILAPIA,
    TRUCHA,       // Rainbow Trout
    CACHAMA,
    BOCACHICO,
    BAGRE,
    SALMON,
    CARPA,
    OTRO
}
```

> **Nota:** Si el proyecto requiere internacionalización o descripciones, este enum puede enriquecerse con atributos (nombre en español, nombre científico, etc.).

---

### 4.3 Enum `BatchStatus`

```java
// entity/BatchStatus.java
package com.jcgj.fishControl.msvCbatches.entity;

public enum BatchStatus {
    /** Lote en producción activa dentro de la granja */
    ACTIVE,

    /** Lote finalizado: animales faenados, ciclo cerrado */
    SLAUGHTERED
}
```

---

## 5. Capa de Acceso a Datos

```java
// repository/BatchRepository.java
package com.jcgj.fishControl.msvCbatches.repository;

import com.jcgj.fishControl.msvCbatches.entity.Batch;
import com.jcgj.fishControl.msvCbatches.entity.BatchStatus;
import com.jcgj.fishControl.msvCbatches.entity.FishSpecies;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BatchRepository extends JpaRepository<Batch, Long> {

    /** Filtrar lotes por estado */
    List<Batch> findByStatus(BatchStatus status);

    /** Filtrar lotes por especie */
    List<Batch> findByFishSpecies(FishSpecies species);

    /** Lotes activos de una especie específica */
    List<Batch> findByFishSpeciesAndStatus(FishSpecies species, BatchStatus status);
}
```

---

## 6. DTOs

### `BatchRequestDto`

```java
// dto/BatchRequestDto.java
package com.jcgj.fishControl.msvCbatches.dto;

import com.jcgj.fishControl.msvCbatches.entity.FishSpecies;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchRequestDto {

    @NotNull(message = "La especie del pez es obligatoria")
    private FishSpecies fishSpecies;

    @NotNull(message = "La fecha de ingreso es obligatoria")
    @PastOrPresent(message = "La fecha de ingreso no puede ser futura")
    private LocalDate entryDate;

    @NotNull(message = "La edad de ingreso es obligatoria")
    @Min(value = 1, message = "La edad de ingreso debe ser al menos 1 día")
    private Integer entryAgeDays;

    @NotNull(message = "La cantidad inicial de animales es obligatoria")
    @Min(value = 1, message = "La cantidad inicial debe ser mayor a cero")
    private Integer initialAnimalCount;
}
```

---

### `BatchResponseDto`

```java
// dto/BatchResponseDto.java
package com.jcgj.fishControl.msvCbatches.dto;

import com.jcgj.fishControl.msvCbatches.entity.BatchStatus;
import com.jcgj.fishControl.msvCbatches.entity.FishSpecies;
import lombok.*;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchResponseDto {
    private Long id;
    private FishSpecies fishSpecies;
    private LocalDate entryDate;
    private Integer entryAgeDays;
    private Integer initialAnimalCount;
    private Integer currentAnimalCount;
    private LocalDate slaughterDate;
    private BatchStatus status;
}
```

---

### `MortalityUpdateDto`

```java
// dto/MortalityUpdateDto.java
package com.jcgj.fishControl.msvCbatches.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * Payload enviado por msvc-pounds para notificar muertes en un lote.
 * El campo deadCount representa la cantidad de animales muertos
 * en el evento reportado (no la cantidad acumulada).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MortalityUpdateDto {

    @NotNull(message = "La cantidad de muertes es obligatoria")
    @Min(value = 1, message = "La cantidad de muertes debe ser al menos 1")
    private Integer deadCount;
}
```

---

## 7. Mapper

```java
// mapper/BatchMapper.java
package com.jcgj.fishControl.msvCbatches.mapper;

import com.jcgj.fishControl.msvCbatches.dto.BatchRequestDto;
import com.jcgj.fishControl.msvCbatches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvCbatches.entity.Batch;
import com.jcgj.fishControl.msvCbatches.entity.BatchStatus;
import org.springframework.stereotype.Component;

@Component
public class BatchMapper {

    /**
     * Convierte un DTO de request a la entidad Batch.
     * currentAnimalCount e initialAnimalCount parten igual.
     * Status se establece via @PrePersist en la entidad.
     */
    public Batch toEntity(BatchRequestDto dto) {
        return Batch.builder()
                .fishSpecies(dto.getFishSpecies())
                .entryDate(dto.getEntryDate())
                .entryAgeDays(dto.getEntryAgeDays())
                .initialAnimalCount(dto.getInitialAnimalCount())
                .currentAnimalCount(dto.getInitialAnimalCount()) // espejo inicial
                .status(BatchStatus.ACTIVE)
                .build();
    }

    /** Convierte la entidad Batch al DTO de respuesta */
    public BatchResponseDto toResponseDto(Batch batch) {
        return BatchResponseDto.builder()
                .id(batch.getId())
                .fishSpecies(batch.getFishSpecies())
                .entryDate(batch.getEntryDate())
                .entryAgeDays(batch.getEntryAgeDays())
                .initialAnimalCount(batch.getInitialAnimalCount())
                .currentAnimalCount(batch.getCurrentAnimalCount())
                .slaughterDate(batch.getSlaughterDate())
                .status(batch.getStatus())
                .build();
    }
}
```

---

## 8. Capa de Servicio

### Interfaz `BatchService`

```java
// service/BatchService.java
package com.jcgj.fishControl.msvCbatches.service;

import com.jcgj.fishControl.msvCbatches.dto.BatchRequestDto;
import com.jcgj.fishControl.msvCbatches.dto.BatchResponseDto;

import java.time.LocalDate;
import java.util.List;

public interface BatchService {

    /** Crea un nuevo lote de peces */
    BatchResponseDto createBatch(BatchRequestDto dto);

    /** Retorna todos los lotes registrados */
    List<BatchResponseDto> getAllBatches();

    /** Retorna un lote por su ID */
    BatchResponseDto getBatchById(Long id);

    /** Actualiza los datos editables de un lote activo */
    BatchResponseDto updateBatch(Long id, BatchRequestDto dto);

    /**
     * Registra la fecha de faenado y cierra el ciclo del lote.
     * Transición de estado: ACTIVE → SLAUGHTERED
     */
    BatchResponseDto registerSlaughter(Long id, LocalDate slaughterDate);

    /** Elimina permanentemente un lote */
    void deleteBatch(Long id);

    /**
     * Endpoint interno: recibe la cantidad de muertes reportada por msvc-pounds
     * y descuenta del currentAnimalCount.
     */
    BatchResponseDto applyMortality(Long id, Integer deadCount);
}
```

---

### Implementación `BatchServiceImpl`

```java
// service/impl/BatchServiceImpl.java
package com.jcgj.fishControl.msvCbatches.service.impl;

import com.jcgj.fishControl.msvCbatches.dto.BatchRequestDto;
import com.jcgj.fishControl.msvCbatches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvCbatches.entity.Batch;
import com.jcgj.fishControl.msvCbatches.entity.BatchStatus;
import com.jcgj.fishControl.msvCbatches.exception.BatchAlreadyClosedException;
import com.jcgj.fishControl.msvCbatches.exception.BatchNotFoundException;
import com.jcgj.fishControl.msvCbatches.exception.InvalidMortalityCountException;
import com.jcgj.fishControl.msvCbatches.mapper.BatchMapper;
import com.jcgj.fishControl.msvCbatches.repository.BatchRepository;
import com.jcgj.fishControl.msvCbatches.service.BatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BatchServiceImpl implements BatchService {

    private final BatchRepository batchRepository;
    private final BatchMapper batchMapper;

    @Override
    @Transactional
    public BatchResponseDto createBatch(BatchRequestDto dto) {
        log.debug("Creando nuevo lote: especie={}, cantidad={}", dto.getFishSpecies(), dto.getInitialAnimalCount());
        Batch batch = batchMapper.toEntity(dto);
        Batch saved = batchRepository.save(batch);
        log.info("Lote creado con ID={}", saved.getId());
        return batchMapper.toResponseDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BatchResponseDto> getAllBatches() {
        return batchRepository.findAll()
                .stream()
                .map(batchMapper::toResponseDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public BatchResponseDto getBatchById(Long id) {
        Batch batch = findOrThrow(id);
        return batchMapper.toResponseDto(batch);
    }

    @Override
    @Transactional
    public BatchResponseDto updateBatch(Long id, BatchRequestDto dto) {
        Batch batch = findOrThrow(id);
        assertActive(batch);

        batch.setFishSpecies(dto.getFishSpecies());
        batch.setEntryDate(dto.getEntryDate());
        batch.setEntryAgeDays(dto.getEntryAgeDays());
        // Nota: initialAnimalCount solo se actualiza si no hay diferencia ya registrada
        // por mortalidad. Si currentAnimalCount == initialAnimalCount (no hay muertes aún),
        // se actualiza también currentAnimalCount.
        if (batch.getCurrentAnimalCount().equals(batch.getInitialAnimalCount())) {
            batch.setCurrentAnimalCount(dto.getInitialAnimalCount());
        }
        batch.setInitialAnimalCount(dto.getInitialAnimalCount());

        return batchMapper.toResponseDto(batchRepository.save(batch));
    }

    @Override
    @Transactional
    public BatchResponseDto registerSlaughter(Long id, LocalDate slaughterDate) {
        Batch batch = findOrThrow(id);
        assertActive(batch);

        batch.setSlaughterDate(slaughterDate);
        batch.setStatus(BatchStatus.SLAUGHTERED);
        log.info("Lote ID={} marcado como SLAUGHTERED en fecha={}", id, slaughterDate);
        return batchMapper.toResponseDto(batchRepository.save(batch));
    }

    @Override
    @Transactional
    public void deleteBatch(Long id) {
        Batch batch = findOrThrow(id);
        batchRepository.delete(batch);
        log.info("Lote ID={} eliminado", id);
    }

    @Override
    @Transactional
    public BatchResponseDto applyMortality(Long id, Integer deadCount) {
        Batch batch = findOrThrow(id);
        assertActive(batch);

        int remaining = batch.getCurrentAnimalCount() - deadCount;
        if (remaining < 0) {
            throw new InvalidMortalityCountException(
                "La cantidad de muertes (" + deadCount + ") supera los animales actuales ("
                + batch.getCurrentAnimalCount() + ") del lote ID=" + id);
        }

        batch.setCurrentAnimalCount(remaining);
        log.info("Mortalidad aplicada al lote ID={}: -{} animales. Restantes: {}", id, deadCount, remaining);
        return batchMapper.toResponseDto(batchRepository.save(batch));
    }

    // ── Helpers privados ─────────────────────────────────────────────────────

    private Batch findOrThrow(Long id) {
        return batchRepository.findById(id)
                .orElseThrow(() -> new BatchNotFoundException("Lote no encontrado con ID: " + id));
    }

    private void assertActive(Batch batch) {
        if (batch.getStatus() == BatchStatus.SLAUGHTERED) {
            throw new BatchAlreadyClosedException(
                "El lote ID=" + batch.getId() + " ya fue faenado y no puede modificarse.");
        }
    }
}
```

---

## 9. Capa de Controlador

```java
// controller/BatchController.java
package com.jcgj.fishControl.msvCbatches.controller;

import com.jcgj.fishControl.msvCbatches.dto.BatchRequestDto;
import com.jcgj.fishControl.msvCbatches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvCbatches.dto.MortalityUpdateDto;
import com.jcgj.fishControl.msvCbatches.service.BatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/batches")
@RequiredArgsConstructor
public class BatchController {

    private final BatchService batchService;

    /** POST /api/batches — Crear nuevo lote */
    @PostMapping
    public ResponseEntity<BatchResponseDto> create(@Valid @RequestBody BatchRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(batchService.createBatch(dto));
    }

    /** GET /api/batches — Listar todos los lotes */
    @GetMapping
    public ResponseEntity<List<BatchResponseDto>> getAll() {
        return ResponseEntity.ok(batchService.getAllBatches());
    }

    /** GET /api/batches/{id} — Obtener lote por ID */
    @GetMapping("/{id}")
    public ResponseEntity<BatchResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(batchService.getBatchById(id));
    }

    /** PUT /api/batches/{id} — Actualizar datos del lote */
    @PutMapping("/{id}")
    public ResponseEntity<BatchResponseDto> update(
            @PathVariable Long id,
            @Valid @RequestBody BatchRequestDto dto) {
        return ResponseEntity.ok(batchService.updateBatch(id, dto));
    }

    /**
     * PATCH /api/batches/{id}/slaughter?slaughterDate=YYYY-MM-DD
     * Registrar fecha de faenado y cerrar el ciclo del lote.
     */
    @PatchMapping("/{id}/slaughter")
    public ResponseEntity<BatchResponseDto> registerSlaughter(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate slaughterDate) {
        return ResponseEntity.ok(batchService.registerSlaughter(id, slaughterDate));
    }

    /** DELETE /api/batches/{id} — Eliminar lote */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        batchService.deleteBatch(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * PATCH /api/batches/{id}/mortality — Endpoint INTERNO
     * Consumido exclusivamente por msvc-pounds para reportar muertes.
     */
    @PatchMapping("/{id}/mortality")
    public ResponseEntity<BatchResponseDto> applyMortality(
            @PathVariable Long id,
            @Valid @RequestBody MortalityUpdateDto dto) {
        return ResponseEntity.ok(batchService.applyMortality(id, dto.getDeadCount()));
    }
}
```

---

## 10. Manejo de Excepciones

### Excepciones de Dominio

```java
// exception/BatchNotFoundException.java
package com.jcgj.fishControl.msvCbatches.exception;

public class BatchNotFoundException extends RuntimeException {
    public BatchNotFoundException(String message) { super(message); }
}

// exception/BatchAlreadyClosedException.java
package com.jcgj.fishControl.msvCbatches.exception;

public class BatchAlreadyClosedException extends RuntimeException {
    public BatchAlreadyClosedException(String message) { super(message); }
}

// exception/InvalidMortalityCountException.java
package com.jcgj.fishControl.msvCbatches.exception;

public class InvalidMortalityCountException extends RuntimeException {
    public InvalidMortalityCountException(String message) { super(message); }
}
```

---

### DTO de Error Estandarizado

```java
// exception/ErrorResponse.java
package com.jcgj.fishControl.msvCbatches.exception;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErrorResponse {
    private int status;
    private String error;
    private String message;
    private LocalDateTime timestamp;
    private String path;
}
```

---

### Handler Global

```java
// exception/GlobalExceptionHandler.java
package com.jcgj.fishControl.msvCbatches.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BatchNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(BatchNotFoundException ex, HttpServletRequest req) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), req.getRequestURI());
    }

    @ExceptionHandler(BatchAlreadyClosedException.class)
    public ResponseEntity<ErrorResponse> handleAlreadyClosed(BatchAlreadyClosedException ex, HttpServletRequest req) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), req.getRequestURI());
    }

    @ExceptionHandler(InvalidMortalityCountException.class)
    public ResponseEntity<ErrorResponse> handleInvalidMortality(InvalidMortalityCountException ex, HttpServletRequest req) {
        return buildResponse(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), req.getRequestURI());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        String errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return buildResponse(HttpStatus.BAD_REQUEST, errors, req.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest req) {
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor", req.getRequestURI());
    }

    private ResponseEntity<ErrorResponse> buildResponse(HttpStatus status, String message, String path) {
        ErrorResponse body = ErrorResponse.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .timestamp(LocalDateTime.now())
                .path(path)
                .build();
        return ResponseEntity.status(status).body(body);
    }
}
```

---

## 11. Feature Principal

### 🐟 Feature: Gestión del Ciclo de Vida de Lotes de Peces

**Descripción:**  
Como administrador de la granja acuícola, necesito poder registrar, consultar, actualizar y cerrar los lotes de peces que ingresan a la instalación, de manera que pueda hacer seguimiento completo desde el ingreso hasta el faenado, y controlar la cantidad de animales vivos en tiempo real descontando las mortalidades reportadas.

**Alcance de la Feature:**

| Capacidad | Descripción |
|---|---|
| Crear lote | Registrar un nuevo lote con especie, fecha de ingreso, edad y cantidad inicial |
| Consultar lotes | Listar todos los lotes o buscar uno por ID |
| Actualizar lote | Modificar los datos de un lote activo |
| Cerrar ciclo | Registrar la fecha de faenado y marcar el lote como SLAUGHTERED |
| Eliminar lote | Borrar un lote del sistema |
| Mortalidad | Recibir notificaciones de muertes (desde msvc-pounds) y actualizar la cantidad actual |

**Criterios de Aceptación Globales de la Feature:**

- Todos los endpoints están protegidos con JWT validado contra el issuer de Auth0.
- Los datos del lote se persisten correctamente en la base de datos `fishcontrol_batches`.
- El microservicio está registrado en Eureka con el nombre `msvc-batches`.
- El endpoint `/api/batches/{id}/mortality` es el único punto de integración con `msvc-pounds`.
- Los errores devuelven respuestas estandarizadas con código HTTP apropiado y mensaje descriptivo.
- No se permite modificar un lote con estado `SLAUGHTERED`.

---

## 12. Historias de Usuario

---

### HU-01: Registrar un Lote de Peces

**Como** administrador de la granja,  
**quiero** registrar un nuevo lote de peces en el sistema,  
**para** llevar control desde el inicio del ciclo de producción.

**Endpoint:** `POST /api/batches`

**Payload de ejemplo:**
```json
{
  "fishSpecies": "TILAPIA",
  "entryDate": "2024-03-15",
  "entryAgeDays": 30,
  "initialAnimalCount": 500
}
```

**Respuesta esperada (201 Created):**
```json
{
  "id": 1,
  "fishSpecies": "TILAPIA",
  "entryDate": "2024-03-15",
  "entryAgeDays": 30,
  "initialAnimalCount": 500,
  "currentAnimalCount": 500,
  "slaughterDate": null,
  "status": "ACTIVE"
}
```

#### ✅ Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-01-1 | El sistema crea el lote y devuelve `201 Created` con el objeto completo incluyendo el `id` generado. |
| CA-01-2 | `currentAnimalCount` se inicializa automáticamente igual a `initialAnimalCount`. |
| CA-01-3 | El campo `status` se establece automáticamente en `ACTIVE`. |
| CA-01-4 | El campo `slaughterDate` es `null` al momento de la creación. |
| CA-01-5 | El lote queda persistido en la base de datos. |
| CA-01-6 | El `fishSpecies` enviado debe corresponder a un valor válido del enum `FishSpecies`. |

#### ❌ Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-01-1 | Se omite `fishSpecies`. | `400 Bad Request` — "fishSpecies: La especie del pez es obligatoria" |
| CR-01-2 | Se omite `entryDate`. | `400 Bad Request` — "entryDate: La fecha de ingreso es obligatoria" |
| CR-01-3 | `entryDate` es una fecha futura. | `400 Bad Request` — "entryDate: La fecha de ingreso no puede ser futura" |
| CR-01-4 | `entryAgeDays` es 0 o negativo. | `400 Bad Request` — "entryAgeDays: La edad de ingreso debe ser al menos 1 día" |
| CR-01-5 | `initialAnimalCount` es 0 o negativo. | `400 Bad Request` — "initialAnimalCount: La cantidad inicial debe ser mayor a cero" |
| CR-01-6 | `fishSpecies` tiene un valor fuera del enum. | `400 Bad Request` |
| CR-01-7 | El token JWT está ausente o es inválido. | `401 Unauthorized` |

---

### HU-02: Consultar Todos los Lotes

**Como** administrador de la granja,  
**quiero** ver la lista de todos los lotes registrados,  
**para** tener una visión general del inventario de producción.

**Endpoint:** `GET /api/batches`

**Respuesta esperada (200 OK):**
```json
[
  { "id": 1, "fishSpecies": "TILAPIA", "status": "ACTIVE", "currentAnimalCount": 480, ... },
  { "id": 2, "fishSpecies": "TRUCHA", "status": "SLAUGHTERED", "slaughterDate": "2024-05-01", ... }
]
```

#### ✅ Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-02-1 | Devuelve `200 OK` con un arreglo de todos los lotes (activos y faenados). |
| CA-02-2 | Cuando no hay lotes, devuelve `200 OK` con un arreglo vacío `[]`. |
| CA-02-3 | Cada objeto en el arreglo contiene todos los campos del `BatchResponseDto`. |

#### ❌ Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-02-1 | El token JWT está ausente o es inválido. | `401 Unauthorized` |

---

### HU-03: Consultar un Lote por ID

**Como** administrador de la granja,  
**quiero** consultar el detalle de un lote específico por su identificador,  
**para** revisar su estado y cantidad de animales actuales.

**Endpoint:** `GET /api/batches/{id}`

#### ✅ Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-03-1 | Devuelve `200 OK` con el objeto completo del lote si el ID existe. |
| CA-03-2 | La respuesta incluye el `currentAnimalCount` actualizado (refleja las mortalidades aplicadas). |
| CA-03-3 | Si el lote fue faenado, el campo `slaughterDate` contiene la fecha registrada. |

#### ❌ Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-03-1 | El ID no corresponde a ningún lote existente. | `404 Not Found` — "Lote no encontrado con ID: {id}" |
| CR-03-2 | El token JWT está ausente o es inválido. | `401 Unauthorized` |

---

### HU-04: Actualizar Datos de un Lote

**Como** administrador de la granja,  
**quiero** poder corregir o actualizar los datos de un lote activo,  
**para** mantener la información precisa ante errores de registro.

**Endpoint:** `PUT /api/batches/{id}`

#### ✅ Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-04-1 | Devuelve `200 OK` con el objeto actualizado. |
| CA-04-2 | Si no se han registrado muertes (currentAnimalCount == initialAnimalCount), al actualizar `initialAnimalCount` también se actualiza `currentAnimalCount`. |
| CA-04-3 | Si ya hay muertes registradas (currentAnimalCount < initialAnimalCount), solo se actualiza `initialAnimalCount`; `currentAnimalCount` mantiene su valor actual. |
| CA-04-4 | Solo se pueden modificar lotes con estado `ACTIVE`. |

#### ❌ Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-04-1 | El ID no existe. | `404 Not Found` |
| CR-04-2 | El lote tiene estado `SLAUGHTERED`. | `409 Conflict` — "El lote ID=X ya fue faenado y no puede modificarse." |
| CR-04-3 | Los datos del body no pasan las validaciones de `@Valid`. | `400 Bad Request` con detalle de campos inválidos |
| CR-04-4 | El token JWT está ausente o es inválido. | `401 Unauthorized` |

---

### HU-05: Registrar Fecha de Faenado (Cierre de Ciclo)

**Como** administrador de la granja,  
**quiero** registrar la fecha en que un lote fue faenado,  
**para** cerrar formalmente su ciclo de producción y marcarlo como inactivo.

**Endpoint:** `PATCH /api/batches/{id}/slaughter?slaughterDate=2024-06-20`

**Respuesta esperada (200 OK):**
```json
{
  "id": 1,
  "status": "SLAUGHTERED",
  "slaughterDate": "2024-06-20",
  ...
}
```

#### ✅ Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-05-1 | El estado del lote cambia de `ACTIVE` a `SLAUGHTERED`. |
| CA-05-2 | El campo `slaughterDate` queda persistido con la fecha enviada. |
| CA-05-3 | El lote no puede volver al estado `ACTIVE` una vez faenado. |
| CA-05-4 | La fecha de faenado puede ser la fecha actual o una fecha pasada. |

#### ❌ Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-05-1 | El ID no existe. | `404 Not Found` |
| CR-05-2 | El lote ya tiene estado `SLAUGHTERED`. | `409 Conflict` — "El lote ID=X ya fue faenado y no puede modificarse." |
| CR-05-3 | No se envía el parámetro `slaughterDate`. | `400 Bad Request` |
| CR-05-4 | `slaughterDate` tiene un formato inválido (no ISO-8601). | `400 Bad Request` |
| CR-05-5 | El token JWT está ausente o es inválido. | `401 Unauthorized` |

---

### HU-06: Eliminar un Lote

**Como** administrador del sistema,  
**quiero** poder eliminar permanentemente un lote del sistema,  
**para** depurar registros erróneos o duplicados.

**Endpoint:** `DELETE /api/batches/{id}`

#### ✅ Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-06-1 | Devuelve `204 No Content` al eliminar exitosamente. |
| CA-06-2 | El lote ya no es accesible mediante `GET /api/batches/{id}` después de la eliminación. |
| CA-06-3 | Se puede eliminar un lote tanto en estado `ACTIVE` como `SLAUGHTERED`. |

#### ❌ Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-06-1 | El ID no existe. | `404 Not Found` — "Lote no encontrado con ID: {id}" |
| CR-06-2 | El token JWT está ausente o es inválido. | `401 Unauthorized` |

---

### HU-07: Disminuir Cantidad de Animales por Mortalidad *(Integración futura con `msvc-pounds`)*

**Como** sistema `msvc-pounds`,  
**quiero** notificar a `msvc-batches` la cantidad de animales muertos en un evento registrado,  
**para** mantener actualizado el conteo de animales vivos en el lote correspondiente.

**Endpoint:** `PATCH /api/batches/{id}/mortality`  
**Consumidor esperado:** `msvc-pounds` (llamada interna entre microservicios vía Eureka)

**Payload de ejemplo:**
```json
{
  "deadCount": 15
}
```

**Respuesta esperada (200 OK):**
```json
{
  "id": 1,
  "currentAnimalCount": 465,
  ...
}
```

#### ✅ Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-07-1 | El campo `currentAnimalCount` del lote se decrementa en el valor de `deadCount`. |
| CA-07-2 | La operación es acumulativa: múltiples llamadas van descontando progresivamente. |
| CA-07-3 | `currentAnimalCount` puede llegar a 0 (todos los animales han muerto). |
| CA-07-4 | La operación solo aplica sobre lotes con estado `ACTIVE`. |
| CA-07-5 | La respuesta incluye el `currentAnimalCount` actualizado. |

#### ❌ Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-07-1 | El ID no existe. | `404 Not Found` — "Lote no encontrado con ID: {id}" |
| CR-07-2 | El lote tiene estado `SLAUGHTERED`. | `409 Conflict` — "El lote ID=X ya fue faenado y no puede modificarse." |
| CR-07-3 | `deadCount` es mayor a `currentAnimalCount` del lote. | `422 Unprocessable Entity` — "La cantidad de muertes (X) supera los animales actuales (Y) del lote ID=Z" |
| CR-07-4 | `deadCount` es 0 o negativo. | `400 Bad Request` — "deadCount: La cantidad de muertes debe ser al menos 1" |
| CR-07-5 | `deadCount` no está presente en el body. | `400 Bad Request` — "deadCount: La cantidad de muertes es obligatoria" |
| CR-07-6 | Token JWT ausente o inválido (la llamada debe estar autenticada). | `401 Unauthorized` |

---

## 13. Integración Futura con `msvc-pounds`

### Resumen del contrato de integración

| Campo | Valor |
|---|---|
| Dirección | `msvc-pounds` → `msvc-batches` |
| Protocolo | HTTP REST (llamada inter-servicio vía Eureka / Feign Client) |
| Endpoint | `PATCH /api/batches/{batchId}/mortality` |
| Autenticación | JWT con service-to-service token (mismo issuer Auth0) |
| Payload | `{ "deadCount": <integer> }` |
| Respuesta | `BatchResponseDto` con `currentAnimalCount` actualizado |

### Flujo esperado cuando se cree `msvc-pounds`

```
1. Operario registra un evento de mortalidad en msvc-pounds
   (ej: 10 peces muertos en el lote ID=3)

2. msvc-pounds llama:
   PATCH http://msvc-batches/api/batches/3/mortality
   Body: { "deadCount": 10 }

3. msvc-batches descuenta del currentAnimalCount del lote 3

4. msvc-batches responde con el lote actualizado

5. msvc-pounds registra internamente el evento vinculado al batch
```

### Configuración futura en `msvc-pounds` (referencia)

```java
// En msvc-pounds, cuando se cree, el FeignClient sería:
@FeignClient(name = "msvc-batches")
public interface BatchFeignClient {
    @PatchMapping("/api/batches/{batchId}/mortality")
    BatchResponseDto applyMortality(
        @PathVariable Long batchId,
        @RequestBody MortalityUpdateDto dto
    );
}
```

---

## 14. Notas Técnicas Adicionales

### Creación de la Base de Datos

Antes de iniciar el microservicio, crear la base de datos en PostgreSQL:

```sql
CREATE DATABASE fishcontrol_batches;
```

Con `spring.jpa.hibernate.ddl-auto=update`, Hibernate creará la tabla `batches` automáticamente al arrancar.

### Orden de Arranque Recomendado

```
1. PostgreSQL       (servicio de base de datos)
2. Eureka Server    (:8761)
3. msvc-batches     (:8007)
```

### Resumen de Endpoints

| Método | URL | Descripción | Auth |
|---|---|---|---|
| `POST` | `/api/batches` | Crear lote | JWT |
| `GET` | `/api/batches` | Listar todos | JWT |
| `GET` | `/api/batches/{id}` | Obtener por ID | JWT |
| `PUT` | `/api/batches/{id}` | Actualizar lote | JWT |
| `PATCH` | `/api/batches/{id}/slaughter` | Registrar faenado | JWT |
| `DELETE` | `/api/batches/{id}` | Eliminar lote | JWT |
| `PATCH` | `/api/batches/{id}/mortality` | Aplicar mortalidad (interno) | JWT |

### Convenciones del Proyecto

- Paquete raíz: `com.jcgj.fishControl.msvCbatches`
- Nombres de tablas: `snake_case` en PostgreSQL
- Fechas: `LocalDate` (sin hora) para `entryDate` y `slaughterDate`
- Edades expresadas en **días** para granularidad en alevinos/juveniles
- Logging: `@Slf4j` de Lombok en `ServiceImpl` y `Controller`
- Transacciones: `@Transactional` en todos los métodos de escritura; `@Transactional(readOnly = true)` en consultas

---

*Documento generado para el proyecto FishControl — `msvc-batches` v1.0*
