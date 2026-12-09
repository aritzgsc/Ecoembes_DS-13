// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.LocalDate;

/** Una medición diaria del número de envases y del nivel de llenado. */
@Embeddable
public class ContainerReading {

    // Hipótesis del prototipo: cada envase pesa 0,03 kg de media.
    public static final double PACKAGE_WEIGHT_KG = 0.03;

    @Column(name = "reading_date", nullable = false)
    private LocalDate date;
    private int packageCount;
    @Enumerated(EnumType.STRING)
    private FillLevel fillLevel;

    protected ContainerReading() {
    }

    public ContainerReading(LocalDate date, int packageCount, FillLevel fillLevel) {
        this.date = date;
        this.packageCount = packageCount;
        this.fillLevel = fillLevel;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getPackageCount() {
        return packageCount;
    }

    public FillLevel getFillLevel() {
        return fillLevel;
    }

    /** Convierte el número de envases en toneladas estimadas. */
    public double getTons() {
        return packageCount * PACKAGE_WEIGHT_KG / 1000;
    }
}
