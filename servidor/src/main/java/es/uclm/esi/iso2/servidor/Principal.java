package es.uclm.esi.iso2.servidor;

import es.uclm.esi.iso2.servidor.copiasseguridad.DatosConexionMysql;
import es.uclm.esi.iso2.servidor.copiasseguridad.EjecutorProcesos;
import es.uclm.esi.iso2.servidor.copiasseguridad.IVolcadorBaseDatos;
import es.uclm.esi.iso2.servidor.copiasseguridad.VolcadorMysqldump;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

/**
 * Punto de entrada del servidor: lee la configuración, se conecta a MySQL y espera clientes.
 */
public final class Principal {

    private Principal() {
    }

    public static void main(String[] args) throws Exception {
        Configuracion configuracion = Configuracion.delSistema();
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                configuracion.valor(Configuracion.BD_URL),
                configuracion.valor(Configuracion.BD_USUARIO),
                configuracion.valor(Configuracion.BD_CONTRASENA));

        // CU24: las copias de seguridad las hace mysqldump con los mismos datos de conexión (DEC-165)
        IVolcadorBaseDatos volcador = new VolcadorMysqldump(
                DatosConexionMysql.desdeUrl(configuracion.valor(Configuracion.BD_URL)),
                configuracion.valor(Configuracion.BD_USUARIO),
                configuracion.valor(Configuracion.BD_CONTRASENA),
                configuracion.valor(Configuracion.MYSQLDUMP),
                new EjecutorProcesos());

        // CU23: el servidor exige sesión salvo en PING, INICIAR_SESION y CERRAR_SESION (DEC-162)
        Servidor servidor = Servidor.crear(configuracion.puerto(), conexiones,
                java.nio.file.Path.of(configuracion.valor(Configuracion.IMAGENES)), true,
                volcador, java.nio.file.Path.of(configuracion.valor(Configuracion.COPIAS)));
        servidor.arrancar();
        System.out.println("Servidor de radiodiagnóstico escuchando en el puerto " + servidor.puerto()
                + " (base de datos " + configuracion.valor(Configuracion.BD_URL) + ")");
    }
}
