package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosCitasPaciente;
import es.uclm.esi.iso2.cliente.logica.GestorCitasPacienteCliente;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Controlador JavaFX de la pantalla «Mis Citas» (frontera {@code PantallaMisCitas}, CU01).
 *
 * <p>Delega todas las validaciones y llamadas al servidor en {@link GestorCitasPacienteCliente}
 * sin contener lógica de negocio (DEC-059 y DEC-060).</p>
 */
public class PantallaMisCitas {

    private final GestorCitasPacienteCliente gestor;

    @FXML private TextField campoDniPaciente;
    @FXML private Label etiquetaPaciente;
    @FXML private Button botonActualizar;
    @FXML private TableView<CitaPacienteDTO> tablaCitas;
    @FXML private TableColumn<CitaPacienteDTO, String> columnaCodigo;
    @FXML private TableColumn<CitaPacienteDTO, String> columnaFecha;
    @FXML private TableColumn<CitaPacienteDTO, String> columnaHora;
    @FXML private TableColumn<CitaPacienteDTO, String> columnaEspecialidad;
    @FXML private TableColumn<CitaPacienteDTO, String> columnaFacultativo;
    @FXML private TableColumn<CitaPacienteDTO, String> columnaEstado;
    @FXML private Button botonConfirmar;
    @FXML private Button botonSolicitarCambio;
    @FXML private Button botonCancelar;
    @FXML private Label mensaje;

