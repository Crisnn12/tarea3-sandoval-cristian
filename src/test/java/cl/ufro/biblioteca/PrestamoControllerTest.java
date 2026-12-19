package cl.ufro.biblioteca;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PrestamoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validarSolicitudExitosaRetornaHttp200() throws Exception {
        mockMvc.perform(post("/api/prestamos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cadena\":\"INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.mensaje").value("Préstamo validado correctamente"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.errores").doesNotExist());
    }

    @Test
    void validarSolicitudConErroresDeReglasRetornaHttp200() throws Exception {
        mockMvc.perform(post("/api/prestamos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cadena\":\"INF-0042,20.345.678-5,estudiante,2026-11-10,2026-11-25\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.errores.length()").value(2))
                .andExpect(jsonPath("$.errores[0].campo").value("rut_usuario"))
                .andExpect(jsonPath("$.errores[0].mensaje").value("Dígito verificador incorrecto"))
                .andExpect(jsonPath("$.errores[1].campo").value("fecha_devolucion"))
                .andExpect(jsonPath("$.errores[1].mensaje").value("El plazo excede el máximo permitido para el tipo de usuario"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void validarCadenaSinCincoCamposRetornaHttp400() throws Exception {
        mockMvc.perform(post("/api/prestamos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cadena\":\"INF-0042,20.345.678-6\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.errores.length()").value(1))
                .andExpect(jsonPath("$.errores[0].campo").value("cadena"))
                .andExpect(jsonPath("$.errores[0].mensaje").value("La cadena debe contener exactamente 5 campos"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }
}
