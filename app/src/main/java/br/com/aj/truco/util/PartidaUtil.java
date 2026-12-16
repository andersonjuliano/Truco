package br.com.aj.truco.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.util.Calendar;
import java.util.List;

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
        trocarTimeNoBanco(AppRoomDatabase.getDatabase(context), partida, antigo, novo);
        avisarTrocaFeita(context);
    }

    /** Parte de banco da correção da partida (sem avisos na tela: usada também nos testes). */
    static void trocarTimeNoBanco(AppRoomDatabase dbs, Partida partida, Time antigo, Time novo) {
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
    }

    private static void avisarTrocaFeita(Context context) {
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
            Time time1 = anterior.getTime1ID() == antigo.getTimeID() ? novo : dbs.timeDAO().getTime(anterior.getTime1ID());
            Time time2 = anterior.getTime2ID() == antigo.getTimeID() ? novo : dbs.timeDAO().getTime(anterior.getTime2ID());
            novaID[0] = criarPartida(dbs, time1, time2);
        });
        concluirNovaPartida(activity, novaID[0], anterior.getPartidaID());
    }

    /**
     * Inicia uma nova partida com os 2 times ativos e os jogadores da mesa (menu "Nova Partida"
     * e tela de Jogadores). Sem 2 times ativos, mostra um aviso e devolve 0; senão devolve o ID
     * da nova partida.
     */
    /** A partida ativa é dos dois times, na mesma ordem (Time 1 e Time 2). */
    public static boolean partidaAtivaDosTimes(Context context, Time time1, Time time2) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(context);
        Partida ativa = dbs.partidaDAO().getPartida(SharedPreferencesUtil.getAppSharedPreferences(context)
                .getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0));
        return ativa != null && ativa.getTime1ID() == time1.getTimeID() && ativa.getTime2ID() == time2.getTimeID();
    }

    /**
     * Grava a mesa (Montar mesa e Sortear times): os dois times ativos (Time 1 e Time 2), cada jogador com
     * o time e a posição na ordem da lista, os demais fora da mesa. Se a partida ativa é desses
     * times, atualiza os jogadores dela; senão inicia uma nova partida.
     *
     * @param ordem jogadores na ordem em que estão sentados, cada um já com o time (setTimeID)
     * @return ID da partida da mesa (a ativa ou a nova); 0 se não conseguiu iniciar a nova
     */
    public static long aplicarMesa(Activity activity, Time time1, Time time2, List<Jogador> ordem) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(activity);
        boolean mesmaPartida = partidaAtivaDosTimes(activity, time1, time2);
        long partidaID = SharedPreferencesUtil.getAppSharedPreferences(activity).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);

        dbs.runInTransaction(() -> {
            for (Time time : dbs.timeDAO().getAll()) {
                boolean primeiro = time.getTimeID() == time1.getTimeID();
                boolean segundo = time.getTimeID() == time2.getTimeID();
                time.setAtivo(primeiro || segundo);
                time.setOrdem(primeiro ? 1 : segundo ? 2 : 0);
                dbs.timeDAO().update(time);
            }
            for (Jogador jogador : dbs.jogadorDAO().getAll()) {
                jogador.setOrdem(0);
                jogador.setTimeID(0);
                dbs.jogadorDAO().update(jogador);
            }
            for (int i = 0; i < ordem.size(); i++) {
                Jogador jogador = ordem.get(i);
                jogador.setOrdem(i + 1);
                dbs.jogadorDAO().update(jogador);
                if (!mesmaPartida)
                    continue;
                PartidaJogador partidaJogador = dbs.partidaJogadorDAO().getByJogadorPartida(jogador.getJogadorID(), partidaID);
                if (partidaJogador == null) {
                    partidaJogador = new PartidaJogador();
                    partidaJogador.setJogadorID(jogador.getJogadorID());
                    partidaJogador.setPartidaID(partidaID);
                    partidaJogador.setTimeJogadorID(jogador.getTimeID());
                    dbs.partidaJogadorDAO().insert(partidaJogador);
                } else {
                    partidaJogador.setTimeJogadorID(jogador.getTimeID());
                    dbs.partidaJogadorDAO().update(partidaJogador);
                }
            }
        });

        return mesmaPartida ? partidaID : iniciarNovaPartida(activity);
    }

    /**
     * Exclui a partida e tudo o que é dela (mãos, pedidos e estatística dos jogadores) numa
     * transação. A partida ativa não é excluída.
     *
     * @return false se for a partida ativa
     */
    public static boolean excluirPartida(Context context, long partidaID) {
        long ativa = SharedPreferencesUtil.getAppSharedPreferences(context).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        if (partidaID == ativa)
            return false;
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(context);
        dbs.runInTransaction(() -> excluirNoBanco(dbs, partidaID));
        return true;
    }

    /** Apaga a partida e o que é dela (sem transação nem regra da ativa: testável). */
    static void excluirNoBanco(AppRoomDatabase dbs, long partidaID) {
        dbs.pedidoTrucoDAO().deleteByPartida(partidaID);
        dbs.partidaJogadaDAO().deleteByPartida(partidaID);
        dbs.partidaJogadorDAO().deleteByPartida(partidaID);
        Partida partida = dbs.partidaDAO().getPartida(partidaID);
        if (partida != null)
            dbs.partidaDAO().delete(partida);
    }

    public static long iniciarNovaPartida(Activity activity) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(activity);
        List<Time> times = dbs.timeDAO().getAtivos();
        if (times.size() < 2) {
            Toast.makeText(activity, R.string.action_times_ativos, Toast.LENGTH_LONG).show();
            return 0;
        }
        long anteriorID = SharedPreferencesUtil.getAppSharedPreferences(activity).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        long[] novaID = new long[1];
        dbs.runInTransaction(() -> novaID[0] = criarPartida(dbs, times.get(0), times.get(1)));
        concluirNovaPartida(activity, novaID[0], anteriorID);
        return novaID[0];
    }

    /** Insere a partida e o registro de cada jogador da mesa, com o time dele. */
    static long criarPartida(AppRoomDatabase dbs, Time time1, Time time2) {
        Partida partida = new Partida();
        partida.setDataPartida(Calendar.getInstance().getTime().getTime());
        partida.setTime1ID(time1.getTimeID());
        partida.setNomeTime1(time1.getNome());
        partida.setTime2ID(time2.getTimeID());
        partida.setNomeTime2(time2.getNome());
        long id = dbs.partidaDAO().insert(partida);

        for (Jogador jogador : dbs.jogadorDAO().getJogadoresNaPartida()) {
            PartidaJogador partidaJogador = new PartidaJogador();
            partidaJogador.setJogadorID(jogador.getJogadorID());
            partidaJogador.setPartidaID(id);
            partidaJogador.setTimeJogadorID(jogador.getTimeID());
            dbs.partidaJogadorDAO().insert(partidaJogador);
        }
        return id;
    }

    /** Torna a nova partida a ativa, avisa o usuário e o placar e mostra o resumo da anterior. */
    private static void concluirNovaPartida(Activity activity, long novaID, long anteriorID) {
        SharedPreferencesUtil.getAppSharedPreferences(activity).edit()
                .putLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, novaID).apply();
        Toast.makeText(activity, R.string.action_nova_partida_iniciada, Toast.LENGTH_LONG).show();
        avisarPlacar(activity);
        CompartilharUtil.mostrarPartidaEncerrada(activity, anteriorID);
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
