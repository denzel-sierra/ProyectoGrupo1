package ujcv.edu.hn.ProyectoGrupo1.herramientas;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Carga unica del inventario inicial del yonker (datos de las hojas del dueno).
 *
 * COMO USARLA (desde IntelliJ):
 *  1. Ejecute la aplicacion normalmente (asi la base de datos queda encendida).
 *  2. Ejecute esta clase (clic derecho sobre el archivo > Run 'CargaInventarioInicial.main()').
 *  3. Para deshacer la carga: edite "Run > Edit Configurations", ponga el argumento "borrar"
 *     en "Program arguments" y vuelva a ejecutar la clase.
 *
 * Lee el archivo src/main/resources/datos/inventario_inicial.csv.
 * Cada fila del archivo trae una cantidad: se crea UNA autoparte por cada unidad,
 * cada una con su propia ubicacion (la validacion de la autoparte no permite
 * dos piezas disponibles en la misma ubicacion).
 */
public class CargaInventarioInicial {

    // Conexion a PostgreSQL (cambia la clave si usaste otra en tu contenedor Podman)
    static final String URL = "jdbc:postgresql://localhost:5432/erp_yonker";
    static final String USUARIO = "erp_yonker";
    static final String CLAVE = "yonker2026";

    static final String ARCHIVO = "/datos/inventario_inicial.csv";
    static final String CODIGO_LOTE = "CARGA-INICIAL-DUENO";
    static final String ZONA = "Bodega Principal";

    // Costo de prueba: el dueno no dio costos; se usa este porcentaje del precio de venta.
    static final BigDecimal PORCENTAJE_COSTO = new BigDecimal("0.40");

    static class Fila {
        String categoria, garantia, marca, modelo, variante;
        int desde, hasta, cantidad;
        BigDecimal precio;
    }

