package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosAgendas;
import es.uclm.esi.iso2.cliente.logica.GestorAgendasCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoAgendas;
import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Controlador de la pantalla de disponibilidad (frontera PantallaDisponibilidad). Es de solo
 * lectura: el Médico consulta las franjas disponibles para citar (DEC-108).
 */
public class PantallaDisponibilidad {

    private final GestorAgendasCliente gestor;

    @FXML private ComboBox<Recurso> comboRecurso;
    @FXML private TextField campoDesde;
    @FXML private TextField campoHasta;
    @FXML private Button botonConsultar;
    @FXML private TableView<Fila> tabla;
    @FXML private Label mensaje;

    public PantallaDisponibilidad(GestorAgendasCliente gestor) {
        this.gestor = gestor;
    }

    /** Una franja disponible, ya preparada para mostrarse en la tabla. */
    private record Fila(String fecha, String recurso, String inicio, String fin, String estado) {
    }

    @FXML
    private void initialize() {
        comboRecurso.setConverter(conversor(Recurso::nombre));
        if (gestor.recursos().isEmpty()) {
            cargarRecursos();
        } else {
            comboRecurso.getItems().setAll(gestor.recursos());
        }

        columna(tabla, "Fecha", 120, Fila::fecha);
        columna(tabla, "Recurso", 200, Fila::recurso);
        columna(tabla, "Inicio", 100, Fila::inicio);
        columna(tabla, "Fin", 100, Fila::fin);
        columna(tabla, "Estado", 130, Fila::estado);
        informar("Elige un recurso y un rango de fechas y pulsa «Consultar».");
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

    @FXML
    private void consultar() {
        TareaAgendas.ejecutar(
                () -> gestor.consultarDisponibilidad(comboRecurso.getValue(), campoDesde.getText(),
                        campoHasta.getText()),
                this::ocupado, r -> {
                    if (r.exito()) {
                        tabla.getItems().setAll(filas(r.valor()));
                    } else {
                        tabla.getItems().clear();
                    }
                    mostrarMensaje(r);
                });
    }

    private List<Fila> filas(List<Agenda> agendas) {
        List<Fila> filas = new ArrayList<>();
        for (Agenda agenda : agendas) {
            for (FranjaAgenda franja : agenda.franjas()) {
                filas.add(new Fila(FormatosAgendas.fecha(agenda.fecha()),
                        gestor.nombreRecurso(agenda.idRecurso()), FormatosAgendas.hora(franja.inicio()),
                        FormatosAgendas.hora(franja.fin()), FormatosAgendas.estado(franja.estado())));
            }
        }
        return filas;
    }

    private void ocupado(boolean ocupado) {
        comboRecurso.setDisable(ocupado);
        campoDesde.setDisable(ocupado);
        campoHasta.setDisable(ocupado);
        botonConsultar.setDisable(ocupado);
        if (ocupado) {
            informar("Conectando con el servidor…");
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

    private static void columna(TableView<Fila> tabla, String titulo, double ancho,
            Function<Fila, String> valor) {
        TableColumn<Fila, String> columna = new TableColumn<>(titulo);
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
