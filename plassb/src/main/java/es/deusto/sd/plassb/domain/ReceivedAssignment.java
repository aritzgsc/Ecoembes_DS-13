// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.plassb.domain;

import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import es.deusto.sd.plassb.dto.AssignmentNotice;

@Entity
public class ReceivedAssignment {

    @Id
    private long assignmentId;
    @Column(name = "service_date")
    private LocalDate date;
    private int containerCount;
    private int packageCount;

    protected ReceivedAssignment() {
    }

    public ReceivedAssignment(AssignmentNotice notice) {
        this.assignmentId = notice.assignmentId();
        this.date = notice.date();
        this.containerCount = notice.containerCount();
        this.packageCount = notice.packageCount();
    }

    public AssignmentNotice toNotice() {
        return new AssignmentNotice(assignmentId, date, containerCount, packageCount);
    }
}
