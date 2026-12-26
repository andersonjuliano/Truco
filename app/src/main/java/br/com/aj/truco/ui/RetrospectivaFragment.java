package br.com.aj.truco.ui;

import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipDrawable;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.QuedaFechada;
import br.com.aj.truco.classe.RankingJogador;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.FragmentRetrospectivaBinding;
import br.com.aj.truco.util.BaseFragment;
import br.com.aj.truco.util.CompartilharUtil;
import br.com.aj.truco.util.JogadoresVisiveisUtil;
import br.com.aj.truco.util.RankingUtil;
import br.com.aj.truco.util.RecordesUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;
import br.com.aj.truco.util.ViradasUtil;

///Retrospectiva do ano: números e destaques, para compartilhar como imagem
public class RetrospectivaFragment extends BaseFragment {

    private FragmentRetrospectivaBinding binding;
    private AppRoomDatabase dbs;
    //jogadores mostrados; null = todos
    private Set<Long> visiveis;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentRetrospectivaBinding.inflate(inflater, container, false);
        dbs = AppRoomDatabase.getDatabase(getContext());

        List<Integer> anos = dbs.partidaDAO().getAnos();
        if (anos.isEmpty()) {
            binding.retroAviso.setVisibility(View.VISIBLE);
            binding.retroConteudo.setVisibility(View.GONE);
            binding.retroCompartilhar.setVisibility(View.GONE);
            binding.getRoot().findViewById(R.id.botao_jogadores_visiveis).setVisibility(View.GONE);
            return binding.getRoot();
        }

        int anoAtual = Calendar.getInstance().get(Calendar.YEAR);
        int padrao = anos.contains(anoAtual) ? anoAtual : anos.get(0);
        for (int ano : anos) {
            Chip chip = new Chip(requireContext());
            //mesmo visual dos chips de escolha do Ranking
            chip.setChipDrawable(ChipDrawable.createFromAttributes(requireContext(), null, 0,
                    com.google.android.material.R.style.Widget_MaterialComponents_Chip_Choice));
            chip.setId(View.generateViewId());
            chip.setText(String.valueOf(ano));
            chip.setCheckable(true);
            chip.setTag(ano);
            binding.retroAnos.addView(chip);
            if (ano == padrao)
                chip.setChecked(true);
        }
        binding.retroAnos.setOnCheckedStateChangeListener((group, ids) -> carregar());
        binding.retroCompartilhar.setOnClickListener(v ->
                CompartilharUtil.compartilharImagem(requireActivity(), binding.retroConteudo));

