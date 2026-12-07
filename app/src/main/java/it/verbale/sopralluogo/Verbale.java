package it.verbale.sopralluogo;

/** Dati del verbale compilati dall'operatore. */
public class Verbale {
    public String numero = "";
    public String data = "";
    public String padiglione = "";
    public String piano = "";
    public String reparto = "";
    public String locale = "";
    public String manutentore = "";
    public String ditta = "";
    public String strumentoTipo = "";
    public String strumentoMatricola = "";
    public String temperatura = "";
    public String riferimento = "";
    public String puntoMisura = "";
    /** null = non indicato, TRUE = conforme, FALSE = non conforme. */
    public Boolean conforme = null;
    public String nomeTecnico = "";
    public String nomeOccupante = "";
    public String osservazioni = "";
    /** Percorsi dei PNG delle firme (null se non firmato). */
    public String firmaTecnico = null;
    public String firmaOccupante = null;
}
