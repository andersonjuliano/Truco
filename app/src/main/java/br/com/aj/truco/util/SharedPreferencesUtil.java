package br.com.aj.truco.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

public class SharedPreferencesUtil {

    public static final String KEY_PARTIDAID_ATIVA = "KEY_PARTIDAID_ATIVA";
    public static final String KEY_TEMA_ESCURO = "KEY_TEMA_ESCURO";
    //lembrete de backup: intervalo em dias (texto, vem do ListPreference; "0" = nunca)
    public static final String KEY_LEMBRETE_BACKUP_DIAS = "KEY_LEMBRETE_BACKUP_DIAS";
    //data (ms) do último Exportar e número da última mão naquele momento
    public static final String KEY_DATA_ULTIMO_BACKUP = "KEY_DATA_ULTIMO_BACKUP";
    public static final String KEY_ULTIMA_JOGADA_BACKUP = "KEY_ULTIMA_JOGADA_BACKUP";
    //estilo dos quadros do placar (ListPreference): preenchido ou só a borda na cor do time
    public static final String KEY_ESTILO_PLACAR = "KEY_ESTILO_PLACAR";
    public static final String ESTILO_PLACAR_PREENCHIDO = "preenchido";
    public static final String ESTILO_PLACAR_BORDA = "borda";


    public static SharedPreferences getAppSharedPreferences(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }
}
