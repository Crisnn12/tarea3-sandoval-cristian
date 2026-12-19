package cl.ufro.biblioteca;

import java.util.List;

public record ResultadoValidacion(boolean valido, List<CampoError> errores, boolean formatoCadenaInvalido) {
}
