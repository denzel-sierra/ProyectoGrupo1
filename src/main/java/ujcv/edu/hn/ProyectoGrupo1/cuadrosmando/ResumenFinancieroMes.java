package ujcv.edu.hn.ProyectoGrupo1.cuadrosmando;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import org.openxava.annotations.Money;

@Entity
@Getter @Setter
@Table(name = "resumen_financiero_mes")
public class ResumenFinancieroMes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;

    private String periodo;

    @Money
    private BigDecimal ingresos;

    @Money
    private BigDecimal egresos;

    // Relación bidireccional: cada resumen pertenece a un CuadroMando
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuadro_mando_id")
    CuadroMando cuadroMando;
}