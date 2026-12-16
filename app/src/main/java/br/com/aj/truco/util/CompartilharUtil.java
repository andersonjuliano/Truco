package br.com.aj.truco.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;

///Monta o texto do placar da partida e abre o compartilhar do Android (WhatsApp, Telegram...)
public final class CompartilharUtil {

    private CompartilharUtil() {
    }

    /**
     * Abre o compartilhar com o texto da partida; sem partida, mostra um aviso.
     */
    public static void compartilhar(Activity activity, long partidaID) {
        String texto = montarTexto(activity, partidaID);
        if (texto == null) {
            Toast.makeText(activity, R.string.compartilhar_sem_partida, Toast.LENGTH_LONG).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, texto);
        activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.compartilhar_escolher)));
    }

    /**
     * Mostra o resumo da partida que acabou de ser encerrada (ao criar uma nova), com a opção
     * de compartilhar; não mostra nada se a partida não teve nenhuma mão marcada.
     */
    public static void mostrarPartidaEncerrada(Activity activity, long partidaID) {
        if (activity == null || AppRoomDatabase.getDatabase(activity).partidaJogadaDAO().getLast(partidaID) == null)
            return;
        String texto = montarTexto(activity, partidaID);
        if (texto == null)
            return;
        new android.app.AlertDialog.Builder(activity)
                .setTitle(R.string.partida_encerrada)
                .setMessage(texto)
                .setNegativeButton(R.string.fechar, null)
                .setPositiveButton(R.string.compartilhar, (dialog, which) -> compartilhar(activity, partidaID))
                .show();
    }

    /**
     * Texto da partida: título, quedas, placar da queda atual e destaques dos jogadores;
     * null se a partida não existir.
     */
    public static String montarTexto(Context context, long partidaID) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(context);
        Partida partida = dbs.partidaDAO().getPartida(partidaID);
        if (partida == null)
            return null;

        String time1 = nomeTime(dbs, partida.getNomeTime1(), partida.getTime1ID());
        String time2 = nomeTime(dbs, partida.getNomeTime2(), partida.getTime2ID());

        StringBuilder texto = new StringBuilder();
        texto.append(context.getString(R.string.compartilhar_titulo, partida.getTitulo())).append("\n\n");
        texto.append(context.getString(R.string.compartilhar_quedas, time1, partida.getVitoriaTime1(), partida.getVitoriaTime2(), time2)).append("\n");
        texto.append(context.getString(R.string.compartilhar_queda_atual, partida.getPontosTime1(), partida.getPontosTime2()));

        StringBuilder destaques = new StringBuilder();
        List<PartidaJogador> estatisticas = dbs.partidaJogadorDAO().getEstatisticaByPartida(partidaID);

        //mais mãos ganhas como pé (empate: melhor aproveitamento)
        PartidaJogador melhorPe = null;
        for (PartidaJogador p : estatisticas) {
            if (p.getVitoria() == 0)
                continue;
            if (melhorPe == null || p.getVitoria() > melhorPe.getVitoria()
                    || (p.getVitoria() == melhorPe.getVitoria() && p.getDerrota() < melhorPe.getDerrota()))
                melhorPe = p;
        }
        if (melhorPe != null)
            linha(destaques, context.getString(R.string.compartilhar_destaque_maos, nomeJogador(context, dbs, melhorPe.getJogadorID()), melhorPe.getVitoria()));

        //mais pedidos ganhos (empate: menos pedidos feitos)
        PedidoTrucoResumo melhorPedido = null;
        int ganhosMelhor = 0, totalMelhor = 0;
        for (PedidoTrucoResumo p : dbs.pedidoTrucoDAO().getResumoByPartida(partidaID)) {
            int ganhos = p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos;
            int total = p.Truco + p.Seis + p.Nove + p.Doze;
            if (ganhos == 0)
                continue;
            if (melhorPedido == null || ganhos > ganhosMelhor || (ganhos == ganhosMelhor && total < totalMelhor)) {
                melhorPedido = p;
                ganhosMelhor = ganhos;
                totalMelhor = total;
            }
        }
        if (melhorPedido != null)
            linha(destaques, context.getString(R.string.compartilhar_destaque_pedidos, nomeJogador(context, dbs, melhorPedido.JogadorID), ganhosMelhor, totalMelhor));

        //saldo de quedas por jogador só diz algo quando houve troca de integrantes
        if (PartidaJogador.houveTrocaDeIntegrantes(estatisticas)) {
            PartidaJogador melhorSaldo = null;
            for (PartidaJogador p : estatisticas) {
                if (melhorSaldo == null || p.SaldoQuedas() > melhorSaldo.SaldoQuedas())
                    melhorSaldo = p;
            }
            if (melhorSaldo != null && melhorSaldo.SaldoQuedas() > 0)
                linha(destaques, context.getString(R.string.compartilhar_destaque_quedas, nomeJogador(context, dbs, melhorSaldo.getJogadorID()), melhorSaldo.SaldoQuedas()));
        }

        if (destaques.length() > 0)
            texto.append("\n\n").append(context.getString(R.string.compartilhar_destaques)).append(destaques);

        return texto.toString();
    }

    private static void linha(StringBuilder destaques, String texto) {
        destaques.append("\n").append(texto);
    }

    private static String nomeTime(AppRoomDatabase dbs, String nomeGravado, long timeID) {
        if (nomeGravado != null && !nomeGravado.isEmpty())
            return nomeGravado;
        Time time = dbs.timeDAO().getTime(timeID);
        return (time != null) ? time.getNome() : "";
    }

    private static String nomeJogador(Context context, AppRoomDatabase dbs, long jogadorID) {
        Jogador jogador = dbs.jogadorDAO().getJogador(jogadorID);
        return (jogador != null) ? jogador.getNome() : context.getString(R.string.jogador_excluido);
    }
}
