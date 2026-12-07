package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EstadoSolicitudTest {

    @Test
    void contieneLosCuatroEstados() {
        assertEquals(4, EstadoSolicitud.values().length);
        assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, EstadoSolicitud.valueOf("PENDIENTE_DE_CITAR"));
        assertEquals(EstadoSolicitud.CITADA, EstadoSolicitud.valueOf("CITADA"));
        assertEquals(EstadoSolicitud.REALIZADA, EstadoSolicitud.valueOf("REALIZADA"));
        assertEquals(EstadoSolicitud.CANCELADA, EstadoSolicitud.valueOf("CANCELADA"));
    }
}
