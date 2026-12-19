package cl.ufro.biblioteca;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrestamoValidatorTest {

        private static final LocalDate FECHA_ACTUAL_FIJA = LocalDate.of(2026, 12, 19);
        private static final Clock FIXED_CLOCK = Clock.fixed(
                        FECHA_ACTUAL_FIJA.atStartOfDay(ZoneOffset.UTC).toInstant(),
                        ZoneOffset.UTC
        );

        private PrestamoValidator validator;

        @BeforeEach
        void setUp() {
                validator = new PrestamoValidator(FIXED_CLOCK);
        }

        @Test
        void solicitudValidaEstudianteEnLimite7Dias() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17");

                assertTrue(resultado.valido());
                assertFalse(resultado.formatoCadenaInvalido());
                assertTrue(resultado.errores().isEmpty());
        }

        @Test
        void solicitudValidaFuncionarioConRutTerminadoEnK() {
                ResultadoValidacion resultado = validator.validar(
                                "MAT-0107,20.345.676-K,funcionario,2026-12-01,2026-12-11");

                assertTrue(resultado.valido());
                assertTrue(resultado.errores().isEmpty());
        }

        @Test
        void solicitudValidaDocenteEnLimite14Dias() {
                ResultadoValidacion resultado = validator.validar(
                                "HIS-0500,18.765.432-7,docente,2026-12-01,2026-12-15");

                assertTrue(resultado.valido());
                assertTrue(resultado.errores().isEmpty());
        }

        @Test
        void cadenaConMenosDeCincoCamposRetornaErrorDeCadena() {
                ResultadoValidacion resultado = validator.validar("INF-0042,20.345.678-6,estudiante,2026-11-10");

                assertFalse(resultado.valido());
                assertTrue(resultado.formatoCadenaInvalido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("cadena", "La cadena debe contener exactamente 5 campos"),
                                resultado.errores().get(0));
        }

        @Test
        void codigoLibroFormatoInvalido() {
                ResultadoValidacion resultado = validator.validar(
                                "inf-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("codigo_libro", "Formato de código no válido"),
                                resultado.errores().get(0));
        }

        @Test
        void codigoLibroNoEncontradoEnCatalogo() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-9999,20.345.678-6,estudiante,2026-11-10,2026-11-17");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("codigo_libro", "Código no encontrado en el catálogo"),
                                resultado.errores().get(0));
        }

        @Test
        void rutUsuarioFormatoInvalido() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20345678-6,estudiante,2026-11-10,2026-11-17");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("rut_usuario", "Formato de RUT no válido"),
                                resultado.errores().get(0));
        }

        @Test
        void rutUsuarioDigitoVerificadorIncorrecto() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20.345.678-5,estudiante,2026-11-10,2026-11-17");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("rut_usuario", "Dígito verificador incorrecto"),
                                resultado.errores().get(0));
        }

        @Test
        void tipoUsuarioInvalido() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20.345.678-6,egresado,2026-11-10,2026-11-17");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("tipo_usuario", "Tipo de usuario no válido"),
                                resultado.errores().get(0));
        }

        @Test
        void fechaPrestamoInexistenteEnCalendario() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20.345.678-6,estudiante,2026-02-30,2026-11-17");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("fecha_prestamo", "Formato de fecha no válido"),
                                resultado.errores().get(0));
        }

        @Test
        void fechaPrestamoPosteriorAHoy() {
                LocalDate manana = FECHA_ACTUAL_FIJA.plusDays(1);
                LocalDate devolucion = manana.plusDays(3);
                String cadena = String.format("INF-0042,20.345.678-6,estudiante,%s,%s", manana, devolucion);

                ResultadoValidacion resultado = validator.validar(cadena);

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("fecha_prestamo",
                                "La fecha de préstamo no puede ser posterior a la fecha actual"),
                                resultado.errores().get(0));
        }

        @Test
        void fechaDevolucionFormatoInvalido() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-02-30");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("fecha_devolucion", "Formato de fecha no válido"),
                                resultado.errores().get(0));
        }

        @Test
        void fechaDevolucionIgualAPrestamo() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-10");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("fecha_devolucion",
                                "La fecha de devolución debe ser posterior a la fecha de préstamo"),
                                resultado.errores().get(0));
        }

        @Test
        void fechaDevolucionExcedePlazoEstudiante() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-18");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("fecha_devolucion",
                                "El plazo excede el máximo permitido para el tipo de usuario"),
                                resultado.errores().get(0));
        }

        @Test
        void fechaDevolucionSoloValidaFormatoCuandoTipoUsuarioEsInvalido() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20.345.678-6,visitante,2026-11-10,2026-11-30");

                assertFalse(resultado.valido());
                assertEquals(1, resultado.errores().size());
                assertEquals(new CampoError("tipo_usuario", "Tipo de usuario no válido"),
                                resultado.errores().get(0));
        }

        @Test
        void multiplesErroresSeReportanEnOrdenDeLaCadena() {
                ResultadoValidacion resultado = validator.validar(
                                "INF-0042,20.345.678-5,estudiante,2026-11-10,2026-11-25");

                assertFalse(resultado.valido());
                assertEquals(2, resultado.errores().size());
                assertEquals(new CampoError("rut_usuario", "Dígito verificador incorrecto"),
                                resultado.errores().get(0));
                assertEquals(new CampoError("fecha_devolucion",
                                "El plazo excede el máximo permitido para el tipo de usuario"),
                                resultado.errores().get(1));
        }

}
