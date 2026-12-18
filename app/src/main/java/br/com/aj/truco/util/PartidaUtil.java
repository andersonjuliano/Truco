package br.com.aj.truco.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogadaJogador;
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
            dbs.partidaJogadaJogadorDAO().trocarTime(partida.getPartidaID(), antigo.getTimeID(), novo.getTimeID());
        });
    }

    private static void avisarTrocaFeita(Context context) {
        //o placar relê a partida ao voltar para a tela (onResume), mantendo o pé atual
        Toast.makeText(context, R.string.time_trocado, Toast.LENGTH_LONG).show();
    }

    /**
     * Encerra a partida ativa: o app fica sem partida em andamento (ela continua no histórico e
     * pode ser reaberta pela lista de partidas). Avisa o placar e mostra o resumo dela.
     */
    public static void encerrarPartida(Activity activity) {
        long anteriorID = SharedPreferencesUtil.getAppSharedPreferences(activity).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        SharedPreferencesUtil.getAppSharedPreferences(activity).edit()
                .putLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0).apply();
        Toast.makeText(activity, R.string.partida_encerrada_aviso, Toast.LENGTH_LONG).show();
        avisarPlacar(activity);
        CompartilharUtil.mostrarPartidaEncerrada(activity, anteriorID);
    }

    /**
     * Refaz vitórias, derrotas e pontos do pé na partida a partir das mãos gravadas (usado pelo
     * Desfazer: recalcular em vez de subtrair não deixa a estatística negativa nem fora de
     * sincronia). As quedas ficam como estão. Grava e devolve a estatística do jogador.
     */
    public static PartidaJogador recalcularPe(AppRoomDatabase dbs, long partidaID, long jogadorID) {
        PartidaJogador atual = dbs.partidaJogadorDAO().getByJogadorPartida(jogadorID, partidaID);
        boolean incluir = (atual == null);
        if (incluir) {
            atual = new PartidaJogador();
            atual.setJogadorID(jogadorID);
            atual.setPartidaID(partidaID);
        }
        //sem mãos do jogador a consulta não devolve nada: tudo zerado
        PartidaJogador somado = dbs.partidaJogadorDAO().getFromPartidaJogadaByPartidaJogador(partidaID, jogadorID);
        atual.setVitoria(somado == null ? 0 : somado.getVitoria());
        atual.setDerrota(somado == null ? 0 : somado.getDerrota());
        atual.setPontosGanhos(somado == null ? 0 : somado.getPontosGanhos());
        atual.setPontosPerdidos(somado == null ? 0 : somado.getPontosPerdidos());
        if (incluir)
            atual.setPartidaJogadorID(dbs.partidaJogadorDAO().insert(atual));
        else
            dbs.partidaJogadorDAO().update(atual);
        return atual;
    }

    /** Grava quem está na mesa (com o time de cada um) na mão que acabou de ser marcada. */
    public static void gravarMesa(AppRoomDatabase dbs, long partidaID, long partidaJogadaID) {
        List<PartidaJogadaJogador> mesa = new ArrayList<>();
        for (Jogador jogador : dbs.jogadorDAO().getJogadoresNaPartida()) {
            if (jogador.getTimeID() <= 0)
                continue;
            PartidaJogadaJogador linha = new PartidaJogadaJogador();
            linha.setPartidaJogadaID(partidaJogadaID);
            linha.setPartidaID(partidaID);
            linha.setJogadorID(jogador.getJogadorID());
            linha.setTimeID(jogador.getTimeID());
            mesa.add(linha);
        }
        if (!mesa.isEmpty())
            dbs.partidaJogadaJogadorDAO().insert(mesa);
    }

    /** Mesa de cada mão, pelo ID da mão. */
    public static Map<Long, List<PartidaJogadaJogador>> mesaPorMao(List<PartidaJogadaJogador> linhas) {
        Map<Long, List<PartidaJogadaJogador>> mesa = new HashMap<>();
        for (PartidaJogadaJogador linha : linhas)
            mesa.computeIfAbsent(linha.getPartidaJogadaID(), k -> new ArrayList<>()).add(linha);
        return mesa;
    }

    /** Há partida ativa (em andamento)? */
    public static boolean temPartidaEmAndamento(Context context) {
        long partidaID = SharedPreferencesUtil.getAppSharedPreferences(context).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        return partidaID > 0 && AppRoomDatabase.getDatabase(context).partidaDAO().getPartida(partidaID) != null;
    }

    /**
     * Times escolhidos na tela de Times (o primeiro será o Time 1). Com partida em andamento, o
     * time que saiu é substituído na partida pelo novo, com os jogadores; sem partida, os dois
     * ficam ativos e todos os jogadores saem da mesa (para montar a mesa em seguida).
     *
     * @return true se havia partida em andamento
     */
    public static boolean escolherTimes(Context context, Time primeiro, Time segundo) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(context);
        Partida partida = dbs.partidaDAO().getPartida(SharedPreferencesUtil.getAppSharedPreferences(context)
                .getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0));
        if (partida == null) {
            dbs.runInTransaction(() -> {
                ativarTimes(dbs, primeiro.getTimeID(), segundo.getTimeID());
                for (Jogador jogador : dbs.jogadorDAO().getAll()) {
                    jogador.setOrdem(0);
                    jogador.setTimeID(0);
                    dbs.jogadorDAO().update(jogador);
                }
            });
            return false;
        }
        long antes1 = partida.getTime1ID(), antes2 = partida.getTime2ID();
        trocarTimesNoBanco(dbs, partida, primeiro, segundo);
        if (partida.getTime1ID() != antes1 || partida.getTime2ID() != antes2)
            avisarTrocaFeita(context);
        return true;
    }

    /**
     * Coloca os dois times escolhidos na partida: o time que já está nela fica na mesma posição
     * (1 ou 2); o que saiu é trocado pelo novo na partida, nas mãos, nos pedidos e nos jogadores.
     */
    static void trocarTimesNoBanco(AppRoomDatabase dbs, Partida partida, Time primeiro, Time segundo) {
        long[] posicoes = {partida.getTime1ID(), partida.getTime2ID()};
        List<Time> entrando = new ArrayList<>();
        for (Time t : new Time[]{primeiro, segundo})
            if (t.getTimeID() != posicoes[0] && t.getTimeID() != posicoes[1])
                entrando.add(t);
        int proximo = 0;
        for (long atual : posicoes) {
            if (atual == primeiro.getTimeID() || atual == segundo.getTimeID())
                continue;
            Time antigo = dbs.timeDAO().getTime(atual);
            if (antigo == null) {   //time excluído: só o ID importa para a troca
                antigo = new Time();
                antigo.setTimeID(atual);
            }
            trocarTimeNoBanco(dbs, partida, antigo, entrando.get(proximo++));
        }
        ativarTimes(dbs, partida.getTime1ID(), partida.getTime2ID());
    }

    /** Só os dois times ficam ativos, como Time 1 e Time 2. */
    private static void ativarTimes(AppRoomDatabase dbs, long time1ID, long time2ID) {
        for (Time time : dbs.timeDAO().getAll()) {
            boolean primeiro = time.getTimeID() == time1ID;
            boolean segundo = time.getTimeID() == time2ID;
            time.setAtivo(primeiro || segundo);
            time.setOrdem(primeiro ? 1 : segundo ? 2 : 0);
            dbs.timeDAO().update(time);
        }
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
        dbs.partidaJogadaJogadorDAO().deleteByPartida(partidaID);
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
