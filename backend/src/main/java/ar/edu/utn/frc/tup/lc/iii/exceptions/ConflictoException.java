package ar.edu.utn.frc.tup.lc.iii.exceptions;

public class ConflictoException extends RuntimeException {
    private final String campo;

    public ConflictoException(String mensaje) {
        this(null, mensaje);
    }

    public ConflictoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
