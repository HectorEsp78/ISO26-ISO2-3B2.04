package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU01 sobre el protocolo de sockets de las citas del paciente
 * ({@link ProtocoloCitasPaciente}): lectura y escritura de listas y citas, formato de las cuatro
 * peticiones y respuestas de error. Casos CP-CU01-21, 22, 82 y 83.
 */
class ProtocoloCitasPacientePruebasCU01Test {

    private static final String DNI = "12345678Z";

    private static CitaPacienteDTO cita(long id, EstadoCitaPaciente estado) {
        return new CitaPacienteDTO(id, DNI, LocalDateTime.of(2026, 12, 15, 9, 30),
                "Radiografía de tórax", "Sala de rayos X 1", estado);
    }

    /** Campos que siguen a {@code OK} en una respuesta de lista. */
    private static List<String> camposDeLista(List<CitaPacienteDTO> citas) {
        List<String> linea = Protocolo.descomponer(ProtocoloCitasPaciente.respuestaCitas(citas));
        assertEquals(Protocolo.OK, linea.get(0));
        return linea.subList(1, linea.size());
    }

    @Test
    @DisplayName("CP-CU01-21: respuestaCitas ↔ citasDesdeCampos con 0, 1 y 3 citas devuelve la misma lista")
    void listaDeCeroUnaYTresCitas() {
        List<CitaPacienteDTO> vacia = List.of();
        List<CitaPacienteDTO> una = List.of(cita(1, EstadoCitaPaciente.PENDIENTE));
        List<CitaPacienteDTO> tres = List.of(cita(1, EstadoCitaPaciente.PENDIENTE),
                cita(2, EstadoCitaPaciente.CONFIRMADA), cita(3, EstadoCitaPaciente.CANCELADA));

        assertEquals("OK;0", ProtocoloCitasPaciente.respuestaCitas(vacia));
        assertEquals(vacia, ProtocoloCitasPaciente.citasDesdeCampos(camposDeLista(vacia)));
        assertEquals(una, ProtocoloCitasPaciente.citasDesdeCampos(camposDeLista(una)));
        assertEquals(tres, ProtocoloCitasPaciente.citasDesdeCampos(camposDeLista(tres)));
        assertEquals(2 + 3 * ProtocoloCitasPaciente.CAMPOS_CITA,
                Protocolo.descomponer(ProtocoloCitasPaciente.respuestaCitas(tres)).size());
    }

    @Test
    @DisplayName("CP-CU01-21: respuestaOk escribe OK y los 6 campos de la cita, que citaDesdeCampos recupera")
    void respuestaConUnaCita() {
        CitaPacienteDTO cita = cita(7, EstadoCitaPaciente.CAMBIO_SOLICITADO);

        String linea = ProtocoloCitasPaciente.respuestaOk(cita);

        assertEquals("OK;7;12345678Z;2026-12-15T09:30;Radiografía de tórax;Sala de rayos X 1;CAMBIO_SOLICITADO",
                linea);
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(cita, ProtocoloCitasPaciente.citaDesdeCampos(campos, 1));
    }

