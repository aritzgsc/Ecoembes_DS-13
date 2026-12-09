// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.exception;

public class PlantCommunicationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PlantCommunicationException(String message) {
        super(message);
    }

    public PlantCommunicationException(String message, Throwable cause) {
        super(message, cause);
    }
}
