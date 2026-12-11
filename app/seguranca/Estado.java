package seguranca;

import calculos.LimitadorDeTentativas;

/** Objetos únicos do servidor. O limitador fica na memória: some ao reiniciar e não é compartilhado entre instâncias. */
public class Estado {

    public static final LimitadorDeTentativas LIMITADOR = new LimitadorDeTentativas();
}
