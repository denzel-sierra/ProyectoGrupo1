package ujcv.edu.hn.ProyectoGrupo1.herramientas;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Actualiza la base de datos para aceptar el metodo de pago "Transferencia".
 *
 * La base de datos antigua tiene una restriccion que solo deja Efectivo y Tarjeta.
 * Esta herramienta la elimina (la aplicacion ya valida los metodos por su cuenta).
 *
 * COMO USARLA (desde IntelliJ):
 *  1. Ejecute la aplicacion normalmente (asi la base de datos queda encendida en el puerto 1666).
 *  2. Ejecute esta clase (clic derecho > Run 'ActualizarMetodosPago.main()').
 *  3. Cada integrante del equipo la ejecuta una vez en su propia computadora.
 *     Si se corre otra vez no hace dano: dice que no hay nada que cambiar.
 */
public class ActualizarMetodosPago {

    static final String URL = "jdbc:hsqldb:hsql://localhost:1666";

    public static void main(String[] args) throws Exception {
        try (Connection con = DriverManager.getConnection(URL, "sa", "")) {
            List<String> pendientes = new ArrayList<>();
            String sql = "SELECT tc.TABLE_NAME, tc.CONSTRAINT_NAME, cc.CHECK_CLAUSE "
                    + "FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc "
                    + "JOIN INFORMATION_SCHEMA.CHECK_CONSTRAINTS cc "
                    + "ON tc.CONSTRAINT_NAME = cc.CONSTRAINT_NAME AND tc.CONSTRAINT_SCHEMA = cc.CONSTRAINT_SCHEMA "
                    + "WHERE tc.CONSTRAINT_TYPE = 'CHECK' AND tc.CONSTRAINT_SCHEMA = 'PUBLIC'";
            try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    String clausula = rs.getString(3) == null ? "" : rs.getString(3).toUpperCase();
                    if (clausula.contains("METODO") && clausula.contains("'TARJETA'")
                            && !clausula.contains("TRANSFERENCIA")) {
                        pendientes.add("ALTER TABLE PUBLIC." + rs.getString(1)
                                + " DROP CONSTRAINT " + rs.getString(2));
                    }
                }
            }
            if (pendientes.isEmpty()) {
                System.out.println("No hay nada que cambiar: la base de datos ya acepta Transferencia.");
                return;
            }
            try (Statement st = con.createStatement()) {
                for (String s : pendientes) {
                    st.execute(s);
                    System.out.println("Hecho: " + s);
                }
            }
            System.out.println("LISTO: ya se puede usar Transferencia como metodo de pago.");
        }
    }
}
