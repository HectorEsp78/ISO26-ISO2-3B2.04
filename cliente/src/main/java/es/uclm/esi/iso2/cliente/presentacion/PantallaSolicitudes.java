package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosSolicitudes;
import es.uclm.esi.iso2.cliente.logica.GestorSolicitudesCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoSolicitudes;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;
import javafx.stage.Window;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Controlador de las pantallas de CU06 (frontera de solicitud de prueba diagnóstica y de consulta
 * de las solicitudes del médico). Solo muestra lo que devuelve {@link GestorSolicitudesCliente}; no
 * contiene lógica (DEC-059, DEC-060 y DEC-081).
 */
public class PantallaSolicitudes {

    private static final String TODAS = "Todos los estados";

    private final GestorSolicitudesCliente gestor;
    private final Map<Integer, String> nombresTipo = new HashMap<>();

    @FXML private Label etiquetaMedico;
    @FXML private TextField campoDni;
    @FXML private ComboBox<TipoPrueba> comboTipo;
    @FXML private ComboBox<Prioridad> comboPrioridad;
    @FXML private TextArea areaIndicacion;
    @FXML private TextArea areaJustificacion;
    @FXML private Label labelPreparacion;
    @FXML private Label labelContraste;
    @FXML private Label labelConsentimiento;
    @FXML private Button botonRegistrar;
    @FXML private TextField filtroDni;
    @FXML private ComboBox<String> filtroEstado;
    @FXML private TextField filtroDesde;
    @FXML private TextField filtroHasta;
    @FXML private Button botonBuscar;
    @FXML private TableView<Solicitud> tabla;
    @FXML private Button botonDetalle;
    @FXML private Label mensaje;

    public PantallaSolicitudes(GestorSolicitudesCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        etiquetaMedico.setText("Médico: " + gestor.idMedico());

        comboTipo.setConverter(conversor(
                t -> t.nombre() + " (" + t.duracionMinutos() + " min)"));
        comboTipo.valueProperty().addListener((o, antes, ahora) -> actualizarRequisitos());
        comboPrioridad.setItems(FXCollections.observableArrayList(Prioridad.values()));
        comboPrioridad.setConverter(conversor(FormatosSolicitudes::aPantalla));

        filtroEstado.getItems().add(TODAS);
        for (EstadoSolicitud estado : EstadoSolicitud.values()) {
            filtroEstado.getItems().add(FormatosSolicitudes.aPantalla(estado));
        }
        filtroEstado.getSelectionModel().select(0);

        columna(tabla, "Solicitud", 80, s -> String.valueOf(s.id()));
        columna(tabla, "DNI/NIE", 100, Solicitud::dniPaciente);
        columna(tabla, "Tipo de prueba", 200, s -> nombresTipo.getOrDefault(s.idTipoPrueba(), "—"));
        columna(tabla, "Prioridad", 90, s -> FormatosSolicitudes.aPantalla(s.prioridad()));
        columna(tabla, "Fecha", 130, s -> FormatosSolicitudes.aPantalla(s.fechaSolicitud()));
        columna(tabla, "Estado", 140, s -> FormatosSolicitudes.aPantalla(s.estado()));
        columna(tabla, "Cita", 70, s -> s.idCita() == null ? "—" : s.idCita().toString());
        tabla.getSelectionModel().selectedItemProperty()
                .addListener((o, antes, ahora) -> botonDetalle.setDisable(ahora == null));

        actualizarRequisitos();
        cargarCatalogo();
    }

    private static <T> void columna(TableView<T> tabla, String titulo, double ancho, Function<T, String> valor) {
        TableColumn<T, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tabla.getColumns().add(c);
    }

    // ---- Catálogo y requisitos ----

    /** Pide los tipos de prueba activos y, después, las solicitudes del médico. */
    private void cargarCatalogo() {
        TareaSolicitudes.ejecutar(gestor::cargarTiposPrueba, this::ocupado, resultado -> {
            if (resultado.exito()) {
                nombresTipo.clear();
                for (TipoPrueba tipo : resultado.valor()) {
                    nombresTipo.put(tipo.id(), tipo.nombre());
                }
                comboTipo.getItems().setAll(resultado.valor());
                if (!resultado.mensaje().isBlank()) {
                    informar(resultado.mensaje());
                }
                buscar();
            } else {
                mostrarError(resultado);
            }
        });
    }

    /** Muestra la preparación, el contraste y el consentimiento del tipo de prueba elegido (CA-07). */
    private void actualizarRequisitos() {
        TipoPrueba tipo = comboTipo.getValue();
        if (tipo == null) {
            labelPreparacion.setText("Preparación previa: —");
            labelContraste.setText("Requiere contraste: —");
            labelConsentimiento.setText("Requiere consentimiento informado: —");
            return;
        }
        labelPreparacion.setText("Preparación previa: " + FormatosSolicitudes.preparacion(tipo));
        labelContraste.setText("Requiere contraste: " + FormatosSolicitudes.aPantalla(tipo.requiereContraste()));
        labelConsentimiento.setText("Requiere consentimiento informado: "
                + FormatosSolicitudes.aPantalla(tipo.requiereConsentimiento()));
    }

