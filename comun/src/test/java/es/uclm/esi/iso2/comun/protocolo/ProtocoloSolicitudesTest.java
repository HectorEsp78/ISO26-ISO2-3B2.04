package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

class ProtocoloSolicitudesTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 30);
    private static final Solicitud SOLICITUD = new Solicitud(7, "12345678Z", "medico1", 2,
            "Dolor; abdominal", "Descartar\napendicitis", Prioridad.URGENTE, FECHA,
            EstadoSolicitud.PENDIENTE_DE_CITAR, null);

    @Test
    void unaSolicitudSonDiezCampos() {
        assertEquals(List.of("7", "12345678Z", "medico1", "2", "Dolor; abdominal",
                "Descartar\napendicitis", "URGENTE", "2026-12-01T10:30", "PENDIENTE_DE_CITAR", ""),
                ProtocoloSolicitudes.camposSolicitud(SOLICITUD));
    }

    @Test
    void respuestaOkSeLeeIgual() {
        Respuesta r = Respuesta.leer(ProtocoloSolicitudes.respuestaOk(SOLICITUD));
        assertTrue(r.correcta());
        assertEquals(SOLICITUD, ProtocoloSolicitudes.solicitudDesdeCampos(r.datos(), 0));
    }

    @Test
    void conCitaAsignada() {
        Solicitud citada = new Solicitud(7, "12345678Z", "medico1", 2, "Dolor", "Justificación",
                Prioridad.ORDINARIO, FECHA, EstadoSolicitud.CITADA, 99L);
        Respuesta r = Respuesta.leer(ProtocoloSolicitudes.respuestaOk(citada));
        assertEquals(citada, ProtocoloSolicitudes.solicitudDesdeCampos(r.datos(), 0));
    }

    @Test
    void listaDeSolicitudesIdaYVuelta() {
        Solicitud otra = new Solicitud(8, "X1234567L", "medico2", 1, "Otra", "Otra más",
                Prioridad.PREFERENTE, FECHA.plusDays(1), EstadoSolicitud.CANCELADA, 100L);
        List<String> datos = Respuesta.leer(ProtocoloSolicitudes.respuestaSolicitudes(
                List.of(SOLICITUD, otra))).datos();
        assertEquals("2", datos.get(0));
        assertEquals(List.of(SOLICITUD, otra), ProtocoloSolicitudes.solicitudesDesdeCampos(datos));
        assertEquals(List.of(), ProtocoloSolicitudes.solicitudesDesdeCampos(List.of("0")));
    }

    @Test
    void tiposActivosIdaYVuelta() {
        List<TipoPrueba> tipos = List.of(
                new TipoPrueba(1, "Radiografía; tórax", 15, "Sin preparación", false, false, true),
                new TipoPrueba(2, "TAC", 30, "Ayuno\n8 h", true, true, true));
        assertEquals(tipos, ProtocoloSolicitudes.tiposActivosDesdeCampos(
                Respuesta.leer(ProtocoloSolicitudes.respuestaTiposActivos(tipos)).datos()));
        assertEquals(List.of(), ProtocoloSolicitudes.tiposActivosDesdeCampos(List.of("0")));
    }

    @Test
    void unTipoSonSeisCamposSinActivo() {
        TipoPrueba t = new TipoPrueba(2, "TAC", 30, "Ayuno", true, false, true);
        assertEquals(List.of("2", "TAC", "30", "Ayuno", "true", "false"),
                ProtocoloSolicitudes.camposTipoPrueba(t));
    }

    @Test
    void peticiones() {
        DatosSolicitud d = new DatosSolicitud("12345678Z", 2, "Dolor; abdominal",
                "Descartar\napendicitis", Prioridad.URGENTE);
        assertEquals("CREAR_SOLICITUD;medico1;12345678Z;2;Dolor\\; abdominal;Descartar\\napendicitis;URGENTE",
                ProtocoloSolicitudes.peticionCrear("medico1", d));
        assertEquals("OBTENER_SOLICITUD;medico1;7", ProtocoloSolicitudes.peticionObtener("medico1", 7));
        assertEquals("BUSCAR_SOLICITUDES;medico1;12345678Z;CITADA;2026-12-01;2026-12-31",
                ProtocoloSolicitudes.peticionBuscar("medico1", new FiltroSolicitudes("12345678Z",
                        EstadoSolicitud.CITADA, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))));
        assertEquals("BUSCAR_SOLICITUDES;medico1;;;;",
                ProtocoloSolicitudes.peticionBuscar("medico1", FiltroSolicitudes.SIN_FILTROS));
        assertEquals("LISTAR_TIPOS_PRUEBA_ACTIVOS", ProtocoloSolicitudes.peticionListarTiposActivos());
    }

    @Test
    void errorConYSinDetalle() {
        assertEquals("ERROR;SOLICITUD_NO_ENCONTRADA;7",
                ProtocoloSolicitudes.respuestaError(CodigoError.SOLICITUD_NO_ENCONTRADA, "7"));
        assertEquals("ERROR;SOLICITUD_NO_ENCONTRADA",
                ProtocoloSolicitudes.respuestaError(CodigoError.SOLICITUD_NO_ENCONTRADA, null));
        assertEquals("ERROR;SOLICITUD_NO_ENCONTRADA",
                ProtocoloSolicitudes.respuestaError(CodigoError.SOLICITUD_NO_ENCONTRADA, ""));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;dni",
                ProtocoloSolicitudes.respuestaError(CodigoError.CAMPO_OBLIGATORIO, "dni"));
    }

    @Test
    void fechasVaciasYListasVacias() {
        assertEquals("", ProtocoloSolicitudes.texto((LocalDateTime) null));
        assertEquals("", ProtocoloSolicitudes.texto((LocalDate) null));
        assertEquals("OK;0", ProtocoloSolicitudes.respuestaSolicitudes(List.of()));
        assertEquals("OK;0", ProtocoloSolicitudes.respuestaTiposActivos(List.of()));
    }

    @Test
    void listasMalFormadas() {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.solicitudesDesdeCampos(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.solicitudesDesdeCampos(List.of("1", "x")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.solicitudesDesdeCampos(List.of("-1")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.solicitudesDesdeCampos(List.of("uno")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.tiposActivosDesdeCampos(List.of("1", "1")));
    }

    @Test
    void solicitudMalFormada() {
        List<String> campos = new java.util.ArrayList<>(ProtocoloSolicitudes.camposSolicitud(SOLICITUD));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.solicitudDesdeCampos(campos, 1));
        campos.set(6, "INVENTADA");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.solicitudDesdeCampos(campos, 0));
        campos.set(6, "URGENTE");
        campos.set(7, "ayer");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.solicitudDesdeCampos(campos, 0));
        campos.set(7, "2026-12-01T10:30");
        campos.set(8, "INVENTADO");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.solicitudDesdeCampos(campos, 0));
        campos.set(8, "PENDIENTE_DE_CITAR");
        campos.set(9, "no-numero");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.solicitudDesdeCampos(campos, 0));
    }

    @Test
    void tipoMalFormado() {
        List<String> campos = new java.util.ArrayList<>(ProtocoloSolicitudes.camposTipoPrueba(
                new TipoPrueba(2, "TAC", 30, "Ayuno", true, true, true)));
        campos.set(0, "no-numero");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.tipoPruebaDesdeCampos(campos, 0));
        campos.set(0, "2");
        campos.set(4, "quizá");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.tipoPruebaDesdeCampos(campos, 0));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSolicitudes.tipoPruebaDesdeCampos(List.of("1"), 0));
    }
}
