# ERP Yonker Acosta

Sistema Integral de Gestión de Inventario, Ventas y Facturación para **Yonker Acosta**, microempresa de autopartes usadas en Juticalpa, Olancho, Honduras.

Proyecto académico de **Ingeniería de Software I** — Universidad José Cecilio del Valle, III Periodo 2026. Cátedra: Ing. Marco Valle.

---

## Tabla de contenido

- [Descripción](#descripción)
- [Integrantes](#integrantes)
- [Tecnologías](#tecnologías)
- [Módulos del sistema](#módulos-del-sistema)
- [Roles de usuario](#roles-de-usuario)
- [Requisitos previos](#requisitos-previos)
- [Instalación y ejecución](#instalación-y-ejecución)
- [Configuración de la base de datos](#configuración-de-la-base-de-datos)
- [Herramientas de apoyo](#herramientas-de-apoyo)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Documentación](#documentación)
- [Tags del repositorio](#tags-del-repositorio)

---

## Descripción

El ERP Yonker Acosta es un sistema web desarrollado sobre **OpenXava 8** y **PostgreSQL** que digitaliza la gestión operativa, comercial y administrativa de Yonker Acosta: inventario de autopartes, control de lotes importados, catálogo de precios, punto de venta con facturación fiscal SAR, clientes, garantías, reclamos, analítica financiera y bitácora de auditoría.

El sistema implementa:

- Registro de autopartes con SKU único, ubicación física y compatibilidad por rango de años.
- Control de vehículos/lotes importados con cálculo de costo prorrateado.
- Catálogo de precios base por categoría y condición.
- Punto de venta con cotizaciones, facturación conforme al SAR (ISV 15 %), múltiples métodos de pago (efectivo, tarjeta, transferencia) y anulación con motivo obligatorio.
- Validación automática de garantías por tipo de pieza (24 h eléctricos, 30 días motores/transmisiones, extendida a talleres).
- Dashboard financiero, reportes de rotación, stock estancado, alta rotación y rentabilidad por lote.
- Bitácora de auditoría inmutable de acciones sensibles.
- Control de acceso granular por rol.

---

## Integrantes

| Cuenta | Nombre | Rol Scrum |
| :--- | :--- | :--- |
| 2017110339 | Denzel Josué Sierra González | Coordinador General / Scrum Master & Desarrollador |
| 2020110466 | Steven Ronaldo Mejía Durón | Product Owner & Desarrollador |
| 2024110515 | Herlan Alexander Bejarano Matute | Desarrollador / Ingeniero de Software |
| 2023130080 | Gary Daniel Montoya Guzmán | Desarrollador / Ingeniero de Software |

---

## Tecnologías

- **Backend:** OpenXava 8 (Java 17+, Jakarta EE 11)
- **Base de datos:** PostgreSQL 14 (producción) / HSQLDB (desarrollo y pruebas)
- **Frontend:** HTML5, CSS3, JavaScript, Bootstrap, Chart.js
- **Control de versiones:** Git + GitHub
- **Autenticación:** BCrypt
- **Reportes:** JxlsWorkbook (exportación a Excel)
- **Herramientas de desarrollo:** IntelliJ IDEA, Maven, DBManager de OpenXava

---

## Módulos del sistema

- **Seguridad y Gestión de Usuarios:** usuarios con contraseña cifrada (BCrypt), roles con permisos granulares, bitácora de auditoría.
- **Inventario y Trazabilidad de Autopartes:** autopartes con SKU, ubicación, compatibilidad por rango de años, estado, precio base.
- **Control de Vehículos e Importaciones:** lotes con VIN, subasta de origen, costo total y cálculo de costo prorrateado.
- **Catálogo de Precios y Políticas de Descuentos:** precios base por categoría y condición, autorización de descuentos con tope del 20 %.
- **Punto de Venta y Facturación:** cotizaciones, facturas con CAI y rango SAR, pagos (efectivo, tarjeta, transferencia), anulación con motivo.
- **Clientes, Garantías y Reclamos:** clientes particulares y talleres, historial de compras, validación automática de garantías.
- **Analítica y Reportes Financieros:** dashboard de balance, rotación, stock estancado, alta rotación y rentabilidad por lote.

---

## Roles de usuario

- **Administrador (ADMIN):** gestiona seguridad, configuración fiscal SAR, precios base, autorización de descuentos, analítica financiera y bitácora.
- **Encargado de Inventario (INVENTARIO):** registra lotes/vehículos, categorías, ubicaciones, autopartes y calcula costos prorrateados.
- **Vendedor (VENDEDOR):** consulta autopartes, registra clientes, cotiza, factura y gestiona reclamos de garantía.

---

## Requisitos previos

- **Java:** JDK 17 o superior (se recomienda 21).
- **Maven:** 3.6.3 o superior.
- **Git:** 2.x.
- **PostgreSQL:** 14 o superior (para producción) o HSQLDB (para desarrollo, incluida en OpenXava).
- **Sistema operativo:** Ubuntu Server 22.04 LTS (producción) o Windows 11 / Linux (desarrollo).

---

## Instalación y ejecución

### 1. Clonar el repositorio

```bash
git clone https://github.com/denzel-sierra/ProyectoGrupo1.git
cd ProyectoGrupo1
```

### 2. Configurar la base de datos

Por defecto, el proyecto usa **HSQLDB** (base embebida de OpenXava) para desarrollo. Para usar **PostgreSQL** en producción, seguir estos pasos:

1. Crear el usuario, la base y el esquema en PostgreSQL:

```bash
sudo -u postgres psql -c "CREATE USER erp_yonker WITH PASSWORD 'tu_contraseña';"
sudo -u postgres psql -c "CREATE DATABASE erp_yonker OWNER erp_yonker;"
sudo -u postgres psql -d erp_yonker -c "CREATE SCHEMA erp_yonker AUTHORIZATION erp_yonker;"
```

2. En `pom.xml`, verificar que la dependencia de PostgreSQL esté activa:

```xml
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <version>42.7.11</version>
</dependency>
```

3. En `ProyectoGrupo1Application.java`, comentar la línea:

```java
// DBServer.start("ProyectoGrupo1-db");
```

4. En `src/main/resources/application.properties`, configurar PostgreSQL:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/erp_yonker
spring.datasource.username=erp_yonker
spring.datasource.password=tu_contraseña
spring.datasource.driver-class-name=org.postgresql.Driver
server.port=8081
server.servlet.context-path=/ProyectoGrupo1
```

### 3. Compilar y ejecutar

```bash
mvn clean package -DskipTests
java -jar target/ProyectoGrupo1.war
```

O bien, desde IntelliJ IDEA, ejecutar la clase `ProyectoGrupo1Application`.

### 4. Acceder al sistema

Abrir en el navegador:

```
http://localhost:8081/ProyectoGrupo1
```

Credenciales iniciales: `admin` / `admin` (usuario de configuración de OpenXava). Para producción, crear los usuarios reales desde el módulo Usuario con su rol correspondiente.

---

## Configuración de la base de datos

### Desarrollo (HSQLDB)

No requiere configuración adicional. La base se crea automáticamente al arrancar el sistema con `DBServer.start("ProyectoGrupo1-db")`. Se puede gestionar con la clase `herramientas.DBManager`.

### Producción (PostgreSQL)

Seguir los pasos de la sección "Configuración de la base de datos" anterior. El sistema crea el esquema automáticamente mediante Hibernate (`jakarta.persistence.schema-generation.database.action=update` en `persistence.xml`).

---

## Herramientas de apoyo

El paquete `ujcv.edu.hn.ProyectoGrupo1.herramientas` incluye:

- **`DBManager`:** gestor de base de datos de desarrollo (HSQLDB).
- **`CargaInventarioInicial`:** carga el inventario inicial del negocio desde `src/main/resources/datos/inventario_inicial.csv` (498 filas, 1008 autopartes). Ejecutar con el sistema en marcha. Para deshacer la carga, ejecutar con el argumento `borrar`.
- **`ActualizarMetodosPago`:** elimina la restricción CHECK que en bases antiguas solo permitía Efectivo y Tarjeta, para habilitar Transferencia. Puede ejecutarse varias veces sin riesgo.

---

## Estructura del proyecto

```
ProyectoGrupo1/
├── pom.xml
├── README.md
├── AGENTS.md
├── GRUPO 1 - DOCUMENTO DE ANÁLISIS Y DISEÑO DEL SISTEMA.pdf
└── src/
    ├── main/
    │   ├── java/ujcv/edu/hn/ProyectoGrupo1/
    │   │   ├── acciones/          # Acciones de OpenXava (botones personalizados)
    │   │   ├── cuadrosmando/      # Dashboards y reportes (CuadroMando, RentabilidadLote)
    │   │   ├── herramientas/      # Herramientas de apoyo (DBManager, CargaInventarioInicial, ...)
    │   │   ├── impl/              # Implementaciones de login y permisos
    │   │   ├── modelo/            # Entidades JPA
    │   │   ├── servicios/         # Servicios de apoyo (Bitácora, Autorización de descuentos)
    │   │   ├── validadores/       # Validadores personalizados
    │   │   └── ProyectoGrupo1Application.java
    │   ├── resources/
    │   │   ├── application.properties
    │   │   ├── datos/inventario_inicial.csv
    │   │   ├── i18n/              # Etiquetas y mensajes en español
    │   │   ├── META-INF/persistence.xml
    │   │   └── xava/              # Controladores, aplicación y configuración de OpenXava
    │   └── webapp/                # Recursos web (JSP, CSS)
    └── test/resources/            # Configuración de pruebas JUnit
```

---

## Documentación

- **Documento Técnico Final** — control de cambios, resumen ejecutivo, grado de cumplimiento de objetivos, documentación de los 8 sprints, pruebas, despliegue y conclusiones.
- **Manual de Usuario por Rol** — guía de operación para los roles Administrador, Encargado de Inventario y Vendedor, con capturas.
- **Manual Técnico de Instalación y Despliegue** — guía de instalación, configuración, operación, respaldos y gestión de incidencias.
- **Documento de Análisis y Diseño** — versión evaluada y aprobada en octubre de 2026 (PDF incluido en la raíz del repositorio).

---

## Tags del repositorio

El repositorio incluye los siguientes tags para marcar el cierre de cada sprint:

- `sprint-5` — HU-07 (lotes) y HU-13 (garantías/reclamos)
- `sprint-6` — HU-15 (dashboard) y HU-16 (rotación/stock)
- `sprint-7` — HU-17 (rentabilidad) y HU-20 (bitácora)
- `sprint-8` — Integración final, migración a PostgreSQL, ISV 15 %, Transferencia, carga de inventario inicial

Los tags anteriores (`sprint-1` a `sprint-4`) se pueden consultar en el historial de commits del repositorio.