package br.com.aj.truco.dao;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.PartidaJogadaJogador;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTruco;
import br.com.aj.truco.classe.Time;

@Database(entities = {
        Jogador.class,
        PartidaJogada.class,
        Time.class,
        Partida.class,
        PartidaJogador.class,
        PedidoTruco.class,
        PartidaJogadaJogador.class},
        version = AppRoomDatabase.DBVERSION
        //verificar se precisa mesmo de autoMigrations
        //, autoMigrations = {@AutoMigration(from = 6, to = 7), @AutoMigration(from = 7, to = 8), @AutoMigration(from = 8, to = 9), @AutoMigration(from = 9, to = 10)}
)
public abstract class AppRoomDatabase extends RoomDatabase {

    public abstract JogadorDAO jogadorDAO();

    public abstract PartidaJogadaDAO partidaJogadaDAO();

    public abstract TimeDAO timeDAO();

    public abstract PartidaDAO partidaDAO();

    public abstract PartidaJogadorDAO partidaJogadorDAO();

    public abstract PedidoTrucoDAO pedidoTrucoDAO();

    public abstract PartidaJogadaJogadorDAO partidaJogadaJogadorDAO();

    private static volatile AppRoomDatabase INSTANCE;
    public static final int DBVERSION = 18;
    /**
     * Fecha o banco e descarta a instância (usado na importação do backup).
     */
    public static void fecharBanco() {
        synchronized (AppRoomDatabase.class) {
            if (INSTANCE != null) {
                INSTANCE.close();
                INSTANCE = null;
            }
        }
    }

