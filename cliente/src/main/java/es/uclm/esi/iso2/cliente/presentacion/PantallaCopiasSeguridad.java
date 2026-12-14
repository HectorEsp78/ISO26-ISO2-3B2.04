package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosCopiasSeguridad;
import es.uclm.esi.iso2.cliente.logica.GestorCopiasSeguridadCliente;
import es.uclm.esi.iso2.cliente.logica.MensajesCopiasSeguridad;
import es.uclm.esi.iso2.cliente.logica.ResultadoCopiasSeguridad;
import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;

import java.util.List;
import java.util.function.Function;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/**
 * Controlador de la pantalla de CU24 (frontera PantallaCopiasSeguridad). Solo muestra lo que devuelve
 * {@link GestorCopiasSeguridadCliente}; no contiene lógica (DEC-059 y DEC-060).
 */
public class PantallaCopiasSeguridad {

    private final GestorCopiasSeguridadCliente gestor;

    @FXML private TableView<CopiaSeguridad> tablaCopias;
    @FXML private Button botonCrear;
    @FXML private Button botonActualizar;
    @FXML private Label mensaje;

    public PantallaCopiasSeguridad(GestorCopiasSeguridadCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        columna("Copia", 360, CopiaSeguridad::nombre);
        columna("Fecha y hora", 160, c -> FormatosCopiasSeguridad.fechaHora(c.fechaHora()));
        TableColumn<CopiaSeguridad, String> tamano = columna("Tamaño", 110,
                c -> FormatosCopiasSeguridad.tamano(c.tamano()));
        tamano.setStyle("-fx-alignment: CENTER-RIGHT;");
        tablaCopias.setPlaceholder(new Label(MensajesCopiasSeguridad.SIN_COPIAS));
        cargar();
    }

    private TableColumn<CopiaSeguridad, String> columna(String titulo, double ancho,
            Function<CopiaSeguridad, String> valor) {
        TableColumn<CopiaSeguridad, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaCopias.getColumns().add(c);
        return c;
    }

    @FXML
    private void cargar() {
        recargar(true);
    }

    /** Recarga la tabla; {@code informar} dice si se escribe el recuento (no tras crear, para no tapar la confirmación). */
    private void recargar(boolean informar) {
        TareaCopiasSeguridad.ejecutar(gestor::copias, enCurso -> ocupado(enCurso, "Conectando con el servidor…"),
                resultado -> {
                    if (resultado.exito()) {
                        List<CopiaSeguridad> copias = resultado.valor();
                        tablaCopias.setItems(FXCollections.observableArrayList(copias));
                        if (informar) {
                            informar(resultado.mensaje());
                        }
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    @FXML
    private void crear() {
        TareaCopiasSeguridad.ejecutar(gestor::crearCopia,
                enCurso -> ocupado(enCurso, MensajesCopiasSeguridad.CREANDO), resultado -> {
                    if (resultado.exito()) {
                        // Primero la recarga (que escribe «Conectando…») y luego la confirmación, que queda a la vista.
                        recargar(false);
                        confirmar(resultado.mensaje());
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    // ---- Mensajes ----

    private void ocupado(boolean enCurso, String texto) {
        botonCrear.setDisable(enCurso);
        botonActualizar.setDisable(enCurso);
        if (enCurso) {
            informar(texto);
        }
    }

    private void mostrarError(ResultadoCopiasSeguridad<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void confirmar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-ok");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }
}
