package br.com.aj.truco.ui;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.charts.BarChart;
import com.google.android.material.chip.ChipGroup;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.aj.truco.R;
import br.com.aj.truco.adapter.RankingAdapter;
import br.com.aj.truco.classe.DuplaResumo;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.QuedaFechada;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.classe.RankingJogador;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.util.BaseFragment;
import br.com.aj.truco.util.PeriodoUtil;
import br.com.aj.truco.util.SequenciasUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;

///Ranking dos jogadores por quedas, mãos como pé ou pedidos de truco, com gráfico dos pedidos
public class RankingFragment extends BaseFragment {

    private AppRoomDatabase dbs;
    private ChipGroup radioCriterio, radioPeriodo;
    //cor do card: time atual (partida atual) ou o time em que o jogador mais jogou (todas)
    private boolean usarTimeAtual = true;
    private RecyclerView recyclerView;
    private BarChart grafico;
    private LineChart evolucao;
    private TextView textVazio;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_ranking, container, false);

        dbs = AppRoomDatabase.getDatabase(getContext());

        radioCriterio = root.findViewById(R.id.ranking_criterio);
        radioPeriodo = root.findViewById(R.id.ranking_periodo);
        recyclerView = root.findViewById(R.id.ranking_recycleview);
        grafico = root.findViewById(R.id.ranking_grafico);
        evolucao = root.findViewById(R.id.ranking_evolucao);
        textVazio = root.findViewById(R.id.ranking_vazio);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        restaurarEscolha();
        radioCriterio.setOnCheckedStateChangeListener((group, checkedIds) -> {
            salvarEscolha();
            carregar();
        });
        radioPeriodo.setOnCheckedStateChangeListener((group, checkedIds) -> {
            salvarEscolha();
            carregar();
        });

        carregar();

        return root;
    }

    //critérios e períodos gravados como texto (o id do botão pode mudar entre versões)
    private static final String[] CRITERIOS = {"quedas", "maos", "pedidos", "duplas", "sequencias"};
    private static final int[] CRITERIOS_ID = {R.id.ranking_criterio_quedas, R.id.ranking_criterio_maos, R.id.ranking_criterio_pedidos, R.id.ranking_criterio_duplas, R.id.ranking_criterio_sequencias};
    private static final String[] PERIODOS = {"atual", "mes", "ano", "todas"};
    private static final int[] PERIODOS_ID = {R.id.ranking_periodo_atual, R.id.ranking_periodo_mes, R.id.ranking_periodo_ano, R.id.ranking_periodo_todas};

    /** Marca a última escolha salva; sem nada salvo, ficam os padrões do layout. */
    private void restaurarEscolha() {
        SharedPreferences prefs = SharedPreferencesUtil.getAppSharedPreferences(getContext());
        marcar(radioCriterio, CRITERIOS, CRITERIOS_ID, prefs.getString(SharedPreferencesUtil.KEY_RANKING_CRITERIO, null));
        marcar(radioPeriodo, PERIODOS, PERIODOS_ID, prefs.getString(SharedPreferencesUtil.KEY_RANKING_PERIODO, null));
    }

    private void marcar(ChipGroup grupo, String[] valores, int[] ids, String valor) {
        for (int i = 0; i < valores.length; i++) {
            if (valores[i].equals(valor))
                grupo.check(ids[i]);
        }
    }

    private void salvarEscolha() {
        SharedPreferencesUtil.getAppSharedPreferences(getContext()).edit()
                .putString(SharedPreferencesUtil.KEY_RANKING_CRITERIO, valorDe(radioCriterio, CRITERIOS, CRITERIOS_ID))
                .putString(SharedPreferencesUtil.KEY_RANKING_PERIODO, valorDe(radioPeriodo, PERIODOS, PERIODOS_ID))
                .apply();
    }

    private String valorDe(ChipGroup grupo, String[] valores, int[] ids) {
        for (int i = 0; i < ids.length; i++) {
            if (ids[i] == grupo.getCheckedChipId())
                return valores[i];
        }
        return null;
    }

    private void carregar() {
        int periodo = radioPeriodo.getCheckedChipId();
        boolean partidaAtual = periodo == R.id.ranking_periodo_atual;
        usarTimeAtual = partidaAtual;
        long partidaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        //este mês / este ano: lista das partidas do período; null = partida atual ou todas
        List<Long> partidasPeriodo = (periodo == R.id.ranking_periodo_mes || periodo == R.id.ranking_periodo_ano)
                ? dbs.partidaDAO().getIDsDesde(PeriodoUtil.inicio(Calendar.getInstance(), periodo == R.id.ranking_periodo_ano))
                : null;

        List<RankingJogador> ranking;
        List<PedidoTrucoResumo> pedidos = null;
        int criterio = radioCriterio.getCheckedChipId();

        if (criterio == R.id.ranking_criterio_duplas) {
            ranking = rankingDuplas(partidaAtual
                    ? dbs.partidaJogadorDAO().getDuplasByPartida(partidaID)
                    : partidasPeriodo != null
                    ? dbs.partidaJogadorDAO().getDuplasByPartidas(partidasPeriodo)
                    : dbs.partidaJogadorDAO().getDuplas());
        } else if (criterio == R.id.ranking_criterio_pedidos) {
            pedidos = partidaAtual
                    ? dbs.pedidoTrucoDAO().getResumoByPartida(partidaID)
                    : partidasPeriodo != null
                    ? dbs.pedidoTrucoDAO().getResumoByPartidas(partidasPeriodo)
                    : dbs.pedidoTrucoDAO().getResumoTodos();
            ranking = rankingPedidos(pedidos);
        } else if (criterio == R.id.ranking_criterio_sequencias) {
            ranking = rankingSequencias(partidaAtual ? Collections.singletonList(partidaID) : partidasPeriodo);
        } else {
            List<PartidaJogador> estatisticas = partidaAtual
                    ? dbs.partidaJogadorDAO().getEstatisticaByPartida(partidaID)
                    : partidasPeriodo != null
                    ? dbs.partidaJogadorDAO().getByPartidas(partidasPeriodo)
                    : dbs.partidaJogadorDAO().getAllConsolidado();
            ranking = (criterio == R.id.ranking_criterio_maos) ? rankingMaos(estatisticas) : rankingQuedas(estatisticas);
        }

        //maior valor primeiro; empate: maior volume
        ranking.sort(Comparator.comparingInt((RankingJogador r) -> r.Valor).thenComparingInt(r -> r.Desempate).reversed());

        recyclerView.setAdapter(new RankingAdapter(getContext(), ranking));
        textVazio.setVisibility(ranking.isEmpty() ? View.VISIBLE : View.GONE);

        if (pedidos != null && !ranking.isEmpty())
            montarGrafico(ranking, pedidos);
        else
            grafico.setVisibility(View.GONE);

        boolean criterioQuedas = criterio == R.id.ranking_criterio_quedas;
        if (criterioQuedas && !partidaAtual && !ranking.isEmpty())
            montarEvolucao(ranking, partidasPeriodo);
        else
            evolucao.setVisibility(View.GONE);
    }

    private List<RankingJogador> rankingQuedas(List<PartidaJogador> estatisticas) {
        List<RankingJogador> ranking = new ArrayList<>();
        for (PartidaJogador p : estatisticas) {
            if (p.getQuedasGanhas() + p.getQuedasPerdidas() == 0)
                continue;
            RankingJogador r = novoItem(p.getJogadorID());
            r.Valor = p.SaldoQuedas();
            r.Desempate = p.getQuedasGanhas();
            r.Detalhe = juntar(plural(R.plurals.qtde_ganhas, p.getQuedasGanhas()), plural(R.plurals.qtde_perdidas, p.getQuedasPerdidas()));
            ranking.add(r);
        }
        return ranking;
    }

    /** Duplas pelo saldo de quedas juntos; empate: mais quedas ganhas. */
    private List<RankingJogador> rankingDuplas(List<DuplaResumo> duplas) {
        List<RankingJogador> ranking = new ArrayList<>();
        for (DuplaResumo d : duplas) {
            RankingJogador r = new RankingJogador();
            r.JogadorID = d.Jogador1ID;
            r.Nome = getString(R.string.ranking_dupla_nome, nomeJogador(d.Jogador1ID), nomeJogador(d.Jogador2ID));
            //cor só na partida atual: no histórico a dupla pode ter jogado por times diferentes
            r.Time = d.TimeID > 0 ? dbs.timeDAO().getTime(d.TimeID) : null;
            r.Valor = d.QuedasGanhas - d.QuedasPerdidas;
            r.Desempate = d.QuedasGanhas;
            r.Detalhe = juntar(juntar(plural(R.plurals.qtde_ganhas, d.QuedasGanhas), plural(R.plurals.qtde_perdidas, d.QuedasPerdidas)),
                    plural(R.plurals.qtde_partidas_juntos, d.Partidas));
            ranking.add(r);
        }
        return ranking;
    }

    private String nomeJogador(long jogadorID) {
        Jogador jogador = dbs.jogadorDAO().getJogador(jogadorID);
        return jogador != null ? jogador.getNome() : getString(R.string.jogador_excluido);
    }

    private List<RankingJogador> rankingMaos(List<PartidaJogador> estatisticas) {
        List<RankingJogador> ranking = new ArrayList<>();
        for (PartidaJogador p : estatisticas) {
            int total = p.getVitoria() + p.getDerrota();
            if (total == 0)
                continue;
            RankingJogador r = novoItem(p.getJogadorID());
            r.Percentual = true;
            r.Valor = Math.round(p.getVitoria() * 100f / total);
            r.Desempate = total;
            r.Detalhe = juntar(plural(R.plurals.qtde_vitorias, p.getVitoria()), plural(R.plurals.qtde_derrotas, p.getDerrota()));
            ranking.add(r);
        }
        return ranking;
    }

    private List<RankingJogador> rankingPedidos(List<PedidoTrucoResumo> pedidos) {
        List<RankingJogador> ranking = new ArrayList<>();
        for (PedidoTrucoResumo p : pedidos) {
            int total = p.Truco + p.Seis + p.Nove + p.Doze;
            if (total == 0)
                continue;
            int ganhos = p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos;
            RankingJogador r = novoItem(p.JogadorID);
            r.Percentual = true;
            r.Valor = Math.round(ganhos * 100f / total);
            r.Desempate = total;
            r.Detalhe = plural(R.plurals.qtde_ganhos, ganhos) + " " + plural(R.plurals.qtde_pedidos, total);
            ranking.add(r);
        }
        return ranking;
    }

    ///Texto no singular ou plural conforme a quantidade (ex.: "1 vitória", "3 vitórias")
    private String plural(int idPlural, int quantidade) {
        return getResources().getQuantityString(idPlural, quantidade, quantidade);
    }

    private String juntar(String parte1, String parte2) {
        return parte1 + getString(R.string.ranking_separador) + parte2;
    }

    /**
     * Maior sequência de quedas ganhas seguidas (desempate: a atual).
     *
     * @param partidas partidas do período; null = todas
     */
    private List<RankingJogador> rankingSequencias(List<Long> partidas) {
        Set<Long> filtro = partidas == null ? null : new HashSet<>(partidas);
        List<QuedaFechada> quedas = new ArrayList<>();
        for (QuedaFechada q : dbs.partidaJogadaDAO().getQuedasFechadas())
            if (filtro == null || filtro.contains(q.PartidaID))
                quedas.add(q);

        //time de cada jogador por partida: o gravado na partida; nas antigas, o time com que foi pé
        Map<Long, Map<Long, Long>> timesPorPartida = new HashMap<>();
        for (PartidaJogada mao : dbs.partidaJogadaDAO().getAll())
            if (mao.getTimeID() != null && mao.getTimeID() > 0)
                timesPorPartida.computeIfAbsent(mao.getPartidaID(), k -> new HashMap<>())
                        .put(mao.getJogadorID(), mao.getTimeID());
        for (PartidaJogador p : dbs.partidaJogadorDAO().getAll())
            if (p.getTimeJogadorID() > 0)
                timesPorPartida.computeIfAbsent(p.getPartidaID(), k -> new HashMap<>())
                        .put(p.getJogadorID(), p.getTimeJogadorID());

        List<RankingJogador> ranking = new ArrayList<>();
        for (Map.Entry<Long, SequenciasUtil.Sequencia> e : SequenciasUtil.porJogador(quedas, timesPorPartida).entrySet()) {
            RankingJogador r = novoItem(e.getKey());
            r.Valor = e.getValue().maior;
            r.Desempate = e.getValue().atual;
            r.Contagem = true;
            r.Detalhe = getString(R.string.sequencia_detalhe,
                    getResources().getQuantityString(R.plurals.qtde_seguidas, e.getValue().maior, e.getValue().maior),
                    e.getValue().atual);
            ranking.add(r);
        }
        return ranking;
    }

    private RankingJogador novoItem(long jogadorID) {
        RankingJogador r = new RankingJogador();
        r.JogadorID = jogadorID;
        Jogador jogador = dbs.jogadorDAO().getJogador(jogadorID);
        if (jogador != null) {
            r.Nome = jogador.getNome();
            long timeID = usarTimeAtual ? jogador.getTimeID() : dbs.partidaJogadorDAO().getTimeMaisFrequente(jogadorID);
            r.Time = timeID > 0 ? dbs.timeDAO().getTime(timeID) : null;
        } else {
            r.Nome = getString(R.string.jogador_excluido);
        }
        return r;
    }

    /**
     * Barras agrupadas por jogador (na ordem do ranking): total de pedidos x pedidos ganhos.
     */
    /**
     * Linha do saldo de quedas acumulado de cada jogador do ranking, partida a partida
     * (só partidas com alguma queda). Cores pela paleta dos times, na ordem do ranking.
     */
    private void montarEvolucao(List<RankingJogador> ranking, List<Long> partidasPeriodo) {
        Set<Long> filtro = partidasPeriodo == null ? null : new HashSet<>(partidasPeriodo);
        //saldo de cada jogador em cada partida, mantendo a ordem das partidas
        Map<Long, Map<Long, Integer>> porPartida = new LinkedHashMap<>();
        for (PartidaJogador p : dbs.partidaJogadorDAO().getComQuedas()) {
            if (filtro != null && !filtro.contains(p.getPartidaID()))
                continue;
            porPartida.computeIfAbsent(p.getPartidaID(), k -> new HashMap<>())
                    .merge(p.getJogadorID(), p.SaldoQuedas(), Integer::sum);
        }
        //com uma partida só não há evolução para mostrar
        if (porPartida.size() < 2) {
            evolucao.setVisibility(View.GONE);
            return;
        }

        List<String> datas = new ArrayList<>();
        for (long partidaID : porPartida.keySet()) {
            Partida partida = dbs.partidaDAO().getPartida(partidaID);
            datas.add(partida != null ? partida.getDiaMes() : "");
        }

        int[] paleta = {R.color.time_cor_1, R.color.time_cor_2, R.color.time_cor_3, R.color.time_cor_4,
                R.color.time_cor_5, R.color.time_cor_6, R.color.time_cor_7, R.color.time_cor_8};
        List<ILineDataSet> linhas = new ArrayList<>();
        for (int i = 0; i < ranking.size(); i++) {
            RankingJogador r = ranking.get(i);
            List<Entry> pontos = new ArrayList<>();
            int acumulado = 0, x = 0;
            for (Map<Long, Integer> saldos : porPartida.values()) {
                acumulado += saldos.getOrDefault(r.JogadorID, 0);
                pontos.add(new Entry(x++, acumulado));
            }
            LineDataSet linha = new LineDataSet(pontos, r.Nome);
            int cor = ContextCompat.getColor(requireContext(), paleta[i % paleta.length]);
            linha.setColor(cor);
            linha.setCircleColor(cor);
            linha.setLineWidth(2f);
            linha.setCircleRadius(3f);
            linha.setDrawCircleHole(false);
            linha.setDrawValues(false);
            linhas.add(linha);
        }

        TypedValue typedValue = new TypedValue();
        requireContext().getTheme().resolveAttribute(R.attr.textColor, typedValue, true);
        int textColor = ContextCompat.getColor(requireContext(), typedValue.resourceId);

        evolucao.setData(new LineData(linhas));
        XAxis xAxis = evolucao.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(datas));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(textColor);
        evolucao.getAxisLeft().setGranularity(1f);
        evolucao.getAxisLeft().setTextColor(textColor);
        evolucao.getAxisLeft().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        });
        evolucao.getAxisRight().setEnabled(false);
        evolucao.getLegend().setTextColor(textColor);
        evolucao.getLegend().setWordWrapEnabled(true);
        evolucao.getDescription().setEnabled(false);
        evolucao.setScaleYEnabled(false);
        evolucao.setVisibility(View.VISIBLE);
        evolucao.invalidate();
    }

    private void montarGrafico(List<RankingJogador> ranking, List<PedidoTrucoResumo> pedidos) {
        Map<Long, PedidoTrucoResumo> porJogador = new HashMap<>();
        for (PedidoTrucoResumo p : pedidos)
            porJogador.put(p.JogadorID, p);

        List<BarEntry> entradasPedidos = new ArrayList<>();
        List<BarEntry> entradasGanhos = new ArrayList<>();
        List<String> nomes = new ArrayList<>();
        for (int i = 0; i < ranking.size(); i++) {
            PedidoTrucoResumo p = porJogador.get(ranking.get(i).JogadorID);
            if (p == null)
                continue;
            entradasPedidos.add(new BarEntry(i, p.Truco + p.Seis + p.Nove + p.Doze));
            entradasGanhos.add(new BarEntry(i, p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos));
            nomes.add(ranking.get(i).Nome);
        }

        TypedValue typedValue = new TypedValue();
        requireContext().getTheme().resolveAttribute(R.attr.textColor, typedValue, true);
        int textColor = ContextCompat.getColor(requireContext(), typedValue.resourceId);

        ValueFormatter inteiro = new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        };

        BarDataSet setPedidos = new BarDataSet(entradasPedidos, getString(R.string.grafico_pedidos));
        setPedidos.setColor(ContextCompat.getColor(requireContext(), R.color.time_cor_7));
        BarDataSet setGanhos = new BarDataSet(entradasGanhos, getString(R.string.grafico_ganhos));
        setGanhos.setColor(ContextCompat.getColor(requireContext(), R.color.time_cor_1));
        for (BarDataSet set : new BarDataSet[]{setPedidos, setGanhos}) {
            set.setValueTextColor(textColor);
            set.setValueFormatter(inteiro);
        }

        //largura das barras para o grupo ocupar 1 unidade: 2 * (barra + espaço) + espaço do grupo = 1
        float espacoGrupo = 0.2f, espacoBarra = 0.04f, larguraBarra = 0.36f;
        BarData data = new BarData(setPedidos, setGanhos);
        data.setBarWidth(larguraBarra);

        grafico.setData(data);
        grafico.groupBars(-0.5f, espacoGrupo, espacoBarra);

        XAxis xAxis = grafico.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(nomes));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setCenterAxisLabels(false);
        xAxis.setAxisMinimum(-0.5f);
        xAxis.setAxisMaximum(nomes.size() - 0.5f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(textColor);

        grafico.getAxisLeft().setAxisMinimum(0f);
        grafico.getAxisLeft().setGranularity(1f);
        grafico.getAxisLeft().setValueFormatter(inteiro);
        grafico.getAxisLeft().setTextColor(textColor);
        grafico.getAxisRight().setEnabled(false);
        grafico.getLegend().setTextColor(textColor);
        grafico.getDescription().setEnabled(false);
        grafico.setScaleEnabled(false);
        grafico.setVisibleXRangeMaximum(6f);

        grafico.setVisibility(View.VISIBLE);
        grafico.invalidate();
    }
}
