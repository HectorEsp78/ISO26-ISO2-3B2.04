package es.uclm.esi.iso2.comun.dominio;

/**
 * Lo que escribe el usuario para entrar (DEC-160): su identificador y su contraseña. Se llama así,
 * como {@code DatosCita} y {@code DatosSolicitud}, para distinguirlo de la entidad. La contraseña no
 * aparece en {@link #toString()}.
 *
 * @param identificador el de siempre: {@code idMedico}, DNI del paciente o {@code idUsuario}
 * @param contrasena    tal como se ha escrito, sin recortar
 */
public record DatosAcceso(String identificador, String contrasena) {

    @Override
    public String toString() {
        return "DatosAcceso[identificador=" + identificador + ", contrasena=***]";
    }
}
