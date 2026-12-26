package br.com.aj.truco;

import android.app.Application;

import br.com.aj.truco.util.RegistroErrosUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;

///Início do app: registro de erros e tema, antes de abrir qualquer tela
public class TrucoApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        RegistroErrosUtil.instalar(this);
        //aplicado aqui, a tela já abre no tema certo (na MainActivity ela era criada duas vezes)
        SharedPreferencesUtil.aplicarTema(this);
    }
}
