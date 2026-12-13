package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosEstadisticas;
import es.uclm.esi.iso2.cliente.logica.GestorEstadisticasGlobalesCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoEstadisticas;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Controlador de la pantalla de CU21 (frontera PantallaEstadisticasGlobales). Solo muestra lo que devuelve
 * {@link GestorEstadisticasGlobalesCliente}; no contiene lógica (DEC-059, DEC-060 y DEC-136).
 */
public class PantallaEstadisticasGlobales {

    /** Las cuatro estadísticas, tal y como se eligen en la lista. */
    private enum Estadistica {
        SOLICITUDES("Solicitudes y adherencia"),
        ESPERAS("Tiempos de espera"),
        RECURSOS("Uso de recursos"),
        MEDICOS("Uso por médico");

        private final String nombre;

        Estadistica(String nombre) {
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    /** Primera opción del filtro: no restringe. */
    private static final TipoPrueba TODOS_LOS_TIPOS = new TipoPrueba(0, "Todos los tipos", 0);

    private static final String AYUDA = "Indica el periodo y pulsa «Consultar».";

    private final GestorEstadisticasGlobalesCliente gestor;
    private boolean tiposCargados;
    /** Líneas del uso de recursos que se muestran, para calcular el porcentaje de cada una. */
    private List<LineaUsoRecurso> usoActual = List.of();

    @FXML private ComboBox<Estadistica> comboEstadistica;
    @FXML private ComboBox<TipoPrueba> comboTipoPrueba;
    @FXML private TextField filtroDesde;
    @FXML private TextField filtroHasta;
    @FXML private Button botonConsultar;
    @FXML private Button botonLimpiar;
    @FXML private TableView<LineaSolicitudesMedico> tablaSolicitudes;
    @FXML private TableView<LineaEsperasMedico> tablaEsperas;
    @FXML private TableView<LineaUsoRecurso> tablaRecursos;
    @FXML private TableView<LineaUsoMedico> tablaMedicos;
    @FXML private Label mensaje;

    public PantallaEstadisticasGlobales(GestorEstadisticasGlobalesCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        crearColumnas();
        vaciarTablas();

        comboTipoPrueba.setConverter(conversor(TipoPrueba::nombre));
        comboTipoPrueba.getItems().setAll(TODOS_LOS_TIPOS);
        comboTipoPrueba.setValue(TODOS_LOS_TIPOS);

        comboEstadistica.getItems().setAll(Estadistica.values());
        comboEstadistica.setValue(Estadistica.SOLICITUDES);
        comboEstadistica.valueProperty().addListener((o, antes, ahora) -> cambiarEstadistica(ahora));

        cargarTipos(() -> informar(""));
    }

    private void crearColumnas() {
        columna(tablaSolicitudes, "Tipo de prueba", 230, LineaSolicitudesMedico::tipoPrueba);
        columna(tablaSolicitudes, "Total", 70, l -> String.valueOf(l.total()));
        columna(tablaSolicitudes, "Pendientes de citar", 145, l -> String.valueOf(l.pendientes()));
        columna(tablaSolicitudes, "Citadas", 80, l -> String.valueOf(l.citadas()));
        columna(tablaSolicitudes, "Realizadas", 95, l -> String.valueOf(l.realizadas()));
        columna(tablaSolicitudes, "Canceladas", 95, l -> String.valueOf(l.canceladas()));
        columna(tablaSolicitudes, "Adherencia", 110, l -> FormatosEstadisticas.porcentaje(l.adherencia()));

        columna(tablaEsperas, "Tipo de prueba", 200, LineaEsperasMedico::tipoPrueba);
        columna(tablaEsperas, "Prioridad", 95, l -> FormatosEstadisticas.prioridad(l.prioridad()));
        columna(tablaEsperas, "Hasta la cita", 130, l -> FormatosEstadisticas.espera(l.hastaCita()));
        columna(tablaEsperas, "Máxima", 80, l -> FormatosEstadisticas.esperaMaxima(l.hastaCita()));
        columna(tablaEsperas, "Hasta la prueba", 135, l -> FormatosEstadisticas.espera(l.hastaRealizacion()));
        columna(tablaEsperas, "Máxima", 80, l -> FormatosEstadisticas.esperaMaxima(l.hastaRealizacion()));
        columna(tablaEsperas, "Sin cita (hasta hoy)", 150, l -> FormatosEstadisticas.espera(l.sinCitar()));
        columna(tablaEsperas, "Máxima", 80, l -> FormatosEstadisticas.esperaMaxima(l.sinCitar()));

        columna(tablaRecursos, "Recurso", 260, LineaUsoRecurso::recurso);
        columna(tablaRecursos, "Citas", 90, l -> String.valueOf(l.citas()));
        columna(tablaRecursos, "Tiempo reservado", 160, l -> FormatosEstadisticas.duracion(l.minutos()));
        columna(tablaRecursos, "Parte del total", 140, l -> FormatosEstadisticas.porcentaje(l.porcentajeDe(usoActual)));

        columna(tablaMedicos, "Médico", 200, LineaUsoMedico::idMedico);
        columna(tablaMedicos, "Total", 70, l -> String.valueOf(l.total()));
        columna(tablaMedicos, "Pendientes de citar", 145, l -> String.valueOf(l.pendientes()));
        columna(tablaMedicos, "Citadas", 80, l -> String.valueOf(l.citadas()));
        columna(tablaMedicos, "Realizadas", 95, l -> String.valueOf(l.realizadas()));
        columna(tablaMedicos, "Canceladas", 95, l -> String.valueOf(l.canceladas()));
        columna(tablaMedicos, "Adherencia", 110, l -> FormatosEstadisticas.porcentaje(l.adherencia()));
    }

    private static <T> void columna(TableView<T> tabla, String titulo, double ancho, Function<T, String> valor) {
        TableColumn<T, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setSortable(false);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tabla.getColumns().add(c);
    }

    private static <T> StringConverter<T> conversor(Function<T, String> nombre) {
        return new StringConverter<>() {
            @Override
            public String toString(T valor) {
                return valor == null ? "" : nombre.apply(valor);
            }

            @Override
            public T fromString(String texto) {
                return null;
            }
        };
    }

    // ---- Filtros ----

    /**
     * Pide los tipos de prueba del filtro. Si falla, se puede consultar igualmente sin filtro y se
     * vuelve a intentar con la siguiente consulta.
     */
    private void cargarTipos(Runnable alTerminar) {
        TareaEstadisticas.ejecutar(gestor::tiposPrueba, this::ocupado, tipos -> {
            if (!tipos.exito()) {
                mostrarError(tipos);
                return;
            }
            comboTipoPrueba.getItems().setAll(TODOS_LOS_TIPOS);
            comboTipoPrueba.getItems().addAll(tipos.valor());
            comboTipoPrueba.setValue(TODOS_LOS_TIPOS);
            tiposCargados = true;
            alTerminar.run();
        });
    }

    /** Cambia la tabla; las fechas y el filtro se conservan. */
    private void cambiarEstadistica(Estadistica estadistica) {
        tablaSolicitudes.setVisible(estadistica == Estadistica.SOLICITUDES);
        tablaEsperas.setVisible(estadistica == Estadistica.ESPERAS);
        tablaRecursos.setVisible(estadistica == Estadistica.RECURSOS);
        tablaMedicos.setVisible(estadistica == Estadistica.MEDICOS);
        vaciarTablas();
        limpiarMarcas();
        informar("");
    }

    @FXML
    private void limpiar() {
        filtroDesde.clear();
        filtroHasta.clear();
        comboTipoPrueba.setValue(TODOS_LOS_TIPOS);
        vaciarTablas();
        limpiarMarcas();
        informar("");
    }

    private void vaciarTablas() {
        usoActual = List.of();
        for (TableView<?> tabla : List.of(tablaSolicitudes, tablaEsperas, tablaRecursos, tablaMedicos)) {
            tabla.getItems().clear();
            tabla.setPlaceholder(new Label(AYUDA));
        }
    }

    // ---- Consultas ----

    @FXML
    private void consultar() {
        String desde = filtroDesde.getText();
        String hasta = filtroHasta.getText();
        TipoPrueba tipo = comboTipoPrueba.getValue();
        Integer idTipo = tipo == null || tipo == TODOS_LOS_TIPOS ? null : Integer.valueOf(tipo.id());
        switch (comboEstadistica.getValue()) {
            case SOLICITUDES -> pedir(tablaSolicitudes, () -> gestor.solicitudes(desde, hasta, idTipo));
            case ESPERAS -> pedir(tablaEsperas, () -> gestor.esperas(desde, hasta, idTipo));
            case RECURSOS -> pedir(tablaRecursos, () -> gestor.recursos(desde, hasta, idTipo));
            case MEDICOS -> pedir(tablaMedicos, () -> gestor.medicos(desde, hasta, idTipo));
        }
    }

    private <T> void pedir(TableView<T> tabla, Supplier<ResultadoEstadisticas<List<T>>> estadistica) {
        TareaEstadisticas.ejecutar(estadistica, this::ocupado, resultado -> {
            limpiarMarcas();
            if (!resultado.exito()) {
                vaciarTablas();
                mostrarError(resultado);
                return;
            }
            if (tabla == tablaRecursos) {
                usoActual = resultado.valor().stream().map(LineaUsoRecurso.class::cast).toList();
            }
            tabla.setItems(FXCollections.observableArrayList(resultado.valor()));
            tabla.setPlaceholder(new Label(resultado.mensaje()));
            informar(resultado.mensaje());
            if (!tiposCargados) {
                cargarTipos(() -> informar(resultado.mensaje()));
            }
        });
    }

    // ---- Mensajes ----

    private void ocupado(boolean ocupado) {
        for (Control control : List.of(comboEstadistica, comboTipoPrueba, botonConsultar, botonLimpiar)) {
            control.setDisable(ocupado);
        }
        if (ocupado) {
            informar("Conectando con el servidor…");
        }
    }

    private void mostrarError(ResultadoEstadisticas<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
        resultado.campo().ifPresent(this::marcar);
    }

    private void marcar(String campo) {
        Control afectado = switch (campo) {
            case ProtocoloEstadisticas.CAMPO_DESDE -> filtroDesde;
            case ProtocoloEstadisticas.CAMPO_HASTA -> filtroHasta;
            case ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA -> comboTipoPrueba;
            default -> null;
        };
        if (afectado != null) {
            afectado.getStyleClass().add("campo-error");
            afectado.requestFocus();
        }
    }

    private void limpiarMarcas() {
        for (Control control : List.of(filtroDesde, filtroHasta, comboTipoPrueba)) {
            control.getStyleClass().remove("campo-error");
        }
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }
}