    // ---- Flujo 6.1: nueva solicitud ----

    @FXML
    private void registrar() {
        TareaSolicitudes.ejecutar(
                () -> gestor.crear(campoDni.getText(), comboTipo.getValue(), areaIndicacion.getText(),
                        areaJustificacion.getText(), comboPrioridad.getValue()),
                this::ocupado,
                resultado -> {
                    if (resultado.exito()) {
                        informarOk(resultado.mensaje());
                        limpiarFormulario();
                        buscar();
                    } else {
                        mostrarError(resultado);
                        if (resultado.sinConexion()) {
                            informar(resultado.mensaje() + " Los datos introducidos se conservan.");
                        }
                    }
                });
    }

    private void limpiarFormulario() {
        campoDni.clear();
        comboTipo.setValue(null);
        comboPrioridad.setValue(null);
        areaIndicacion.clear();
        areaJustificacion.clear();
        actualizarRequisitos();
    }

    // ---- Consulta de las solicitudes del médico ----

    @FXML
    private void buscar() {
        EstadoSolicitud estado = estadoElegido();
        TareaSolicitudes.ejecutar(
                () -> gestor.buscar(filtroDni.getText(), estado, filtroDesde.getText(), filtroHasta.getText()),
                this::ocupado,
                resultado -> {
                    if (resultado.exito()) {
                        tabla.setItems(FXCollections.observableArrayList(resultado.valor()));
                        informar(resultado.mensaje());
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    @FXML
    private void verDetalle() {
        Solicitud seleccionada = tabla.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            return;
        }
        TareaSolicitudes.ejecutar(() -> gestor.obtener(seleccionada.id()), this::ocupado, resultado -> {
            if (resultado.exito()) {
                mostrarDetalle(resultado.valor());
            } else {
                mostrarError(resultado);
            }
        });
    }

    private void mostrarDetalle(Solicitud solicitud) {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.initOwner(ventana());
        dialogo.setTitle("Solicitud " + solicitud.id());
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        GridPane datos = new GridPane();
        datos.setHgap(12);
        datos.setVgap(6);
        String[][] filas = {
            {"Solicitud", String.valueOf(solicitud.id())},
            {"Paciente (DNI/NIE)", solicitud.dniPaciente()},
            {"Médico", solicitud.idMedico()},
            {"Tipo de prueba", nombresTipo.getOrDefault(solicitud.idTipoPrueba(), "—")},
            {"Prioridad", FormatosSolicitudes.aPantalla(solicitud.prioridad())},
            {"Fecha de solicitud", FormatosSolicitudes.aPantalla(solicitud.fechaSolicitud())},
            {"Estado", FormatosSolicitudes.aPantalla(solicitud.estado())},
            {"Cita", solicitud.idCita() == null ? "—" : solicitud.idCita().toString()},
            {"Indicación clínica", FormatosSolicitudes.oGuion(solicitud.indicacionClinica())},
            {"Justificación", FormatosSolicitudes.oGuion(solicitud.justificacion())},
        };
        for (int i = 0; i < filas.length; i++) {
            Label etiqueta = new Label(filas[i][0]);
            etiqueta.getStyleClass().add("etiqueta");
            Label valor = new Label(filas[i][1]);
            valor.setWrapText(true);
            datos.add(etiqueta, 0, i);
            datos.add(valor, 1, i);
        }
        datos.setPadding(new Insets(8));
        dialogo.getDialogPane().setContent(datos);
        dialogo.showAndWait();
    }

    // ---- Auxiliares ----

    private EstadoSolicitud estadoElegido() {
        int indice = filtroEstado.getSelectionModel().getSelectedIndex();
        return indice <= 0 ? null : EstadoSolicitud.values()[indice - 1];
    }

    private void ocupado(boolean ocupado) {
        campoDni.setDisable(ocupado);
        comboTipo.setDisable(ocupado);
        comboPrioridad.setDisable(ocupado);
        areaIndicacion.setDisable(ocupado);
        areaJustificacion.setDisable(ocupado);
        botonRegistrar.setDisable(ocupado);
        filtroDni.setDisable(ocupado);
        filtroEstado.setDisable(ocupado);
        filtroDesde.setDisable(ocupado);
        filtroHasta.setDisable(ocupado);
        botonBuscar.setDisable(ocupado);
        if (ocupado) {
            botonDetalle.setDisable(true);
            informar("Conectando con el servidor…");
        }
    }

    private void mostrarError(ResultadoSolicitudes<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
    }

    private void informarOk(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-ok");
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }

    private Window ventana() {
        return mensaje.getScene().getWindow();
    }

    /** Muestra en el desplegable el texto indicado en lugar del {@code toString} del objeto. */
    private static <T> StringConverter<T> conversor(Function<T, String> texto) {
        return new StringConverter<>() {
            @Override
            public String toString(T objeto) {
                return objeto == null ? "" : texto.apply(objeto);
            }

            @Override
            public T fromString(String cadena) {
                return null;
            }
        };
    }
}
