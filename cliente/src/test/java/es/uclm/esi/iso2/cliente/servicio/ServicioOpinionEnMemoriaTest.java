package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** El servicio en memoria aplica las mismas reglas que el servidor. */
class ServicioOpinionEnMemoriaTest {

    private static final String PACIENTE = ServicioOpinionEnMemoria.PACIENTE_EJEMPLO;

    private ServicioOpinionEnMemoria servicio;

    @BeforeEach
    void preparar() {
        servicio = ServicioOpinionEnMemoria.conDatosDeEjemplo();
    }

    private static CodigoError codigo(Runnable operacion) {
        return assertThrows(ExcepcionServicioOpinion.class, operacion::run).codigo();
    }

    @Test
    @DisplayName("Lista las pruebas del paciente, la más reciente primero, con la 3 ya valorada")
    void listar() {
        List<PruebaValorable> pruebas = servicio.pruebasValorables(PACIENTE);
        assertEquals(List.of(3L, 2L, 1L), pruebas.stream().map(PruebaValorable::idPrueba).toList());
        assertTrue(pruebas.get(0).valorada());
        assertFalse(pruebas.get(1).valorada());
    }

    @Test
    @DisplayName("Paciente sin pruebas → lista vacía; DNI en minúsculas se normaliza")
    void sinPruebas() {
        assertEquals(List.of(), servicio.pruebasValorables(ServicioOpinionEnMemoria.PACIENTE_SIN_PRUEBAS));
        assertEquals(3, servicio.pruebasValorables(" 12345678z ").size());
    }

    @Test
    @DisplayName("DNI vacío o mal escrito, paciente no registrado y de baja")
    void errorPaciente() {
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, codigo(() -> servicio.pruebasValorables("")));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, codigo(() -> servicio.pruebasValorables("12345678A")));
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, codigo(() -> servicio.pruebasValorables("11111111H")));
        assertEquals(CodigoError.PACIENTE_DE_BAJA,
                codigo(() -> servicio.pruebasValorables(ServicioOpinionEnMemoria.PACIENTE_DE_BAJA)));
    }

    @Test
    @DisplayName("Registra una incidencia con y sin prueba y la guarda")
    void incidencia() {
        IncidenciaPaciente sin = servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, null, "  Algo  ");
        IncidenciaPaciente con = servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.ESPERA, 2L, "Mucha espera");

        assertEquals("Algo", sin.descripcion());
        assertNull(sin.idPrueba());
        assertEquals(2L, con.idPrueba());
        assertEquals(2L, con.id());
        assertEquals(List.of(sin, con), servicio.incidenciasRegistradas());
    }

    @Test
    @DisplayName("Incidencia: errores de campo, de paciente y de prueba")
    void incidenciaErrores() {
        assertEquals(CodigoError.CAMPO_OBLIGATORIO,
                codigo(() -> servicio.registrarIncidencia(PACIENTE, null, null, "Algo")));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO,
                codigo(() -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, null, " ")));
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO,
                codigo(() -> servicio.registrarIncidencia("11111111H", CategoriaIncidencia.OTRA, null, "Algo")));
        assertEquals(CodigoError.PRUEBA_NO_ENCONTRADA,
                codigo(() -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, 99L, "Algo")));
        assertEquals(List.of(), servicio.incidenciasRegistradas());
    }

    @Test
    @DisplayName("Registra una encuesta y la prueba pasa a valorada; una segunda es ENCUESTA_YA_EXISTE")
    void encuesta() {
        EncuestaSatisfaccion e = servicio.registrarEncuesta(PACIENTE, 2, 5, 4, 3, " Bien ");

        assertEquals("Bien", e.comentario());
        assertTrue(servicio.pruebasValorables(PACIENTE).stream().filter(p -> p.idPrueba() == 2).findFirst().get().valorada());
        assertEquals(List.of(e), servicio.encuestasRegistradas());
        assertEquals(CodigoError.ENCUESTA_YA_EXISTE, codigo(() -> servicio.registrarEncuesta(PACIENTE, 2, 1, 1, 1, "")));
        assertEquals(CodigoError.ENCUESTA_YA_EXISTE, codigo(() -> servicio.registrarEncuesta(PACIENTE, 3, 1, 1, 1, "")));
    }

    @Test
    @DisplayName("Encuesta: valoración fuera de rango, paciente y prueba incorrectos")
    void encuestaErrores() {
        assertEquals(CodigoError.CAMPO_NO_VALIDO, codigo(() -> servicio.registrarEncuesta(PACIENTE, 1, 0, 3, 3, "")));
        assertEquals(CodigoError.CAMPO_NO_VALIDO,
                codigo(() -> servicio.registrarEncuesta(PACIENTE, 1, 3, 3, 3, "a".repeat(501))));
        assertEquals(CodigoError.PACIENTE_DE_BAJA,
                codigo(() -> servicio.registrarEncuesta(ServicioOpinionEnMemoria.PACIENTE_DE_BAJA, 1, 3, 3, 3, "")));
        assertEquals(CodigoError.PRUEBA_NO_ENCONTRADA, codigo(() -> servicio.registrarEncuesta(PACIENTE, 99, 3, 3, 3, "")));
        assertEquals(List.of(), servicio.encuestasRegistradas());
    }
}
