package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosInformesOperativos;
import es.uclm.esi.iso2.cliente.logica.GestorInformesOperativosCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoInformesOperativos;
import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;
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
 * Controlador de la pantalla de CU16 (frontera PantallaInformesOperativos). Solo muestra lo que
 * devuelve {@link GestorInformesOperativosCliente}; no contiene lógica (DEC-059, DEC-060 y DEC-128).
 */
public class PantallaInformesOperativos {

    /** Los tres informes, tal y como se eligen en la lista. */
    private enum Informe {
        OCUPACION("Ocupación de las agendas"),
        ESPERAS("Tiempos de espera"),
        CANCELACIONES("Cancelaciones");

        private final String nombre;

        Informe(String nombre) {
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    /** Primera opción de cada filtro: no restringe. */
    private static final Recurso TODOS_LOS_RECURSOS = new Recurso(0, "Todos los recursos");
    private static final TipoPrueba TODOS_LOS_TIPOS = new TipoPrueba(0, "Todos los tipos", 0);

    private static final String AYUDA = "Indica el periodo y pulsa «Generar».";

    private final GestorInformesOperativosCliente gestor;
    private boolean catalogosCargados;

    @FXML private ComboBox<Informe> comboInforme;
    @FXML private Label etiquetaFiltro;
    @FXML private ComboBox<Recurso> comboRecurso;
    @FXML private ComboBox<TipoPrueba> comboTipoPrueba;
    @FXML private TextField filtroDesde;
    @FXML private TextField filtroHasta;
    @FXML private Button botonGenerar;
    @FXML private Button botonLimpiar;
    @FXML private TableView<LineaOcupacion> tablaOcupacion;
    @FXML private TableView<LineaEsperas> tablaEsperas;
    @FXML private TableView<LineaCancelaciones> tablaCancelaciones;
    @FXML private Label mensaje;

    public PantallaInformesOperativos(GestorInformesOperativosCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        crearColumnas();
        vaciarTablas();

        comboRecurso.setConverter(conversor(Recurso::nombre));
        comboRecurso.getItems().setAll(TODOS_LOS_RECURSOS);
        comboRecurso.setValue(TODOS_LOS_RECURSOS);
        comboTipoPrueba.setConverter(conversor(TipoPrueba::nombre));
        comboTipoPrueba.getItems().setAll(TODOS_LOS_TIPOS);
        comboTipoPrueba.setValue(TODOS_LOS_TIPOS);

        comboInforme.getItems().setAll(Informe.values());
        comboInforme.setValue(Informe.OCUPACION);
        comboInforme.valueProperty().addListener((o, antes, ahora) -> cambiarInforme(ahora));

        cargarCatalogos(() -> informar(""));
    }

    private void crearColumnas() {
        columna(tablaOcupacion, "Recurso", 220, LineaOcupacion::recurso);
        columna(tablaOcupacion, "Minutos disponibles", 160, l -> String.valueOf(l.minutosDisponibles()));
        columna(tablaOcupacion, "Minutos ocupados", 150, l -> String.valueOf(l.minutosOcupados()));
        columna(tablaOcupacion, "Ocupación", 190, FormatosInformesOperativos::ocupacion);
        columna(tablaOcupacion, "Citas fuera de agenda", 170, l -> String.valueOf(l.citasFueraDeAgenda()));

        columna(tablaEsperas, "Tipo de prueba", 220, LineaEsperas::tipoPrueba);
        columna(tablaEsperas, "Prioridad", 95, l -> FormatosInformesOperativos.prioridad(l.prioridad()));
        columna(tablaEsperas, "Asignadas", 90, l -> String.valueOf(l.asignadas().numero()));
        columna(tablaEsperas, "Media", 90, l -> FormatosInformesOperativos.esperaMedia(l.asignadas()));
        columna(tablaEsperas, "Máxima", 90, l -> FormatosInformesOperativos.esperaMaxima(l.asignadas()));
        columna(tablaEsperas, "En espera", 90, l -> String.valueOf(l.enEspera().numero()));
        columna(tablaEsperas, "Media hasta hoy", 130, l -> FormatosInformesOperativos.esperaMedia(l.enEspera()));
        columna(tablaEsperas, "Máxima hasta hoy", 140, l -> FormatosInformesOperativos.esperaMaxima(l.enEspera()));

        columna(tablaCancelaciones, "Tipo de prueba", 220, LineaCancelaciones::tipoPrueba);
        columna(tablaCancelaciones, "Citas", 65, l -> String.valueOf(l.totalCitas()));
        columna(tablaCancelaciones, "Canceladas", 95, l -> String.valueOf(l.canceladas()));
        columna(tablaCancelaciones, "Porcentaje", 95, l -> FormatosInformesOperativos.porcentaje(l.porcentaje()));
        columna(tablaCancelaciones, "Por el paciente", 125, l -> motivo(l, GrupoMotivo.PACIENTE));
        columna(tablaCancelaciones, "Por el médico", 115, l -> motivo(l, GrupoMotivo.MEDICO));
        columna(tablaCancelaciones, "Baja del paciente", 135, l -> motivo(l, GrupoMotivo.BAJA_PACIENTE));
        columna(tablaCancelaciones, "Otros motivos", 115, l -> motivo(l, GrupoMotivo.OTROS));
    }

    private static String motivo(LineaCancelaciones linea, GrupoMotivo grupo) {
        return String.valueOf(linea.porMotivo().get(grupo));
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
     * Pide los recursos y los tipos de prueba de los filtros. Si falla, los informes se pueden
     * generar igualmente sin filtro y se vuelve a intentar con el siguiente informe.
     */
    private void cargarCatalogos(Runnable alTerminar) {
        TareaInformesOperativos.ejecutar(gestor::recursos, this::ocupado, recursos -> {
            if (!recursos.exito()) {
                mostrarError(recursos);
                return;
            }
            TareaInformesOperativos.ejecutar(gestor::tiposPrueba, this::ocupado, tipos -> {
                if (!tipos.exito()) {
                    mostrarError(tipos);
                    return;
                }
                comboRecurso.getItems().setAll(TODOS_LOS_RECURSOS);
                comboRecurso.getItems().addAll(recursos.valor());
                comboRecurso.setValue(TODOS_LOS_RECURSOS);
                comboTipoPrueba.getItems().setAll(TODOS_LOS_TIPOS);
                comboTipoPrueba.getItems().addAll(tipos.valor());
                comboTipoPrueba.setValue(TODOS_LOS_TIPOS);
                catalogosCargados = true;
                alTerminar.run();
            });
        });
    }

    /** Cambia el filtro y la tabla; las fechas se conservan. */
    private void cambiarInforme(Informe informe) {
        boolean ocupacion = informe == Informe.OCUPACION;
        etiquetaFiltro.setText(ocupacion ? "Recurso" : "Tipo de prueba");
        comboRecurso.setVisible(ocupacion);
        comboTipoPrueba.setVisible(!ocupacion);
        tablaOcupacion.setVisible(ocupacion);
        tablaEsperas.setVisible(informe == Informe.ESPERAS);
        tablaCancelaciones.setVisible(informe == Informe.CANCELACIONES);
        vaciarTablas();
        limpiarMarcas();
        informar("");
    }

    @FXML
    private void limpiar() {
        filtroDesde.clear();
        filtroHasta.clear();
        comboRecurso.setValue(TODOS_LOS_RECURSOS);
        comboTipoPrueba.setValue(TODOS_LOS_TIPOS);
        vaciarTablas();
        limpiarMarcas();
        informar("");
    }

    private void vaciarTablas() {
        for (TableView<?> tabla : List.of(tablaOcupacion, tablaEsperas, tablaCancelaciones)) {
            tabla.getItems().clear();
            tabla.setPlaceholder(new Label(AYUDA));
        }
    }

    // ---- Informes ----

    @FXML
    private void generar() {
        String desde = filtroDesde.getText();
        String hasta = filtroHasta.getText();
        Recurso recurso = comboRecurso.getValue();
        TipoPrueba tipo = comboTipoPrueba.getValue();
        Integer idRecurso = recurso == TODOS_LOS_RECURSOS ? null : Integer.valueOf(recurso.id());
        Integer idTipo = tipo == TODOS_LOS_TIPOS ? null : Integer.valueOf(tipo.id());
        switch (comboInforme.getValue()) {
            case OCUPACION -> pedir(tablaOcupacion, () -> gestor.ocupacion(desde, hasta, idRecurso));
            case ESPERAS -> pedir(tablaEsperas, () -> gestor.esperas(desde, hasta, idTipo));
            case CANCELACIONES -> pedir(tablaCancelaciones, () -> gestor.cancelaciones(desde, hasta, idTipo));
        }
    }

    private <T> void pedir(TableView<T> tabla, Supplier<ResultadoInformesOperativos<List<T>>> informe) {
        TareaInformesOperativos.ejecutar(informe, this::ocupado, resultado -> {
            limpiarMarcas();
            if (!resultado.exito()) {
                vaciarTablas();
                mostrarError(resultado);
                return;
            }
            tabla.setItems(FXCollections.observableArrayList(resultado.valor()));
            tabla.setPlaceholder(new Label(resultado.mensaje()));
            informar(resultado.mensaje());
            if (!catalogosCargados) {
                cargarCatalogos(() -> informar(resultado.mensaje()));
            }
        });
    }

    // ---- Mensajes ----

    private void ocupado(boolean ocupado) {
        for (Control control : List.of(comboInforme, comboRecurso, comboTipoPrueba, botonGenerar, botonLimpiar)) {
            control.setDisable(ocupado);
        }
        if (ocupado) {
            informar("Conectando con el servidor…");
        }
    }

    private void mostrarError(ResultadoInformesOperativos<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
        resultado.campo().ifPresent(this::marcar);
    }

    private void marcar(String campo) {
        Control afectado = switch (campo) {
            case ProtocoloInformesOperativos.CAMPO_DESDE -> filtroDesde;
            case ProtocoloInformesOperativos.CAMPO_HASTA -> filtroHasta;
            case ProtocoloInformesOperativos.CAMPO_RECURSO -> comboRecurso;
            case ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA -> comboTipoPrueba;
            default -> null;
        };
        if (afectado != null) {
            afectado.getStyleClass().add("campo-error");
            afectado.requestFocus();
        }
    }

    private void limpiarMarcas() {
        for (Control control : List.of(filtroDesde, filtroHasta, comboRecurso, comboTipoPrueba)) {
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
