package br.com.aj.truco.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.util.Calendar;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Troca de um time que está na partida ativa por outro: corrigindo a própria partida
 * ou encerrando-a e iniciando uma nova.
 */
public class PartidaUtil {

    /**
     * Corrige a partida atual: o time novo assume o lugar do antigo nos times ativos,
     * nos jogadores, na partida e nas mãos/pedidos desta partida (outras partidas ficam intactas).
     */
    public static void trocarTimeNaPartida(Context context, Partida partida, Time antigo, Time novo) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(context);
        dbs.runInTransaction(() -> {
            trocarTimeAtivo(dbs, partida, antigo, novo);

            if (partida.getTime1ID() == antigo.getTimeID()) {
                partida.setTime1ID(novo.getTimeID());
                partida.setNomeTime1(novo.getNome());
            } else if (partida.getTime2ID() == antigo.getTimeID()) {
                partida.setTime2ID(novo.getTimeID());
                partida.setNomeTime2(novo.getNome());
            }
            dbs.partidaDAO().update(partida);

            dbs.partidaJogadaDAO().trocarTime(partida.getPartidaID(), antigo.getTimeID(), novo.getTimeID());
            dbs.pedidoTrucoDAO().trocarTime(partida.getPartidaID(), antigo.getTimeID(), novo.getTimeID());
            dbs.partidaJogadorDAO().trocarTime(partida.getPartidaID(), antigo.getTimeID(), novo.getTimeID());
        });
        //o placar relê a partida ao voltar para a tela (onResume), mantendo o pé atual
        Toast.makeText(context, R.string.time_trocado, Toast.LENGTH_LONG).show();
    }

    /**
     * Troca o time ativo e inicia uma nova partida com os mesmos times da atual (o novo no
     * lugar do antigo) e os jogadores da mesa; a partida anterior fica como estava e o resumo
     * dela é mostrado.
     */
    public static void trocarTimeENovaPartida(Activity activity, Partida anterior, Time antigo, Time novo) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(activity);
        long[] novaID = new long[1];
        dbs.runInTransaction(() -> {
            trocarTimeAtivo(dbs, anterior, antigo, novo);

            Partida partida = new Partida();
            partida.setDataPartida(Calendar.getInstance().getTime().getTime());
            Time time1 = anterior.getTime1ID() == antigo.getTimeID() ? novo : dbs.timeDAO().getTime(anterior.getTime1ID());
            Time time2 = anterior.getTime2ID() == antigo.getTimeID() ? novo : dbs.timeDAO().getTime(anterior.getTime2ID());
            partida.setTime1ID(time1.getTimeID());
            partida.setNomeTime1(time1.getNome());
            partida.setTime2ID(time2.getTimeID());
            partida.setNomeTime2(time2.getNome());
            novaID[0] = dbs.partidaDAO().insert(partida);

            for (Jogador jogador : dbs.jogadorDAO().getJogadoresNaPartida()) {
                PartidaJogador partidaJogador = new PartidaJogador();
                partidaJogador.setJogadorID(jogador.getJogadorID());
                partidaJogador.setPartidaID(novaID[0]);
                partidaJogador.setTimeJogadorID(jogador.getTimeID());
                dbs.partidaJogadorDAO().insert(partidaJogador);
            }
        });

        SharedPreferencesUtil.getAppSharedPreferences(activity).edit()
                .putLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, novaID[0]).apply();
        Toast.makeText(activity, R.string.action_nova_partida_iniciada, Toast.LENGTH_LONG).show();
        avisarPlacar(activity);
        CompartilharUtil.mostrarPartidaEncerrada(activity, anterior.getPartidaID());
    }

    /**
     * O time novo fica ativo na mesma posição do antigo na partida (ordem 1 ou 2), e o antigo
     * fica inativo; os jogadores do time antigo passam para o novo.
     */
    private static void trocarTimeAtivo(AppRoomDatabase dbs, Partida partida, Time antigo, Time novo) {
        novo.setAtivo(true);
        novo.setOrdem(partida.getTime1ID() == antigo.getTimeID() ? 1 : 2);
        antigo.setAtivo(false);
        antigo.setOrdem(0);
        dbs.timeDAO().update(antigo);
        dbs.timeDAO().update(novo);
        dbs.jogadorDAO().trocarTime(antigo.getTimeID(), novo.getTimeID());
    }

    private static void avisarPlacar(Context context) {
        LocalBroadcastManager.getInstance(context).sendBroadcast(new Intent(Constantes.ACTION_NOVA_PARTIDA));
    }
}