    public static void main(String[] args) {
        boolean borrar = args.length > 0 && args[0].equalsIgnoreCase("borrar");
        try (Connection con = DriverManager.getConnection(URL, USUARIO, CLAVE)) {
            con.setAutoCommit(false);
            try {
                if (borrar) borrar(con);
                else cargar(con);
                con.commit();
            } catch (Exception e) {
                con.rollback();
                System.out.println();
                System.out.println("*** NO SE HIZO NINGUN CAMBIO (se deshizo todo) ***");
                System.out.println("Motivo: " + e.getMessage());
                if (!(e instanceof IllegalStateException)) e.printStackTrace();
            }
        } catch (SQLException e) {
            System.out.println("No se pudo conectar a la base de datos en " + URL);
            System.out.println("Primero ejecute la aplicacion (asi se enciende la base de datos) y despues esta clase.");
            System.out.println("Detalle: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ cargar
    static void cargar(Connection con) throws Exception {
        if (!existeColumnaAnioHasta(con)) {
            throw new IllegalStateException("La tabla de autopartes todavia no tiene la columna ANIO_HASTA. "
                    + "Haga Rebuild del proyecto, reinicie la aplicacion una vez y vuelva a ejecutar esta clase.");
        }
        if (buscarLote(con) != null) {
            throw new IllegalStateException("La carga inicial ya existe (lote " + CODIGO_LOTE + "). "
                    + "Si quiere repetirla, ejecute primero con el argumento 'borrar'.");
        }

        List<Fila> filas = leerArchivo();
        System.out.println("Filas leidas del archivo: " + filas.size());

        // costo total del lote = suma del costo de todas las unidades
        BigDecimal costoTotal = BigDecimal.ZERO;
        for (Fila f : filas) {
            costoTotal = costoTotal.add(costoDe(f.precio).multiply(BigDecimal.valueOf(f.cantidad)));
        }
        if (costoTotal.compareTo(new BigDecimal("0.01")) < 0) costoTotal = new BigDecimal("0.01");

        // categorias (se reutilizan las que ya existen, sin importar mayusculas)
        Map<String, Integer> categorias = new HashMap<>();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("select id, nombre from categorias")) {
            while (rs.next()) categorias.put(rs.getString(2).trim().toLowerCase(), rs.getInt(1));
        }
        List<String> ordenCategorias = new ArrayList<>();
        Map<String, String> garantias = new HashMap<>();
        for (Fila f : filas) {
            if (!garantias.containsKey(f.categoria)) {
                ordenCategorias.add(f.categoria);
                garantias.put(f.categoria, f.garantia);
            }
        }
        int categoriasNuevas = 0;
        for (String nombre : ordenCategorias) {
            if (!categorias.containsKey(nombre.toLowerCase())) {
                try (PreparedStatement ps = con.prepareStatement(
                        "insert into categorias (nombre, descripcion, tipo_garantia) values (?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nombre);
                    ps.setString(2, "Carga inicial del inventario del yonker");
                    ps.setString(3, garantias.get(nombre));
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) {
                        k.next();
                        categorias.put(nombre.toLowerCase(), k.getInt(1));
                    }
                }
                categoriasNuevas++;
            }
        }

        // lote unico de la carga
        int loteId;
        try (PreparedStatement ps = con.prepareStatement(
                "insert into lotes (codigo, fecha_adquisicion, costo_total, observaciones) values (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, CODIGO_LOTE);
            ps.setDate(2, Date.valueOf(LocalDate.now()));
            ps.setBigDecimal(3, costoTotal);
            ps.setString(4, "Inventario inicial tomado de las hojas del dueno. Costos de prueba (40% del precio de venta).");
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                loteId = k.getInt(1);
            }
        }

        // SKU: mismo formato que usa la aplicacion (3 letras de la categoria - anio - consecutivo)
        Set<String> skus = new HashSet<>();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("select sku from autopartes")) {
            while (rs.next()) skus.add(rs.getString(1));
        }
        long consecutivo = skus.size() + 1L;

        Timestamp ahora = Timestamp.valueOf(LocalDateTime.now());
        int unidades = 0;
        BigDecimal valorVenta = BigDecimal.ZERO;
        Map<String, Integer> lineaPorCategoria = new HashMap<>();

        try (PreparedStatement psUbi = con.prepareStatement(
                "insert into ubicaciones (zona, pasillo, estante, nivel, descripcion) values (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS);
             PreparedStatement psAut = con.prepareStatement(
                     "insert into autopartes (anio, anio_hasta, condicion, costo_prorrateado, creado_en, descripcion, "
                             + "estado, marca, modelo, precio_base, sku, categoria_id, lote_id, ubicacion_id) "
                             + "values (?, ?, 'Usada', ?, ?, ?, 'Disponible', ?, ?, ?, ?, ?, ?, ?)")) {

            for (Fila f : filas) {
                int linea = lineaPorCategoria.merge(f.categoria, 1, Integer::sum);
                int pasillo = ordenCategorias.indexOf(f.categoria) + 1;
                int categoriaId = categorias.get(f.categoria.toLowerCase());
                String rango = f.desde == f.hasta ? String.valueOf(f.desde) : f.desde + "-" + f.hasta;
                String descripcion = f.categoria + " " + f.marca + " " + f.modelo
                        + (f.variante.isEmpty() ? "" : " " + f.variante) + " " + rango;
                if (descripcion.length() > 200) descripcion = descripcion.substring(0, 200);
                String prefijo = f.categoria.replaceAll("[^A-Za-z]", "").substring(0, 3).toUpperCase();

                for (int u = 1; u <= f.cantidad; u++) {
                    // ubicacion propia de cada unidad
                    psUbi.setString(1, ZONA);
                    psUbi.setString(2, String.format("P%02d", pasillo));
                    psUbi.setString(3, String.format("E%03d", linea));
                    psUbi.setString(4, String.format("N%02d", u));
                    psUbi.setString(5, f.categoria);
                    psUbi.executeUpdate();
                    int ubicacionId;
                    try (ResultSet k = psUbi.getGeneratedKeys()) {
                        k.next();
                        ubicacionId = k.getInt(1);
                    }

                    String sku;
                    do {
                        sku = String.format("%s-%d-%04d", prefijo, f.desde, consecutivo++);
                    } while (skus.contains(sku));
                    skus.add(sku);

                    psAut.setInt(1, f.desde);
                    psAut.setInt(2, f.hasta);
                    psAut.setBigDecimal(3, costoDe(f.precio));
                    psAut.setTimestamp(4, ahora);
                    psAut.setString(5, descripcion);
                    psAut.setString(6, f.marca);
                    psAut.setString(7, f.modelo);
                    psAut.setBigDecimal(8, f.precio);
                    psAut.setString(9, sku);
                    psAut.setInt(10, categoriaId);
                    psAut.setInt(11, loteId);
                    psAut.setInt(12, ubicacionId);
                    psAut.executeUpdate();

                    unidades++;
                    valorVenta = valorVenta.add(f.precio);
                }
            }
        }

        System.out.println();
        System.out.println("CARGA TERMINADA CORRECTAMENTE");
        System.out.println("  Categorias nuevas creadas : " + categoriasNuevas);
        System.out.println("  Lote                      : " + CODIGO_LOTE + " (costo total L. " + costoTotal + ")");
        System.out.println("  Autopartes creadas        : " + unidades);
        System.out.println("  Valor total de venta      : L. " + valorVenta);
    }

    // ------------------------------------------------------------------ borrar
    static void borrar(Connection con) throws Exception {
        Integer loteId = buscarLote(con);
        if (loteId == null) {
            throw new IllegalStateException("No hay una carga inicial para borrar (no existe el lote " + CODIGO_LOTE + ").");
        }
        List<Integer> ubicaciones = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                "select distinct ubicacion_id from autopartes where lote_id = ?")) {
            ps.setInt(1, loteId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ubicaciones.add(rs.getInt(1));
            }
        }
        int piezas;
        try (PreparedStatement ps = con.prepareStatement("delete from autopartes where lote_id = ?")) {
            ps.setInt(1, loteId);
            piezas = ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement("delete from ubicaciones where id = ?")) {
            for (Integer id : ubicaciones) {
                ps.setInt(1, id);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        try (PreparedStatement ps = con.prepareStatement("delete from lotes where id = ?")) {
            ps.setInt(1, loteId);
            ps.executeUpdate();
        }
        System.out.println("CARGA BORRADA: " + piezas + " autopartes, " + ubicaciones.size()
                + " ubicaciones y el lote " + CODIGO_LOTE + ". (Las categorias se dejaron.)");
    }

    // ------------------------------------------------------------------ utilidades
    static BigDecimal costoDe(BigDecimal precio) {
        return precio.multiply(PORCENTAJE_COSTO).setScale(2, RoundingMode.HALF_UP);
    }

    // Corregido para funcionar en HSQLDB y PostgreSQL (normaliza a minusculas)
    static boolean existeColumnaAnioHasta(Connection con) throws SQLException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("select count(*) from INFORMATION_SCHEMA.COLUMNS "
                     + "where lower(TABLE_NAME) = 'autopartes' and lower(COLUMN_NAME) = 'anio_hasta'")) {
            rs.next();
            return rs.getInt(1) > 0;
        }
    }

