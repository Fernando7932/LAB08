package pe.edu.ulima.is2.viajes.reportes;

/** Estrategia de emisión para un tipo específico de comprobante electrónico. */
interface EstrategiaComprobante {

    void emitirCuerpo(StringBuilder sb, SolicitudComprobante solicitud);
}
