// Nuevo para P3 con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.proxy;

/** Resultado no satisfactorio de una operación remota. */
public class ServiceProxyException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final int status;

    public ServiceProxyException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
