// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Column;

/** Representa a una persona del equipo de Ecoembes autorizada para usar el sistema. */
@Entity
public class Employee {

    @Id
    private long id;
    private String name;
    @Column(nullable = false, unique = true)
    private String email;
    private String passwordHash;

    protected Employee() {
    }

    public Employee(long id, String name, String email, String passwordHash) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    /** Devuelve el hash BCrypt, nunca la contraseña original. */
    public String getPasswordHash() {
        return passwordHash;
    }
}
