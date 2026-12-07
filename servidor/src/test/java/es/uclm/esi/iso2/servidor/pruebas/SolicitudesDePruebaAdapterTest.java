package es.uclm.esi.iso2.servidor.pruebas;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SolicitudesDePruebaAdapterTest {

    private static final Solicitud SOLICITUD = new Solicitud(
            7L, "12345678Z", "MED01", 2, "Dolor abdominal", "Sospecha clínica",
            Prioridad.URGENTE, LocalDateTime.of(2026, 12, 1, 9, 0),
            EstadoSolicitud.CITADA, 42L);

    private static final ICatalogoPruebas CATALOGO = new ICatalogoPruebas() {
        @Override
        public List<TipoPrueba> listarTiposPruebaActivos() {
            return List.of(new TipoPrueba(2, "Ecografía abdominal", 30, "Ayuno", false, false, true));
        }

        @Override
        public TipoPrueba obtenerTipoPrueba(int id) {
            return new TipoPrueba(id, "Ecografía abdominal", 30, "Ayuno", false, false, true);
        }
    };

    @Test
    void buscarTraduceSolicitudExistente() {
        SolicitudesDePruebaAdapter adapter = new SolicitudesDePruebaAdapter(new StubSolicitudes(), CATALOGO);

        Optional<SolicitudDePrueba> resultado = adapter.buscar(7L);

        assertTrue(resultado.isPresent());
        SolicitudDePrueba s = resultado.get();
        assertEquals(7L, s.idSolicitud());
        assertEquals("12345678Z", s.dniPaciente());
        assertEquals("MED01", s.idMedico());
        assertEquals("Ecografía abdominal", s.tipoPrueba());
        assertEquals("URGENTE", s.prioridad());
        assertEquals(42L, s.idCita());
    }

    @Test
    void buscarDevuelveVacioSiNoExiste() {
        SolicitudesDePruebaAdapter adapter = new SolicitudesDePruebaAdapter(new StubSolicitudes(), CATALOGO);

        assertTrue(adapter.buscar(999L).isEmpty());
    }

    @Test
    void buscarPropagaOtrosErroresDeSolicitud() {
        StubSolicitudes stub = new StubSolicitudes();
        stub.errorObtener = new SolicitudException(CodigoError.SOLICITUD_NO_MODIFICABLE);
        SolicitudesDePruebaAdapter adapter = new SolicitudesDePruebaAdapter(stub, CATALOGO);

        SolicitudException ex = assertThrows(SolicitudException.class, () -> adapter.buscar(7L));
        assertEquals(CodigoError.SOLICITUD_NO_MODIFICABLE, ex.codigo());
    }

    @Test
    void conCitaDelMedicoTraduceListaYNormalizaDniNulo() {
        StubSolicitudes stub = new StubSolicitudes();
        SolicitudesDePruebaAdapter adapter = new SolicitudesDePruebaAdapter(stub, CATALOGO);

        List<SolicitudDePrueba> lista = adapter.conCitaDelMedico("MED01", null);

        assertEquals(1, lista.size());
        assertEquals("", stub.ultimoDniBuscado);
        assertEquals("Ecografía abdominal", lista.getFirst().tipoPrueba());

        adapter.conCitaDelMedico("MED01", "12345678Z");
        assertEquals("12345678Z", stub.ultimoDniBuscado);
    }

    @Test
    void marcarRealizadaYCanceladaDeleganEnServicio() {
        StubSolicitudes stub = new StubSolicitudes();
        SolicitudesDePruebaAdapter adapter = new SolicitudesDePruebaAdapter(stub, CATALOGO);

        adapter.marcarRealizada(7L);
        adapter.marcarCancelada(8L);

        assertEquals(7L, stub.ultimaRealizada);
        assertEquals(8L, stub.ultimaCancelada);
    }

    private static final class StubSolicitudes implements ISolicitudService {
        SolicitudException errorObtener;
        String ultimoDniBuscado;
        long ultimaRealizada;
        long ultimaCancelada;

        @Override
        public Solicitud crearSolicitud(String idMedico, DatosSolicitud datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud obtenerSolicitud(long id) {
            if (errorObtener != null) {
                throw errorObtener;
            }
            if (id == SOLICITUD.id()) {
                return SOLICITUD;
            }
            throw new SolicitudException(CodigoError.SOLICITUD_NO_ENCONTRADA);
        }

        @Override
        public List<Solicitud> buscarSolicitudes(String idMedico, FiltroSolicitudes filtro) {
            return List.of();
        }

        @Override
        public List<Solicitud> solicitudesConCita(String idMedico, String dni) {
            this.ultimoDniBuscado = dni;
            return List.of(SOLICITUD);
        }

        @Override
        public Solicitud asignarCita(long idSolicitud, long idCita) {
            return SOLICITUD;
        }

        @Override
        public Solicitud marcarRealizada(long idSolicitud) {
            this.ultimaRealizada = idSolicitud;
            return SOLICITUD;
        }

        @Override
        public Solicitud marcarCancelada(long idSolicitud) {
            this.ultimaCancelada = idSolicitud;
            return SOLICITUD;
        }

        @Override
        public void desasignarCita(long idCita) {
        }
    }
}
