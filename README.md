# logsservicio

Microservicio REST desarrollado con Spring Boot 3 para el registro de logs de sistemas. Permite guardar entradas de log mediante un endpoint HTTP POST, con validación de campos obligatorios y restricción de fechas futuras.

---

## Requisitos previos

- Java 21
- Maven 3.8+
- PostgreSQL 14+

---

## 1. Cómo correr el proyecto

### 1.1 Crear la base de datos en PostgreSQL

```sql
CREATE DATABASE prueba;
```

### 1.2 Configurar credenciales

Editar `src/main/resources/application.properties` con los datos de tu entorno:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/prueba
spring.datasource.username=postgres
spring.datasource.password=postgres
```

### 1.3 Compilar y ejecutar

```bash
./mvnw spring-boot:run
```

O bien compilar primero y ejecutar el JAR:

```bash
./mvnw clean package
java -jar target/logsservicio-0.0.1-SNAPSHOT.jar
```

La aplicación levanta en `http://localhost:8080`.

> La tabla `log_entries` se crea automáticamente al iniciar gracias a `spring.jpa.hibernate.ddl-auto=update`.

---

## 2. Endpoints

### `POST /api/logs` — Guardar un log

**Request body:**

```json
{
  "sourceSystem": "inventory-service",
  "message": "Stock updated for product SKU-001",
  "level": "INFO",
  "timestamp": "2026-05-22T10:00:00.000+00:00"
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `sourceSystem` | String | ✅ | Sistema de origen del log |
| `message` | String | ✅ | Descripción del evento |
| `level` | String | ✅ | Nivel del log (INFO, WARN, ERROR, DEBUG) |
| `timestamp` | OffsetDateTime | ✅ | Fecha/hora del evento. No puede ser futura |

---

### Ejemplos de respuesta

#### ✅ Correcto — `201 Created`

```json
{
  "id": 1,
  "sourceSystem": "inventory-service",
  "message": "Stock updated for product SKU-001",
  "level": "INFO",
  "timestamp": "2026-05-22T10:00:00+00:00"
}
```

#### ❌ Campos vacíos — `400 Bad Request`

```json
// Request con sourceSystem y message vacíos
{
  "sourceSystem": "",
  "message": "",
  "level": "ERROR",
  "timestamp": "2026-05-22T09:00:00.000+00:00"
}

// Response
{
  "timestamp": "2026-05-22T19:30:00.000+00:00",
  "status": 400,
  "error": "Bad Request",
  "path": "/api/logs"
}
```

#### ❌ Fecha futura — `400 Bad Request`

```json
// Request con timestamp en el futuro
{
  "sourceSystem": "payment-service",
  "message": "Transaction processed",
  "level": "DEBUG",
  "timestamp": "2027-12-31T23:59:00.000+00:00"
}

// Response
{
  "error": "timestamp must not be a future date"
}
```

---

## 3. Decisiones técnicas

### Estructura del proyecto

Se utilizó una arquitectura en capas estándar para Spring Boot:

```
entity/      → LogEntry (entidad JPA mapeada a la tabla log_entries)
repository/  → LogEntryRepository (extiende JpaRepository)
service/     → LogEntryService (lógica de negocio y validación)
controller/  → LogEntryController (exposición del endpoint REST)
```

### Validación de fechas futuras — doble capa

La restricción de no permitir fechas futuras se implementó en dos niveles:

1. **`@PastOrPresent`** en el campo `timestamp` de la entidad → activado por `@Valid` en el controller (Bean Validation / Jakarta)
2. **Chequeo explícito en `LogEntryService`** con `OffsetDateTime.now()` → como segunda línea de defensa a nivel de negocio

### Tipo de dato para `timestamp`

Se eligió `OffsetDateTime` en lugar de `LocalDateTime` para soportar timestamps con zona horaria en el formato ISO 8601 (`+00:00`, `+05:30`, etc.), que es el estándar más común en APIs REST.

### `ddl-auto=update`

Se configuró Hibernate para crear/actualizar el esquema automáticamente, evitando la necesidad de scripts SQL manuales durante el desarrollo.

---

## 4. Problemas encontrados

### Error 400 con timestamps en formato ISO 8601 completo

**Síntoma:** Al realizar un POST con un timestamp válido en formato `"2025-05-22T10:00:00.000+00:00"`, la API devolvía `400 Bad Request` con el cuerpo genérico de Spring:

```json
{
  "timestamp": "2026-05-22T19:23:20.920+00:00",
  "status": 400,
  "error": "Bad Request",
  "path": "/api/logs"
}
```

**Causa:** El campo `timestamp` estaba declarado como `LocalDateTime`, que **no acepta offset de zona horaria**. Jackson fallaba al deserializar `+00:00` antes de llegar a la lógica de validación, produciendo un error genérico sin mensaje descriptivo.

**Solución:** Cambiar el tipo del campo a `OffsetDateTime` tanto en la entidad (`LogEntry`) como en el servicio (`LogEntryService`), que sí soporta timestamps con zona horaria.

| Tipo | `"2026-05-22T10:00:00.000+00:00"` |
|---|---|
| `LocalDateTime` | ❌ Falla en deserialización |
| `OffsetDateTime` | ✅ Funciona correctamente |

### Error generado por IA — tipo de dato incorrecto en timestamp

El código inicial generado con asistencia de IA utilizó `LocalDateTime` para el campo `timestamp`. Si bien es el tipo más habitual en ejemplos de tutoriales, no es adecuado cuando los clientes envían timestamps con zona horaria (formato estándar de APIs REST). El error solo fue detectable al probar con una petición real, ya que el código compilaba sin problemas.

**Lección:** Los tipos de fecha en Java (`LocalDateTime`, `OffsetDateTime`, `ZonedDateTime`, `Instant`) tienen comportamientos distintos frente a la serialización/deserialización JSON. Cuando la API es consumida desde clientes externos, `OffsetDateTime` es la opción más robusta.
