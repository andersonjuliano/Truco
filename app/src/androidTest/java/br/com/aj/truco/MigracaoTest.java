package br.com.aj.truco;

import static org.junit.Assert.assertEquals;

import android.database.Cursor;

import androidx.room.migration.Migration;
import androidx.room.testing.MigrationTestHelper;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;

import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Testa as migrações do banco com os schemas de app/schemas/: os dados do usuário precisam
 * sobreviver a todas as atualizações. Roda somente em emulador (gradlew connectedDebugAndroidTest).
 */
@RunWith(AndroidJUnit4.class)
public class MigracaoTest {

    //banco próprio do teste, não é o banco do app ("app_database")
    private static final String BANCO_TESTE = "migracao-teste";

    private static final Migration[] MIGRACOES = {
            AppRoomDatabase.MIGRATION_6_7,
            AppRoomDatabase.MIGRATION_7_8,
            AppRoomDatabase.MIGRATION_8_9,
            AppRoomDatabase.MIGRATION_9_10,
            AppRoomDatabase.MIGRATION_10_11,
            AppRoomDatabase.MIGRATION_11_12,
            AppRoomDatabase.MIGRATION_12_13,
            AppRoomDatabase.MIGRATION_13_14,
            AppRoomDatabase.MIGRATION_14_15,
            AppRoomDatabase.MIGRATION_15_16,
            AppRoomDatabase.MIGRATION_16_17,
            AppRoomDatabase.MIGRATION_17_18,
    };

