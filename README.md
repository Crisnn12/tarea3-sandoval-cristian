# Tarea 3 - Ingeniería de Software (UFRO)

Sistema de validación de solicitudes de préstamo de libros para la Biblioteca Central de la Universidad de La Frontera.

- **Estudiante:** Cristian Sandoval
- **Usuario de GitHub:** Crisnn12

## Ejemplo de uso (`curl`)

Levantar la aplicación:

```bash
./mvnw spring-boot:run
```

En Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

Ejemplo de llamada al endpoint `POST /api/prestamos/validar`:

```bash
curl -X POST http://localhost:8080/api/prestamos/validar \
  -H "Content-Type: application/json" \
  -d '{"cadena": "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17"}'
```

En PowerShell (usando `curl.exe`):

```powershell
curl.exe -X POST http://localhost:8080/api/prestamos/validar -H "Content-Type: application/json" -d '{\"cadena\": \"INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17\"}'
```

## Informe SonarQube

> Pendiente: completar después de ejecutar el análisis inicial y final de SonarQube (Desafío 2).

### Tabla 1: Métricas antes y después de las mejoras

| Métrica | Antes | Después |
| --- | --- | --- |
| Bugs | | |
| Vulnerabilidades | | |
| Cobertura | | |
| Code Smells | | |

### Tabla 2: Registro de mejoras (`feature/SonarQube`)

| Commit | Problema reportado por SonarQube | Cambio realizado |
| --- | --- | --- |
| | | |
