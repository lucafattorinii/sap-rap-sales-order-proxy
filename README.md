# SAP RAP Proxy - Sales Order Management API

[![Java](https://img.shields.io/badge/Java-17+-green.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Docker](https://img.shields.io/badge/Docker-Ready-blue.svg)](https://www.docker.com/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

## English | [Español](#español)

---

## Overview

This project demonstrates a **RESTful ABAP Programming (RAP) equivalent** implemented in Java Spring Boot. It serves as a proof-of-concept that showcases understanding of SAP S/4HANA Cloud, Clean Core principles, and RAP architecture patterns while using a modern Java stack.

### Why This Project Matters for SAP ABAP Cloud/RAP Positions

As a Java developer transitioning to SAP ABAP Cloud/RAP, this project demonstrates:

1. **SAP RAP Architecture Understanding**: The code structure directly maps to SAP RAP concepts:
   - **CDS Views** (Core Data Services) -> `SalesOrderView` projections
   - **Behavior Definitions** (BDEF) -> `SalesOrderService` interface with validations, determinations, actions
   - **Behavior Pool** -> `SalesOrderServiceImpl` implementation
   - **Service Binding** -> `SalesOrderController` REST API layer

2. **Clean Core Compliance**: Follows SAP's Clean Core principles by:
   - Decoupling business logic from persistence
   - Using projections instead of direct entity exposure
   - Implementing proper validation layers
   - Maintaining separation of concerns

3. **Business Process Understanding**: Implements a complete Sales Order management workflow with:
   - Credit limit validation
   - Approval processes
   - Status management
   - Business rule enforcement

## Architecture

```
com.luca.sales.api           # Service Binding (REST API Layer)
com.luca.sales.business      # Behavior Pool (Business Logic Layer)
com.luca.sales.model.entity  # Database Tables (Persistence Layer)
com.luca.sales.model.projection # CDS Views (Data Projection Layer)
```

### SAP RAP Mapping

| Concepto SAP RAP | Implementación en este Repo | Propósito |
|------------------|---------------------------|----------|
| **CDS View** | Proyecciones DTO con MapStruct | Vistas de datos con campos calculados |
| **Behavior Definition** | Interfaces de Servicio con validaciones custom | Definición de comportamiento de negocio |
| **Behavior Pool** | `SalesOrderServiceImpl` | Lógica de negocio desacoplada |
| **Service Binding** | Spring Boot Controllers (REST/OData) | API REST compatible OData |
| **Clean Core** | Desacoplamiento via Inyección de Dependencias | Principio Clean Core de SAP |

| SAP RAP Concept | Java Implementation | Purpose |
|----------------|-------------------|---------|
| **CDS View** | `SalesOrderView` | Data projection with calculated fields |
| **BDEF** | `SalesOrderService` | Behavior definition interface |
| **Behavior Pool** | `SalesOrderServiceImpl` | Business logic implementation |
| **Service Binding** | `SalesOrderController` | OData-compatible REST API |
| **Validations** | `validateCreditLimit()`, `validateOrderData()` | Business rule validation |
| **Determinations** | `calculateTaxAmount()`, `determineApprovalRequired()` | Automatic value calculations |
| **Actions** | `approveOrder()`, `rejectOrder()`, `submitOrder()` | State-changing operations |

## Key Features Demonstrated

### Validations (SAP RAP Validation Behavior)
- **Credit Limit Validation**: Prevents orders exceeding customer credit limits
- **Business Data Validation**: Ensures data integrity before saving
- **Status Transition Validation**: Controls valid state changes

### Determinations (SAP RAP Determination Behavior)
- **Tax Calculation**: Automatic tax amount calculation based on tax codes
- **Approval Requirement**: Determines if approval is needed based on amount
- **Order Number Generation**: Automatic business document numbering

### Actions (SAP RAP Action Behavior)
- **Approve Order**: Changes status to approved with audit trail
- **Reject Order**: Rejects orders with reason tracking
- **Submit Order**: Initiates approval workflow
- **Complete Order**: Finalizes approved orders

### Clean Core Principles
- **No Direct Database Access**: Business logic uses repository layer
- **Projection-Based API**: External consumers see views, not entities
- **Decoupled Components**: Each layer has single responsibility
- **Extensible Design**: Easy to add new business rules without core changes

## Quick Start

### Prerequisites
- Java 17+
- Docker & Docker Compose
- Maven 3.8+

### Run with Docker

```bash
# Clone and run
git clone <repository-url>
cd sap-rap-proxy-sales-order
docker-compose up -d
```

The API will be available at `http://localhost:8080`

### Run Locally

```bash
# Install dependencies and run
mvn clean install
mvn spring-boot:run
```

## API Documentation

### Base URL: `http://localhost:8080/api/v1/sales-orders`

### Core Operations

| Method | Endpoint | Description | SAP RAP Equivalent |
|--------|----------|-------------|-------------------|
| POST | `/` | Create sales order | CREATE |
| GET | `/{id}` | Get sales order | READ |
| PUT | `/{id}` | Update sales order | UPDATE |
| DELETE | `/{id}` | Delete sales order | DELETE |

### Validation & Actions

| Method | Endpoint | Description | SAP RAP Type |
|--------|----------|-------------|-------------|
| POST | `/{id}/validate-credit` | Validate credit limit | Validation |
| POST | `/{id}/approve` | Approve order | Action |
| POST | `/{id}/reject` | Reject order | Action |
| POST | `/{id}/submit` | Submit for approval | Action |
| POST | `/{id}/complete` | Complete order | Action |

### Business Operations

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/credit-check` | Check credit availability |
| GET | `/credit-summary/{customerId}` | Get customer credit summary |

## Example Usage

### Create Sales Order

```bash
curl -X POST http://localhost:8080/api/v1/sales-orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST001",
    "customerName": "Acme Corporation",
    "totalAmount": 15000.00,
    "currency": "USD",
    "creditLimit": 50000.00,
    "notes": "Urgent order"
  }'
```

### Approve Order

```bash
curl -X POST http://localhost:8080/api/v1/sales-orders/{id}/approve \
  -H "Content-Type: application/json" \
  -d '{"approvedBy": "john.doe"}'
```

### Check Credit

```bash
curl "http://localhost:8080/api/v1/sales-orders/credit-check?customerId=CUST001&amount=25000.00"
```

## Technical Stack

- **Java 17+** - Modern Java features
- **Spring Boot 3.x** - Enterprise application framework
- **Spring Data JPA** - Database abstraction
- **MySQL/PostgreSQL** - Persistent storage
- **Lombok** - Clean code generation
- **MapStruct** - Professional mapping
- **Docker** - Containerization

## Testing

```bash
# Run unit tests
mvn test

# Run integration tests
mvn verify

# Generate test coverage report
mvn jacoco:report
```

## Contributing

This project follows SAP Clean Core principles. When contributing:
1. Maintain the RAP-equivalent architecture
2. Add proper validations for new business rules
3. Use projections for external data exposure
4. Include comprehensive unit tests

## License

MIT License - see [LICENSE](LICENSE) file for details.

---

# Español

---

## Resumen

Este proyecto demuestra un **equivalente de RESTful ABAP Programming (RAP)** implementado en Java Spring Boot. Sirve como prueba de concepto que muestra comprensión de SAP S/4HANA Cloud, principios Clean Core y patrones de arquitectura RAP utilizando un stack moderno de Java.

### Por Qué Este Proyecto es Importante para Posiciones SAP ABAP Cloud/RAP

Como desarrollador Java en transición a SAP ABAP Cloud/RAP, este proyecto demuestra:

1. **Comprensión de Arquitectura SAP RAP**: La estructura del código mapea directamente conceptos SAP RAP:
   - **Vistas CDS** (Core Data Services) -> Proyecciones `SalesOrderView`
   - **Definiciones de Comportamiento** (BDEF) -> Interfaz `SalesOrderService` con validaciones, determinaciones, acciones
   - **Behavior Pool** -> Implementación `SalesOrderServiceImpl`
   - **Service Binding** -> Capa API REST `SalesOrderController`

2. **Cumplimiento Clean Core**: Sigue principios Clean Core de SAP mediante:
   - Desacoplar lógica de negocio de persistencia
   - Usar proyecciones en lugar de exposición directa de entidades
   - Implementar capas de validación apropiadas
   - Mantener separación de responsabilidades

3. **Comprensión de Procesos de Negocio**: Implementa un flujo completo de gestión de órdenes de venta con:
   - Validación de límite de crédito
   - Procesos de aprobación
   - Gestión de estados
   - Cumplimiento de reglas de negocio

## Arquitectura

```
com.luca.sales.api           # Service Binding (Capa API REST)
com.luca.sales.business      # Behavior Pool (Capa Lógica de Negocio)
com.luca.sales.model.entity  # Tablas de Base de Datos (Capa Persistencia)
com.luca.sales.model.projection # Vistas CDS (Capa Proyección de Datos)
```

### Mapeo SAP RAP

| Concepto SAP RAP | Implementación Java | Propósito |
|----------------|-------------------|---------|
| **Vista CDS** | `SalesOrderView` | Proyección de datos con campos calculados |
| **BDEF** | `SalesOrderService` | Interfaz definición de comportamiento |
| **Behavior Pool** | `SalesOrderServiceImpl` | Implementación lógica de negocio |
| **Service Binding** | `SalesOrderController` | API REST compatible OData |
| **Validaciones** | `validateCreditLimit()`, `validateOrderData()` | Validación reglas de negocio |
| **Determinaciones** | `calculateTaxAmount()`, `determineApprovalRequired()` | Cálculos automáticos de valores |
| **Acciones** | `approveOrder()`, `rejectOrder()`, `submitOrder()` | Operaciones que cambian estado |

## Características Clave Demostradas

### Validaciones (Comportamiento Validación SAP RAP)
- **Validación Límite Crédito**: Previene órdenes que exceden límites de crédito
- **Validación Datos Negocio**: Asegura integridad de datos antes de guardar
- **Validación Transición Estado**: Controla cambios de estado válidos

### Determinaciones (Comportamiento Determinación SAP RAP)
- **Cálculo Impuestos**: Cálculo automático de impuestos basado en códigos
- **Requerimiento Aprobación**: Determina si se necesita aprobación basada en monto
- **Generación Número Orden**: Numeración automática de documentos de negocio

### Acciones (Comportamiento Acción SAP RAP)
- **Aprobar Orden**: Cambia estado a aprobado con auditoría
- **Rechazar Orden**: Rechaza órdenes con seguimiento de motivo
- **Enviar Orden**: Inicia flujo de aprobación
- **Completar Orden**: Finaliza órdenes aprobadas

### Principios Clean Core
- **Sin Acceso Directo BD**: Lógica de negocio usa capa repositorio
- **API Basada en Proyecciones**: Consumidores externos ven vistas, no entidades
- **Componentes Desacoplados**: Cada capa tiene responsabilidad única
- **Diseño Extensible**: Fácil agregar nuevas reglas de negocio sin cambios core

## Inicio Rápido

### Prerrequisitos
- Java 17+
- Docker & Docker Compose
- Maven 3.8+

### Ejecutar con Docker

```bash
# Clonar y ejecutar
git clone <repository-url>
cd sap-rap-proxy-sales-order
docker-compose up -d
```

La API estará disponible en `http://localhost:8080`

### Ejecutar Localmente

```bash
# Instalar dependencias y ejecutar
mvn clean install
mvn spring-boot:run
```

## Documentación API

### URL Base: `http://localhost:8080/api/v1/sales-orders`

### Operaciones Core

| Método | Endpoint | Descripción | Equivalente SAP RAP |
|--------|----------|-------------|-------------------|
| POST | `/` | Crear orden de venta | CREATE |
| GET | `/{id}` | Obtener orden de venta | READ |
| PUT | `/{id}` | Actualizar orden de venta | UPDATE |
| DELETE | `/{id}` | Eliminar orden de venta | DELETE |

### Validaciones y Acciones

| Método | Endpoint | Descripción | Tipo SAP RAP |
|--------|----------|-------------|-------------|
| POST | `/{id}/validate-credit` | Validar límite crédito | Validación |
| POST | `/{id}/approve` | Aprobar orden | Acción |
| POST | `/{id}/reject` | Rechazar orden | Acción |
| POST | `/{id}/submit` | Enviar para aprobación | Acción |
| POST | `/{id}/complete` | Completar orden | Acción |

### Operaciones de Negocio

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/credit-check` | Verificar disponibilidad de crédito |
| GET | `/credit-summary/{customerId}` | Obtener resumen crédito cliente |

## Ejemplo de Uso

### Crear Orden de Venta

```bash
curl -X POST http://localhost:8080/api/v1/sales-orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST001",
    "customerName": "Acme Corporation",
    "totalAmount": 15000.00,
    "currency": "USD",
    "creditLimit": 50000.00,
    "notes": "Orden urgente"
  }'
