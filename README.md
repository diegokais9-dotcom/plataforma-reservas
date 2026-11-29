# Plataforma de Reservas y Servicios Hoteleros (Back-end)

API REST en Spring Boot para gestionar las habitaciones, los servicios y las reservas de un hotel, con autenticación JWT y control de acceso por roles. Es el back-end del proyecto; el front-end está en [plataforma-reservas-frontend](https://github.com/diegokais9-dotcom/plataforma-reservas-frontend).

Proyecto del curso **Desarrollo Web Integrado** (Universidad Tecnológica del Perú, sección 34380, Grupo 4, ciclo 2026-II).

## Sistema desplegado

| Componente | Dirección |
| ---------- | --------- |
| Aplicación web (Vercel) | https://plataforma-reservas-frontend.vercel.app |
| API REST (Railway) | https://plataforma-reservas-production-12eaa50b.up.railway.app/api |

La base de datos MySQL también está en Railway.

## Tecnologías

| Tecnología | Versión |
| ---------- | ------- |
| Java | 21 |
| Spring Boot | 4.1.0 |
| Spring Security + JWT (jjwt) | 7 / 0.11.5 |
| Spring Data JPA / Hibernate | 7.4.1 |
| MySQL | 8.0 |
| Maven | Maven Wrapper (`mvnw`) |
| Pruebas | JUnit y Mockito |

## Requisitos

- Java 21
- MySQL 8.0 en el puerto 3310, con la base `plataforma_reservas` creada

## Cómo ejecutarlo en local

```
.\mvnw spring-boot:run
```

La API queda en `http://localhost:8080/api`. Las tablas se crean solas al iniciar (`ddl-auto: update`). Para ejecutar las pruebas:

```
.\mvnw test
```

Resultado esperado: 12 pruebas, sin fallos (11 de la lógica de reservas y la prueba de arranque).

## Variables de entorno

`application.yml` lee estos valores del entorno y conserva valores por defecto para el trabajo local.

| Variable | Uso |
| -------- | --- |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión a MySQL |
| `JWT_SECRET` | Clave de firma de los tokens (HS512: mínimo 64 caracteres) |
| `CORS_ORIGINS` | Orígenes permitidos, separados por coma |

## Cuentas de prueba

| Rol | Correo | Contraseña |
| --- | ------ | ---------- |
| Administrador | `admin@hotel.com` | `Admin1234` |
| Cliente | `cliente@hotel.com` | `Cliente123` |

El administrador se crea al iniciar el back-end. El cliente se registra desde la pantalla de registro. Son credenciales de demostración.

## Endpoints

| Método | Ruta | Descripción | Acceso |
| ------ | ---- | ----------- | ------ |
| POST | `/api/auth/register` | Registrar un cliente | Público |
| POST | `/api/auth/login` | Iniciar sesión (devuelve el JWT) | Público |
| GET | `/api/auth/verificar` | Verificar el token | Autenticado |
| GET | `/api/habitaciones` | Listar habitaciones | Autenticado |
| GET | `/api/habitaciones/disponibles?capacidad=` | Habitaciones disponibles | Autenticado |
| GET | `/api/habitaciones/{id}` | Consultar una habitación | Autenticado |
| POST, PUT, DELETE | `/api/habitaciones`, `/api/habitaciones/{id}` | Registrar, actualizar, eliminar | ADMIN |
| GET | `/api/servicios`, `/api/servicios/buscar?nombre=`, `/api/servicios/{id}` | Consultar servicios | Autenticado |
| POST, PUT, DELETE | `/api/servicios`, `/api/servicios/{id}` | Registrar, actualizar, eliminar | ADMIN |
| POST | `/api/reservas` | Crear una reserva | Autenticado |
| GET | `/api/reservas/mis-reservas` | Mis reservas | Autenticado |
| GET | `/api/reservas` | Todas las reservas | ADMIN |
| GET | `/api/reservas/{id}` | Consultar una reserva propia | Dueño |
| PUT | `/api/reservas/{id}/cancelar` | Cancelar una reserva propia | Dueño |

Códigos de respuesta: 200, 201 (creado), 204 (eliminado), 400 (datos inválidos), 401 (sin token o credenciales inválidas), 403 (sin permisos), 404 (no existe) y 409 (conflicto: duplicado, fechas cruzadas o reserva ya cancelada).

## Reglas de las reservas

- La fecha de salida debe ser posterior a la de entrada.
- Una habitación en mantenimiento no se puede reservar.
- Dos reservas confirmadas de la misma habitación no pueden cruzarse. Una reserva que termina el día en que otra empieza no es un cruce.
- El total es el número de noches por el precio de la noche.

## Estructura

```
com.reservas.plataformareservas
├── config       SecurityConfig, DataInitializer, JwtAuthenticationEntryPoint
├── controller   Autenticacion, Habitacion, Servicio y Reserva
├── dto          Objetos de transferencia con validaciones
├── entity       Usuario, Rol, Habitacion, Servicio, Reserva
├── repository   Spring Data JPA y consultas JPQL
├── security     JwtService, JwtFilter, UserDetails
└── service      Lógica de negocio
```

## Integrantes

- Contreras Mamani, Diego Andrés
- Hervis Alarcón, Rodrigo Orlando
- Tenorio Rojas, Kevin Antony
- Blanco Vilca, Luis Abner

**Docente:** Chavez Bedoya, Wenceslao Hoberth