    @Test
    @DisplayName("CP-CU01-22: las cuatro peticiones tienen el formato OPERACION;argumentos")
    void formatoDeLasCuatroPeticiones() {
        assertEquals("LISTAR_MIS_CITAS;12345678Z", ProtocoloCitasPaciente.peticionListar(DNI));
        assertEquals("CONFIRMAR_CITA;7;12345678Z",
                ProtocoloCitasPaciente.peticionConfirmar(new ConfirmarCitaRequestDTO(7, DNI)));
        assertEquals("SOLICITAR_CAMBIO_CITA;7;12345678Z;2026-12-15T10:00;Cambio de turno",
                ProtocoloCitasPaciente.peticionSolicitarCambio(new SolicitudCambioRequestDTO(7, DNI,
                        LocalDateTime.of(2026, 12, 15, 10, 0), "Cambio de turno")));
        assertEquals("CANCELAR_CITA_PACIENTE;7;12345678Z",
                ProtocoloCitasPaciente.peticionCancelar(new CancelarCitaRequestDTO(7, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-22: un ; o un salto de línea en la especialidad y en el motivo se escapan y se recuperan")
    void caracteresEspecialesSeEscapan() {
        CitaPacienteDTO rara = new CitaPacienteDTO(9, DNI, LocalDateTime.of(2026, 12, 15, 9, 30),
                "Eco; abdominal", "Sala\n1", EstadoCitaPaciente.PENDIENTE);

        List<CitaPacienteDTO> leida = ProtocoloCitasPaciente.citasDesdeCampos(camposDeLista(List.of(rara)));
        assertEquals(List.of(rara), leida);

        String peticion = ProtocoloCitasPaciente.peticionSolicitarCambio(new SolicitudCambioRequestDTO(9, DNI,
                LocalDateTime.of(2026, 12, 15, 10, 0), "Otro; día\nmejor"));
        List<String> campos = Protocolo.descomponer(peticion);
        assertEquals(5, campos.size());
        assertEquals("Otro; día\nmejor", campos.get(4));
    }

    @Test
    @DisplayName("CP-CU01-22: respuestaError escribe el código y, si lo hay, el detalle")
    void respuestasDeError() {
        assertEquals("ERROR;CITA_NO_AUTORIZADA",
                ProtocoloCitasPaciente.respuestaError(CodigoError.CITA_NO_AUTORIZADA, null));
        assertEquals("ERROR;CITA_NO_AUTORIZADA",
                ProtocoloCitasPaciente.respuestaError(CodigoError.CITA_NO_AUTORIZADA, ""));
        assertEquals("ERROR;CAMPO_NO_VALIDO;motivoCambio",
                ProtocoloCitasPaciente.respuestaError(CodigoError.CAMPO_NO_VALIDO,
                        ProtocoloCitasPaciente.CAMPO_MOTIVO));
    }

    @Test
    @DisplayName("CP-CU01-22: peticionListar con DNI nulo escribe el campo vacío")
    void listarConDniNuloEscribeCampoVacio() {
        assertEquals("LISTAR_MIS_CITAS;", ProtocoloCitasPaciente.peticionListar(null));
    }

    @Test
    @DisplayName("CP-CU01-82: citasDesdeCampos rechaza n no numérico, negativo, sin n o que no cuadra con los campos")
    void listaConNumeroDeCitasNoValido() {
        List<String> unaCita = new ArrayList<>(camposDeLista(List.of(cita(1, EstadoCitaPaciente.PENDIENTE))));

        List<String> noNumerico = new ArrayList<>(unaCita);
        noNumerico.set(0, "abc");
        assertThrows(IllegalArgumentException.class, () -> ProtocoloCitasPaciente.citasDesdeCampos(noNumerico));

        List<String> negativo = new ArrayList<>(unaCita);
        negativo.set(0, "-1");
        assertThrows(IllegalArgumentException.class, () -> ProtocoloCitasPaciente.citasDesdeCampos(negativo));

        List<String> masDeLasQueHay = new ArrayList<>(unaCita);
        masDeLasQueHay.set(0, "2");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloCitasPaciente.citasDesdeCampos(masDeLasQueHay));

        List<String> menosDeLasQueHay = new ArrayList<>(unaCita);
        menosDeLasQueHay.set(0, "0");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloCitasPaciente.citasDesdeCampos(menosDeLasQueHay));

        assertThrows(IllegalArgumentException.class, () -> ProtocoloCitasPaciente.citasDesdeCampos(List.of()));
    }

    @Test
    @DisplayName("CP-CU01-83: citaDesdeCampos rechaza campos que faltan, estado desconocido, fecha mal formada e id no numérico")
    void citaConCamposNoValidos() {
        List<String> buena = Protocolo.descomponer(ProtocoloCitasPaciente.respuestaOk(
                cita(5, EstadoCitaPaciente.CONFIRMADA)));
        assertTrue(buena.size() == 1 + ProtocoloCitasPaciente.CAMPOS_CITA);

        List<String> faltaUno = buena.subList(0, buena.size() - 1);
        assertThrows(IllegalArgumentException.class, () -> ProtocoloCitasPaciente.citaDesdeCampos(faltaUno, 1));

        List<String> estadoDesconocido = new ArrayList<>(buena);
        estadoDesconocido.set(6, "XXX");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloCitasPaciente.citaDesdeCampos(estadoDesconocido, 1));

        List<String> fechaMala = new ArrayList<>(buena);
        fechaMala.set(3, "10/12/2026");
        assertThrows(IllegalArgumentException.class, () -> ProtocoloCitasPaciente.citaDesdeCampos(fechaMala, 1));

        List<String> idNoNumerico = new ArrayList<>(buena);
        idNoNumerico.set(1, "uno");
        assertThrows(IllegalArgumentException.class, () -> ProtocoloCitasPaciente.citaDesdeCampos(idNoNumerico, 1));
    }
}
