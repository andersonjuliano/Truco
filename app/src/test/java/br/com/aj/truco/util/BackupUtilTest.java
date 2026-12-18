package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

///Rotação do backup automático (BackupUtil.antigosParaApagar)
public class BackupUtilTest {

    @Test
    public void mantemOsCincoMaisNovosEIgnoraOutrosArquivos() {
        List<String> nomes = Arrays.asList(
                "truco-backup-2026-01-10.db", "truco-backup-2026-03-01.db", "fotos.jpg",
                "truco-backup-2025-12-31.db", "truco-backup-2026-02-15.db", "truco-backup-2026-12-01.db",
                "truco-backup-2026-06-30.db", "truco-backup-2026-06-30 (1).db", "meu-truco-backup-2020-01-01.db");

        List<String> apagar = BackupUtil.antigosParaApagar(nomes, 5);

        assertEquals(Arrays.asList("truco-backup-2025-12-31.db"), apagar);
    }

    @Test
    public void ateCincoNaoApagaNada() {
        assertTrue(BackupUtil.antigosParaApagar(Arrays.asList(
                "truco-backup-2026-01-01.db", "truco-backup-2026-01-02.db", "outro.db"), 5).isEmpty());
    }
}
