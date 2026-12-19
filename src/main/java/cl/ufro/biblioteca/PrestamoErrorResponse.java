package cl.ufro.biblioteca;

import java.util.List;

public record PrestamoErrorResponse(boolean valido, List<CampoError> errores, String timestamp) {
}
