package br.com.aj.truco.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import androidx.sqlite.db.SupportSQLiteDatabase;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import br.com.aj.truco.R;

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
    //intervalo padrão do lembrete de backup, em dias
    private static final int LEMBRETE_PADRAO_DIAS = 15;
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
            registrarBackup(context);
        } finally {
            apagar(temporario);
        }
    }

    ///Guarda a data do backup e o número da última mão, usados pelo lembrete
    private static void registrarBackup(Context context) {
        SharedPreferencesUtil.getAppSharedPreferences(context).edit()
                .putLong(SharedPreferencesUtil.KEY_DATA_ULTIMO_BACKUP, System.currentTimeMillis())
                .putLong(SharedPreferencesUtil.KEY_ULTIMA_JOGADA_BACKUP,
                        AppRoomDatabase.getDatabase(context).partidaJogadaDAO().getUltimoID())
                .apply();
    }

    /**
     * Dias desde o último backup exportado; -1 se nunca foi feito.
     */
    public static int diasDesdeUltimoBackup(Context context) {
        long data = SharedPreferencesUtil.getAppSharedPreferences(context).getLong(SharedPreferencesUtil.KEY_DATA_ULTIMO_BACKUP, 0);
        if (data == 0)
            return -1;
        return (int) TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - data);
    }

    /**
     * Indica se deve lembrar o usuário de fazer backup: o lembrete está ligado, houve mãos
     * marcadas depois do último backup e ele nunca foi feito ou já passou do intervalo escolhido.
     */
    public static boolean precisaLembrar(Context context) {
        SharedPreferences prefs = SharedPreferencesUtil.getAppSharedPreferences(context);
        int intervalo;
        try {
            intervalo = Integer.parseInt(prefs.getString(SharedPreferencesUtil.KEY_LEMBRETE_BACKUP_DIAS, String.valueOf(LEMBRETE_PADRAO_DIAS)));
        } catch (NumberFormatException e) {
            intervalo = LEMBRETE_PADRAO_DIAS;
        }
        if (intervalo <= 0)
            return false;

        long ultimaJogada = AppRoomDatabase.getDatabase(context).partidaJogadaDAO().getUltimoID();
        if (ultimaJogada <= prefs.getLong(SharedPreferencesUtil.KEY_ULTIMA_JOGADA_BACKUP, 0))
            return false;

        int dias = diasDesdeUltimoBackup(context);
        return dias < 0 || dias >= intervalo;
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

    /** Seletor de arquivos para salvar o backup (o nome leva a data de hoje). */
    public static Intent intentExportar(Context context) {
        String data = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/octet-stream");
        intent.putExtra(Intent.EXTRA_TITLE, context.getString(R.string.backup_nome_arquivo, data));
        return intent;
    }

    /** Seletor de arquivos para escolher o backup a importar. */
    public static Intent intentImportar() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        return intent;
    }

    /** Grava o backup no arquivo escolhido e avisa o resultado. */
    public static void concluirExportacao(Context context, Uri destino) {
        try {
            exportar(context, destino);
            Toast.makeText(context, R.string.backup_exportado, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.e(TAG, "Erro ao exportar backup", e);
            Toast.makeText(context, R.string.backup_erro_exportar, Toast.LENGTH_LONG).show();
        }
    }

    /** Importa o backup escolhido, avisa o resultado e reinicia o app quando o banco foi trocado. */
    public static void concluirImportacao(Activity activity, Uri origem) {
        switch (importar(activity, origem)) {
            case SUCESSO:
                Toast.makeText(activity, R.string.backup_importado, Toast.LENGTH_LONG).show();
                reiniciarApp(activity);
                break;
            case VERSAO_MAIS_NOVA:
                new android.app.AlertDialog.Builder(activity)
                        .setMessage(R.string.backup_versao_nova)
                        .setPositiveButton(R.string.ok, null)
                        .show();
                break;
            case ARQUIVO_INVALIDO:
                Toast.makeText(activity, R.string.backup_arquivo_invalido, Toast.LENGTH_LONG).show();
                break;
            default:
                //o banco pode ter sido fechado e restaurado: reinicia para reabrir
                Toast.makeText(activity, R.string.backup_erro_importar, Toast.LENGTH_LONG).show();
                reiniciarApp(activity);
                break;
        }
    }

    /**
     * Apaga partidas, mãos, pedidos, estatísticas, jogadores e times e zera a partida ativa.
     * As configurações (tema, placar, backup) ficam.
     */
    public static void apagarTudo(Context context) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(context);
        dbs.runInTransaction(() -> {
            dbs.pedidoTrucoDAO().deleteAll();
            dbs.partidaJogadaDAO().deleteAll();
            dbs.partidaJogadaJogadorDAO().deleteAll();
            dbs.partidaJogadorDAO().deleteAll();
            dbs.partidaDAO().deleteAll();
            dbs.jogadorDAO().deleteAll();
            dbs.timeDAO().deleteAll();
        });
        SharedPreferencesUtil.getAppSharedPreferences(context).edit()
                .putLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0).apply();
    }

    /** Reinicia o app para que todas as telas abram o banco novamente. */
    public static void reiniciarApp(Activity activity) {
        Intent intent = activity.getPackageManager().getLaunchIntentForPackage(activity.getPackageName());
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
        }
        activity.finish();
    }
}
