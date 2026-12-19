package cl.ufro.biblioteca;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class PrestamoValidator {

    private static final Pattern CODIGO_PATTERN = Pattern.compile("^[A-Z]{3}-\\d{4}$");
    private static final Pattern RUT_PATTERN = Pattern.compile("^\\d{2}\\.\\d{3}\\.\\d{3}-[0-9K]$");
    private static final DateTimeFormatter FECHA_FORMATTER = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final Map<String, Long> PLAZOS_MAXIMOS = Map.of(
            "estudiante", 7L,
            "funcionario", 10L,
            "docente", 14L
    );
    private static final String MSG_FORMATO_FECHA = "Formato de fecha no válido";
    private static final String CAMPO_FECHA_DEVOLUCION = "fecha_devolucion";

    private final Set<String> catalogoCodigos;
    private final Clock clock;

    @Autowired
    public PrestamoValidator() {
        this(Clock.systemDefaultZone());
    }

    public PrestamoValidator(Clock clock) {
        this.catalogoCodigos = cargarCatalogo();
        this.clock = clock;
    }

    public ResultadoValidacion validar(String cadena) {
        if (cadena == null) {
            return errorCadena();
        }
        String[] campos = cadena.split(",", -1);
        if (campos.length != 5) {
            return errorCadena();
        }

        List<CampoError> errores = new ArrayList<>();
        validarCodigoLibro(campos[0], errores);
        validarRutUsuario(campos[1], errores);
        boolean tipoUsuarioValido = validarTipoUsuario(campos[2], errores);
        LocalDate fechaPrestamoValida = validarFechaPrestamo(campos[3], errores);
        validarFechaDevolucion(campos[4], campos[2], tipoUsuarioValido, fechaPrestamoValida, errores);

        return new ResultadoValidacion(errores.isEmpty(), errores, false);
    }

    private void validarCodigoLibro(String codigoLibro, List<CampoError> errores) {
        if (!CODIGO_PATTERN.matcher(codigoLibro).matches()) {
            errores.add(new CampoError("codigo_libro", "Formato de código no válido"));
        } else if (!catalogoCodigos.contains(codigoLibro)) {
            errores.add(new CampoError("codigo_libro", "Código no encontrado en el catálogo"));
        }
    }

    private void validarRutUsuario(String rutUsuario, List<CampoError> errores) {
        if (!RUT_PATTERN.matcher(rutUsuario).matches()) {
            errores.add(new CampoError("rut_usuario", "Formato de RUT no válido"));
        } else if (!esRutValido(rutUsuario)) {
            errores.add(new CampoError("rut_usuario", "Dígito verificador incorrecto"));
        }
    }

    private boolean validarTipoUsuario(String tipoUsuario, List<CampoError> errores) {
        if (!PLAZOS_MAXIMOS.containsKey(tipoUsuario)) {
            errores.add(new CampoError("tipo_usuario", "Tipo de usuario no válido"));
            return false;
        }
        return true;
    }

    private LocalDate validarFechaPrestamo(String textoFecha, List<CampoError> errores) {
        LocalDate fechaPrestamo = parsearFecha(textoFecha);
        if (fechaPrestamo == null) {
            errores.add(new CampoError("fecha_prestamo", MSG_FORMATO_FECHA));
            return null;
        }
        if (fechaPrestamo.isAfter(LocalDate.now(clock))) {
            errores.add(new CampoError("fecha_prestamo",
                    "La fecha de préstamo no puede ser posterior a la fecha actual"));
            return null;
        }
        return fechaPrestamo;
    }

    private void validarFechaDevolucion(
            String textoFecha,
            String tipoUsuario,
            boolean tipoUsuarioValido,
            LocalDate fechaPrestamoValida,
            List<CampoError> errores
    ) {
        LocalDate fechaDevolucion = parsearFecha(textoFecha);
        if (fechaDevolucion == null) {
            errores.add(new CampoError(CAMPO_FECHA_DEVOLUCION, MSG_FORMATO_FECHA));
            return;
        }
        if (fechaPrestamoValida == null || !tipoUsuarioValido) {
            return;
        }
        if (!fechaDevolucion.isAfter(fechaPrestamoValida)) {
            errores.add(new CampoError(CAMPO_FECHA_DEVOLUCION,
                    "La fecha de devolución debe ser posterior a la fecha de préstamo"));
            return;
        }
        long dias = ChronoUnit.DAYS.between(fechaPrestamoValida, fechaDevolucion);
        if (dias > PLAZOS_MAXIMOS.get(tipoUsuario)) {
            errores.add(new CampoError(CAMPO_FECHA_DEVOLUCION,
                    "El plazo excede el máximo permitido para el tipo de usuario"));
        }
    }

    private ResultadoValidacion errorCadena() {
        return new ResultadoValidacion(
                false,
                List.of(new CampoError("cadena", "La cadena debe contener exactamente 5 campos")),
                true
        );
    }

    private LocalDate parsearFecha(String texto) {
        try {
            return LocalDate.parse(texto, FECHA_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private boolean esRutValido(String rut) {
        String[] partes = rut.split("-");
        String cuerpo = partes[0].replace(".", "");
        char dvIngresado = partes[1].charAt(0);

        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }

        int resto = 11 - (suma % 11);
        char dvEsperado = switch (resto) {
            case 11 -> '0';
            case 10 -> 'K';
            default -> (char) ('0' + resto);
        };
        return dvIngresado == dvEsperado;
    }

    private Set<String> cargarCatalogo() {
        Set<String> codigos = new HashSet<>();
        try (InputStream is = getClass().getResourceAsStream("/libros.csv")) {
            if (is == null) {
                throw new IllegalStateException("No se encontró libros.csv en resources");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String linea = reader.readLine();
                while ((linea = reader.readLine()) != null) {
                    String trimmed = linea.trim();
                    if (!trimmed.isEmpty()) {
                        String[] partes = trimmed.split(",", 2);
                        codigos.add(partes[0].trim());
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Error al leer libros.csv", e);
        }
        return codigos;
    }
}
