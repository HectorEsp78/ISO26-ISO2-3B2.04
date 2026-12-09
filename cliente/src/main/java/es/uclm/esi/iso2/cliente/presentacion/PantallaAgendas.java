package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosAgendas;
import es.uclm.esi.iso2.cliente.logica.GestorAgendasCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoAgendas;
import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.util.Optional;
import java.util.function.Function;

/**
 * Controlador de la pantalla de agendas (frontera PantallaAgendas). Solo muestra lo que devuelve
 * {@link GestorAgendasCliente}; no contiene lógica (DEC-059 y DEC-060).
 */
public class PantallaAgendas {

    private final GestorAgendasCliente gestor;
    private Agenda agendaActual;

    @FXML private ComboBox<Recurso> comboRecurso;
    @FXML private TextField filtroFecha;
    @FXML private Button botonBuscar;
    @FXML private Button botonNueva;
    @FXML private Label etiquetaAgenda;
    @FXML private TableView<FranjaAgenda> tabla;
    @FXML private Button botonAnadir;
    @FXML private Button botonModificar;
    @FXML private Button botonBloquear;
    @FXML private Button botonDesbloquear;
    @FXML private Button botonCerrar;
    @FXML private Button botonEliminar;
    @FXML private Label mensaje;

    public PantallaAgendas(GestorAgendasCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        comboRecurso.setConverter(conversor(Recurso::nombre));
        if (gestor.recursos().isEmpty()) {
            cargarRecursos();
        } else {
            comboRecurso.getItems().setAll(gestor.recursos());
        }

        columna(tabla, "Inicio", 110, franja -> FormatosAgendas.hora(franja.inicio()));
        columna(tabla, "Fin", 110, franja -> FormatosAgendas.hora(franja.fin()));
        columna(tabla, "Estado", 130, franja -> FormatosAgendas.estado(franja.estado()));
        columna(tabla, "Motivo de bloqueo", 260, franja -> FormatosAgendas.oGuion(franja.motivoBloqueo()));
        tabla.getSelectionModel().selectedItemProperty()
                .addListener((obs, antes, ahora) -> actualizarBotones());

        mostrarAgenda(null);
        informar("Elige un recurso y una fecha para consultar su agenda, o crea una nueva.");
    }

    private void cargarRecursos() {
        TareaAgendas.ejecutar(gestor::cargarRecursos, this::ocupado, r -> {
            if (r.exito()) {
                comboRecurso.getItems().setAll(gestor.recursos());
                informar(r.mensaje());
            } else {
                mostrarMensaje(r);
            }
        });
    }

    // ---- Consulta ----

    @FXML
    private void buscar() {
        TareaAgendas.ejecutar(() -> gestor.buscar(comboRecurso.getValue(), filtroFecha.getText()),
                this::ocupado, r -> {
                    if (r.exito()) {
                        mostrarAgenda(r.valor());
                    } else {
                        mostrarAgenda(null);
                    }
                    mostrarMensaje(r);
                });
    }

    // ---- Agenda ----

    @FXML
    private void nuevaAgenda() {
        FormularioAgenda.abrir(ventana(), gestor).ifPresent(r -> {
            mostrarMensaje(r);
            if (r.exito()) {
                seleccionar(r.valor());
            }
        });
    }

    @FXML
    private void cerrarAgenda() {
        if (agendaActual == null || !confirmar("Cerrar la agenda",
                "¿Cerrar la agenda del " + FormatosAgendas.fecha(agendaActual.fecha())
                        + "? Dejará de admitir citas y cambios.")) {
            return;
        }
        TareaAgendas.ejecutar(() -> gestor.cerrar(agendaActual.id()), this::ocupado, r -> {
            if (r.exito()) {
                mostrarAgenda(r.valor());
            }
            mostrarMensaje(r);
        });
    }

    @FXML
    private void eliminarAgenda() {
        if (agendaActual == null || !confirmar("Eliminar la agenda",
                "¿Eliminar la agenda del " + FormatosAgendas.fecha(agendaActual.fecha())
                        + " y todas sus franjas? Esta acción no se puede deshacer.")) {
            return;
        }
        TareaAgendas.ejecutar(() -> gestor.eliminar(agendaActual.id()), this::ocupado, r -> {
            if (r.exito()) {
                mostrarAgenda(null);
            }
            mostrarMensaje(r);
        });
    }

    // ---- Franjas ----

    @FXML
    private void anadirFranja() {
        if (!gestor.puedeAdministrar(agendaActual)) {
            return;
        }
        FormularioFranja.abrir(ventana(), gestor, agendaActual.id(), null).ifPresent(this::tratarFranja);
    }

    @FXML
    private void modificarFranja() {
        FranjaAgenda franja = tabla.getSelectionModel().getSelectedItem();
        if (franja == null || !gestor.puedeAdministrar(agendaActual)) {
            return;
        }
        FormularioFranja.abrir(ventana(), gestor, agendaActual.id(), franja).ifPresent(this::tratarFranja);
    }

