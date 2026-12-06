# Induztek — Documentación técnica

## Arquitectura

La aplicación Android, desarrollada en Kotlin y Jetpack Compose, consume una API REST mediante Retrofit. Las solicitudes ingresan por Spring Cloud Gateway, que utiliza Eureka y LoadBalancer para dirigirlas al microservicio correspondiente.

Cada microservicio de negocio utiliza su propia base de datos MySQL y expone sus endpoints mediante Spring Web MVC. La comunicación entre `tareas-service` y `protocolos-service`, y entre `usuarios-service` y `roles-service`, se realiza con WebClient.

| Componente | Puerto | Base de datos |
|---|---:|---|
| Eureka Server | 8761 | No aplica |
| API Gateway | 8080 | No aplica |
| roles-service | 8081 | induztek_roles |
| usuarios-service | 8082 | induztek_usuarios |
| equipos-service | 8083 | induztek_equipos |
| solicitudes-service | 8084 | induztek_solicitudes |
| protocolos-service | 8085 | induztek_protocolos |
| tareas-service | 8086 | induztek_tareas |

## Requisitos

- JDK 17.
- MySQL 8.
- Android Studio con el SDK Android configurado.
- Conexión a Internet para descargar dependencias la primera vez.

## Ejecución local

1. Iniciar MySQL en el puerto `3306`.
2. Ejecutar `eureka-server/eureka-server`.
3. Ejecutar `gateway-service/gateway-service`.
4. Ejecutar los seis microservicios de negocio.
5. Confirmar el registro en `http://localhost:8761`.
6. Ejecutar la aplicación Android desde `Front/Induztek`.

Cada módulo incluye Maven Wrapper. Desde la carpeta del módulo se ejecuta:

```powershell
.\mvnw.cmd spring-boot:run
```

La configuración de Docker es opcional. Desde `Back` se puede levantar la arquitectura completa con:

```powershell
docker compose up --build
```

## Rutas del Gateway

| Prefijo | Microservicio |
|---|---|
| `/api/roles/**` | roles-service |
| `/api/usuarios/**` | usuarios-service |
| `/api/equipos/**` | equipos-service |
| `/api/instalaciones/**` | equipos-service |
| `/api/instrumentos/**` | equipos-service |
| `/api/tipos-equipo` | equipos-service |
| `/api/solicitudes/**` | solicitudes-service |
| `/api/protocolos/**` | protocolos-service |
| `/api/tipos-prueba/**` | protocolos-service |
| `/api/tipos-equipo/**` | protocolos-service |
| `/api/visitas/**` | tareas-service |

La URL base de los microservicios para la aplicación móvil es la del Gateway, por ejemplo `http://192.168.1.97:8080/` en una red local.

## Configuración de la aplicación Android

La URL del backend se configura en `Front/Induztek/local.properties`:

```properties
API_URL=http://192.168.1.97:8080/
```

También se puede indicar al ejecutar Gradle:

```powershell
.\gradlew.bat -PAPI_URL=http://192.168.1.97:8080/ assembleRelease bundleRelease
```

La URL debe terminar en `/`. Para defender en otro computador o red, actualizar `API_URL` antes de compilar.

## Swagger

Cada microservicio de negocio incorpora Springdoc OpenAPI. Con el servicio en ejecución, su documentación está disponible en:

```text
http://localhost:<puerto>/swagger-ui.html
```

El contrato OpenAPI está disponible en:

```text
http://localhost:<puerto>/v3/api-docs
```

## Pruebas unitarias y cobertura

Los microservicios utilizan JUnit 5, Mockito y JaCoCo. Cada módulo de negocio exige al menos 80% de cobertura de líneas durante la fase `verify`.

Desde la carpeta de cada microservicio:

```powershell
.\mvnw.cmd clean verify
```

El resultado se encuentra en:

```text
target/site/jacoco/index.html
```

La aplicación Android utiliza JUnit 4. Sus pruebas de lógica están en `app/src/test`:

```powershell
.\gradlew.bat testDebugUnitTest
```

El informe se encuentra en:

```text
app/build/reports/tests/testDebugUnitTest/index.html
```

## Firma y distribución

La configuración de firma está en `app/build.gradle.kts`. El almacén es `app/induztek-release.jks` y el alias es `induztek`.

Las contraseñas se leen desde `local.properties` o desde propiedades de Gradle y no quedan escritas en el archivo de compilación:

```properties
INDUZTEK_STORE_PASSWORD=<contraseña del almacén>
INDUZTEK_KEY_PASSWORD=<contraseña de la clave>
```

Para generar y firmar los archivos de distribución:

```powershell
.\gradlew.bat assembleRelease bundleRelease
```

Los archivos resultantes son:

```text
app/build/outputs/apk/release/app-release.apk
app/build/outputs/bundle/release/app-release.aab
app/induztek-release.jks
```

## Referencias

- Android Developers: [Firmar aplicaciones](https://developer.android.com/studio/publish/app-signing)
- Spring Cloud Gateway: [Documentación oficial](https://spring.io/projects/spring-cloud-gateway)
- Springdoc OpenAPI: [Documentación oficial](https://springdoc.org/)
- JaCoCo: [Documentación oficial](https://www.jacoco.org/jacoco/trunk/doc/)
- Retrofit: [Documentación oficial](https://square.github.io/retrofit/)
