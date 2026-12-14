package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosConsultaSeguimientos;
import es.uclm.esi.iso2.cliente.logica.GestorConsultaSeguimientosCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoConsultaSeguimientos;
import es.uclm.esi.iso2.comun.dominio.CitaProximaRevision;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConsultaSeguimientos;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

/**
 * Controlador de la pantalla de CU05 (frontera PantallaMisSeguimientos). Solo muestra lo que
 * devuelve {@link GestorConsultaSeguimientosCliente}; no contiene lógica (DEC-059 y DEC-060).
 */
public class PantallaMisSeguimientos {

    private final GestorConsultaSeguimientosCliente gestor;
    private final String dniInicial;

    @FXML private TextField campoDni;
    @FXML private Button botonConsultar;
    @FXML private TableView<SeguimientoPaciente> tablaSeguimientos;
    @FXML private Button botonDetalle;
    @FXML private Label mensaje;

    /**
     * @param dniInicial DNI/NIE con el que se arranca (provisional hasta CU23, DEC-099); si está
     *                   vacío el paciente lo escribe
     */
    public PantallaMisSeguimientos(GestorConsultaSeguimientosCliente gestor, String dniInicial) {
        this.gestor = gestor;
        this.dniInicial = dniInicial == null ? "" : dniInicial;
    }

