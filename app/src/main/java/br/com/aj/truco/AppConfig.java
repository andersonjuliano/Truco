package br.com.aj.truco;

import com.github.mikephil.charting.BuildConfig;

import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.util.Constantes;

public class AppConfig {

    public static class AppBuild {
        public static boolean DEBUG = BuildConfig.DEBUG;
        public static String VERSION_NAME = Constantes.VERSAO;
        public static int VERSION_BANCO = AppRoomDatabase.DBVERSION;

    }


}
