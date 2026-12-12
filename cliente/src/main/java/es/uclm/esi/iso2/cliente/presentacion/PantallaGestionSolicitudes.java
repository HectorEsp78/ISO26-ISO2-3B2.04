package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosSolicitudes;
import es.uclm.esi.iso2.cliente.logica.GestorGestionSolicitudesCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoSolicitudes;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Controlador de la pantalla «Mis solicitudes» de CU08 (frontera del médico). Solo muestra lo que
 * devuelve {@link GestorGestionSolicitudesCliente}; no contiene lógica (DEC-059 y DEC-124).
 */
public class PantallaGestionSolicitudes {

    private static final String TODOS = "Todos los estados";

    private final GestorGestionSolicitudesCliente gestor;
    private final Map<Integer, String> nombresTipo = new HashMap<>();
    private DetalleSolicitud detalleActual;
    /** Evita pedir otra vez el detalle cuando la tabla cambia por una cancelación. */
    private boolean actualizandoFila;

    @FXML private Label etiquetaMedico;
    @FXML private TextField filtroDni;
    @FXML private ComboBox<String> filtroEstado;
    @FXML private TextField filtroDesde;
    @FXML private TextField filtroHasta;
    @FXML private Button botonBuscar;
    @FXML private Button botonLimpiar;
    @FXML private TableView<Solicitud> tabla;
    @FXML private Label tituloDetalle;
    @FXML private Label valorPaciente;
    @FXML private Label valorTipo;
    @FXML private Label valorPrioridad;
    @FXML private Label valorFecha;
    @FXML private Label valorEstado;
    @FXML private Label valorIndicacion;
    @FXML private Label valorJustificacion;
    @FXML private Label valorCita;
    @FXML private Button botonCancelar;
    @FXML private Label mensaje;

    public PantallaGestionSolicitudes(GestorGestionSolicitudesCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        etiquetaMedico.setText("Médico: " + gestor.idMedico());

        filtroEstado.getItems().add(TODOS);
        for (EstadoSolicitud estado : EstadoSolicitud.values()) {
            filtroEstado.getItems().add(FormatosSolicitudes.aPantalla(estado));
        }
        filtroEstado.getSelectionModel().select(0);

        columna("Solicitud", 80, s -> String.valueOf(s.id()));
        columna("DNI/NIE", 100, Solicitud::dniPaciente);
        columna("Tipo de prueba", 220, s -> nombresTipo.getOrDefault(s.idTipoPrueba(), "Tipo " + s.idTipoPrueba()));
        columna("Prioridad", 90, s -> FormatosSolicitudes.aPantalla(s.prioridad()));
        columna("Fecha", 130, s -> FormatosSolicitudes.aPantalla(s.fechaSolicitud()));
        columna("Estado", 140, s -> FormatosSolicitudes.aPantalla(s.estado()));
        tabla.getSelectionModel().selectedItemProperty().addListener((o, antes, ahora) -> verDetalle(ahora));

        limpiarDetalle();
        cargarTiposYBuscar();
    }

    private void columna(String titulo, double ancho, Function<Solicitud, String> valor) {
        TableColumn<Solicitud, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tabla.getColumns().add(c);
    }

    // ---- Flujo 6.1: consulta ----

    /** Carga los nombres de los tipos de prueba y muestra las solicitudes sin filtros (paso 2). */
    private void cargarTiposYBuscar() {
        TareaSolicitudes.ejecutar(gestor::cargarTiposPrueba, this::ocupado, resultado -> {
            if (resultado.exito()) {
                nombresTipo.clear();
                for (TipoPrueba tipo : resultado.valor()) {
                    nombresTipo.put(tipo.id(), tipo.nombre());
                }
            }
            buscar();
        });
    }

    @FXML
    private void buscar() {
        EstadoSolicitud estado = estadoElegido();
        TareaSolicitudes.ejecutar(
                () -> gestor.buscar(filtroDni.getText(), estado, filtroDesde.getText(), filtroHasta.getText()),
                this::ocupado,
                resultado -> {
                    if (resultado.exito()) {
                        tabla.setItems(FXCollections.observableArrayList(resultado.valor()));
                        limpiarDetalle();
                        informar(resultado.mensaje());
                    } else {
                        mostrarError(resultado); // FA-03 y FA-08: los filtros se conservan
                    }
                });
    }

    @FXML
    private void limpiar() {
        filtroDni.clear();
        filtroEstado.getSelectionModel().select(0);
        filtroDesde.clear();
        filtroHasta.clear();
        buscar();
    }

    // ---- Flujo 6.2: detalle ----

