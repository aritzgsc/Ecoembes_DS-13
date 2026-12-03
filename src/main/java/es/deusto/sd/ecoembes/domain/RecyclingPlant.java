// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Planta conocida por Ecoembes. La factoría decide su conexión. */
@Entity
public class RecyclingPlant {

    @Id
    private String id;
    private String name;

    protected RecyclingPlant() {
    }

    public RecyclingPlant(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
