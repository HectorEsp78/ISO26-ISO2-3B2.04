package es.uclm.esi.iso2.comun.dominio;

/**
 * Unidades de periodicidad admitidas para una prescripción de seguimiento (CU07, RN-04).
 */
public enum UnidadPeriodicidad {
    DIAS(1, 365),
    SEMANAS(1, 52),
    MESES(1, 60),
    ANOS(1, 5);

    private final int minimo;
    private final int maximo;

    UnidadPeriodicidad(int minimo, int maximo) {
        this.minimo = minimo;
        this.maximo = maximo;
    }

    public int minimo() {
        return minimo;
    }

    public int maximo() {
        return maximo;
    }

    public boolean intervaloValido(int intervalo) {
        return intervalo >= minimo && intervalo <= maximo;
    }
}