    private void verDetalle(Solicitud seleccionada) {
        if (actualizandoFila) {
            return;
        }
        if (seleccionada == null) {
            limpiarDetalle();
            return;
        }
        TareaSolicitudes.ejecutar(() -> gestor.obtenerDetalle(seleccionada.id()), this::ocupado, resultado -> {
            if (resultado.exito()) {
                mostrarDetalle(resultado.valor());
                informar("");
            } else {
                limpiarDetalle();
                mostrarError(resultado);
            }
        });
    }

    private void mostrarDetalle(DetalleSolicitud detalle) {
        detalleActual = detalle;
        Solicitud s = detalle.solicitud();
        if (!detalle.nombreTipoPrueba().isBlank()) {
            nombresTipo.put(s.idTipoPrueba(), detalle.nombreTipoPrueba());
        }
        tituloDetalle.setText("Detalle de la solicitud " + s.id());
        valorPaciente.setText(s.dniPaciente());
        valorTipo.setText(FormatosSolicitudes.oGuion(detalle.nombreTipoPrueba()));
        valorPrioridad.setText(FormatosSolicitudes.aPantalla(s.prioridad()));
        valorFecha.setText(FormatosSolicitudes.aPantalla(s.fechaSolicitud()));
        valorEstado.setText(FormatosSolicitudes.aPantalla(s.estado()));
        valorIndicacion.setText(FormatosSolicitudes.oGuion(s.indicacionClinica()));
        valorJustificacion.setText(FormatosSolicitudes.oGuion(s.justificacion()));
        valorCita.setText(gestor.textoCita(detalle));
        botonCancelar.setDisable(!gestor.esCancelable(s));
    }

    private void limpiarDetalle() {
        detalleActual = null;
        tituloDetalle.setText("Detalle de la solicitud");
        for (Label valor : new Label[] {valorPaciente, valorTipo, valorPrioridad, valorFecha, valorEstado,
                valorIndicacion, valorJustificacion, valorCita}) {
            valor.setText("—");
        }
        botonCancelar.setDisable(true);
    }

    // ---- Flujo 6.3: cancelación ----

    @FXML
    private void cancelar() {
        DetalleSolicitud detalle = detalleActual;
        if (detalle == null || !gestor.esCancelable(detalle.solicitud())) {
            return;
        }
        ButtonType si = new ButtonType("Sí, cancelar", ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("No", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION, gestor.confirmacionCancelar(detalle), si, no);
        confirmacion.initOwner(mensaje.getScene().getWindow());
        confirmacion.setTitle("Cancelar solicitud");
        confirmacion.setHeaderText("Cancelar solicitud");
        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        if (respuesta.isEmpty() || respuesta.get() != si) {
            informar("No se ha realizado ningún cambio."); // FA-05
            return;
        }
        long id = detalle.solicitud().id();
        TareaSolicitudes.ejecutar(() -> gestor.cancelar(id), this::ocupado, resultado -> {
            if (resultado.exito()) {
                sustituirFila(resultado.valor());
                informarOk(resultado.mensaje());
            } else {
                mostrarError(resultado);
            }
        });
    }

    /**
     * Pone en la tabla y en el detalle la solicitud ya cancelada, sin volver a pedirla al servidor.
     * Al cancelarse, la solicitud queda sin cita (DEC-089).
     */
    private void sustituirFila(Solicitud cancelada) {
        String nombreTipo = detalleActual == null ? "" : detalleActual.nombreTipoPrueba();
        actualizandoFila = true;
        try {
            for (int i = 0; i < tabla.getItems().size(); i++) {
                if (tabla.getItems().get(i).id() == cancelada.id()) {
                    tabla.getItems().set(i, cancelada);
                    tabla.getSelectionModel().select(i);
                }
            }
        } finally {
            actualizandoFila = false;
        }
        mostrarDetalle(DetalleSolicitud.sinCita(cancelada, nombreTipo));
    }

    // ---- Auxiliares ----

    private EstadoSolicitud estadoElegido() {
        int indice = filtroEstado.getSelectionModel().getSelectedIndex();
        return indice <= 0 ? null : EstadoSolicitud.values()[indice - 1];
    }

    private void ocupado(boolean ocupado) {
        filtroDni.setDisable(ocupado);
        filtroEstado.setDisable(ocupado);
        filtroDesde.setDisable(ocupado);
        filtroHasta.setDisable(ocupado);
        botonBuscar.setDisable(ocupado);
        botonLimpiar.setDisable(ocupado);
        tabla.setDisable(ocupado);
        if (ocupado) {
            botonCancelar.setDisable(true);
            informar("Conectando con el servidor…");
        } else {
            botonCancelar.setDisable(detalleActual == null || !gestor.esCancelable(detalleActual.solicitud()));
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
}
