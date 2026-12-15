package br.com.aj.truco.dao;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.room.AutoMigration;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTruco;
import br.com.aj.truco.classe.Time;


@Database(entities = {
        Jogador.class,
        PartidaJogada.class,
        Time.class,
        Partida.class,
        PartidaJogador.class,
        PedidoTruco.class},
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

    private static volatile AppRoomDatabase INSTANCE;
    //static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(NUMBER_OF_THREADS);
    static final ExecutorService databaseWriteExecutor = Executors.newSingleThreadExecutor();

    public static final int DBVERSION = 14;
    public static final String DATABASE_NAME = "truco-db.db";
    private final MutableLiveData<Boolean> mIsDatabaseCreated = new MutableLiveData<>();

    /**
     * Check whether the database already exists and expose it via {@link #getDatabaseCreated()}
     */
    private void updateDatabaseCreated(final Context context) {
        if (context.getDatabasePath(DATABASE_NAME).exists()) {
            setDatabaseCreated();
        }
    }

    private void setDatabaseCreated() {
        mIsDatabaseCreated.postValue(true);
    }

    public LiveData<Boolean> getDatabaseCreated() {
        return mIsDatabaseCreated;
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
                            // .fallbackToDestructiveMigration()
                            .allowMainThreadQueries()
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {

            database.execSQL("ALTER TABLE PartidaJogada ADD COLUMN TimeID INTEGER NULL");

        }
    };
    static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {

            database.execSQL("ALTER TABLE Jogador ADD COLUMN Ativo INTEGER");

        }
    };
    static final Migration MIGRATION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {

            database.execSQL("ALTER TABLE Partida ADD COLUMN NomeTime1 VARCHAR2");
            database.execSQL("ALTER TABLE Partida ADD COLUMN NomeTime2 VARCHAR2");
            database.execSQL("UPDATE Partida SET NomeTime1 = 'Novos', NomeTime2 = 'Velhos'");

        }
    };
    static final Migration MIGRATION_9_10 = new Migration(9, 10) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE 'Partida' ADD COLUMN 'Time1ID' INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE 'Partida' ADD COLUMN 'Time2ID' INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE 'Time' ADD COLUMN 'Ativo' INTEGER");
            database.execSQL("UPDATE Partida SET Time1ID = 1, Time2ID = 2");

        }
    };
    static final Migration MIGRATION_10_11 = new Migration(10, 11) {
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
    static final Migration MIGRATION_11_12 = new Migration(11, 12) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("UPDATE PartidaJogador SET QuedasGanhas = 0, QuedasPerdidas = 0");
        }
    };

    /**
     * Versão 13: nova tabela PedidoTruco, com quem pediu truco, seis, nove ou doze em cada mão.
     */
    static final Migration MIGRATION_12_13 = new Migration(12, 13) {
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
    static final Migration MIGRATION_13_14 = new Migration(13, 14) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE 'Time' ADD COLUMN 'Cor' INTEGER NOT NULL DEFAULT 0");
        }
    };
}