    public PantallaMisCitas(GestorCitasPacienteCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        campoDniPaciente.setText(gestor.dniAutenticado());
        actualizarEtiquetaPaciente();

        columna(columnaCodigo, FormatosCitasPaciente::codigo);
        columna(columnaFecha, c -> FormatosCitasPaciente.fecha(c.fechaHora().toLocalDate()));
        columna(columnaHora, c -> FormatosCitasPaciente.hora(c.fechaHora().toLocalTime()));
        columna(columnaEspecialidad, CitaPacienteDTO::especialidad);
        columna(columnaFacultativo, CitaPacienteDTO::facultativo);
        columna(columnaEstado, c -> FormatosCitasPaciente.estado(c.estado()));

        tablaCitas.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, actual) -> actualizarBotones());

        if (!gestor.dniAutenticado().isBlank()) {
            cargarCitas();
        } else {
            tablaCitas.setPlaceholder(new Label("Introduzca su DNI/NIE y pulse «Actualizar»."));
        }
    }

    @FXML
    public void cargarCitas() {
        gestor.establecerDniAutenticado(campoDniPaciente.getText());
        actualizarEtiquetaPaciente();
        TareaCitas.ejecutar(gestor::consultarMisCitas, this::ocupado, r -> {
            if (r.exito()) {
                mostrarListadoCitas(r.valor());
                if (r.valor().isEmpty()) {
                    mostrarSinCitas();
                } else {
                    mostrarMensajeExito(r.mensaje());
                }
            } else {
                tablaCitas.getItems().clear();
                mostrarMensajeError(r.mensaje());
            }
        });
    }

    @FXML
    public void onConfirmarCita() {
        CitaPacienteDTO seleccionada = tablaCitas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            return;
        }
        TareaCitas.ejecutar(() -> gestor.confirmar(seleccionada), this::ocupado, r -> {
            if (r.exito()) {
                sustituirCita(r.valor());
                mostrarMensajeExito(r.mensaje());
            } else {
                mostrarMensajeError(r.mensaje());
            }
        });
    }

    @FXML
    public void onSolicitarCambio() {
        CitaPacienteDTO seleccionada = tablaCitas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            return;
        }
        Optional<CitaPacienteDTO> actualizada = FormularioCambioCita.abrir(ventana(), gestor, seleccionada);
        actualizada.ifPresent(cita -> {
            sustituirCita(cita);
            mostrarMensajeExito("Solicitud de cambio registrada para la cita " + cita.codigo() + ".");
        });
    }

    @FXML
    public void onCancelarCita() {
        CitaPacienteDTO seleccionada = tablaCitas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            return;
        }
        if (!mostrarDialogoConfirmacionCancelacion(seleccionada)) {
            mostrarInfo("Operación cancelada. La cita no ha sufrido cambios.");
            return;
        }
        TareaCitas.ejecutar(() -> gestor.cancelar(seleccionada), this::ocupado, r -> {
            if (r.exito()) {
                sustituirCita(r.valor());
                mostrarMensajeExito(r.mensaje());
            } else {
                mostrarMensajeError(r.mensaje());
            }
        });
    }

    public void mostrarListadoCitas(List<CitaPacienteDTO> citas) {
        tablaCitas.getItems().setAll(citas);
        actualizarBotones();
    }

    public void mostrarSinCitas() {
        tablaCitas.setPlaceholder(new Label(GestorCitasPacienteCliente.MENSAJE_SIN_CITAS));
        mostrarInfo(GestorCitasPacienteCliente.MENSAJE_SIN_CITAS);
    }

    public boolean mostrarDialogoConfirmacionCancelacion(CitaPacienteDTO cita) {
        ButtonType confirmar = new ButtonType("Sí, cancelar cita", ButtonBar.ButtonData.OK_DONE);
        ButtonType volver = new ButtonType("Volver", ButtonBar.ButtonData.CANCEL_CLOSE);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.initOwner(ventana());
        dialogo.setTitle("Confirmar cancelación de cita");
        dialogo.setHeaderText("Cancelar cita " + cita.codigo());
        dialogo.setContentText(gestor.preguntaConfirmacionCancelar(cita));
        dialogo.getDialogPane().getButtonTypes().setAll(confirmar, volver);

        Optional<ButtonType> respuesta = dialogo.showAndWait();
        return respuesta.isPresent() && respuesta.get() == confirmar;
    }

    public void mostrarMensajeExito(String texto) {
        mensaje.setText(texto == null ? "" : texto);
        estilo("mensaje-ok");
    }

    public void mostrarMensajeError(String texto) {
        mensaje.setText(texto == null ? "" : texto);
        estilo("mensaje-error");
    }

    private void mostrarInfo(String texto) {
        mensaje.setText(texto == null ? "" : texto);
        estilo("mensaje-info");
    }

    private void sustituirCita(CitaPacienteDTO citaActualizada) {
        List<CitaPacienteDTO> filas = tablaCitas.getItems();
        for (int i = 0; i < filas.size(); i++) {
            if (filas.get(i).idCita() == citaActualizada.idCita()) {
                filas.set(i, citaActualizada);
                tablaCitas.getSelectionModel().select(citaActualizada);
                actualizarBotones();
                return;
            }
        }
        cargarCitas();
    }

    private void actualizarEtiquetaPaciente() {
        String dni = gestor.dniAutenticado();
        etiquetaPaciente.setText(dni.isEmpty()
                ? "Introduzca su DNI/NIE para consultar sus citas."
                : "Paciente autenticado (DNI/NIE): " + dni + " · Seleccione una cita activa para gestionar.");
    }

    private void actualizarBotones() {
        CitaPacienteDTO seleccionada = tablaCitas.getSelectionModel().getSelectedItem();
        botonConfirmar.setDisable(!gestor.puedeConfirmar(seleccionada));
        botonSolicitarCambio.setDisable(!gestor.puedeSolicitarCambio(seleccionada));
        botonCancelar.setDisable(!gestor.puedeCancelar(seleccionada));
    }

    private void ocupado(boolean ocupado) {
        campoDniPaciente.setDisable(ocupado);
        botonActualizar.setDisable(ocupado);
        if (ocupado) {
            botonConfirmar.setDisable(true);
            botonSolicitarCambio.setDisable(true);
            botonCancelar.setDisable(true);
            mostrarInfo("Conectando con el servidor…");
        } else {
            actualizarBotones();
        }
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }

    private Window ventana() {
        return tablaCitas.getScene().getWindow();
    }

    private static void columna(TableColumn<CitaPacienteDTO, String> columna,
            Function<CitaPacienteDTO, String> valor) {
        columna.setCellValueFactory(fila -> new ReadOnlyStringWrapper(valor.apply(fila.getValue())));
    }
}
