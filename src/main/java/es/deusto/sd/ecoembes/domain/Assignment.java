// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Asignación de contenedores a una planta, registrada para su auditoría. */
@Entity
@Table(name = "plant_assignment")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private RecyclingPlant plant;
    @Column(name = "service_date", nullable = false)
    private LocalDate date;
    @ManyToMany(fetch = FetchType.EAGER)
    @OrderColumn(name = "container_order")
    private List<Container> containers;
    private int totalPackages;
    private double totalTons;
    @ManyToOne(optional = false)
    private Employee assignedBy;
    private LocalDateTime createdAt;
    private boolean notified;

    protected Assignment() {
    }

    public Assignment(RecyclingPlant plant, LocalDate date, List<Container> containers,
            int totalPackages, double totalTons, Employee assignedBy) {
        this(0L, plant, date, containers, totalPackages, totalTons, assignedBy);
    }

    public Assignment(long id, RecyclingPlant plant, LocalDate date,
            List<Container> containers, int totalPackages, double totalTons, Employee assignedBy) {
        this.id = id == 0 ? null : id;
        this.plant = plant;
        this.date = date;
        this.containers = new ArrayList<>(containers);
        this.totalPackages = totalPackages;
        this.totalTons = totalTons;
        this.assignedBy = assignedBy;
        this.createdAt = LocalDateTime.now();
    }

    public long getId() {
        return id;
    }

    public RecyclingPlant getPlant() {
        return plant;
    }

    public LocalDate getDate() {
        return date;
    }

    public List<Container> getContainers() {
        return List.copyOf(containers);
    }

    public int getTotalPackages() {
        return totalPackages;
    }

    public double getTotalTons() {
        return totalTons;
    }

    public Employee getAssignedBy() {
        return assignedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