    @Rule
    public MigrationTestHelper helper = new MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppRoomDatabase.class.getCanonicalName(),
            new FrameworkSQLiteOpenHelperFactory());

    /**
     * Cria o banco na versão 6 com uma partida, roda todas as migrações até a atual e confere
     * que os dados continuam lá (o Room também valida a estrutura de cada tabela).
     */
    @Test
    public void migraDaVersao6AteAAtualMantendoOsDados() throws IOException {
        SupportSQLiteDatabase db = helper.createDatabase(BANCO_TESTE, 6);
        db.execSQL("INSERT INTO Time (TimeID, Nome) VALUES (1, 'Novos'), (2, 'Velhos')");
        db.execSQL("INSERT INTO Jogador (JogadorID, TimeID, Ordem, Nome) VALUES (1, 1, 1, 'Ana'), (2, 2, 2, 'Bia')");
        db.execSQL("INSERT INTO Partida (PartidaID, DataPartida, PontosTime1, PontosTime2, VitoriaTime1, VitoriaTime2, JogadorID) " +
                "VALUES (1, 1700000000000, 4, 3, 1, 0, 1)");
        db.execSQL("INSERT INTO PartidaJogada (PartidaID, JogadorID, Pontos, PontosTime1, PontosTime2, VitoriasTime1, VitoriasTime2, Vitoria) " +
                "VALUES (1, 1, 1, 1, 0, 0, 0, 1), (1, 2, 3, 1, 3, 0, 0, 0)");
        db.execSQL("INSERT INTO PartidaJogador (TimeJogadorID, PartidaID, JogadorID, Vitoria, Derrota, PontosGanhos, PontosPerdidos) " +
                "VALUES (1, 1, 1, 1, 0, 1, 0), (2, 1, 2, 0, 1, 0, 3)");
        db.close();

        db = helper.runMigrationsAndValidate(BANCO_TESTE, AppRoomDatabase.DBVERSION, true, MIGRACOES);

        assertEquals(1, contar(db, "SELECT COUNT(*) FROM Partida"));
        assertEquals(2, contar(db, "SELECT COUNT(*) FROM PartidaJogada"));
        assertEquals(2, contar(db, "SELECT COUNT(*) FROM Jogador"));
        assertEquals(2, contar(db, "SELECT COUNT(*) FROM PartidaJogador"));
        assertEquals(4, contar(db, "SELECT PontosTime1 FROM Partida WHERE PartidaID = 1"));
        assertEquals(3, contar(db, "SELECT PontosPerdidos FROM PartidaJogador WHERE JogadorID = 2"));
        db.close();
    }

    /**
     * A migração 14 -> 15 junta as linhas duplicadas de PartidaJogador somando os valores.
     */
    @Test
    public void migracao14Para15JuntaLinhasDuplicadas() throws IOException {
        SupportSQLiteDatabase db = helper.createDatabase(BANCO_TESTE, 14);
        String colunas = "(TimeJogadorID, PartidaID, JogadorID, Vitoria, Derrota, PontosGanhos, PontosPerdidos, QuedasGanhas, QuedasPerdidas)";
        db.execSQL("INSERT INTO PartidaJogador " + colunas + " VALUES " +
                "(0, 1, 10, 5, 3, 20, 9, 2, 1), " +    //duplicada: valores na 1ª
                "(7, 1, 10, 0, 0, 0, 0, 0, 0), " +     //duplicada: 2ª zerada
                "(7, 1, 11, 4, 4, 12, 12, 1, 2), " +   //sem duplicata
                "(7, 2, 10, 1, 0, 3, 0, 0, 0), " +     //triplicada: valores em duas
                "(0, 2, 10, 2, 1, 6, 1, 1, 0), " +
                "(0, 2, 10, 0, 0, 0, 0, 0, 0)");
        db.close();

        db = helper.runMigrationsAndValidate(BANCO_TESTE, 15, true, AppRoomDatabase.MIGRATION_14_15);

        assertEquals(3, contar(db, "SELECT COUNT(*) FROM PartidaJogador"));
        assertEquals(5, contar(db, "SELECT Vitoria FROM PartidaJogador WHERE PartidaID = 1 AND JogadorID = 10"));
        assertEquals(7, contar(db, "SELECT TimeJogadorID FROM PartidaJogador WHERE PartidaID = 1 AND JogadorID = 10"));
        assertEquals(4, contar(db, "SELECT Vitoria FROM PartidaJogador WHERE PartidaID = 1 AND JogadorID = 11"));
        assertEquals(3, contar(db, "SELECT Vitoria FROM PartidaJogador WHERE PartidaID = 2 AND JogadorID = 10"));
        assertEquals(9, contar(db, "SELECT PontosGanhos FROM PartidaJogador WHERE PartidaID = 2 AND JogadorID = 10"));
        db.close();
    }

    /** 15 → 16: os pedidos continuam (sem corrida) e a mesa de cada mão passa a existir, vazia. */
    @Test
    public void migracao15Para16CriaAMesaEMantemOsPedidos() throws IOException {
        SupportSQLiteDatabase db = helper.createDatabase(BANCO_TESTE, 15);
        db.execSQL("INSERT INTO PedidoTruco (PartidaJogadaID, PartidaID, JogadorID, TimeID, Pontos, Ganhou) " +
                "VALUES (1, 1, 10, 7, 3, 1)");
        db.close();

        db = helper.runMigrationsAndValidate(BANCO_TESTE, 16, true, AppRoomDatabase.MIGRATION_15_16);

        assertEquals(1, contar(db, "SELECT COUNT(*) FROM PedidoTruco"));
        assertEquals(0, contar(db, "SELECT Correu FROM PedidoTruco"));
        assertEquals(0, contar(db, "SELECT COUNT(*) FROM PartidaJogadaJogador"));
        db.execSQL("INSERT INTO PartidaJogadaJogador (PartidaJogadaID, PartidaID, JogadorID, TimeID) VALUES (1, 1, 10, 7)");
        assertEquals(1, contar(db, "SELECT COUNT(*) FROM PartidaJogadaJogador WHERE PartidaJogadaID = 1"));
        db.close();
    }

    /** 16 → 17: as mãos continuam e ficam sem marca de mão de 11 (0). */
    @Test
    public void migracao16Para17MantemAsMaos() throws IOException {
        SupportSQLiteDatabase db = helper.createDatabase(BANCO_TESTE, 16);
        db.execSQL("INSERT INTO PartidaJogada (PartidaID, TimeID, JogadorID, Pontos, PontosTime1, PontosTime2, VitoriasTime1, VitoriasTime2, Vitoria) " +
                "VALUES (1, 7, 10, 3, 11, 4, 0, 0, 1)");
        db.close();

        db = helper.runMigrationsAndValidate(BANCO_TESTE, 17, true, AppRoomDatabase.MIGRATION_16_17);

        assertEquals(1, contar(db, "SELECT COUNT(*) FROM PartidaJogada"));
        assertEquals(0, contar(db, "SELECT MaoDeOnze FROM PartidaJogada"));
        assertEquals(11, contar(db, "SELECT PontosTime1 FROM PartidaJogada"));
        db.close();
    }

    /** 17 → 18: as mãos continuam e ficam sem hora (0). */
    @Test
    public void migracao17Para18MantemAsMaosSemHora() throws IOException {
        SupportSQLiteDatabase db = helper.createDatabase(BANCO_TESTE, 17);
        db.execSQL("INSERT INTO PartidaJogada (PartidaID, TimeID, JogadorID, Pontos, PontosTime1, PontosTime2, VitoriasTime1, VitoriasTime2, Vitoria, MaoDeOnze) " +
                "VALUES (1, 7, 10, 3, 11, 4, 0, 0, 1, 1)");
        db.close();

        db = helper.runMigrationsAndValidate(BANCO_TESTE, 18, true, AppRoomDatabase.MIGRATION_17_18);

        assertEquals(1, contar(db, "SELECT COUNT(*) FROM PartidaJogada"));
        assertEquals(0, contar(db, "SELECT DataHora FROM PartidaJogada"));
        assertEquals(1, contar(db, "SELECT MaoDeOnze FROM PartidaJogada"));
        db.close();
    }

    private static long contar(SupportSQLiteDatabase db, String sql) {
        try (Cursor cursor = db.query(sql)) {
            cursor.moveToFirst();
            return cursor.getLong(0);
        }
    }
}