    @FXML
    private void initialize() {
        columna("Prueba", 200, s -> FormatosConsultaSeguimientos.textoOGuion(s.tipoPrueba()));
        columna("Periodicidad", 130, s -> FormatosConsultaSeguimientos.periodicidad(
                s.prescripcion().intervaloPeriodicidad(), s.prescripcion().unidadPeriodicidad()));
        columna("Última realización", 130, s -> FormatosConsultaSeguimientos.fecha(s.fechaUltimaRealizacion()));
        columna("Próxima revisión", 130, s -> FormatosConsultaSeguimientos.fecha(s.fechaProximaRevisionMostrada()));
        columna("Estado de la revisión", 160, s -> FormatosConsultaSeguimientos.estadoRevision(s.estadoRevision()));
        tablaSeguimientos.setPlaceholder(new Label("Escribe tu DNI/NIE y pulsa «Consultar»."));
        tablaSeguimientos.getSelectionModel().selectedItemProperty()
                .addListener((o, antes, ahora) -> botonDetalle.setDisable(ahora == null));
        tablaSeguimientos.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                verDetalle();
            }
        });
        campoDni.setText(dniInicial);
        if (!dniInicial.isBlank()) {
            consultar();
        }
    }

    private void columna(String titulo, double ancho, Function<SeguimientoPaciente, String> valor) {
        TableColumn<SeguimientoPaciente, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaSeguimientos.getColumns().add(c);
    }

    // ---- Flujo 6.1: listado ----

    @FXML
    private void consultar() {
        String dni = campoDni.getText();
        TareaConsultaSeguimientos.ejecutar(() -> gestor.listar(dni), this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                List<SeguimientoPaciente> seguimientos = resultado.valor();
                tablaSeguimientos.setItems(FXCollections.observableArrayList(seguimientos));
                tablaSeguimientos.setPlaceholder(new Label(resultado.mensaje()));
                informar(seguimientos.isEmpty() ? resultado.mensaje()
                        : seguimientos.size() + (seguimientos.size() == 1 ? " seguimiento." : " seguimientos."));
            } else {
                tablaSeguimientos.getItems().clear();
                mostrarError(resultado);
            }
        });
    }

    // ---- Flujo 6.2: detalle ----

    @FXML
    private void verDetalle() {
        SeguimientoPaciente seguimiento = tablaSeguimientos.getSelectionModel().getSelectedItem();
        if (seguimiento == null) {
            return;
        }
        TareaConsultaSeguimientos.ejecutar(
                () -> gestor.obtener(campoDni.getText(), seguimiento.id()), this::ocupado, resultado -> {
                    if (resultado.exito()) {
                        informar("");
                        mostrarDetalle(resultado.valor(), resultado.mensaje());
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    private void mostrarDetalle(DetalleSeguimientoPaciente d, String aviso) {
        SeguimientoPaciente s = d.seguimiento();
        GridPane datos = new GridPane();
        datos.setHgap(10);
        datos.setVgap(6);
        fila(datos, 0, "Tipo de prueba", FormatosConsultaSeguimientos.textoOGuion(s.tipoPrueba()));
        fila(datos, 1, "Indicación", FormatosConsultaSeguimientos.textoOGuion(s.prescripcion().indicacionClinica()));
        fila(datos, 2, "Justificación", FormatosConsultaSeguimientos.textoOGuion(s.prescripcion().justificacion()));
        fila(datos, 3, "Prioridad", FormatosConsultaSeguimientos.prioridad(s.prescripcion().prioridad()));
        fila(datos, 4, "Periodicidad", FormatosConsultaSeguimientos.periodicidad(
                s.prescripcion().intervaloPeriodicidad(), s.prescripcion().unidadPeriodicidad()));
        fila(datos, 5, "Primera revisión", FormatosConsultaSeguimientos.fecha(s.prescripcion().fechaPrimeraRevision()));
        fila(datos, 6, "Próxima revisión", FormatosConsultaSeguimientos.fecha(s.fechaProximaRevisionMostrada()));
        fila(datos, 7, "Última realización", FormatosConsultaSeguimientos.fecha(s.fechaUltimaRealizacion()));
        fila(datos, 8, "Revisiones generadas", String.valueOf(s.prescripcion().revisionesGeneradas()));
        fila(datos, 9, "Estado", s.prescripcion().estado().name());
        fila(datos, 10, "Estado de la revisión", FormatosConsultaSeguimientos.estadoRevision(s.estadoRevision()));
        CitaProximaRevision c = s.citaProximaRevision();
        fila(datos, 11, "Cita", c == null ? "—" : FormatosConsultaSeguimientos.fechaHora(c.inicio())
                + " · " + c.recurso());

        TableView<RevisionSeguimiento> tabla = new TableView<>();
        columnaRevision(tabla, "Ciclo", r -> String.valueOf(r.ciclo().numeroCiclo()));
        columnaRevision(tabla, "Fecha prevista", r -> FormatosConsultaSeguimientos.fecha(r.ciclo().fechaPrevista()));
        columnaRevision(tabla, "Solicitud", r -> String.valueOf(r.ciclo().idSolicitud()));
        columnaRevision(tabla, "Estado solicitud", r -> r.estadoSolicitud() == null ? "—" : r.estadoSolicitud().name());
        columnaRevision(tabla, "Cita", r -> r.cita() == null ? "—" : FormatosConsultaSeguimientos.fechaHora(r.cita().inicio()));
        columnaRevision(tabla, "Recurso", r -> FormatosConsultaSeguimientos.textoOGuion(r.recurso()));
        tabla.setItems(FXCollections.observableArrayList(d.revisiones()));
        tabla.setPlaceholder(new Label(aviso.isEmpty() ? "Sin revisiones." : aviso));

        VBox contenido = new VBox(12, datos, new Label("Revisiones generadas"), tabla);
        contenido.setPadding(new Insets(10));

        Dialog<Void> dialogo = new Dialog<>();
        dialogo.initOwner(mensaje.getScene().getWindow());
        dialogo.setTitle("Seguimiento de " + FormatosConsultaSeguimientos.textoOGuion(s.tipoPrueba()));
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialogo.getDialogPane().setPrefWidth(760);
        dialogo.showAndWait();
    }

    private static void columnaRevision(TableView<RevisionSeguimiento> tabla, String titulo,
            Function<RevisionSeguimiento, String> valor) {
        TableColumn<RevisionSeguimiento, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(110);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tabla.getColumns().add(c);
    }

    private static void fila(GridPane rejilla, int fila, String etiqueta, String valor) {
        Label nombre = new Label(etiqueta + ":");
        nombre.setStyle("-fx-font-weight: bold;");
        Label dato = new Label(valor);
        dato.setWrapText(true);
        rejilla.addRow(fila, nombre, dato);
    }

    // ---- Mensajes ----

    private void ocupado(boolean ocupado) {
        botonConsultar.setDisable(ocupado);
        if (ocupado) {
            botonDetalle.setDisable(true);
            informar("Conectando con el servidor…");
        } else {
            botonDetalle.setDisable(tablaSeguimientos.getSelectionModel().getSelectedItem() == null);
        }
    }

    private void mostrarError(ResultadoConsultaSeguimientos<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
        resultado.campo().ifPresent(this::marcar);
    }

    private void marcar(String campo) {
        if (ProtocoloConsultaSeguimientos.CAMPO_DNI.equals(campo)) {
            campoDni.getStyleClass().add("campo-error");
            campoDni.requestFocus();
        }
    }

    private void limpiarMarcas() {
        campoDni.getStyleClass().remove("campo-error");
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
