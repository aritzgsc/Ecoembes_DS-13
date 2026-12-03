// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.domain;

import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Última capacidad total declarada por una planta para un día de servicio. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"plant_id", "capacity_date"}))
public class PlantCapacityRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "plant_id")
    private RecyclingPlant plant;

    @Column(name = "capacity_date", nullable = false)
    private LocalDate date;
    private double totalTons;

    protected PlantCapacityRecord() {
    }

    public PlantCapacityRecord(RecyclingPlant plant, LocalDate date, double totalTons) {
        if (plant == null || date == null) {
            throw new IllegalArgumentException("La planta y la fecha son obligatorias.");
        }
        this.plant = plant;
        this.date = date;
        updateTotal(totalTons);
    }

    public String getPlantId() {
        return plant.getId();
    }

    public LocalDate getDate() {
        return date;
    }

    public double getTotalTons() {
        return totalTons;
    }

    public void updateTotal(double totalTons) {
        if (!Double.isFinite(totalTons) || totalTons < 0) {
            throw new IllegalArgumentException("La capacidad no es válida.");
        }
        this.totalTons = totalTons;
    }
}
