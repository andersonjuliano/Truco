package br.com.aj.truco.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Corrida;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.PartidaJogadaJogador;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.FragmentConquistasBinding;
import br.com.aj.truco.util.BaseFragment;
import br.com.aj.truco.util.CompartilharUtil;
import br.com.aj.truco.util.ConquistasUtil;
import br.com.aj.truco.util.CorTimeUtil;
import br.com.aj.truco.util.DestaquesUtil;
import br.com.aj.truco.util.JogadoresVisiveisUtil;
import br.com.aj.truco.util.PartidaUtil;
import br.com.aj.truco.util.RankingUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;
import br.com.aj.truco.util.ViradasUtil;

///Conquistas acumuladas por jogador: medalhas e coleção de selos, para compartilhar como imagem
public class ConquistasFragment extends BaseFragment {

    private FragmentConquistasBinding binding;
    private AppRoomDatabase dbs;
    private RankingUtil calculo;
    private Map<Long, int[]> valores;
    private Map<Long, Map<String, Integer>> selos;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentConquistasBinding.inflate(inflater, container, false);
        dbs = AppRoomDatabase.getDatabase(getContext());
        calculo = new RankingUtil(requireContext(), dbs, 0, null);

        int desvantagem = SharedPreferencesUtil.getDesvantagemVirada(getContext());
        List<Mao> maos = dbs.partidaJogadaDAO().getMaos();
        List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(maos);
        Map<Long, Map<Long, Long>> times = calculo.timesPorPartida();
        valores = ConquistasUtil.valores(dbs.partidaJogadorDAO().getAll(), dbs.pedidoTrucoDAO().getResumoTodos(),
                quedas, times, desvantagem);
        selos = colecaoDeSelos(maos, desvantagem);

