// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.plassb.domain;

import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class CapacityDay {

    @Id
    @Column(name = "service_date")
    private LocalDate date;
    private double totalTons;

    protected CapacityDay() {
    }

    public CapacityDay(LocalDate date, double totalTons) {
        this.date = date;
        this.totalTons = totalTons;
    }

    public double getTotalTons() {
        return totalTons;
    }
}