    public static AppRoomDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppRoomDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppRoomDatabase.class, "app_database")
                            .addMigrations(MIGRATION_6_7)
                            .addMigrations(MIGRATION_7_8)
                            .addMigrations(MIGRATION_8_9)
                            .addMigrations(MIGRATION_9_10)
                            .addMigrations(MIGRATION_10_11)
                            .addMigrations(MIGRATION_11_12)
                            .addMigrations(MIGRATION_12_13)
                            .addMigrations(MIGRATION_13_14)
                            .addMigrations(MIGRATION_14_15)
                            .addMigrations(MIGRATION_15_16)
                            .addMigrations(MIGRATION_16_17)
                            .addMigrations(MIGRATION_17_18)
                            // .fallbackToDestructiveMigration()
                            .allowMainThreadQueries()
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    public static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {

            database.execSQL("ALTER TABLE PartidaJogada ADD COLUMN TimeID INTEGER");

        }
    };
    public static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {

            database.execSQL("ALTER TABLE Jogador ADD COLUMN Ativo INTEGER");

        }
    };
    public static final Migration MIGRATION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {

            database.execSQL("ALTER TABLE Partida ADD COLUMN NomeTime1 VARCHAR2");
            database.execSQL("ALTER TABLE Partida ADD COLUMN NomeTime2 VARCHAR2");
            database.execSQL("UPDATE Partida SET NomeTime1 = 'Novos', NomeTime2 = 'Velhos'");

        }
    };
    public static final Migration MIGRATION_9_10 = new Migration(9, 10) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE 'Partida' ADD COLUMN 'Time1ID' INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE 'Partida' ADD COLUMN 'Time2ID' INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE 'Time' ADD COLUMN 'Ativo' INTEGER");
            database.execSQL("UPDATE Partida SET Time1ID = 1, Time2ID = 2");

        }
    };
    public static final Migration MIGRATION_10_11 = new Migration(10, 11) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE 'Time' ADD COLUMN 'Ordem' INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE 'PartidaJogador' ADD COLUMN 'QuedasGanhas' INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE 'PartidaJogador' ADD COLUMN 'QuedasPerdidas' INTEGER NOT NULL DEFAULT 0");

        }
    };

    /**
     * Versão 12: sem alteração de estrutura. Zera as quedas gravadas até aqui, pois estavam
     * incorretas (TimeJogadorID não era gravado). A contagem correta começa a partir desta versão.
     */
    public static final Migration MIGRATION_11_12 = new Migration(11, 12) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("UPDATE PartidaJogador SET QuedasGanhas = 0, QuedasPerdidas = 0");
        }
    };

    /**
     * Versão 13: nova tabela PedidoTruco, com quem pediu truco, seis, nove ou doze em cada mão.
     */
    public static final Migration MIGRATION_12_13 = new Migration(12, 13) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `PedidoTruco` (`PedidoTrucoID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`PartidaJogadaID` INTEGER NOT NULL, `PartidaID` INTEGER NOT NULL, `JogadorID` INTEGER NOT NULL, " +
                    "`TimeID` INTEGER NOT NULL, `Pontos` INTEGER NOT NULL, `Ganhou` INTEGER NOT NULL)");
        }
    };

    /**
     * Versão 14: cor do time (posição na paleta; 0 = sem cor escolhida, usa a cor padrão pela ordem).
     */
    public static final Migration MIGRATION_13_14 = new Migration(13, 14) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE 'Time' ADD COLUMN 'Cor' INTEGER NOT NULL DEFAULT 0");
        }
    };

    /**
     * Versão 15: sem alteração de estrutura. Junta as linhas duplicadas de PartidaJogador (mesma
     * partida e jogador), criadas pelo bug da nova partida na tela de Jogadores: a linha mais antiga
     * recebe a soma de todas e as demais são apagadas.
     */
    public static final Migration MIGRATION_14_15 = new Migration(14, 15) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("UPDATE PartidaJogador SET " +
                    "   Vitoria = (SELECT SUM(Vitoria) FROM PartidaJogador p WHERE p.PartidaID = PartidaJogador.PartidaID AND p.JogadorID = PartidaJogador.JogadorID)," +
                    "   Derrota = (SELECT SUM(Derrota) FROM PartidaJogador p WHERE p.PartidaID = PartidaJogador.PartidaID AND p.JogadorID = PartidaJogador.JogadorID)," +
                    "   PontosGanhos = (SELECT SUM(PontosGanhos) FROM PartidaJogador p WHERE p.PartidaID = PartidaJogador.PartidaID AND p.JogadorID = PartidaJogador.JogadorID)," +
                    "   PontosPerdidos = (SELECT SUM(PontosPerdidos) FROM PartidaJogador p WHERE p.PartidaID = PartidaJogador.PartidaID AND p.JogadorID = PartidaJogador.JogadorID)," +
                    "   QuedasGanhas = (SELECT SUM(QuedasGanhas) FROM PartidaJogador p WHERE p.PartidaID = PartidaJogador.PartidaID AND p.JogadorID = PartidaJogador.JogadorID)," +
                    "   QuedasPerdidas = (SELECT SUM(QuedasPerdidas) FROM PartidaJogador p WHERE p.PartidaID = PartidaJogador.PartidaID AND p.JogadorID = PartidaJogador.JogadorID)," +
                    "   TimeJogadorID = (SELECT MAX(TimeJogadorID) FROM PartidaJogador p WHERE p.PartidaID = PartidaJogador.PartidaID AND p.JogadorID = PartidaJogador.JogadorID)" +
                    " WHERE PartidaJogadorID IN (SELECT MIN(PartidaJogadorID) FROM PartidaJogador " +
                    "                             GROUP BY PartidaID, JogadorID HAVING COUNT(*) > 1)");

            database.execSQL("DELETE FROM PartidaJogador " +
                    " WHERE PartidaJogadorID NOT IN (SELECT MIN(PartidaJogadorID) FROM PartidaJogador " +
                    "                                 GROUP BY PartidaID, JogadorID)");
        }
    };

    /**
     * Mesa de cada mão (tabela PartidaJogadaJogador) e a marca de quem correu do truco
     * (PedidoTruco.Correu). Os dados existentes ficam como estão: as mãos antigas não têm mesa.
     */
    public static final Migration MIGRATION_15_16 = new Migration(15, 16) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `PartidaJogadaJogador` (" +
                    "`PartidaJogadaJogadorID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`PartidaJogadaID` INTEGER NOT NULL, `PartidaID` INTEGER NOT NULL, " +
                    "`JogadorID` INTEGER NOT NULL, `TimeID` INTEGER NOT NULL)");
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_PartidaJogadaJogador_PartidaJogadaID` " +
                    "ON `PartidaJogadaJogador` (`PartidaJogadaID`)");
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_PartidaJogadaJogador_PartidaID` " +
                    "ON `PartidaJogadaJogador` (`PartidaID`)");
            database.execSQL("ALTER TABLE `PedidoTruco` ADD COLUMN `Correu` INTEGER NOT NULL DEFAULT 0");
        }
    };

    /** Mão de 11: se o time com 11 jogou (1) ou correu (2); as mãos existentes ficam com 0. */
    public static final Migration MIGRATION_16_17 = new Migration(16, 17) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE `PartidaJogada` ADD COLUMN `MaoDeOnze` INTEGER NOT NULL DEFAULT 0");
        }
    };

    /** Hora em que cada mão foi marcada; as mãos existentes ficam com 0 (sem hora). */
    public static final Migration MIGRATION_17_18 = new Migration(17, 18) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE `PartidaJogada` ADD COLUMN `DataHora` INTEGER NOT NULL DEFAULT 0");
        }
    };
}