    static Integer buscarLote(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("select id from lotes where codigo = ?")) {
            ps.setString(1, CODIGO_LOTE);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    static List<Fila> leerArchivo() throws Exception {
        InputStream in = CargaInventarioInicial.class.getResourceAsStream(ARCHIVO);
        if (in == null) {
            throw new IllegalStateException("No se encontro el archivo " + ARCHIVO
                    + ". Haga Rebuild del proyecto para que se copie a 'target/classes'.");
        }
        List<Fila> filas = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String linea = br.readLine(); // encabezado
            int numero = 1;
            while ((linea = br.readLine()) != null) {
                numero++;
                if (linea.trim().isEmpty()) continue;
                String[] c = linea.split(";", -1);
                if (c.length < 9) throw new IllegalStateException("Fila " + numero + " incompleta: " + linea);
                Fila f = new Fila();
                f.categoria = c[0].trim();
                f.garantia = c[1].trim();
                f.marca = c[2].trim();
                f.modelo = c[3].trim();
                f.variante = c[4].trim();
                f.desde = Integer.parseInt(c[5].trim());
                f.hasta = Integer.parseInt(c[6].trim());
                f.cantidad = Integer.parseInt(c[7].trim());
                f.precio = new BigDecimal(c[8].trim());
                if (f.cantidad < 1 || f.hasta < f.desde) {
                    throw new IllegalStateException("Fila " + numero + " con datos invalidos: " + linea);
                }
                filas.add(f);
            }
        }
        return filas;
    }
}