package es.uclm.esi.iso2.servidor.integracion;

import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Qué adaptador atiende cada tipo de sistema externo (DEC-155). Hoy todos son simulados; para integrar
 * un sistema real basta con registrar aquí su adaptador.
 */
public class RegistroAdaptadores {

    private final Map<TipoSistemaExterno, IAdaptadorSistemaExterno> adaptadores =
            new EnumMap<>(TipoSistemaExterno.class);

    /** Registra los adaptadores; si dos atienden el mismo tipo, se queda el último. */
    public RegistroAdaptadores(List<IAdaptadorSistemaExterno> lista) {
        lista.forEach(a -> adaptadores.put(a.tipo(), a));
    }

    /** Un adaptador simulado para cada tipo de sistema. */
    public static RegistroAdaptadores conSimulados() {
        return new RegistroAdaptadores(Arrays.stream(TipoSistemaExterno.values())
                .map(t -> (IAdaptadorSistemaExterno) new AdaptadorSimulado(t)).toList());
    }

    /** El adaptador del tipo, o vacío si no hay ninguno registrado. */
    public Optional<IAdaptadorSistemaExterno> adaptador(TipoSistemaExterno tipo) {
        return Optional.ofNullable(adaptadores.get(tipo));
    }
}
