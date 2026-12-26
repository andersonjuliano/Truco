package br.com.aj.truco.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.preference.PreferenceManager;

import androidx.appcompat.app.AppCompatDelegate;

public class SharedPreferencesUtil {

    public static final String KEY_PARTIDAID_ATIVA = "KEY_PARTIDAID_ATIVA";
    //antiga chave liga/desliga do tema escuro; usada só para converter para KEY_TEMA
    public static final String KEY_TEMA_ESCURO = "KEY_TEMA_ESCURO";
    //tema do app (ListPreference): seguir o sistema, claro ou escuro
    public static final String KEY_TEMA = "KEY_TEMA";
    public static final String TEMA_SISTEMA = "sistema";
    public static final String TEMA_CLARO = "claro";
    public static final String TEMA_ESCURO = "escuro";
    //lembrete de backup: intervalo em dias (texto, vem do ListPreference; "0" = nunca)
    public static final String KEY_LEMBRETE_BACKUP_DIAS = "KEY_LEMBRETE_BACKUP_DIAS";
    //data (ms) do último Exportar e número da última mão naquele momento
    //backup automático ao abrir o app e a pasta escolhida (endereço com permissão guardada)
    public static final String KEY_BACKUP_AUTOMATICO = "KEY_BACKUP_AUTOMATICO";
    public static final String KEY_PASTA_BACKUP = "KEY_PASTA_BACKUP";
    public static final String KEY_DATA_ULTIMO_BACKUP = "KEY_DATA_ULTIMO_BACKUP";
    public static final String KEY_ULTIMA_JOGADA_BACKUP = "KEY_ULTIMA_JOGADA_BACKUP";
    //estilo dos quadros do placar (ListPreference): preenchido ou só a borda na cor do time
    public static final String KEY_ESTILO_PLACAR = "KEY_ESTILO_PLACAR";
    //última escolha do Ranking (gravada como texto, não como id do botão)
    public static final String KEY_RANKING_CRITERIO = "KEY_RANKING_CRITERIO";
    public static final String KEY_RANKING_PERIODO = "KEY_RANKING_PERIODO";
    //jogadores mostrados no Ranking, Conquistas e Retrospectiva: opção e ids marcados em Escolher
    public static final String KEY_JOGADORES_MODO = "KEY_JOGADORES_MODO";
    public static final String KEY_JOGADORES_VISIVEIS = "KEY_JOGADORES_VISIVEIS";
    public static final String ESTILO_PLACAR_PREENCHIDO = "preenchido";
    public static final String ESTILO_PLACAR_BORDA = "borda";
    //narração do placar (ListPreference)
    public static final String KEY_NARRAR_PLACAR = "KEY_NARRAR_PLACAR";
    //placar: vibrar ao fechar a queda e perguntar quem pediu truco (ambos ligados por padrão)
    public static final String KEY_VIBRAR_QUEDA = "KEY_VIBRAR_QUEDA";
    public static final String KEY_MARCAR_PEDIDOS = "KEY_MARCAR_PEDIDOS";
    //botão Correu no placar (só vale com KEY_MARCAR_PEDIDOS ligado)
    public static final String KEY_MARCAR_CORREU = "KEY_MARCAR_CORREU";
    //o botão Correu já foi confirmado uma vez: depois marca direto
    //regra da mão de 11 no placar (ligada por padrão)
    public static final String KEY_REGRA_MAO_DE_ONZE = "KEY_REGRA_MAO_DE_ONZE";
    public static final String KEY_CORREU_CONFIRMADO = "KEY_CORREU_CONFIRMADO";
    //pontos atrás (6 a 11) que o vencedor precisa ter superado para a queda ser uma virada
    public static final String KEY_VIRADA_DESVANTAGEM = "KEY_VIRADA_DESVANTAGEM";
    //intervalo entre mãos (minutos) acima do qual é pausa
    public static final String KEY_PAUSA_MINUTOS = "KEY_PAUSA_MINUTOS";
    public static final String KEY_LEGENDA_COMPARTILHAR = "KEY_LEGENDA_COMPARTILHAR";
    //seção "Recordes dos destaques" na tela Recordes (ligada por padrão)
    public static final String KEY_RECORDES_DESTAQUES = "KEY_RECORDES_DESTAQUES";
    public static final String NARRAR_DESLIGADO = "desligado";
    public static final String NARRAR_QUEDAS = "quedas";
    public static final String NARRAR_MAO_DE_ONZE = "mao_de_onze";
    public static final String NARRAR_INTERMEDIARIO = "intermediario";
    public static final String NARRAR_TODA_MAO = "toda_mao";


