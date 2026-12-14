package es.uclm.esi.iso2.servidor.copiasseguridad;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;

import java.util.List;

/** Servicio de CU24 «Crear copia de seguridad» (DEC-164). */
public interface ICopiaSeguridadService {

    /** Copias de la carpeta, de la más reciente a la más antigua (RN-07). Vacía si no hay ninguna. */
    List<CopiaSeguridad> listarCopias();

    /**
     * Vuelca la base de datos completa a un fichero nuevo de la carpeta de copias (RN-01 a RN-05).
     *
     * @return la copia creada
     * @throws CopiaSeguridadException con {@code COPIA_EN_CURSO} si ya hay otra en curso, o con
     *                                 {@code COPIA_FALLIDA} y su motivo si no se ha podido crear
     */
    CopiaSeguridad crearCopia();
}
