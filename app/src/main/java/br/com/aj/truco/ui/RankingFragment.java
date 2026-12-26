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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.aj.truco.R;
import br.com.aj.truco.adapter.RankingAdapter;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.classe.RankingJogador;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.util.BaseFragment;
import br.com.aj.truco.util.JogadoresVisiveisUtil;
import br.com.aj.truco.util.PeriodoUtil;
import br.com.aj.truco.util.RankingUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;

///Ranking dos jogadores por quedas, mãos como pé, pedidos, duplas, sequências e mãos de onze, com gráficos
public class RankingFragment extends BaseFragment {

    private AppRoomDatabase dbs;
    private ChipGroup radioCriterio, radioPeriodo;
    private RecyclerView recyclerView;
    private BarChart grafico;
    private LineChart evolucao;
    private TextView textVazio, textResumo;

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
        textResumo = root.findViewById(R.id.ranking_resumo);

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

        JogadoresVisiveisUtil.ligarBotao(root.findViewById(R.id.botao_jogadores_visiveis), dbs, this::carregar);
        carregar();

        return root;
    }

    //critérios e períodos gravados como texto (o id do botão pode mudar entre versões)
    private static final String[] CRITERIOS = {"quedas", "maos", "pedidos", "duplas", "sequencias", "rei_do_11", "onze_a_onze"};
    private static final int[] CRITERIOS_ID = {R.id.ranking_criterio_quedas, R.id.ranking_criterio_maos, R.id.ranking_criterio_pedidos,
            R.id.ranking_criterio_duplas, R.id.ranking_criterio_sequencias,
            R.id.ranking_criterio_rei_do_11, R.id.ranking_criterio_onze_a_onze};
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
        long partidaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        //este mês / este ano: lista das partidas do período; null = partida atual ou todas
        List<Long> partidasPeriodo = (periodo == R.id.ranking_periodo_mes || periodo == R.id.ranking_periodo_ano)
                ? dbs.partidaDAO().getIDsDesde(PeriodoUtil.inicio(Calendar.getInstance(), periodo == R.id.ranking_periodo_ano))
                : null;

        //"Atual" sem partida em andamento: nada a mostrar (e não todas as partidas)
        if (partidaAtual && dbs.partidaDAO().getPartida(partidaID) == null) {
            partidaID = 0;
            partidasPeriodo = new ArrayList<>();
        }
        RankingUtil calculo = new RankingUtil(requireContext(), dbs, partidaAtual ? partidaID : 0, partidasPeriodo);
        List<PedidoTrucoResumo> pedidos = null;
        int criterio = radioCriterio.getCheckedChipId();
        String resumo = null;

        List<RankingJogador> ranking;
        if (criterio == R.id.ranking_criterio_duplas) {
            ranking = calculo.duplas();
        } else if (criterio == R.id.ranking_criterio_pedidos) {
            ranking = calculo.pedidos();
            pedidos = calculo.pedidosResumo;
        } else if (criterio == R.id.ranking_criterio_sequencias) {
            ranking = calculo.sequencias();
        } else if (criterio == R.id.ranking_criterio_rei_do_11) {
            ranking = calculo.reiDo11();
        } else if (criterio == R.id.ranking_criterio_onze_a_onze) {
            ranking = calculo.onzeAOnze();
            resumo = resumoTimes(R.string.onze_a_onze_times, calculo.onzeAOnzeTimes());
        } else if (criterio == R.id.ranking_criterio_amigo_da_onca) {
            ranking = calculo.amigoDaOnca();
        } else if (criterio == R.id.ranking_criterio_corridas) {
            ranking = calculo.rankingCorridas();
            resumo = resumoTimes(R.string.corridas_times, calculo.corridasTimes());
        } else if (criterio == R.id.ranking_criterio_maos) {
            ranking = calculo.maos();
        } else {
            ranking = calculo.quedas();
        }

        ranking = JogadoresVisiveisUtil.filtrar(ranking, JogadoresVisiveisUtil.visiveis(requireContext(), dbs));
        RankingUtil.ordenar(ranking);
        textResumo.setText(resumo);
        textResumo.setVisibility(resumo != null ? View.VISIBLE : View.GONE);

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

    /** Quedas dos times no 11 a 11, por exemplo "Times no 11 a 11: Novos 5 x 3 Velhos". */
    private String resumoTimes(int titulo, List<RankingJogador> times) {
        if (times.isEmpty())
            return null;
        RankingUtil.ordenar(times);
        String placar;
        if (times.size() == 2) {
            placar = getString(R.string.placar_times, times.get(0).Nome, times.get(0).Valor, times.get(1).Valor, times.get(1).Nome);
        } else {
            StringBuilder sb = new StringBuilder();
            for (RankingJogador t : times)
                sb.append(sb.length() > 0 ? "\n" : "").append(getString(R.string.time_detalhe, t.Nome, t.Detalhe));
            placar = sb.toString();
        }
        return getString(titulo, placar);
    }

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