        JogadoresVisiveisUtil.ligarBotao(binding.getRoot().findViewById(R.id.botao_jogadores_visiveis), dbs, this::carregar);
        carregar();
        return binding.getRoot();
    }

    private void carregar() {
        Chip chip = binding.retroAnos.findViewById(binding.retroAnos.getCheckedChipId());
        if (chip == null)
            return;
        int ano = (int) chip.getTag();
        visiveis = JogadoresVisiveisUtil.visiveis(requireContext(), dbs);

        Calendar inicio = Calendar.getInstance();
        inicio.clear();
        inicio.set(ano, Calendar.JANUARY, 1);
        Calendar fim = (Calendar) inicio.clone();
        fim.add(Calendar.YEAR, 1);
        List<Long> partidas = dbs.partidaDAO().getIDsEntre(inicio.getTimeInMillis(), fim.getTimeInMillis());

        binding.retroTitulo.setText(getString(R.string.retro_titulo, ano));
        binding.retroResumo.setText(resumo(partidas));
        binding.retroDestaques.removeAllViews();

        RankingUtil calculo = new RankingUtil(requireContext(), dbs, 0, partidas);
        adicionar(R.string.retro_times, placarTimes(calculo.quedasFechadas()));
        adicionar(R.string.retro_maior_vencedor, melhores(calculo.quedas(), null));
        adicionar(R.string.retro_melhor_dupla, melhores(calculo.duplas(), null));
        adicionar(R.string.retro_maior_sequencia, melhores(calculo.sequencias(), null));
        adicionar(R.string.retro_melhor_pe, melhores(calculo.maos(), null));
        //quem mais pediu: maior número de pedidos (Desempate = total)
        adicionar(R.string.retro_mais_pediu, melhores(calculo.pedidos(), Comparator.comparingInt(r -> r.Desempate)));
        adicionar(R.string.retro_mao_de_onze, melhores(calculo.maoDeOnze(), null));
        adicionar(R.string.retro_rei_do_11, melhores(semZero(calculo.reiDo11()), null));
        adicionar(R.string.retro_onze_a_onze, placar(calculo.onzeAOnzeTimes()));
        List<RankingJogador> onzeAOnze = calculo.onzeAOnze();
        //pé quente: mais ganhas (Desempate); pé frio: mais perdidas (ganhas - saldo)
        adicionar(R.string.retro_pe_quente, melhores(onzeAOnze, Comparator.comparingInt((RankingJogador r) -> r.Desempate)
                .thenComparingInt(r -> r.Valor)));
        adicionar(R.string.retro_pe_frio, melhores(onzeAOnze, Comparator.comparingInt((RankingJogador r) -> r.Desempate - r.Valor)
                .thenComparingInt(r -> -r.Desempate)));
        adicionarViradas(partidas, calculo);
    }

    /** Viradas dos times no ano e a maior delas (limite de pontos das configurações). */
    private void adicionarViradas(List<Long> partidas, RankingUtil calculo) {
        Set<Long> ids = new HashSet<>(partidas);
        List<Mao> maos = new ArrayList<>();
        for (Mao m : dbs.partidaJogadaDAO().getMaos())
            if (ids.contains(m.PartidaID))
                maos.add(m);
        List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(maos);
        int minimo = SharedPreferencesUtil.getDesvantagemVirada(getContext());

        //viradas por time; o time que só sofreu virada aparece com 0
        Map<Long, Integer> viradas = new LinkedHashMap<>();
        for (ViradasUtil.Queda q : quedas) {
            if (!q.virada(minimo))
                continue;
            viradas.merge(q.TimeVencedorID, 1, Integer::sum);
            viradas.putIfAbsent(q.TimePerdedorID, 0);
        }
        List<RankingJogador> times = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : viradas.entrySet()) {
            RankingJogador r = new RankingJogador();
            r.Nome = nomeTime(e.getKey());
            r.Valor = e.getValue();
            r.Detalhe = plural(R.plurals.qtde_viradas, e.getValue());
            times.add(r);
        }
        adicionar(R.string.retro_viradas, placar(times));

        ViradasUtil.Queda maior = RecordesUtil.maiorVirada(quedas, minimo);
        if (maior != null) {
            Partida partida = dbs.partidaDAO().getPartida(maior.PartidaID);
            String data = partida == null ? "" : DateFormat.getDateFormat(requireContext()).format(new Date(partida.getDataPartida()));
            String time = nomeTime(maior.TimeVencedorID);
            //pé fora dos jogadores mostrados: a virada aparece sem o nome dele
            adicionar(R.string.retro_maior_virada, JogadoresVisiveisUtil.mostrar(visiveis, maior.PeID)
                    ? getString(R.string.recorde_virada_valor, time, maior.vencedorNaDesvantagem,
                    maior.perdedorNaDesvantagem, maior.perdedorFinal, calculo.nomeJogador(maior.PeID), data)
                    : getString(R.string.recorde_virada_valor_sem_pe, time, maior.vencedorNaDesvantagem,
                    maior.perdedorNaDesvantagem, maior.perdedorFinal, data));
        }
    }

    private String nomeTime(long timeID) {
        Time time = dbs.timeDAO().getTime(timeID);
        return time != null ? time.getNome() : getString(R.string.time_excluido);
    }

    /** Dias de jogo, partidas, quedas e mãos do ano. */
    private String resumo(List<Long> partidas) {
        Set<Long> ids = new HashSet<>(partidas);
        Set<String> dias = new HashSet<>();
        int quedas = 0, maos = 0;
        for (long id : partidas) {
            Partida p = dbs.partidaDAO().getPartida(id);
            if (p == null)
                continue;
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(p.getDataPartida());
            dias.add(c.get(Calendar.YEAR) + "-" + c.get(Calendar.DAY_OF_YEAR));
            quedas += p.getVitoriaTime1() + p.getVitoriaTime2();
        }
        for (PartidaJogada m : dbs.partidaJogadaDAO().getAll())
            if (ids.contains(m.getPartidaID()))
                maos++;
        return getString(R.string.retro_resumo,
                plural(R.plurals.qtde_dias_de_jogo, dias.size()), plural(R.plurals.qtde_partidas, partidas.size()),
                plural(R.plurals.qtde_quedas, quedas), plural(R.plurals.qtde_maos, maos));
    }

    /** Quedas ganhas por time no ano, por exemplo "Novos 48 x 41 Velhos". */
    private String placarTimes(List<QuedaFechada> quedas) {
        Map<Long, Integer> ganhas = new HashMap<>();
        for (QuedaFechada q : quedas)
            ganhas.merge(q.TimeVencedorID, 1, Integer::sum);
        List<RankingJogador> times = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : ganhas.entrySet()) {
            RankingJogador r = new RankingJogador();
            Time time = dbs.timeDAO().getTime(e.getKey());
            r.Nome = time != null ? time.getNome() : getString(R.string.time_excluido);
            r.Valor = e.getValue();
            r.Detalhe = plural(R.plurals.qtde_quedas, e.getValue());
            times.add(r);
        }
        return placar(times);
    }

    /** Dois times: "Novos 5 x 3 Velhos"; mais times: uma linha por time. */
    private String placar(List<RankingJogador> times) {
        if (times.isEmpty())
            return null;
        RankingUtil.ordenar(times);
        if (times.size() == 2)
            return getString(R.string.placar_times, times.get(0).Nome, times.get(0).Valor, times.get(1).Valor, times.get(1).Nome);
        StringBuilder sb = new StringBuilder();
        for (RankingJogador t : times)
            sb.append(sb.length() > 0 ? "\n" : "").append(getString(R.string.time_detalhe, t.Nome, t.Detalhe));
        return sb.toString();
    }

    private static List<RankingJogador> semZero(List<RankingJogador> lista) {
        List<RankingJogador> resultado = new ArrayList<>();
        for (RankingJogador r : lista)
            if (r.Valor > 0)
                resultado.add(r);
        return resultado;
    }

    /**
     * O primeiro colocado entre os jogadores mostrados (pela ordem do Ranking ou pelo critério dado), com os empatados:
     * "Juliano e Eder · +12 · 30 ganhas · 18 perdidas".
     */
    private String melhores(List<RankingJogador> todos, Comparator<RankingJogador> criterio) {
        List<RankingJogador> lista = JogadoresVisiveisUtil.filtrar(todos, visiveis);
        if (lista.isEmpty())
            return null;
        Comparator<RankingJogador> ordem = criterio != null
                ? criterio.reversed()
                : Comparator.comparingInt((RankingJogador r) -> r.Valor).thenComparingInt(r -> r.Desempate).reversed();
        lista.sort(ordem);
        RankingJogador primeiro = lista.get(0);
        StringBuilder nomes = new StringBuilder(primeiro.Nome);
        for (int i = 1; i < lista.size() && ordem.compare(lista.get(i), primeiro) == 0; i++)
            nomes.append(getString(R.string.retro_e)).append(lista.get(i).Nome);
        return getString(R.string.retro_valor, nomes, valorTexto(primeiro), primeiro.Detalhe);
    }

    private String valorTexto(RankingJogador r) {
        if (r.Percentual)
            return getString(R.string.ranking_percentual, r.Valor);
        if (r.Contagem || r.Valor <= 0)
            return String.valueOf(r.Valor);
        return "+" + r.Valor;
    }

    /** Uma linha de destaque: título em negrito e o valor embaixo; sem valor, não aparece. */
    private void adicionar(int titulo, String valor) {
        if (valor == null)
            return;
        TextView textTitulo = new TextView(requireContext());
        textTitulo.setText(titulo);
        textTitulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        textTitulo.setTypeface(textTitulo.getTypeface(), android.graphics.Typeface.BOLD);
        textTitulo.setPadding(0, dp(12), 0, 0);
        TextView textValor = new TextView(requireContext());
        textValor.setText(valor);
        textValor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        binding.retroDestaques.addView(textTitulo);
        binding.retroDestaques.addView(textValor);
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    private String plural(int idPlural, int quantidade) {
        return getResources().getQuantityString(idPlural, quantidade, quantidade);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
