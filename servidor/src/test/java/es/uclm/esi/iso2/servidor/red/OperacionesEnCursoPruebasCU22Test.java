package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;
import es.uclm.esi.iso2.servidor.operaciones.IOperacionEnCursoDAO;
import es.uclm.esi.iso2.servidor.operaciones.OperacionEnCursoService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU22 (DEC-052) sobre {@link OperacionesEnCurso}: peticiones de texto contra el
 * servicio real, con un DAO en memoria propio y un reloj fijo.
 */
class OperacionesEnCursoPruebasCU22Test {

    private ManejadorPeticiones manejador;

    /** DAO en memoria mínimo para estas pruebas. */
    private static final class DaoEnMemoria implements IOperacionEnCursoDAO {
        private final Map<Long, OperacionEnCurso> filas = new TreeMap<>();
        private long siguiente = 1;

        @Override
        public OperacionEnCurso insertar(OperacionEnCurso operacion) {
            OperacionEnCurso guardada = operacion.conId(siguiente++);
            filas.put(guardada.id(), guardada);
            return guardada;
        }

        @Override
        public Optional<OperacionEnCurso> buscarPorId(long id) {
            return Optional.ofNullable(filas.get(id));
        }

        @Override
        public List<OperacionEnCurso> listarEnCurso(String idUsuario, TipoOperacion tipo, LocalDateTime ahora) {
            List<OperacionEnCurso> lista = new ArrayList<>();
            for (OperacionEnCurso o : filas.values()) {
                if (o.idUsuario().equals(idUsuario) && o.enCurso() && !o.caducada(ahora)
                        && (tipo == null || o.tipo() == tipo)) {
                    lista.add(o);
                }
            }
            return lista;
        }

        @Override
        public boolean actualizar(OperacionEnCurso operacion) {
            filas.put(operacion.id(), operacion);
            return true;
        }
    }

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
        manejador = new ManejadorPeticiones();
        OperacionesEnCurso.registrar(manejador, new OperacionEnCursoService(new DaoEnMemoria(), List.of(), reloj));
    }

    @Test
    @DisplayName("CP-CU22-122: GUARDAR_OPERACION y luego RECUPERAR_OPERACION devuelven la misma operación (CEV-26, CEV-27)")
    void guardarYRecuperar() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("citas", "15,2,2026-12-10T09:30,20\n16,,,30");
        String guardada = manejador.atender(
                ProtocoloOperaciones.peticionGuardar("recepcion1", null, TipoOperacion.REPROGRAMAR_CITAS, datos));
        assertTrue(guardada.startsWith("OK;"), guardada);
        OperacionEnCurso o = ProtocoloOperaciones.operacionDesdeCampos(Respuesta.leer(guardada).datos());
        assertEquals(EstadoOperacion.EN_CURSO, o.estado());
        assertEquals(datos, o.datos());

        String recuperada = manejador.atender(ProtocoloOperaciones.peticionRecuperar("recepcion1", o.id()));
        assertEquals(guardada, recuperada);
    }

    @Test
    @DisplayName("CP-CU22-159: argumentos de menos o de más → ERROR;PETICION_NO_VALIDA (CEI-25)")
    void numeroDeArgumentos() {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("RECUPERAR_OPERACION;recepcion1"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("RECUPERAR_OPERACION;recepcion1;1;2"));
    }

    @Test
    @DisplayName("CP-CU22-160: id vacío → CAMPO_OBLIGATORIO;id e id no numérico → CAMPO_NO_VALIDO;id (CEI-26, CEI-27)")
    void idDeLaPeticion() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;id", manejador.atender("RECUPERAR_OPERACION;recepcion1;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;id", manejador.atender("RECUPERAR_OPERACION;recepcion1;abc"));
    }
}