        JogadoresVisiveisUtil.ligarBotao(binding.getRoot().findViewById(R.id.botao_jogadores_visiveis), dbs, this::carregar);
        binding.conquistasCompartilhar.setOnClickListener(v ->
                CompartilharUtil.compartilharImagem(requireActivity(), binding.conquistasConteudo));
        carregar();
        return binding.getRoot();
    }

    /**
     * Selos de cada jogador em todas as partidas encerradas (a em andamento fica de fora), com o
     * mesmo cálculo da Estatística: mesa, corridas e mão de 11.
     */
    private Map<Long, Map<String, Integer>> colecaoDeSelos(List<Mao> maos, int desvantagem) {
        long ativa = SharedPreferencesUtil.getAppSharedPreferences(requireContext())
                .getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        Map<Long, List<Mao>> maosPorPartida = new HashMap<>();
        for (Mao m : maos)
            maosPorPartida.computeIfAbsent(m.PartidaID, k -> new ArrayList<>()).add(m);
        Map<Long, List<MaoDeOnze>> onzePorPartida = new HashMap<>();
        for (MaoDeOnze m : dbs.partidaJogadaDAO().getMaosDeOnze())
            onzePorPartida.computeIfAbsent(m.PartidaID, k -> new ArrayList<>()).add(m);
        Map<Long, List<Corrida>> corridasPorPartida = new HashMap<>();
        for (Corrida c : dbs.pedidoTrucoDAO().getCorridas())
            corridasPorPartida.computeIfAbsent(c.PartidaID, k -> new ArrayList<>()).add(c);
        Map<Long, List<PartidaJogadaJogador>> mesa = PartidaUtil.mesaPorMao(dbs.partidaJogadaJogadorDAO().getAll());

        Map<Long, Map<String, Integer>> colecao = new HashMap<>();
        for (Map.Entry<Long, List<Mao>> e : maosPorPartida.entrySet()) {
            long partidaID = e.getKey();
            if (partidaID == ativa)
                continue;
            List<PartidaJogador> estatisticas = dbs.partidaJogadorDAO().getEstatisticaByPartida(partidaID);
            DestaquesUtil destaques = DestaquesUtil.calcular(estatisticas, dbs.pedidoTrucoDAO().getResumoByPartida(partidaID),
                            onzePorPartida.getOrDefault(partidaID, new ArrayList<>()), e.getValue(), desvantagem,
                            PartidaJogador.houveTrocaDeIntegrantes(estatisticas))
                    .comCorridas(corridasPorPartida.getOrDefault(partidaID, new ArrayList<>()))
                    .comMesa(mesa);
            for (PartidaJogador p : estatisticas)
                ConquistasUtil.somarSelos(colecao, p.getJogadorID(), destaques.selos(p.getJogadorID()));
        }
        return colecao;
    }

    /** Um card por jogador (só os mostrados), com mais medalhas primeiro. */
    private void carregar() {
        Set<Long> visiveis = JogadoresVisiveisUtil.visiveis(requireContext(), dbs);
        List<ConquistasUtil.Conquistas> lista = new ArrayList<>();
        for (Jogador j : dbs.jogadorDAO().getAllOrdem()) {
            if (!JogadoresVisiveisUtil.mostrar(visiveis, j.getJogadorID()))
                continue;
            ConquistasUtil.Conquistas c = ConquistasUtil.montar(j.getJogadorID(), valores.get(j.getJogadorID()),
                    selos.get(j.getJogadorID()));
            if (!c.vazia())
                lista.add(c);
        }

        binding.conquistasLista.removeAllViews();
        for (ConquistasUtil.Conquistas c : ConquistasUtil.ordenar(lista))
            binding.conquistasLista.addView(card(c));
        boolean vazio = lista.isEmpty();
        binding.conquistasAviso.setVisibility(vazio ? View.VISIBLE : View.GONE);
        binding.conquistasConteudo.setVisibility(vazio ? View.GONE : View.VISIBLE);
        binding.conquistasDica.setVisibility(vazio ? View.GONE : View.VISIBLE);
        binding.conquistasCompartilhar.setVisibility(vazio ? View.GONE : View.VISIBLE);
    }

    /** Card do jogador: nome na cor do time, resumo, medalhas e selos; tocar compartilha só ele. */
    private View card(ConquistasUtil.Conquistas c) {
        CardView card = new CardView(requireContext());
        LinearLayout.LayoutParams margens = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        margens.setMargins(dp(4), dp(4), dp(4), dp(4));
        card.setLayoutParams(margens);
        card.setRadius(dp(10));

        LinearLayout conteudo = new LinearLayout(requireContext());
        conteudo.setOrientation(LinearLayout.VERTICAL);
        conteudo.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.addView(conteudo);

        TextView nome = texto(calculo.nomeJogador(c.JogadorID), 18);
        nome.setTypeface(nome.getTypeface(), android.graphics.Typeface.BOLD);
        nome.setPadding(dp(8), dp(2), dp(8), dp(2));
        ColorStateList corPadrao = nome.getTextColors();
        long timeID = dbs.partidaJogadorDAO().getTimeMaisFrequente(c.JogadorID);
        CorTimeUtil.aplicarEtiqueta(nome, CorTimeUtil.getCor(requireContext(),
                timeID > 0 ? dbs.timeDAO().getTime(timeID) : null), corPadrao);
        LinearLayout.LayoutParams ajustado = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        conteudo.addView(nome, ajustado);

        if (!c.medalhas.isEmpty())
            conteudo.addView(texto(getString(R.string.conquistas_resumo, c.ouros, c.pratas, c.bronzes), 15));
        for (ConquistasUtil.Medalha m : c.medalhas) {
            String nomeMedalha = getString(m.regra.nome);
            String emoji = ConquistasUtil.EMOJI_NIVEL[m.nivel];
            conteudo.addView(texto(m.nivel == ConquistasUtil.OURO
                    ? getString(R.string.conquista_linha_maxima, emoji, m.regra.emoji, nomeMedalha, m.valor)
                    : getString(R.string.conquista_linha, emoji, m.regra.emoji, nomeMedalha, m.valor,
                    getString(nomeNivel(m.proximoNivel)), m.proximoAlvo), 15));
        }
        if (!c.selos.isEmpty()) {
            List<String> partes = new ArrayList<>();
            for (Map.Entry<String, Integer> e : c.selos.entrySet())
                partes.add(getString(R.string.conquista_selo, e.getKey(), e.getValue()));
            TextView textoSelos = texto(getString(R.string.conquistas_selos, String.join("  ", partes)), 15);
            textoSelos.setPadding(0, dp(6), 0, 0);
            conteudo.addView(textoSelos);
        }

        card.setOnClickListener(v -> CompartilharUtil.compartilharImagem(requireActivity(), card));
        return card;
    }

    private static int nomeNivel(int nivel) {
        if (nivel == ConquistasUtil.OURO)
            return R.string.nivel_ouro;
        return nivel == ConquistasUtil.PRATA ? R.string.nivel_prata : R.string.nivel_bronze;
    }

    private TextView texto(String valor, int tamanho) {
        TextView t = new TextView(requireContext());
        t.setText(valor);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, tamanho);
        t.setPadding(0, dp(2), 0, 0);
        return t;
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
