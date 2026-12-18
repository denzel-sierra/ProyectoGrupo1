package ujcv.edu.hn.ProyectoGrupo1.modelo;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.hibernate.annotations.Synchronize;
import org.openxava.annotations.*;

/**
 * Vista de solo lectura: agrupa las autopartes por pieza, marca, modelo y rango de anios
 * y muestra cuantas hay disponibles, cuantas se vendieron y el precio de venta.
 * No es una tabla: se calcula en el momento a partir de las autopartes.
 */
@Entity
@Immutable
@Getter @Setter
@Subselect("select min(a.id) as id, c.nombre as categoria, a.marca as marca, a.modelo as modelo, "
        + "a.descripcion as descripcion, a.anio as anio_desde, a.anio_hasta as anio_hasta, "
        + "sum(case when a.estado = 'Disponible' then 1 else 0 end) as disponibles, "
        + "sum(case when a.estado = 'Vendida' then 1 else 0 end) as vendidas, "
        + "count(*) as total, max(a.precio_base) as precio "
        + "from autopartes a join categorias c on c.id = a.categoria_id "
        + "group by c.nombre, a.marca, a.modelo, a.descripcion, a.anio, a.anio_hasta")
@Synchronize({"autopartes", "categorias"})
@View(members = "categoria, descripcion; marca, modelo, anioDesde, anioHasta; disponibles, vendidas, total, precio")
@Tab(properties = "marca, modelo, anioDesde, anioHasta, categoria, disponibles, vendidas, precio, descripcion",
        defaultOrder = "${marca} asc, ${modelo} asc, ${anioDesde} asc")
public class Existencia {

    @Id
    @Hidden
    @Column(name = "id")
    Integer id;

    @Column(name = "categoria")
    String categoria;

    @Column(name = "descripcion")
    String descripcion;

    @Column(name = "marca")
    String marca;

    @Column(name = "modelo")
    String modelo;

    @Column(name = "anio_desde")
    Integer anioDesde;

    @Column(name = "anio_hasta")
    Integer anioHasta;

    @Column(name = "disponibles")
    Long disponibles;

    @Column(name = "vendidas")
    Long vendidas;

    @Column(name = "total")
    Long total;

    @Column(name = "precio")
    @Money
    BigDecimal precio;
}
