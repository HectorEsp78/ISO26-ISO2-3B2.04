package es.uclm.esi.iso2.servidor.informes;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.dominio.ValidadorInforme;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de las reglas de CU09 con H2, las pruebas de ejemplo y almacén y aviso simulados.
 * «Ahora» es el 26/11/2026 a las 10:00. Pruebas de ejemplo: 1 y 2 realizadas de MEDICO1, 3
 * cancelada de MEDICO1 y 4 realizada de OTRO_MEDICO.
 */
class InformeServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 26, 10, 0);
    private static final byte[] PNG = {1, 2, 3, 4, 5};

    private InformeDAO dao;
    private AlmacenImagenesEnMemoria almacen;
    private List<String> avisos;
    private InformeService servicio;

    @BeforeEach
    void preparar() {
        dao = new InformeDAO(BaseDatosInformes.nueva());
        almacen = new AlmacenImagenesEnMemoria();
        avisos = new ArrayList<>();
        servicio = crear(almacen, (dni, id) -> avisos.add(dni + ":" + id));
    }

    private InformeService crear(IAlmacenImagenes almacenImagenes, INotificador notificador) {
        Clock reloj = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
        return new InformeService(dao, new PruebasSimuladas(), notificador, almacenImagenes, reloj);
    }

    private static void esperaError(CodigoError codigo, String detalle, Runnable accion) {
        InformeException e = assertThrows(InformeException.class, accion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    // ---- Crear ----

    @Test
    void creaUnInformeBorrador() {
        Informe informe = servicio.crearInforme(" MEDICO1 ", 1L, "  Sin hallazgos  ", "Normal");

        assertEquals(1, informe.idPrueba());
        assertEquals("12345678Z", informe.dni());
        assertEquals("MEDICO1", informe.idMedico());
        assertEquals("Sin hallazgos", informe.hallazgos());
        assertEquals(EstadoInforme.BORRADOR, informe.estado());
        assertEquals(AHORA, informe.fechaCreacion());
        assertNull(informe.fechaFinalizacion());
        assertEquals(informe, servicio.obtenerInforme("MEDICO1", informe.id()));
    }

    @Test
    void crearRechazaDatosIncorrectos() {
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "medico", () -> servicio.crearInforme(" ", 1L, "a", "b"));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "medico", () -> servicio.crearInforme(null, 1L, "a", "b"));
        esperaError(CodigoError.CAMPO_NO_VALIDO, "medico", () -> servicio.crearInforme("M".repeat(21), 1L, "a", "b"));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "idPrueba", () -> servicio.crearInforme("MEDICO1", null, "a", "b"));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "hallazgos", () -> servicio.crearInforme("MEDICO1", 1L, " ", "b"));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "conclusion", () -> servicio.crearInforme("MEDICO1", 1L, "a", null));
        esperaError(CodigoError.CAMPO_NO_VALIDO, "hallazgos", () -> servicio.crearInforme("MEDICO1", 1L,
                "x".repeat(ValidadorInforme.MAX_HALLAZGOS + 1), "b"));
        esperaError(CodigoError.CAMPO_NO_VALIDO, "conclusion", () -> servicio.crearInforme("MEDICO1", 1L, "a",
                "x".repeat(ValidadorInforme.MAX_CONCLUSION + 1)));
        assertTrue(servicio.buscarInformes("MEDICO1", null, null, null, null, null).isEmpty());
    }

    @Test
    void crearCompruebaLaPrueba() {
        esperaError(CodigoError.PRUEBA_NO_ENCONTRADA, null, () -> servicio.crearInforme("MEDICO1", 99L, "a", "b"));
        esperaError(CodigoError.PRUEBA_NO_REALIZADA, null, () -> servicio.crearInforme("MEDICO1", 3L, "a", "b"));
        esperaError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> servicio.crearInforme("MEDICO1", 4L, "a", "b"));
    }

    @Test
    void soloUnInformePorPrueba() {
        Informe primero = servicio.crearInforme("MEDICO1", 1L, "a", "b");

        esperaError(CodigoError.INFORME_YA_EXISTE, String.valueOf(primero.id()),
                () -> servicio.crearInforme("MEDICO1", 1L, "c", "d"));
    }

    // ---- Editar ----

    @Test
    void editaUnBorrador() {
        Informe informe = servicio.crearInforme("MEDICO1", 1L, "a", "b");

        Informe editado = servicio.editarInforme("MEDICO1", informe.id(), " nuevos ", "nueva");

        assertEquals("nuevos", editado.hallazgos());
        assertEquals(editado, servicio.obtenerInforme("MEDICO1", informe.id()));
    }

    @Test
    void editarRechazaLoQueNoSePuedeEditar() {
        Informe informe = servicio.crearInforme("MEDICO1", 1L, "a", "b");

        esperaError(CodigoError.CAMPO_OBLIGATORIO, "idInforme", () -> servicio.editarInforme("MEDICO1", null, "a", "b"));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "hallazgos",
                () -> servicio.editarInforme("MEDICO1", informe.id(), "", "b"));
        esperaError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.editarInforme("MEDICO1", 99L, "a", "b"));
        esperaError(CodigoError.INFORME_NO_ENCONTRADO, null,
                () -> servicio.editarInforme("OTRO_MEDICO", informe.id(), "a", "b"));

        servicio.finalizarInforme("MEDICO1", informe.id());
        esperaError(CodigoError.INFORME_NO_EDITABLE, null,
                () -> servicio.editarInforme("MEDICO1", informe.id(), "otro", "otra"));
        assertEquals("a", servicio.obtenerInforme("MEDICO1", informe.id()).hallazgos());
    }

    @Test
    void editarFallaSiAlguienLoFinalizoEntreLaLecturaYLaEscritura() {
        Informe informe = servicio.crearInforme("MEDICO1", 1L, "a", "b");
        // Un DAO que lee el informe como borrador, pero lo finaliza antes de actualizar (concurrencia)
        InformeDAO concurrente = new InformeDAO(BaseDatosInformes.nueva()) {
            @Override
            public boolean actualizarTextosSiBorrador(long id, String hallazgos, String conclusion) {
                dao.finalizarSiBorrador(id, AHORA);
                return dao.actualizarTextosSiBorrador(id, hallazgos, conclusion);
            }

            @Override
            public java.util.Optional<Informe> buscarPorId(long id) {
                return dao.buscarPorId(id);
            }
        };
        InformeService otro = new InformeService(concurrente, new PruebasSimuladas(),
                (dni, id) -> { }, almacen);

        esperaError(CodigoError.INFORME_NO_EDITABLE, null,
                () -> otro.editarInforme("MEDICO1", informe.id(), "nuevo", "nueva"));
        assertEquals("a", dao.buscarPorId(informe.id()).orElseThrow().hallazgos());
    }

    // ---- Finalizar ----

    @Test
    void finalizaYAvisaAlPaciente() {
        Informe informe = servicio.crearInforme("MEDICO1", 1L, "a", "b");

        Informe finalizado = servicio.finalizarInforme("MEDICO1", informe.id());

        assertEquals(EstadoInforme.FINALIZADO, finalizado.estado());
        assertEquals(AHORA, finalizado.fechaFinalizacion());
        assertEquals(finalizado, servicio.obtenerInforme("MEDICO1", informe.id()));
        assertEquals(List.of("12345678Z:" + informe.id()), avisos);
    }

    @Test
    void noSePuedeFinalizarDosVecesNiUnInformeAjeno() {
        Informe informe = servicio.crearInforme("MEDICO1", 1L, "a", "b");
        servicio.finalizarInforme("MEDICO1", informe.id());

        esperaError(CodigoError.INFORME_NO_EDITABLE, null, () -> servicio.finalizarInforme("MEDICO1", informe.id()));
        esperaError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.finalizarInforme("OTRO_MEDICO", informe.id()));
        esperaError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.finalizarInforme("MEDICO1", 99L));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "idInforme", () -> servicio.finalizarInforme("MEDICO1", null));
        assertEquals(1, avisos.size());
    }

    @Test
    void siFallaElAvisoElInformeQuedaFinalizado() {
        InformeService conAvisoRoto = crear(almacen, (dni, id) -> {
            throw new IllegalStateException("sin servicio de avisos");
        });
        Informe informe = conAvisoRoto.crearInforme("MEDICO1", 1L, "a", "b");

        Informe finalizado = conAvisoRoto.finalizarInforme("MEDICO1", informe.id());

        assertEquals(EstadoInforme.FINALIZADO, finalizado.estado());
        assertEquals(EstadoInforme.FINALIZADO, conAvisoRoto.obtenerInforme("MEDICO1", informe.id()).estado());
    }

    // ---- Buscar y obtener ----

    @Test
    void buscaSoloLosInformesDelMedico() {
        Informe uno = servicio.crearInforme("MEDICO1", 1L, "a", "b");
        Informe dos = servicio.crearInforme("MEDICO1", 2L, "c", "d");
        servicio.finalizarInforme("MEDICO1", dos.id());
        servicio.crearInforme("OTRO_MEDICO", 4L, "e", "f");

        assertEquals(List.of(dos.id(), uno.id()), ids(servicio.buscarInformes("MEDICO1", "", null, null, null, null)));
        assertEquals(List.of(uno.id()), ids(servicio.buscarInformes("MEDICO1", " 12345678Z ", null, null, null, null)));
        assertEquals(List.of(dos.id()), ids(servicio.buscarInformes("MEDICO1", null, 2L, null, null, null)));
        assertEquals(List.of(dos.id()),
                ids(servicio.buscarInformes("MEDICO1", null, null, null, null, EstadoInforme.FINALIZADO)));
        LocalDate hoy = AHORA.toLocalDate();
        assertEquals(2, servicio.buscarInformes("MEDICO1", null, null, hoy, hoy, null).size());
        assertTrue(servicio.buscarInformes("MEDICO1", null, null, hoy.plusDays(1), null, null).isEmpty());
        assertEquals(1, servicio.buscarInformes("OTRO_MEDICO", null, null, null, null, null).size());
    }

    @Test
    void buscarRechazaUnRangoDeFechasInvertido() {
        LocalDate hoy = AHORA.toLocalDate();
        esperaError(CodigoError.CAMPO_NO_VALIDO, "hasta",
                () -> servicio.buscarInformes("MEDICO1", null, null, hoy, hoy.minusDays(1), null));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "medico",
                () -> servicio.buscarInformes("", null, null, null, null, null));
    }

    @Test
    void obtenerRechazaInformesInexistentesOAjenos() {
        Informe informe = servicio.crearInforme("MEDICO1", 1L, "a", "b");

        esperaError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.obtenerInforme("MEDICO1", 99L));
        esperaError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.obtenerInforme("OTRO_MEDICO", informe.id()));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "idInforme", () -> servicio.obtenerInforme("MEDICO1", null));
    }

    // ---- Imágenes ----

    @Test
    void adjuntaListaYObtieneUnaImagen() {
        ImagenDiagnostica imagen = servicio.adjuntarImagen("MEDICO1", 1L, " torax.png ", FormatoImagen.PNG, PNG);

        assertEquals("torax.png", imagen.nombre());
        assertEquals(PNG.length, imagen.tamano());
        assertEquals(AHORA, imagen.fechaAlta());
        assertEquals(List.of(imagen), servicio.listarImagenes("MEDICO1", 1L));
        assertTrue(servicio.listarImagenes("MEDICO1", 2L).isEmpty());

        ImagenConContenido leida = servicio.obtenerImagen("MEDICO1", imagen.id());
        assertEquals(imagen, leida.imagen());
        assertArrayEquals(PNG, leida.contenido());
    }

    @Test
    void adjuntarRechazaImagenesNoValidas() {
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "nombre",
                () -> servicio.adjuntarImagen("MEDICO1", 1L, " ", FormatoImagen.PNG, PNG));
        esperaError(CodigoError.CAMPO_NO_VALIDO, "nombre",
                () -> servicio.adjuntarImagen("MEDICO1", 1L, "../x.png", FormatoImagen.PNG, PNG));
        esperaError(CodigoError.IMAGEN_FORMATO_NO_VALIDO, null,
                () -> servicio.adjuntarImagen("MEDICO1", 1L, "x.gif", null, PNG));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "contenido",
                () -> servicio.adjuntarImagen("MEDICO1", 1L, "x.png", FormatoImagen.PNG, new byte[0]));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "contenido",
                () -> servicio.adjuntarImagen("MEDICO1", 1L, "x.png", FormatoImagen.PNG, null));
        esperaError(CodigoError.IMAGEN_DEMASIADO_GRANDE, null, () -> servicio.adjuntarImagen("MEDICO1", 1L, "x.png",
                FormatoImagen.PNG, new byte[ValidadorInforme.TAMANO_MAXIMO + 1]));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "idPrueba",
                () -> servicio.adjuntarImagen("MEDICO1", null, "x.png", FormatoImagen.PNG, PNG));
        assertTrue(servicio.listarImagenes("MEDICO1", 1L).isEmpty());
    }

    @Test
    void adjuntarYListarCompruebanLaPrueba() {
        esperaError(CodigoError.PRUEBA_NO_ENCONTRADA, null,
                () -> servicio.adjuntarImagen("MEDICO1", 99L, "x.png", FormatoImagen.PNG, PNG));
        esperaError(CodigoError.PRUEBA_NO_REALIZADA, null,
                () -> servicio.adjuntarImagen("MEDICO1", 3L, "x.png", FormatoImagen.PNG, PNG));
        esperaError(CodigoError.PRUEBA_NO_PERMITIDA, null,
                () -> servicio.adjuntarImagen("MEDICO1", 4L, "x.png", FormatoImagen.PNG, PNG));
        esperaError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> servicio.listarImagenes("MEDICO1", 4L));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "idPrueba", () -> servicio.listarImagenes("MEDICO1", null));
    }

    @Test
    void siFallaElAlmacenNoQuedaLaFilaEnLaBaseDeDatos() {
        IAlmacenImagenes roto = new IAlmacenImagenes() {
            @Override
            public void guardar(long idImagen, FormatoImagen formato, byte[] contenido) {
                throw new IllegalStateException("disco lleno");
            }

            @Override
            public byte[] leer(long idImagen, FormatoImagen formato) {
                throw new IllegalStateException();
            }
        };
        InformeService conAlmacenRoto = crear(roto, (dni, id) -> { });

        assertThrows(IllegalStateException.class,
                () -> conAlmacenRoto.adjuntarImagen("MEDICO1", 1L, "x.png", FormatoImagen.PNG, PNG));
        assertTrue(dao.listarImagenes(1).isEmpty());
    }

    @Test
    void obtenerImagenConFicheroPerdidoOAjena() {
        ImagenDiagnostica imagen = servicio.adjuntarImagen("MEDICO1", 1L, "x.png", FormatoImagen.PNG, PNG);

        esperaError(CodigoError.IMAGEN_NO_DISPONIBLE, null, () -> servicio.obtenerImagen("MEDICO1", 99L));
        esperaError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> servicio.obtenerImagen("OTRO_MEDICO", imagen.id()));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, "idImagen", () -> servicio.obtenerImagen("MEDICO1", null));

        almacen.borrar(imagen.id(), FormatoImagen.PNG);
        esperaError(CodigoError.IMAGEN_NO_DISPONIBLE, null, () -> servicio.obtenerImagen("MEDICO1", imagen.id()));
        // El resto de la consulta sigue funcionando (FA-09)
        assertEquals(List.of(imagen), servicio.listarImagenes("MEDICO1", 1L));
    }

    private static List<Long> ids(List<Informe> informes) {
        return informes.stream().map(Informe::id).toList();
    }
}