    /**
     * Retorna o tema escolhido. Na primeira vez converte a antiga opção liga/desliga
     * (KEY_TEMA_ESCURO) e grava o resultado; instalação nova segue o sistema.
     */
    public static String getTema(Context context) {
        SharedPreferences prefs = getAppSharedPreferences(context);
        String tema = prefs.getString(KEY_TEMA, null);
        if (tema == null) {
            if (prefs.contains(KEY_TEMA_ESCURO))
                tema = prefs.getBoolean(KEY_TEMA_ESCURO, false) ? TEMA_ESCURO : TEMA_CLARO;
            else
                tema = TEMA_SISTEMA;
            prefs.edit().putString(KEY_TEMA, tema).apply();
        }
        return tema;
    }

    public static void aplicarTema(Context context) {
        aplicarTema(getTema(context));
    }

    public static void aplicarTema(String tema) {
        if (TEMA_ESCURO.equals(tema))
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        else if (TEMA_CLARO.equals(tema))
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        else
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public static SharedPreferences getAppSharedPreferences(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    /** Desvantagem mínima da virada escolhida nas configurações (padrão 6). */
    public static int getDesvantagemVirada(Context context) {
        try {
            return Integer.parseInt(getAppSharedPreferences(context).getString(KEY_VIRADA_DESVANTAGEM,
                    String.valueOf(ViradasUtil.DESVANTAGEM_PADRAO)));
        } catch (NumberFormatException e) {
            return ViradasUtil.DESVANTAGEM_PADRAO;
        }
    }

    /** Limite de pausa em milissegundos: intervalo entre mãos acima disso conta como uma mão média. */
    public static long getLimitePausa(Context context) {
        int minutos;
        try {
            minutos = Integer.parseInt(getAppSharedPreferences(context).getString(KEY_PAUSA_MINUTOS,
                    String.valueOf(TempoUtil.PAUSA_PADRAO_MINUTOS)));
        } catch (NumberFormatException e) {
            minutos = TempoUtil.PAUSA_PADRAO_MINUTOS;
        }
        return minutos * 60000L;
    }

    /** Incluir a explicação dos destaques no texto e na imagem compartilhados. */
    /** Mostra o botão Correu: precisa de "Marcar quem pediu" e "Marcar quando correm" ligados. */
    public static boolean marcarCorreu(Context context) {
        SharedPreferences prefs = getAppSharedPreferences(context);
        return prefs.getBoolean(KEY_MARCAR_PEDIDOS, true) && prefs.getBoolean(KEY_MARCAR_CORREU, true);
    }

    public static boolean regraMaoDeOnze(Context context) {
        return getAppSharedPreferences(context).getBoolean(KEY_REGRA_MAO_DE_ONZE, true);
    }

    public static boolean correuConfirmado(Context context) {
        return getAppSharedPreferences(context).getBoolean(KEY_CORREU_CONFIRMADO, false);
    }

    public static void setCorreuConfirmado(Context context) {
        getAppSharedPreferences(context).edit().putBoolean(KEY_CORREU_CONFIRMADO, true).apply();
    }

    public static boolean mostrarRecordesDestaques(Context context) {
        return getAppSharedPreferences(context).getBoolean(KEY_RECORDES_DESTAQUES, true);
    }

    public static boolean isBackupAutomatico(Context context) {
        return getAppSharedPreferences(context).getBoolean(KEY_BACKUP_AUTOMATICO, false);
    }

    /** Pasta do backup automático; null se ainda não foi escolhida. */
    public static Uri getPastaBackup(Context context) {
        String pasta = getAppSharedPreferences(context).getString(KEY_PASTA_BACKUP, null);
        return pasta == null || pasta.isEmpty() ? null : Uri.parse(pasta);
    }

    public static void setPastaBackup(Context context, Uri pasta) {
        getAppSharedPreferences(context).edit().putString(KEY_PASTA_BACKUP, pasta.toString()).apply();
    }

    public static boolean incluirLegendaAoCompartilhar(Context context) {
        return getAppSharedPreferences(context).getBoolean(KEY_LEGENDA_COMPARTILHAR, false);
    }
}