```

### Aprobar Orden

```bash
curl -X POST http://localhost:8080/api/v1/sales-orders/{id}/approve \
  -H "Content-Type: application/json" \
  -d '{"approvedBy": "juan.perez"}'
```

### Verificar Crédito

```bash
curl "http://localhost:8080/api/v1/sales-orders/credit-check?customerId=CUST001&amount=25000.00"
```

## Stack Técnico

- **Java 17+** - Características modernas Java
- **Spring Boot 3.x** - Framework aplicaciones enterprise
- **Spring Data JPA** - Abstracción base de datos
- **MySQL/PostgreSQL** - Almacenamiento persistente
- **Lombok** - Generación código limpio
- **MapStruct** - Mapeo profesional
- **Docker** - Contenerización

## Pruebas

```bash
# Ejecutar pruebas unitarias
mvn test

# Ejecutar pruebas de integración
mvn verify

# Generar reporte cobertura pruebas
mvn jacoco:report
```

## Contribuir

Este proyecto sigue principios Clean Core de SAP. Al contribuir:
1. Mantener la arquitectura equivalente RAP
2. Agregar validaciones apropiadas para nuevas reglas de negocio
3. Usar proyecciones para exposición externa de datos
4. Incluir pruebas unitarias comprehensivas

## Licencia

MIT License - ver archivo [LICENSE](LICENSE) para detalles.
