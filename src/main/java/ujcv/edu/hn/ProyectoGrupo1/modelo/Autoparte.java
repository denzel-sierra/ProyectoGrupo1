package ujcv.edu.hn.ProyectoGrupo1.modelo;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import org.openxava.annotations.*;
import org.openxava.jpa.XPersistence;
import ujcv.edu.hn.ProyectoGrupo1.herramientas.FiltroStockEstancado;
import ujcv.edu.hn.ProyectoGrupo1.validadores.ValidadorAutoparte;

@Entity
@Getter @Setter
@Table(name = "autopartes")
@EntityValidator(
        value = ValidadorAutoparte.class,
        properties = {
                @PropertyValue(name = "id"),
                @PropertyValue(name = "descripcion"),
                @PropertyValue(name = "anio"),
                @PropertyValue(name = "anioHasta"),
                @PropertyValue(name = "precioBase"),
                @PropertyValue(name = "costoProrrateado"),
                @PropertyValue(name = "ubicacion")
        }
)
@View(members =
        "Identificacion [ sku, estado, fechaVenta, creadoEn; estadoRotacion ];" +
                "DatosDeLaAutoparte [" +
                "   descripcion;" +
                "   marca, modelo;" +
                "   anio, anioHasta, compatibilidad;" +
                "   categoria, condicion;" +
                "];" +
                "Almacenamiento [" +
                "   ubicacion;" +
                "   lote, costoProrrateado, precioBase;" +
                "]"
)
@Tabs({
        @Tab(properties = "sku, descripcion, marca, modelo, anio, anioHasta, condicion, estado, categoria.nombre, ubicacion.zona, ubicacion.pasillo, ubicacion.estante, lote.codigo, costoProrrateado, precioBase"),
        @Tab(name = "Consulta",
                properties = "sku, descripcion, marca, modelo, anio, anioHasta, condicion, estado, disponibilidad, fechaVenta, precioVenta, avisoPrecio, categoria.nombre, ubicacion.zona, ubicacion.pasillo, ubicacion.estante, ubicacion.nivel",
                defaultOrder = "${sku} asc"),
        // HU-16 / S-02: piezas Disponibles con mas de 90 dias sin venderse
        @Tab(name = "Estancado",
                baseCondition = "${estado} = 'Disponible' and ${creadoEn} < ?",
                filter = FiltroStockEstancado.class,
                properties = "sku, descripcion, categoria.nombre, marca, modelo, creadoEn, diasEnStock, estadoRotacion",
                defaultOrder = "${creadoEn} asc"),
        // HU-16 / S-02: piezas vendidas (alta rotacion); se filtra por fecha de venta y categoria
        @Tab(name = "Vendidas",
                baseCondition = "${estado} = 'Vendida'",
                properties = "sku, descripcion, categoria.nombre, marca, modelo, fechaVenta, diasEnStock",
                defaultOrder = "${fechaVenta} desc")
})
public class Autoparte {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;

    @Column(length = 30, nullable = false, unique = true)
    @ReadOnly
    String sku;

    @Column(length = 200, nullable = false)
    @Required(message = "La descripcion debe tener al menos 5 caracteres")
    String descripcion;

    @Column(length = 50, nullable = false)
    @Required(message = "Ingrese una marca valida")
    @Pattern(regexp = "^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ .-]+$", message = "Ingrese una marca valida")
    String marca;

    @Column(length = 50, nullable = false)
    @Required(message = "Ingrese un modelo valido")
    @Pattern(regexp = "^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ ./-]+$", message = "Ingrese un modelo valido")
    String modelo;

    @Column(nullable = false)
    @Required(message = "Ingrese un anio valido")
    Integer anio;

