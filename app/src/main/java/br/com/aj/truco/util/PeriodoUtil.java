package br.com.aj.truco.util;

import java.util.Calendar;

/** Início dos períodos do Ranking (este mês, este ano). */
public class PeriodoUtil {

    private PeriodoUtil() {
    }

    /** Início (0h) do mês de "agora" ou, com doAno, de 1º de janeiro do ano de "agora". */
    public static long inicio(Calendar agora, boolean doAno) {
        Calendar c = (Calendar) agora.clone();
        if (doAno)
            c.set(Calendar.MONTH, Calendar.JANUARY);
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
