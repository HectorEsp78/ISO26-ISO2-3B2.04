package es.uclm.esi.iso2.servidor.informes;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.EstadoPrueba;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.dominio.ValidadorInforme;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.pruebas.DatosPrueba;
import es.uclm.esi.iso2.servidor.pruebas.IConsultaPruebas;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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

    @Nested
    @DisplayName("CU09 — Casos de prueba Each Use y Valores Límite (InformeService)")
    class CasosEachUseCu09 {

        @Test
        @DisplayName("CP-CU09-07: Crear informe nominal válido en estado BORRADOR (CEV-7, CEV-8, CEV-9, AVL-V11)")
        void cpCu0907CrearInformeNominal() {
            Informe informe = servicio.crearInforme(" MEDICO1 ", 1L, "  Sin hallazgos; OK\nL2  ", "Normal");

            assertEquals(1L, informe.idPrueba());
            assertEquals("12345678Z", informe.dni());
            assertEquals("MEDICO1", informe.idMedico());
            assertEquals("Sin hallazgos; OK\nL2", informe.hallazgos());
            assertEquals("Normal", informe.conclusion());
            assertEquals(EstadoInforme.BORRADOR, informe.estado());
            assertEquals(AHORA, informe.fechaCreacion());
            assertNull(informe.fechaFinalizacion());
            assertEquals(informe, servicio.obtenerInforme("MEDICO1", informe.id()));
        }

        @Test
        @DisplayName("CP-CU09-08: Crear informe con límites inferiores idMedico=1 car. y textos=1 car. (AVL-V9, AVL-V1, AVL-V3)")
        void cpCu0908CrearInformeLimitesInferiores() {
            IConsultaPruebas pruebasUnCar = id -> new DatosPrueba(1L, "12345678Z", "M", EstadoPrueba.REALIZADA);
            Clock reloj = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
            InformeService s = new InformeService(dao, pruebasUnCar, (d, i) -> { }, almacen, reloj);

            Informe informe = s.crearInforme("M", 1L, "h", "c");
            assertEquals("M", informe.idMedico());
            assertEquals("h", informe.hallazgos());
            assertEquals("c", informe.conclusion());
            assertEquals(EstadoInforme.BORRADOR, informe.estado());
        }

        @Test
        @DisplayName("CP-CU09-09: Crear informe con límites superiores idMedico=20 car., hallazgos=4000, conclusion=1000 (AVL-V10, AVL-V2, AVL-V4)")
        void cpCu0909CrearInformeLimitesSuperiores() {
            String medico20 = "M".repeat(20);
            IConsultaPruebas pruebas20 = id -> new DatosPrueba(1L, "12345678Z", medico20, EstadoPrueba.REALIZADA);
            Clock reloj = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
            InformeService s = new InformeService(dao, pruebas20, (d, i) -> { }, almacen, reloj);

            String h4000 = "h".repeat(ValidadorInforme.MAX_HALLAZGOS);
            String c1000 = "c".repeat(ValidadorInforme.MAX_CONCLUSION);
            Informe informe = s.crearInforme(medico20, 1L, h4000, c1000);
            assertEquals(medico20, informe.idMedico());
            assertEquals(4000, informe.hallazgos().length());
            assertEquals(1000, informe.conclusion().length());
            assertEquals(EstadoInforme.BORRADOR, informe.estado());
        }

        @Test
        @DisplayName("CP-CU09-10: Editar informe BORRADOR conserva id, prueba, dni y fechaCreacion (CEV-10, CEV-11)")
        void cpCu0910EditarInformeBorrador() {
            Informe creado = servicio.crearInforme("MEDICO1", 1L, "Original", "Inicial");
            Informe editado = servicio.editarInforme("MEDICO1", creado.id(), "  Actualizado  ", "Nueva conclusión");

            assertEquals(creado.id(), editado.id());
            assertEquals(creado.idPrueba(), editado.idPrueba());
            assertEquals(creado.dni(), editado.dni());
            assertEquals(creado.fechaCreacion(), editado.fechaCreacion());
            assertEquals("Actualizado", editado.hallazgos());
            assertEquals("Nueva conclusión", editado.conclusion());
            assertEquals(EstadoInforme.BORRADOR, editado.estado());
        }

        @Test
        @DisplayName("CP-CU09-11: Finalizar informe BORRADOR asigna fechaFinalizacion y avisa a CU02 (CEV-10, CEV-11, CEV-12)")
        void cpCu0911FinalizarYAvisar() {
            Informe creado = servicio.crearInforme("MEDICO1", 1L, "Hallazgos", "Conclusión");
            Informe finalizado = servicio.finalizarInforme("MEDICO1", creado.id());

            assertEquals(EstadoInforme.FINALIZADO, finalizado.estado());
            assertEquals(AHORA, finalizado.fechaFinalizacion());
            assertEquals(List.of("12345678Z:" + creado.id()), avisos);
        }

        @Test
        @DisplayName("CP-CU09-12: Finalizar informe con fallo en CU02 deja el informe FINALIZADO igualmente (CEV-13, FA-11)")
        void cpCu0912FinalizarConNotificadorCaido() {
            InformeService conFallo = crear(almacen, (dni, id) -> {
                throw new RuntimeException("CU02 no responde");
            });
            Informe creado = conFallo.crearInforme("MEDICO1", 1L, "Hallazgos", "Conclusión");
            Informe finalizado = conFallo.finalizarInforme("MEDICO1", creado.id());

            assertEquals(EstadoInforme.FINALIZADO, finalizado.estado());
            assertEquals(AHORA, finalizado.fechaFinalizacion());
            assertEquals(EstadoInforme.FINALIZADO, conFallo.obtenerInforme("MEDICO1", creado.id()).estado());
        }

        @Test
        @DisplayName("CP-CU09-13: Buscar sin filtros devuelve solo informes del médico en orden descendente y obtener devuelve propio (CEV-14, CEV-16, CEV-18, CEV-20, CEV-23)")
        void cpCu0913BuscarSinFiltrosYObtener() {
            Informe primero = servicio.crearInforme("MEDICO1", 1L, "h1", "c1");
            Informe segundo = servicio.crearInforme("MEDICO1", 2L, "h2", "c2");
            servicio.crearInforme("OTRO_MEDICO", 4L, "h4", "c4");

            List<Informe> encontrados = servicio.buscarInformes("MEDICO1", null, null, null, null, null);
            assertEquals(List.of(segundo.id(), primero.id()), ids(encontrados));
            assertEquals(primero, servicio.obtenerInforme("MEDICO1", primero.id()));
        }

        @Test
        @DisplayName("CP-CU09-14: Buscar combinando DNI en minúsculas/espacios, idPrueba, desde<hasta y estado BORRADOR (CEV-15, CEV-17, CEV-19, CEV-21)")
        void cpCu0914BuscarConFiltrosCombinadosYDniNormalizado() {
            Informe primero = servicio.crearInforme("MEDICO1", 1L, "h1", "c1");
            Informe segundo = servicio.crearInforme("MEDICO1", 2L, "h2", "c2");
            servicio.finalizarInforme("MEDICO1", segundo.id());
            LocalDate hoy = AHORA.toLocalDate();

            List<Informe> encontrados = servicio.buscarInformes("MEDICO1", " 12345678z ", 1L,
                    hoy.minusDays(1), hoy.plusDays(1), EstadoInforme.BORRADOR);
            assertEquals(List.of(primero.id()), ids(encontrados));
        }

        @Test
        @DisplayName("CP-CU09-15: Buscar con desde==hasta y estado FINALIZADO incluye día completo (AVL-V12, CEV-22)")
        void cpCu0915BuscarMismoDiaFinalizado() {
            servicio.crearInforme("MEDICO1", 1L, "h1", "c1");
            Informe segundo = servicio.crearInforme("MEDICO1", 2L, "h2", "c2");
            servicio.finalizarInforme("MEDICO1", segundo.id());
            LocalDate hoy = AHORA.toLocalDate();

            List<Informe> encontrados = servicio.buscarInformes("MEDICO1", null, null, hoy, hoy,
                    EstadoInforme.FINALIZADO);
            assertEquals(List.of(segundo.id()), ids(encontrados));
        }

        @Test
        @DisplayName("CP-CU09-16: Buscar solo con desde posterior devuelve lista vacía (AVL-V13, CEV-24, FA-05)")
        void cpCu0916BuscarSinCoincidencias() {
            servicio.crearInforme("MEDICO1", 1L, "h1", "c1");
            LocalDate manana = AHORA.toLocalDate().plusDays(1);

            assertTrue(servicio.buscarInformes("MEDICO1", null, null, manana, null, null).isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-17: Adjuntar, listar y obtener imagen PNG en disco (CEV-25, CEV-3, CEV-5, CEV-6, CEV-26)")
        void cpCu0917AdjuntarListarYObtenerEnDisco(@TempDir Path carpeta) {
            InformeService conDisco = crear(new AlmacenImagenesEnDisco(carpeta), (d, i) -> { });
            ImagenDiagnostica img = conDisco.adjuntarImagen("MEDICO1", 1L, " torax.png ", FormatoImagen.PNG, PNG);

            assertEquals("torax.png", img.nombre());
            assertEquals(FormatoImagen.PNG, img.formato());
            assertEquals(PNG.length, img.tamano());
            assertTrue(Files.exists(carpeta.resolve(img.id() + ".png")));
            assertEquals(List.of(img), conDisco.listarImagenes("MEDICO1", 1L));
            ImagenConContenido leida = conDisco.obtenerImagen("MEDICO1", img.id());
            assertEquals(img, leida.imagen());
            assertArrayEquals(PNG, leida.contenido());
        }

        @Test
        @DisplayName("CP-CU09-18: Adjuntar imágenes JPG en límites 1 byte y 5 MB y listar prueba vacía (AVL-V7, AVL-V8, AVL-V14)")
        void cpCu0918AdjuntarLimitesTamanoYListarVacia() {
            byte[] uno = new byte[] {42};
            byte[] cincoMb = new byte[ValidadorInforme.TAMANO_MAXIMO];
            ImagenDiagnostica imgMin = servicio.adjuntarImagen("MEDICO1", 1L, "min.jpg", FormatoImagen.JPG, uno);
            ImagenDiagnostica imgMax = servicio.adjuntarImagen("MEDICO1", 1L, "max.jpg", FormatoImagen.JPG, cincoMb);

            assertEquals(1, imgMin.tamano());
            assertEquals(ValidadorInforme.TAMANO_MAXIMO, imgMax.tamano());
            assertEquals(List.of(imgMin, imgMax), servicio.listarImagenes("MEDICO1", 1L));
            assertTrue(servicio.listarImagenes("MEDICO1", 2L).isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-21..24: Crear informe con hallazgos o conclusión inválidos no persiste nada")
        void cpCu0921A24CrearConTextosInvalidosNoPersiste() {
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "hallazgos", () -> servicio.crearInforme("MEDICO1", 1L, " ", "c"));
            esperaError(CodigoError.CAMPO_NO_VALIDO, "hallazgos",
                    () -> servicio.crearInforme("MEDICO1", 1L, "a".repeat(4001), "c"));
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "conclusion", () -> servicio.crearInforme("MEDICO1", 1L, "h", ""));
            esperaError(CodigoError.CAMPO_NO_VALIDO, "conclusion",
                    () -> servicio.crearInforme("MEDICO1", 1L, "h", "a".repeat(1001)));
            assertTrue(servicio.buscarInformes("MEDICO1", null, null, null, null, null).isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-25..31: Adjuntar imagen con nombre, formato o tamaño inválidos rechaza sin guardar")
        void cpCu0925A31AdjuntarImagenInvalida() {
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "nombre",
                    () -> servicio.adjuntarImagen("MEDICO1", 1L, " ", FormatoImagen.PNG, PNG));
            esperaError(CodigoError.CAMPO_NO_VALIDO, "nombre",
                    () -> servicio.adjuntarImagen("MEDICO1", 1L, "../rx.png", FormatoImagen.PNG, PNG));
            esperaError(CodigoError.CAMPO_NO_VALIDO, "nombre",
                    () -> servicio.adjuntarImagen("MEDICO1", 1L, "dir\\rx.png", FormatoImagen.PNG, PNG));
            esperaError(CodigoError.CAMPO_NO_VALIDO, "nombre",
                    () -> servicio.adjuntarImagen("MEDICO1", 1L, "a".repeat(101), FormatoImagen.PNG, PNG));
            esperaError(CodigoError.IMAGEN_FORMATO_NO_VALIDO, null,
                    () -> servicio.adjuntarImagen("MEDICO1", 1L, "rx.gif", null, PNG));
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "contenido",
                    () -> servicio.adjuntarImagen("MEDICO1", 1L, "rx.png", FormatoImagen.PNG, null));
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "contenido",
                    () -> servicio.adjuntarImagen("MEDICO1", 1L, "rx.png", FormatoImagen.PNG, new byte[0]));
            esperaError(CodigoError.IMAGEN_DEMASIADO_GRANDE, null, () -> servicio.adjuntarImagen("MEDICO1", 1L,
                    "rx.png", FormatoImagen.PNG, new byte[ValidadorInforme.TAMANO_MAXIMO + 1]));
            assertTrue(servicio.listarImagenes("MEDICO1", 1L).isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-32..34: Crear informe con idMedico nulo/largo o idPrueba nulo (CEI-7, AVL-I6, CEI-8)")
        void cpCu0932A34CrearConMedicoOPruebaInvalidos() {
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "medico", () -> servicio.crearInforme(null, 1L, "h", "c"));
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "medico", () -> servicio.crearInforme("   ", 1L, "h", "c"));
            esperaError(CodigoError.CAMPO_NO_VALIDO, "medico",
                    () -> servicio.crearInforme("M".repeat(21), 1L, "h", "c"));
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "idPrueba", () -> servicio.crearInforme("MEDICO1", null, "h", "c"));
        }

        @Test
        @DisplayName("CP-CU09-36..39: Precondiciones de prueba inexistente, no realizada, ajena y duplicada (CEI-9..12)")
        void cpCu0936A39PrecondicionesCreacion() {
            esperaError(CodigoError.PRUEBA_NO_ENCONTRADA, null, () -> servicio.crearInforme("MEDICO1", 99L, "h", "c"));
            esperaError(CodigoError.PRUEBA_NO_REALIZADA, null, () -> servicio.crearInforme("MEDICO1", 3L, "h", "c"));
            esperaError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> servicio.crearInforme("MEDICO1", 4L, "h", "c"));

            Informe primero = servicio.crearInforme("MEDICO1", 1L, "h", "c");
            esperaError(CodigoError.INFORME_YA_EXISTE, String.valueOf(primero.id()),
                    () -> servicio.crearInforme("MEDICO1", 1L, "otro", "otra"));
        }

        @Test
        @DisplayName("CP-CU09-40..45: Edición, finalización y consulta con id nulo, inexistente, ajeno, finalizado o textos inválidos")
        void cpCu0940A45EdicionFinalizacionConsultaInvalidas() {
            Informe creado = servicio.crearInforme("MEDICO1", 1L, "a", "b");

            // CP-CU09-40: idInforme null
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "idInforme", () -> servicio.editarInforme("MEDICO1", null, "x", "y"));
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "idInforme", () -> servicio.finalizarInforme("MEDICO1", null));
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "idInforme", () -> servicio.obtenerInforme("MEDICO1", null));

            // CP-CU09-41: informe inexistente
            esperaError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.editarInforme("MEDICO1", 99L, "x", "y"));
            esperaError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.finalizarInforme("MEDICO1", 99L));
            esperaError(CodigoError.INFORME_NO_ENCONTRADO, null, () -> servicio.obtenerInforme("MEDICO1", 99L));

            // CP-CU09-42: informe de otro médico
            esperaError(CodigoError.INFORME_NO_ENCONTRADO, null,
                    () -> servicio.editarInforme("OTRO_MEDICO", creado.id(), "x", "y"));
            esperaError(CodigoError.INFORME_NO_ENCONTRADO, null,
                    () -> servicio.finalizarInforme("OTRO_MEDICO", creado.id()));
            esperaError(CodigoError.INFORME_NO_ENCONTRADO, null,
                    () -> servicio.obtenerInforme("OTRO_MEDICO", creado.id()));

            // CP-CU09-45: edición con textos inválidos mantiene los originales intactos (FA-06)
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "hallazgos",
                    () -> servicio.editarInforme("MEDICO1", creado.id(), "", "b"));
            esperaError(CodigoError.CAMPO_NO_VALIDO, "conclusion",
                    () -> servicio.editarInforme("MEDICO1", creado.id(), "a", "x".repeat(1001)));
            Informe sinCambios = servicio.obtenerInforme("MEDICO1", creado.id());
            assertEquals("a", sinCambios.hallazgos());
            assertEquals("b", sinCambios.conclusion());

            // CP-CU09-43 y CP-CU09-44: finalizado no se edita ni finaliza dos veces
            servicio.finalizarInforme("MEDICO1", creado.id());
            esperaError(CodigoError.INFORME_NO_EDITABLE, null,
                    () -> servicio.editarInforme("MEDICO1", creado.id(), "nuevo", "nueva"));
            esperaError(CodigoError.INFORME_NO_EDITABLE, null,
                    () -> servicio.finalizarInforme("MEDICO1", creado.id()));
            assertEquals(1, avisos.size());
        }

        @Test
        @DisplayName("CP-CU09-46: Buscar con DNI de formato inválido devuelve CAMPO_NO_VALIDO (dni) (CEI-17)")
        void cpCu0946BuscarConDniInvalido() {
            esperaError(CodigoError.CAMPO_NO_VALIDO, "dni",
                    () -> servicio.buscarInformes("MEDICO1", "123", null, null, null, null));
        }

        @Test
        @DisplayName("CP-CU09-49: Buscar con rango invertido desde > hasta devuelve CAMPO_NO_VALIDO (hasta) (AVL-I8)")
        void cpCu0949BuscarConRangoInvertido() {
            LocalDate hoy = AHORA.toLocalDate();
            esperaError(CodigoError.CAMPO_NO_VALIDO, "hasta",
                    () -> servicio.buscarInformes("MEDICO1", null, null, hoy, hoy.minusDays(1), null));
        }

        @Test
        @DisplayName("CP-CU09-51..56: Errores en adjuntar, listar y obtener imágenes (no realizada, inexistente, ajena, fallo almacén, fichero ausente)")
        void cpCu0951A56ErroresImagenes() {
            // CP-CU09-51: prueba no realizada
            esperaError(CodigoError.PRUEBA_NO_REALIZADA, null,
                    () -> servicio.adjuntarImagen("MEDICO1", 3L, "rx.png", FormatoImagen.PNG, PNG));

            // CP-CU09-52: prueba inexistente o de otro médico
            esperaError(CodigoError.PRUEBA_NO_ENCONTRADA, null,
                    () -> servicio.adjuntarImagen("MEDICO1", 99L, "rx.png", FormatoImagen.PNG, PNG));
            esperaError(CodigoError.PRUEBA_NO_PERMITIDA, null,
                    () -> servicio.adjuntarImagen("MEDICO1", 4L, "rx.png", FormatoImagen.PNG, PNG));
            esperaError(CodigoError.PRUEBA_NO_ENCONTRADA, null, () -> servicio.listarImagenes("MEDICO1", 99L));
            esperaError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> servicio.listarImagenes("MEDICO1", 4L));

            // CP-CU09-53: fallo en almacén revierte fila en BD
            InformeService conFalloAlmacen = crear(new IAlmacenImagenes() {
                @Override
                public void guardar(long idImagen, FormatoImagen formato, byte[] contenido) {
                    throw new IllegalStateException("fallo de E/S");
                }

                @Override
                public byte[] leer(long idImagen, FormatoImagen formato) {
                    throw new IllegalStateException();
                }
            }, (d, i) -> { });
            assertThrows(IllegalStateException.class,
                    () -> conFalloAlmacen.adjuntarImagen("MEDICO1", 1L, "rx.png", FormatoImagen.PNG, PNG));
            assertTrue(dao.listarImagenes(1L).isEmpty());

            // CP-CU09-54, CP-CU09-55, CP-CU09-56: obtener imagen nula, inexistente, ajena y fichero ausente (FA-09)
            ImagenDiagnostica img = servicio.adjuntarImagen("MEDICO1", 1L, "rx.png", FormatoImagen.PNG, PNG);
            esperaError(CodigoError.CAMPO_OBLIGATORIO, "idImagen", () -> servicio.obtenerImagen("MEDICO1", null));
            esperaError(CodigoError.IMAGEN_NO_DISPONIBLE, null, () -> servicio.obtenerImagen("MEDICO1", 99L));
            esperaError(CodigoError.PRUEBA_NO_PERMITIDA, null, () -> servicio.obtenerImagen("OTRO_MEDICO", img.id()));

            almacen.borrar(img.id(), FormatoImagen.PNG);
            esperaError(CodigoError.IMAGEN_NO_DISPONIBLE, null, () -> servicio.obtenerImagen("MEDICO1", img.id()));
            assertEquals(List.of(img), servicio.listarImagenes("MEDICO1", 1L));
        }
    }
}