    @FXML
    private void bloquearFranja() {
        FranjaAgenda franja = tabla.getSelectionModel().getSelectedItem();
        if (franja == null || !gestor.puedeAdministrar(agendaActual)) {
            return;
        }
        Optional<String> motivo = pedirMotivo(franja);
        if (motivo.isEmpty()) {
            informar("No se ha bloqueado la franja.");
            return;
        }
        TareaAgendas.ejecutar(() -> gestor.bloquearFranja(agendaActual.id(), franja.id(), motivo.get()),
                this::ocupado, r -> {
                    if (r.exito()) {
                        mostrarAgenda(r.valor());
                    }
                    mostrarMensaje(r);
                });
    }

    @FXML
    private void desbloquearFranja() {
        FranjaAgenda franja = tabla.getSelectionModel().getSelectedItem();
        if (franja == null || !gestor.puedeAdministrar(agendaActual)) {
            return;
        }
        TareaAgendas.ejecutar(() -> gestor.desbloquearFranja(agendaActual.id(), franja.id()), this::ocupado, r -> {
            if (r.exito()) {
                mostrarAgenda(r.valor());
            }
            mostrarMensaje(r);
        });
    }

    private Optional<String> pedirMotivo(FranjaAgenda franja) {
        TextInputDialog dialogo = new TextInputDialog();
        dialogo.initOwner(ventana());
        dialogo.setTitle("Bloquear franja");
        dialogo.setHeaderText("Motivo del bloqueo de la franja " + FormatosAgendas.franja(franja));
        dialogo.setContentText("Motivo (obligatorio, hasta 255 caracteres):");
        return dialogo.showAndWait();
    }

    private void tratarFranja(ResultadoAgendas<Agenda> r) {
        if (r.exito()) {
            mostrarAgenda(r.valor());
        }
        mostrarMensaje(r);
    }

    // ---- Mostrar ----

    private void seleccionar(Agenda agenda) {
        comboRecurso.getItems().stream()
                .filter(recurso -> recurso.id() == agenda.idRecurso())
                .findFirst()
                .ifPresent(comboRecurso::setValue);
        filtroFecha.setText(FormatosAgendas.fecha(agenda.fecha()));
        mostrarAgenda(agenda);
    }

    private void mostrarAgenda(Agenda agenda) {
        agendaActual = agenda;
        if (agenda == null) {
            etiquetaAgenda.setText("Elige un recurso y una fecha y pulsa «Buscar».");
            tabla.getItems().clear();
        } else {
            etiquetaAgenda.setText("Agenda nº " + agenda.id() + " · " + gestor.nombreRecurso(agenda.idRecurso())
                    + " · " + FormatosAgendas.fecha(agenda.fecha()) + " · "
                    + FormatosAgendas.intervalo(agenda.apertura(), agenda.cierre()) + " · "
                    + FormatosAgendas.estado(agenda.estado()) + " · Observaciones: "
                    + FormatosAgendas.oGuion(agenda.observaciones()));
            tabla.getItems().setAll(agenda.franjas());
        }
        actualizarBotones();
    }

    private void actualizarBotones() {
        FranjaAgenda franja = tabla.getSelectionModel().getSelectedItem();
        boolean abierta = gestor.puedeAdministrar(agendaActual);
        botonAnadir.setDisable(!abierta);
        botonModificar.setDisable(!abierta || franja == null);
        botonBloquear.setDisable(!abierta || franja == null || franja.estado() == EstadoFranja.BLOQUEADA);
        botonDesbloquear.setDisable(!abierta || franja == null || franja.estado() == EstadoFranja.DISPONIBLE);
        botonCerrar.setDisable(!abierta);
        botonEliminar.setDisable(agendaActual == null);
    }

    private void ocupado(boolean ocupado) {
        comboRecurso.setDisable(ocupado);
        filtroFecha.setDisable(ocupado);
        botonBuscar.setDisable(ocupado);
        botonNueva.setDisable(ocupado);
        if (ocupado) {
            botonAnadir.setDisable(true);
            botonModificar.setDisable(true);
            botonBloquear.setDisable(true);
            botonDesbloquear.setDisable(true);
            botonCerrar.setDisable(true);
            botonEliminar.setDisable(true);
            informar("Conectando con el servidor…");
        } else {
            actualizarBotones();
        }
    }

    private void mostrarMensaje(ResultadoAgendas<?> resultado) {
        mensaje.setText(resultado.mensaje() == null ? "" : resultado.mensaje());
        estilo(resultado.exito() ? "mensaje-ok" : "mensaje-error");
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }

    private boolean confirmar(String titulo, String texto) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, texto, ButtonType.OK, ButtonType.CANCEL);
        alerta.initOwner(ventana());
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        return alerta.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    private Window ventana() {
        return tabla.getScene().getWindow();
    }

    private static void columna(TableView<FranjaAgenda> tabla, String titulo, double ancho,
            Function<FranjaAgenda, String> valor) {
        TableColumn<FranjaAgenda, String> columna = new TableColumn<>(titulo);
        columna.setPrefWidth(ancho);
        columna.setCellValueFactory(fila -> new ReadOnlyStringWrapper(valor.apply(fila.getValue())));
        tabla.getColumns().add(columna);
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
