package cl.ufro.biblioteca;

import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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

    private final Set<String> catalogoCodigos;

    public PrestamoValidator() {
        this.catalogoCodigos = cargarCatalogo();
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

        String codigoLibro = campos[0];
        if (!CODIGO_PATTERN.matcher(codigoLibro).matches()) {
            errores.add(new CampoError("codigo_libro", "Formato de código no válido"));
        } else if (!catalogoCodigos.contains(codigoLibro)) {
            errores.add(new CampoError("codigo_libro", "Código no encontrado en el catálogo"));
        }

        String rutUsuario = campos[1];
        if (!RUT_PATTERN.matcher(rutUsuario).matches()) {
            errores.add(new CampoError("rut_usuario", "Formato de RUT no válido"));
        } else if (!esRutValido(rutUsuario)) {
            errores.add(new CampoError("rut_usuario", "Dígito verificador incorrecto"));
        }

        String tipoUsuario = campos[2];
        boolean tipoUsuarioValido = PLAZOS_MAXIMOS.containsKey(tipoUsuario);
        if (!tipoUsuarioValido) {
            errores.add(new CampoError("tipo_usuario", "Tipo de usuario no válido"));
        }

        LocalDate fechaPrestamo = parsearFecha(campos[3]);
        boolean fechaPrestamoValida = false;
        if (fechaPrestamo == null) {
            errores.add(new CampoError("fecha_prestamo", "Formato de fecha no válido"));
        } else if (fechaPrestamo.isAfter(LocalDate.now())) {
            errores.add(new CampoError("fecha_prestamo", "La fecha de préstamo no puede ser posterior a la fecha actual"));
        } else {
            fechaPrestamoValida = true;
        }

        LocalDate fechaDevolucion = parsearFecha(campos[4]);
        if (fechaDevolucion == null) {
            errores.add(new CampoError("fecha_devolucion", "Formato de fecha no válido"));
        } else if (fechaPrestamoValida && tipoUsuarioValido) {
            if (!fechaDevolucion.isAfter(fechaPrestamo)) {
                errores.add(new CampoError("fecha_devolucion", "La fecha de devolución debe ser posterior a la fecha de préstamo"));
            } else {
                long dias = ChronoUnit.DAYS.between(fechaPrestamo, fechaDevolucion);
                long maximo = PLAZOS_MAXIMOS.get(tipoUsuario);
                if (dias > maximo) {
                    errores.add(new CampoError("fecha_devolucion", "El plazo excede el máximo permitido para el tipo de usuario"));
                }
            }
        }

        return new ResultadoValidacion(errores.isEmpty(), errores, false);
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
        char dvEsperado;
        if (resto == 11) {
            dvEsperado = '0';
        } else if (resto == 10) {
            dvEsperado = 'K';
        } else {
            dvEsperado = (char) ('0' + resto);
        }
        return dvIngresado == dvEsperado;
    }

    private Set<String> cargarCatalogo() {
        Set<String> codigos = new HashSet<>();
        try (InputStream is = getClass().getResourceAsStream("/libros.csv")) {
            if (is == null) {
                throw new IllegalStateException("No se encontró libros.csv en resources");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String linea;
                boolean primera = true;
                while ((linea = reader.readLine()) != null) {
                    if (primera) {
                        primera = false;
                        continue;
                    }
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
