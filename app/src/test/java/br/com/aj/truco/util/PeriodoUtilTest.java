package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Calendar;
import java.util.GregorianCalendar;

///Início dos períodos do Ranking (PeriodoUtil.inicio)
public class PeriodoUtilTest {

    private static final Calendar AGORA = new GregorianCalendar(2026, Calendar.DECEMBER, 16, 18, 30, 45);

    @Test
    public void inicioDoMes() {
        assertEquals(new GregorianCalendar(2026, Calendar.DECEMBER, 1).getTimeInMillis(), PeriodoUtil.inicio(AGORA, false));
    }

    @Test
    public void inicioDoAno() {
        assertEquals(new GregorianCalendar(2026, Calendar.JANUARY, 1).getTimeInMillis(), PeriodoUtil.inicio(AGORA, true));
    }

    @Test
    public void naoAlteraADataRecebida() {
        long antes = AGORA.getTimeInMillis();
        PeriodoUtil.inicio(AGORA, true);
        assertEquals(antes, AGORA.getTimeInMillis());
    }
}
