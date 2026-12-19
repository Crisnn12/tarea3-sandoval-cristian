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

### Tabla 1: Métricas antes y después de las mejoras

| Métrica | Antes | Después |
| --- | --- | --- |
| Bugs | 2 | 0 |
| Vulnerabilidades | 0 | 0 |
| Cobertura | 92.7% | 92.9% |
| Code Smells | 5 | 0 |

### Tabla 2: Registro de mejoras (`feature/SonarQube`)

| Commit | Problema reportado por SonarQube | Cambio realizado |
| --- | --- | --- |
| `2ebfec1` | Uso de `LocalDate.now()` sin `ZoneId`/`Clock` en `PrestamoValidator` y uso del reloj del sistema en `PrestamoValidatorTest` | Se inyectó `Clock` en `PrestamoValidator` y se usó `Clock.fixed` con fecha fija en `PrestamoValidatorTest` |
| `b29a7dc` | Literal `"fecha_devolucion"` duplicado 3 veces y cadena `if/else` en `esRutValido` de `PrestamoValidator` | Se definió la constante `CAMPO_FECHA_DEVOLUCION` y se reemplazó el `if/else` por una expresión `switch` |
| `1c37712` | 10 pruebas unitarias repetitivas en `PrestamoValidatorTest` | Se agruparon los casos de error único en un `@ParameterizedTest` con `@MethodSource` |
| `afecc86` | Uso del literal entero `12` en `LocalDate.of(...)` dentro de `PrestamoValidatorTest` | Se reemplazó `12` por la constante del enum `Month.DECEMBER` |
