package br.com.aj.truco.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.util.Log;

import androidx.sqlite.db.SupportSQLiteDatabase;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.dao.AppRoomDatabase;

///Exporta e importa o banco de dados (arquivo .db) por meio do seletor de arquivos do Android
public final class BackupUtil {

    private static final String TAG = BackupUtil.class.getSimpleName();

    public enum ResultadoImportacao {
        SUCESSO,
        ARQUIVO_INVALIDO,
        VERSAO_MAIS_NOVA,
        ERRO
    }

    //nome real do banco usado no Room.databaseBuilder
    private static final String NOME_BANCO = "app_database";
    private static final String NOME_COPIA_SEGURANCA = "backup_antes_importacao.db";
    //menor versão que as migrações registradas conseguem atualizar (MIGRATION_6_7)
    private static final int VERSAO_MINIMA = 6;
    private static final String[] TABELAS_OBRIGATORIAS = {"Partida", "Jogador", "Time", "PartidaJogada", "PartidaJogador"};

    private BackupUtil() {
    }

    /**
     * Gera uma cópia do banco e grava no destino escolhido pelo usuário.
     */
    public static void exportar(Context context, Uri destino) throws IOException {
        File temporario = new File(context.getCacheDir(), "exportacao.db");
        try {
            gerarCopia(context, temporario);
            try (InputStream in = new FileInputStream(temporario);
                 OutputStream out = context.getContentResolver().openOutputStream(destino, "wt")) {
                if (out == null)
                    throw new IOException("Destino indisponível");
                copiar(in, out);
            }
        } finally {
            apagar(temporario);
        }
    }

    /**
     * Valida o arquivo escolhido e substitui o banco atual por ele. Antes, guarda uma cópia de
     * segurança do banco atual; se a troca falhar, restaura essa cópia.
     * Após SUCESSO ou ERRO o app deve ser reiniciado (o banco pode ter sido fechado).
     */
    public static ResultadoImportacao importar(Context context, Uri origem) {
        File importado = new File(context.getCacheDir(), "importacao.db");
        try {
            try (InputStream in = context.getContentResolver().openInputStream(origem);
                 OutputStream out = new FileOutputStream(importado)) {
                if (in == null)
                    return ResultadoImportacao.ERRO;
                copiar(in, out);
            }

            ResultadoImportacao validacao = validar(importado);
            if (validacao != ResultadoImportacao.SUCESSO)
                return validacao;

            File copiaSeguranca = new File(context.getFilesDir(), NOME_COPIA_SEGURANCA);
            gerarCopia(context, copiaSeguranca);

            File banco = context.getDatabasePath(NOME_BANCO);
            AppRoomDatabase.fecharBanco();
            try {
                substituirBanco(banco, importado);
                //reabre o banco (executa as migrações, se o backup for de versão anterior)
                atualizarPartidaAtiva(context);
            } catch (Exception e) {
                Log.e(TAG, "Erro ao substituir o banco, restaurando a cópia de segurança", e);
                AppRoomDatabase.fecharBanco();
                substituirBanco(banco, copiaSeguranca);
                return ResultadoImportacao.ERRO;
            }

            return ResultadoImportacao.SUCESSO;

        } catch (Exception e) {
            Log.e(TAG, "Erro ao importar backup", e);
            return ResultadoImportacao.ERRO;
        } finally {
            apagar(importado);
        }
    }

    /**
     * Cópia consistente e compactada do banco aberto (VACUUM INTO não aceita arquivo existente).
     */
    private static void gerarCopia(Context context, File destino) throws IOException {
        if (!apagar(destino))
            throw new IOException("Não foi possível apagar " + destino.getName());
        SupportSQLiteDatabase db = AppRoomDatabase.getDatabase(context).getOpenHelper().getWritableDatabase();
        db.execSQL("VACUUM INTO '" + destino.getAbsolutePath().replace("'", "''") + "'");
    }

    private static ResultadoImportacao validar(File arquivo) {
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(arquivo.getPath(), null, SQLiteDatabase.OPEN_READONLY)) {

            int versao = db.getVersion();
            if (versao > AppRoomDatabase.DBVERSION)
                return ResultadoImportacao.VERSAO_MAIS_NOVA;
            if (versao < VERSAO_MINIMA)
                return ResultadoImportacao.ARQUIVO_INVALIDO;

            for (String tabela : TABELAS_OBRIGATORIAS) {
                try (Cursor cursor = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", new String[]{tabela})) {
                    if (!cursor.moveToFirst())
                        return ResultadoImportacao.ARQUIVO_INVALIDO;
                }
            }
            return ResultadoImportacao.SUCESSO;

        } catch (Exception e) {
            //não é um banco SQLite válido
            Log.e(TAG, "Arquivo de backup inválido", e);
            return ResultadoImportacao.ARQUIVO_INVALIDO;
        }
    }

    /**
     * Coloca o arquivo no lugar do banco. Remove os arquivos de trabalho do banco anterior
     * (-wal, -shm, -journal), que corromperiam o banco novo.
     */
    private static void substituirBanco(File banco, File origem) throws IOException {
        for (String sufixo : new String[]{"-wal", "-shm", "-journal"}) {
            File arquivo = new File(banco.getPath() + sufixo);
            if (!apagar(arquivo))
                throw new IOException("Não foi possível apagar " + arquivo.getName());
        }
        try (InputStream in = new FileInputStream(origem);
             OutputStream out = new FileOutputStream(banco)) {
            copiar(in, out);
        }
    }

    /**
     * A partida ativa passa a ser a última partida do backup (ou nenhuma).
     */
    private static void atualizarPartidaAtiva(Context context) {
        Partida ultima = AppRoomDatabase.getDatabase(context).partidaDAO().getLastPartida();
        SharedPreferences.Editor editor = SharedPreferencesUtil.getAppSharedPreferences(context).edit();
        editor.putLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, ultima != null ? ultima.getPartidaID() : 0);
        editor.apply();
    }

    /**
     * Apaga o arquivo, se existir; registra no log quando não consegue.
     */
    private static boolean apagar(File arquivo) {
        if (!arquivo.exists() || arquivo.delete())
            return true;
        Log.w(TAG, "Não foi possível apagar " + arquivo.getName());
        return false;
    }

    private static void copiar(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[8192];
        int lidos;
        while ((lidos = in.read(buffer)) != -1)
            out.write(buffer, 0, lidos);
        out.flush();
    }
}
