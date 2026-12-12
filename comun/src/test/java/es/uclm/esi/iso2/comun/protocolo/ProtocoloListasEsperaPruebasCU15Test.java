package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU15 sobre el protocolo de sockets de las listas de espera
 * ({@link ProtocoloListasEspera}): formato de las seis peticiones, lectura y escritura de
 * entradas, huecos y asignaciones, y respuestas de error. Casos CP-CU15-46 (todas las variantes).
 */
class ProtocoloListasEsperaPruebasCU15Test {

    private static final LocalDateTime ENTRADA = LocalDateTime.of(2026, 12, 1, 9, 30);
    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 15, 10, 0);

    private static EntradaListaEspera entrada(long id) {
        return new EntradaListaEspera(id, 45, "12345678Z", 5, Prioridad.URGENTE, ENTRADA,
                EstadoListaEspera.EN_ESPERA, "", "", null, null, "Dolor; agudo");
    }

    /** Campos que siguen a {@code OK} en una respuesta. */
    private static List<String> tras(String respuesta) {
        List<String> linea = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, linea.get(0));
        return linea.subList(1, linea.size());
    }

    @Test
    @DisplayName("CP-CU15-46: una entrada viaja por el protocolo sin perder ningún campo, incluidos los separadores dentro del texto")
    void entradaIdaYVuelta() {
        EntradaListaEspera original = entrada(101);
        assertEquals(original, ProtocoloListasEspera.entradaUnicaDesdeCampos(
                tras(ProtocoloListasEspera.respuestaOk(original))));
    }

    @Test
    @DisplayName("CP-CU15-46: una entrada asignada o retirada también viaja completa (cita, fecha de resolución, motivo)")
    void entradaAsignadaYRetirada() {
        EntradaListaEspera asignada = entrada(1).conPrioridad(Prioridad.PREFERENTE, "Motivo").asignada(9, INICIO);
        EntradaListaEspera retirada = entrada(2).retirada("No acude", INICIO);
        assertEquals(asignada, ProtocoloListasEspera.entradaUnicaDesdeCampos(
                tras(ProtocoloListasEspera.respuestaOk(asignada))));
        assertEquals(retirada, ProtocoloListasEspera.entradaUnicaDesdeCampos(
                tras(ProtocoloListasEspera.respuestaOk(retirada))));
    }

    @Test
    @DisplayName("CP-CU15-46: la lista de entradas conserva el orden; una lista vacía es OK;0 (FA-04)")
    void listaDeEntradas() {
        List<EntradaListaEspera> lista = List.of(entrada(3), entrada(1), entrada(2));
        assertEquals(lista, ProtocoloListasEspera.entradasDesdeCampos(
                tras(ProtocoloListasEspera.respuestaEntradas(lista))));
        assertEquals("OK;0", ProtocoloListasEspera.respuestaEntradas(List.of()));
        assertEquals(List.of(), ProtocoloListasEspera.entradasDesdeCampos(
                tras(ProtocoloListasEspera.respuestaEntradas(List.of()))));
    }

    @Test
    @DisplayName("CP-CU15-46: los huecos disponibles viajan completos y una lista vacía es OK;0 (FA-07)")
    void huecos() {
        List<HuecoDisponibleDTO> huecos = List.of(
                new HuecoDisponibleDTO(5, INICIO, INICIO.plusMinutes(45), 45),
                new HuecoDisponibleDTO(5, INICIO.plusMinutes(45), INICIO.plusMinutes(90), 45));
        assertEquals(huecos, ProtocoloListasEspera.huecosDesdeCampos(
                tras(ProtocoloListasEspera.respuestaHuecos(huecos))));
        assertEquals("OK;0", ProtocoloListasEspera.respuestaHuecos(List.of()));
    }

    @Test
    @DisplayName("CP-CU15-46: la asignación de un hueco devuelve la entrada asignada y la cita creada")
    void asignacion() {
        Cita cita = new Cita(300, "12345678Z", 5, 5, INICIO, 45, EstadoCita.PROGRAMADA, "");
        AsignacionHuecoResponseDTO respuesta = new AsignacionHuecoResponseDTO(entrada(1).asignada(300, INICIO), cita);
        AsignacionHuecoResponseDTO leida = ProtocoloListasEspera.asignacionDesdeCampos(
                tras(ProtocoloListasEspera.respuestaAsignacion(respuesta)));
        assertEquals(respuesta.entrada(), leida.entrada());
        assertEquals(respuesta.cita(), leida.cita());
    }

    @Test
    @DisplayName("CP-CU15-46: formato de las peticiones: operación y campos en orden, vacíos si no hay valor")
    void peticiones() {
        assertEquals("LISTAR_ESPERA;;;;", ProtocoloListasEspera.peticionListar(FiltroListaEsperaDTO.SIN_FILTROS));
        assertEquals("LISTAR_ESPERA;5;URGENTE;EN_ESPERA;12345678Z", ProtocoloListasEspera.peticionListar(
                new FiltroListaEsperaDTO(5, Prioridad.URGENTE, EstadoListaEspera.EN_ESPERA, "12345678Z")));
        assertEquals("REGISTRAR_ESPERA;45;;", ProtocoloListasEspera.peticionRegistrar(
                new AltaListaEsperaRequestDTO(45L, null, null)));
        assertEquals("REGISTRAR_ESPERA;45;ORDINARIO;obs", ProtocoloListasEspera.peticionRegistrar(
                new AltaListaEsperaRequestDTO(45L, Prioridad.ORDINARIO, "obs")));
        assertEquals("CAMBIAR_PRIORIDAD_ESPERA;101;URGENTE;Empeora", ProtocoloListasEspera.peticionCambiarPrioridad(
                new CambiarPrioridadRequestDTO(101, Prioridad.URGENTE, "Empeora")));
        assertEquals("CONSULTAR_HUECOS_ESPERA;101;5;2026-12-15;2026-12-20", ProtocoloListasEspera
                .peticionConsultarHuecos(101, 5, LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 20)));
        assertEquals("ASIGNAR_HUECO_ESPERA;101;5;2026-12-15T10:00;45", ProtocoloListasEspera.peticionAsignarHueco(
                new AsignarHuecoRequestDTO(101, 5, INICIO, 45)));
        assertEquals("ASIGNAR_HUECO_ESPERA;101;5;2026-12-15T10:00;", ProtocoloListasEspera.peticionAsignarHueco(
                new AsignarHuecoRequestDTO(101, 5, INICIO, null)));
        assertEquals("RETIRAR_ESPERA;101;No acude", ProtocoloListasEspera.peticionRetirar(
                new RetirarEntradaRequestDTO(101, "No acude")));
    }

    @Test
    @DisplayName("CP-CU15-46: las respuestas de error llevan el código y, si existe, el detalle")
    void errores() {
        assertEquals("ERROR;ENTRADA_ESPERA_NO_ENCONTRADA",
                ProtocoloListasEspera.respuestaError(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA, null));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;motivo",
                ProtocoloListasEspera.respuestaError(CodigoError.CAMPO_OBLIGATORIO, "motivo"));
    }

    @Test
    @DisplayName("CP-CU15-46: respuestas mal formadas (campos de menos o de más, valores que no son número ni fecha) lanzan IllegalArgumentException")
    void respuestasMalFormadas() {
        List<String> campos = tras(ProtocoloListasEspera.respuestaEntradas(List.of(entrada(1))));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloListasEspera.entradasDesdeCampos(campos.subList(0, campos.size() - 1)));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloListasEspera.entradasDesdeCampos(
                List.of("1", "x", "12345678Z", "5", "URGENTE", "no-fecha", "EN_ESPERA", "", "", "", "", "")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloListasEspera.entradasDesdeCampos(List.of("-1")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloListasEspera.huecosDesdeCampos(List.of("1", "5")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloListasEspera.asignacionDesdeCampos(List.of("1")));
    }
}
