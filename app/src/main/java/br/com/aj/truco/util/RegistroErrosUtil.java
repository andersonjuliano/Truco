package br.com.aj.truco.util;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import br.com.aj.truco.R;

/**
 * Registro dos erros que fecharam o app, num arquivo interno (nada é enviado). Também lê os
 * motivos dos últimos fechamentos, que o próprio Android guarda.
 */
public class RegistroErrosUtil {

    private static final String TAG = RegistroErrosUtil.class.getSimpleName();
    private static final String ARQUIVO = "registro_erros.txt";
    static final int MAXIMO = 10;
    private static final int TAMANHO_MAXIMO = 4000;
    static final String SEPARADOR = "\n----------\n";

    private RegistroErrosUtil() {
    }

    /** Grava o erro e devolve ao Android, que fecha o app como antes. */
    public static void instalar(Context context) {
        Context app = context.getApplicationContext();
        Thread.UncaughtExceptionHandler anterior = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, erro) -> {
            try {
                gravar(app, thread, erro);
            } catch (Throwable t) {
                //o registro nunca pode atrapalhar o fechamento
                Log.e(TAG, "Erro ao gravar o registro", t);
            } finally {
                if (anterior != null)
                    anterior.uncaughtException(thread, erro);
            }
        });
    }

    private static void gravar(Context context, Thread thread, Throwable erro) throws IOException {
        String novo = context.getString(R.string.registro_erros_item, dataHora(System.currentTimeMillis()),
                versao(context), Build.VERSION.RELEASE, thread.getName()) + "\n" + Log.getStackTraceString(erro).trim();
        Files.write(arquivo(context).toPath(), acrescentar(lerErros(context), novo).getBytes(StandardCharsets.UTF_8));
    }

    /** Erro novo primeiro, só os últimos MAXIMO e cada um com tamanho limitado (sem Android: testável). */
    static String acrescentar(String atual, String novo) {
        List<String> erros = new ArrayList<>();
        erros.add(novo.length() > TAMANHO_MAXIMO ? novo.substring(0, TAMANHO_MAXIMO) : novo);
        if (!atual.isEmpty())
            erros.addAll(Arrays.asList(atual.split(SEPARADOR)));
        return String.join(SEPARADOR, erros.subList(0, Math.min(MAXIMO, erros.size())));
    }

    /** Erros gravados, do mais novo para o mais antigo; vazio se não há. */
    public static String lerErros(Context context) {
        File arquivo = arquivo(context);
        if (!arquivo.exists())
            return "";
        try {
            return new String(Files.readAllBytes(arquivo.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.e(TAG, "Erro ao ler o registro", e);
            return "";
        }
    }

    /** Texto da tela: erros gravados e fechamentos anormais guardados pelo Android; null se não há nada. */
    public static String montarTexto(Context context) {
        List<String> partes = new ArrayList<>();
        String erros = lerErros(context);
        if (!erros.isEmpty())
            partes.add(erros);
        String fechamentos = String.join("\n", fechamentos(context));
        if (!fechamentos.isEmpty())
            partes.add(context.getString(R.string.registro_erros_fechamentos, fechamentos));
        return partes.isEmpty() ? null : String.join("\n\n", partes);
    }

    private static List<String> fechamentos(Context context) {
        ActivityManager manager = context.getSystemService(ActivityManager.class);
        if (manager == null)
            return Collections.emptyList();
        List<String> linhas = new ArrayList<>();
        for (ApplicationExitInfo info : manager.getHistoricalProcessExitReasons(null, 0, 0)) {
            boolean naTela = info.getImportance() <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
            int motivo = motivo(info.getReason(), naTela);
            if (motivo == 0)
                continue;
            linhas.add(context.getString(R.string.registro_erros_fechamento, dataHora(info.getTimestamp()),
                    context.getString(motivo), info.getReason(), info.getDescription() == null ? "" : info.getDescription()));
        }
        return linhas;
    }

    /** Texto do motivo; 0 = fechamento normal (pelo usuário, atualização, segundo plano). */
    private static int motivo(int motivo, boolean naTela) {
        switch (motivo) {
            case ApplicationExitInfo.REASON_CRASH:
                return R.string.fechamento_erro;
            case ApplicationExitInfo.REASON_CRASH_NATIVE:
                return R.string.fechamento_erro_nativo;
            case ApplicationExitInfo.REASON_ANR:
                return R.string.fechamento_travou;
            case ApplicationExitInfo.REASON_INITIALIZATION_FAILURE:
                return R.string.fechamento_nao_iniciou;
            case ApplicationExitInfo.REASON_USER_REQUESTED:
            case ApplicationExitInfo.REASON_USER_STOPPED:
            case ApplicationExitInfo.REASON_PERMISSION_CHANGE:
            case ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE:
            case ApplicationExitInfo.REASON_PACKAGE_UPDATED:
                return 0;
            case ApplicationExitInfo.REASON_LOW_MEMORY:
                return naTela ? R.string.fechamento_memoria : 0;
            default:
                return naTela ? R.string.fechamento_outro : 0;
        }
    }

    /** Apaga os erros gravados (os fechamentos são do Android e ficam). */
    public static void limpar(Context context) {
        try {
            Files.write(arquivo(context).toPath(), new byte[0]);
        } catch (IOException e) {
            Log.e(TAG, "Erro ao limpar o registro", e);
        }
    }

    private static File arquivo(Context context) {
        return new File(context.getFilesDir(), ARQUIVO);
    }

    private static String dataHora(long data) {
        return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(new Date(data));
    }

    private static String versao(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }
}