    // Compatibilidad: ultimo anio del rango de vehiculos al que le sirve la pieza (vacio = solo el anio desde)
    @Column(name = "anio_hasta")
    Integer anioHasta;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, nullable = false)
    @Required(message = "Seleccione una condicion")
    CondicionAutoparte condicion;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    @Required(message = "Seleccione un estado")
    EstadoAutoparte estado = EstadoAutoparte.Disponible;

    @Column(name = "costo_prorrateado", precision = 10, scale = 2)
    @Required(message = "El costo debe ser un numero positivo")
    @DecimalMin(value = "0.00", message = "El costo debe ser un numero positivo")
    @Money
    BigDecimal costoProrrateado = BigDecimal.ZERO;

    @Column(name = "precio_base", precision = 10, scale = 2)
    @Money
    BigDecimal precioBase = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    @DescriptionsList(descriptionProperties = "nombre")
    @Required(message = "Seleccione una categoria")
    Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ubicacion_id", nullable = false)
    @DescriptionsList(descriptionProperties = "ubicacionCompleta")
    @Required(message = "Ingrese al menos la zona")
    Ubicacion ubicacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "lote_id", nullable = true)
    @DescriptionsList(descriptionProperties = "codigo, subastaOrigen")
    Lote lote;

    @Column(name = "creado_en", updatable = false)
    @ReadOnly
    LocalDateTime creadoEn;

    // HU-04: fecha en que la pieza paso a Vendida (se llena sola, ver antesDeActualizar)
    @Column(name = "fecha_venta")
    @ReadOnly
    LocalDateTime fechaVenta;

    // Rango de compatibilidad (por ejemplo 2002 - 2006)
    @Depends("anio, anioHasta")
    public String getCompatibilidad() {
        if (anio == null) return "";
        if (anioHasta == null || anioHasta.equals(anio)) return String.valueOf(anio);
        return anio + " - " + anioHasta;
    }

    // HU-04 CA-02: una pieza que no esta Disponible se muestra como "No disponible"
    @Depends("estado")
    public String getDisponibilidad() {
        return estado == EstadoAutoparte.Disponible ? "Disponible" : "No disponible";
    }

    // HU-06 CA-01: precio de venta vigente (el precio base que aplica el catalogo de precios).
    // Solo se muestra; el vendedor no puede modificarlo.
    @Money
    @Depends("precioBase")
    public BigDecimal getPrecioVenta() {
        return tienePrecio() ? precioBase : null;
    }

    // HU-06 CA-02: alerta cuando la pieza no tiene precio base asignado
    @Depends("precioBase")
    public String getAvisoPrecio() {
        return tienePrecio() ? "" : "Sin precio asignado: consulte al administrador";
    }

    // HU-12 CA-02 / RN-04: hasta cuando cubre la garantia de una pieza vendida
    @Hidden
    public LocalDateTime getGarantiaHasta() {
        if (estado != EstadoAutoparte.Vendida || fechaVenta == null || categoria == null) return null;
        int horas = categoria.getHorasGarantia();
        if (horas <= 0) return null;
        // RN-05: si la pieza se vendio a un taller, la garantia se extiende a 30 dias
        if (vendidaATaller()) horas = Math.max(horas, Cliente.DIAS_GARANTIA_TALLER * 24);
        return fechaVenta.plusHours(horas);
    }

    private boolean vendidaATaller() {
        if (id == null) return false;
        try {
            jakarta.persistence.EntityManager em = org.openxava.jpa.XPersistence.getManager();
            Long n = em.createQuery("select count(f) from Factura f join f.autopartes a "
                            + "where a.id = :id and f.estado = :estado and f.cliente.tipo = 'Taller'", Long.class)
                    .setParameter("id", id)
                    .setParameter("estado", EstadoFactura.Emitida)
                    .setFlushMode(jakarta.persistence.FlushModeType.COMMIT)
                    .getSingleResult();
            return n != null && n > 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Hidden
    public boolean isGarantiaVigente() {
        LocalDateTime hasta = getGarantiaHasta();
        return hasta != null && LocalDateTime.now().isBefore(hasta);
    }

    @Depends("estado, fechaVenta, categoria")
    public String getEstadoGarantia() {
        if (estado != EstadoAutoparte.Vendida) return "";
        if (fechaVenta == null) return "Sin fecha de venta";
        LocalDateTime hasta = getGarantiaHasta();
        if (hasta == null) return "Sin garantia";
        String f = hasta.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        return isGarantiaVigente() ? "VIGENTE hasta " + f : "Vencida el " + f;
    }

    // HU-16: dias que la pieza lleva en el inventario (hasta venderse, o hasta hoy)
    @Depends("estado, fechaVenta, creadoEn")
    public long getDiasEnStock() {
        if (creadoEn == null) return 0;
        LocalDateTime fin = (estado == EstadoAutoparte.Vendida && fechaVenta != null)
                ? fechaVenta : LocalDateTime.now();
        return Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(creadoEn, fin));
    }

    // HU-16 CA-01 y CA-02: estado de rotacion de la pieza
    @Depends("estado, fechaVenta, creadoEn")
    public String getEstadoRotacion() {
        if (estado == EstadoAutoparte.Vendida) return "Vendida";
        if (estado != EstadoAutoparte.Disponible) return "No aplica";
        long dias = getDiasEnStock();
        if (dias > FiltroStockEstancado.DIAS_CRITICA) {
            return "CRITICA: mas de 180 dias en stock - se sugiere aplicar promocion o descuento";
        }
        if (dias > FiltroStockEstancado.DIAS_ESTANCADA) {
            return "ESTANCADA: mas de 90 dias sin movimiento";
        }
        return "Normal";
    }

    private boolean tienePrecio() {
        return precioBase != null && precioBase.compareTo(BigDecimal.ZERO) > 0;
    }

    @PrePersist
    void antesDeCrear() {
        creadoEn = LocalDateTime.now();
        if (estado == null) {
            estado = EstadoAutoparte.Disponible;
        }
        if (estado == EstadoAutoparte.Vendida && fechaVenta == null) {
            fechaVenta = LocalDateTime.now();
        }
        if (sku == null || sku.isBlank()) {
            String prefijo = "AUT";
            if (categoria != null && categoria.getNombre() != null && categoria.getNombre().trim().length() >= 3) {
                prefijo = categoria.getNombre().trim().substring(0, 3).toUpperCase();
            }
            Long conteo = XPersistence.getManager()
                    .createQuery("select count(a) from Autoparte a", Long.class)
                    .getSingleResult();
            long consecutivo = (conteo != null ? conteo : 0L) + 1L;
            sku = String.format("%s-%d-%04d", prefijo, (anio != null ? anio : 0), consecutivo);
        }
    }

    // HU-04: al pasar a Vendida se guarda la fecha; si la pieza vuelve a otro estado
    // (por ejemplo, se anula la factura) la fecha se borra.
    @PreUpdate
    void antesDeActualizar() {
        if (estado == EstadoAutoparte.Vendida) {
            if (fechaVenta == null) {
                fechaVenta = LocalDateTime.now();
            }
        } else {
            fechaVenta = null;
        }
    }
}
