package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Sesion;

/** Entrar en el sistema (CU23, DEC-163). */
public interface IAutenticacionService {

    /**
     * Comprueba las credenciales y, si son correctas y la cuenta está activa, abre una sesión.
     *
     * @throws AutenticacionException {@code CAMPO_OBLIGATORIO} o {@code CAMPO_NO_VALIDO} (el detalle
     *                                es el campo), {@code CREDENCIALES_INCORRECTAS},
     *                                {@code CUENTA_BLOQUEADA} (el detalle son los minutos que faltan)
     *                                o {@code CUENTA_DESACTIVADA}
     */
    Sesion iniciarSesion(DatosAcceso datos);
}
