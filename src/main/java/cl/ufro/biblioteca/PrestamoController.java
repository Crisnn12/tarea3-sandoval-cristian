package cl.ufro.biblioteca;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/api/prestamos")
public class PrestamoController {

    private final PrestamoValidator prestamoValidator;

    public PrestamoController(PrestamoValidator prestamoValidator) {
        this.prestamoValidator = prestamoValidator;
    }

    @PostMapping("/validar")
    public ResponseEntity<Object> validar(@RequestBody(required = false) SolicitudPrestamoRequest request) {
        String cadena = request != null ? request.cadena() : null;
        ResultadoValidacion resultado = prestamoValidator.validar(cadena);
        String timestamp = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();

        if (resultado.formatoCadenaInvalido()) {
            return ResponseEntity.badRequest()
                    .body(new PrestamoErrorResponse(false, resultado.errores(), timestamp));
        }
        if (resultado.valido()) {
            return ResponseEntity.ok(
                    new PrestamoExitoResponse(true, "Préstamo validado correctamente", timestamp));
        }
        return ResponseEntity.ok(new PrestamoErrorResponse(false, resultado.errores(), timestamp));
    }
}
