// Nuevo para P3 con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.proxy;

/** Contrato de operaciones remotas visible para el Client Controller. */
public interface IEcoembesServiceProxy {
    long login(String email, String password);
    void logout(long token);
}
