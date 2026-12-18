package br.com.aj.truco.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.navigation.Navigation;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Corrida;
import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.ui.EstatisticaFragment;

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
        compartilharTexto(activity, texto);
    }

    /** Abre o compartilhar com um texto pronto. */
    public static void compartilharTexto(Activity activity, String texto) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, texto);
        activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.compartilhar_escolher)));
    }

    /**
     * Gera uma imagem com todo o conteúdo da view (inclusive a parte fora da tela), no fundo do
     * tema atual, e abre o compartilhar. A imagem fica em cache/imagens e é sobrescrita a cada vez.
     */
    public static void compartilharImagem(Activity activity, View conteudo) {
        try {
            Bitmap bitmap = Bitmap.createBitmap(conteudo.getWidth(), conteudo.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            TypedValue fundo = new TypedValue();
            activity.getTheme().resolveAttribute(android.R.attr.colorBackground, fundo, true);
            canvas.drawColor(fundo.data);
            conteudo.draw(canvas);

            File pasta = new File(activity.getCacheDir(), "imagens");
            if (!pasta.exists() && !pasta.mkdirs())
                throw new IOException(pasta.getPath());
            File arquivo = new File(pasta, "estatistica.png");
            try (FileOutputStream saida = new FileOutputStream(arquivo)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, saida);
            }
            bitmap.recycle();

            Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".arquivos", arquivo);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("image/png");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.compartilhar_imagem)));
        } catch (Exception e) {
            Toast.makeText(activity, R.string.erro_compartilhar_imagem, Toast.LENGTH_LONG).show();
        }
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
                .setNeutralButton(R.string.compartilhar_texto, (dialog, which) -> compartilhar(activity, partidaID))
                .setPositiveButton(R.string.compartilhar_imagem_botao, (dialog, which) -> abrirImagem(activity, partidaID))
                .show();
    }

    /**
     * Abre a Estatística da partida encerrada já compartilhando a imagem; se não der para
     * navegar (fora da tela principal), compartilha o texto.
     */
    private static void abrirImagem(Activity activity, long partidaID) {
        Bundle args = new Bundle();
        args.putLong(EstatisticaFragment.ARG_PARTIDA_ID, partidaID);
        args.putBoolean(EstatisticaFragment.ARG_COMPARTILHAR, true);
        try {
            Navigation.findNavController(activity, R.id.nav_host_fragment_content_main).navigate(R.id.nav_estatistica, args);
        } catch (IllegalArgumentException | IllegalStateException e) {
            compartilhar(activity, partidaID);
        }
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
        String tempo = TempoUtil.linhaPartida(context, dbs.partidaJogadaDAO().getMaosByPartida(partidaID),
                SharedPreferencesUtil.getLimitePausa(context));
        if (tempo != null)
            texto.append("\n").append(tempo);

        List<PartidaJogador> estatisticas = dbs.partidaJogadorDAO().getEstatisticaByPartida(partidaID);
        //saldo de quedas por jogador só diz algo quando houve troca de integrantes
        List<MaoDeOnze> maosDeOnze = new ArrayList<>();
        for (MaoDeOnze m : dbs.partidaJogadaDAO().getMaosDeOnze())
            if (m.PartidaID == partidaID)
                maosDeOnze.add(m);
        List<Mao> maos = new ArrayList<>();
        for (Mao m : dbs.partidaJogadaDAO().getMaos())
            if (m.PartidaID == partidaID)
                maos.add(m);
        DestaquesUtil calculo = DestaquesUtil.calcular(estatisticas, dbs.pedidoTrucoDAO().getResumoByPartida(partidaID),
                maosDeOnze, maos, SharedPreferencesUtil.getDesvantagemVirada(context),
                PartidaJogador.houveTrocaDeIntegrantes(estatisticas));
        List<Corrida> corridas = new ArrayList<>();
        for (Corrida c : dbs.pedidoTrucoDAO().getCorridas())
            if (c.PartidaID == partidaID)
                corridas.add(c);
        calculo.comCorridas(corridas);
        List<String> destaques = calculo.linhas(context);
        if (!destaques.isEmpty())
            texto.append("\n\n").append(context.getString(R.string.compartilhar_destaques))
                    .append("\n").append(String.join("\n", destaques));
        //explicação só dos destaques da partida, se ligada nas Configurações
        if (!destaques.isEmpty() && SharedPreferencesUtil.incluirLegendaAoCompartilhar(context))
            texto.append("\n\n").append(context.getString(R.string.destaques_legenda_titulo))
                    .append("\n").append(String.join("\n", calculo.legenda(context)));

        return texto.toString();
    }

    private static String nomeTime(AppRoomDatabase dbs, String nomeGravado, long timeID) {
        if (nomeGravado != null && !nomeGravado.isEmpty())
            return nomeGravado;
        Time time = dbs.timeDAO().getTime(timeID);
        return (time != null) ? time.getNome() : "";
    }
}
