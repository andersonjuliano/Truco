package br.com.aj.truco.ui;

import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.Date;
import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.FragmentRecordesBinding;
import br.com.aj.truco.util.BaseFragment;
import br.com.aj.truco.util.CompartilharUtil;
import br.com.aj.truco.util.RankingUtil;
import br.com.aj.truco.util.RecordesUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;
import br.com.aj.truco.util.TempoUtil;
import br.com.aj.truco.util.ViradasUtil;

///Recordes de todos os tempos, para compartilhar como imagem
public class RecordesFragment extends BaseFragment {

    private FragmentRecordesBinding binding;
    private AppRoomDatabase dbs;
    private RankingUtil calculo;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentRecordesBinding.inflate(inflater, container, false);
        dbs = AppRoomDatabase.getDatabase(getContext());

        List<Mao> maos = dbs.partidaJogadaDAO().getMaos();
        List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(maos);
        if (quedas.isEmpty()) {
            binding.recordesAviso.setVisibility(View.VISIBLE);
            binding.recordesConteudo.setVisibility(View.GONE);
            binding.recordesCompartilhar.setVisibility(View.GONE);
            return binding.getRoot();
        }
        binding.recordesCompartilhar.setOnClickListener(v ->
                CompartilharUtil.compartilharImagem(requireActivity(), binding.recordesConteudo));

        calculo = new RankingUtil(requireContext(), dbs, 0, null);

        RecordesUtil.Recorde sequencia = RecordesUtil.maiorSequencia(quedas, calculo.timesPorPartida());
        if (sequencia != null)
            adicionar(R.string.recorde_sequencia, getString(R.string.recorde_valor, calculo.nomeJogador(sequencia.JogadorID),
                    plural(R.plurals.qtde_seguidas, sequencia.valor), data(sequencia.PartidaID)));

        RecordesUtil.Recorde maisQuedas = RecordesUtil.partidaComMaisQuedas(quedas);
        Partida partida = maisQuedas == null ? null : dbs.partidaDAO().getPartida(maisQuedas.PartidaID);
        if (partida != null)
            adicionar(R.string.recorde_partida, getString(R.string.recorde_com_data,
                    getString(R.string.placar_times, nomeTime(partida.getTime1ID()), partida.getVitoriaTime1(),
                            partida.getVitoriaTime2(), nomeTime(partida.getTime2ID())),
                    data(partida.getPartidaID())));

        ViradasUtil.Queda virada = RecordesUtil.maiorVirada(quedas, SharedPreferencesUtil.getDesvantagemVirada(getContext()));
        if (virada != null)
            adicionar(R.string.recorde_virada, getString(R.string.recorde_virada_valor, nomeTime(virada.TimeVencedorID),
                    virada.vencedorNaDesvantagem, virada.perdedorNaDesvantagem, virada.perdedorFinal,
                    calculo.nomeJogador(virada.PeID), data(virada.PartidaID)));

        adicionarQueda(R.string.recorde_rapida, RecordesUtil.maisRapida(quedas));
        adicionarQueda(R.string.recorde_longa, RecordesUtil.maisLonga(quedas));

        //tempo de jogo: só das mãos marcadas com hora; pausas contam como uma mão média
        long limitePausa = SharedPreferencesUtil.getLimitePausa(requireContext());
        TempoUtil.preencherDuracao(quedas, maos, limitePausa);
        RecordesUtil.Recorde longa = RecordesUtil.partidaMaisLonga(maos, limitePausa);
        Partida partidaLonga = longa == null ? null : dbs.partidaDAO().getPartida(longa.PartidaID);
        if (partidaLonga != null)
            adicionar(R.string.recorde_partida_longa, getString(R.string.recorde_valor,
                    getString(R.string.placar_times, nomeTime(partidaLonga.getTime1ID()), partidaLonga.getVitoriaTime1(),
                            partidaLonga.getVitoriaTime2(), nomeTime(partidaLonga.getTime2ID())),
                    TempoUtil.formatar(requireContext(), longa.valor * 60000L), data(longa.PartidaID)));
        ViradasUtil.Queda demorada = RecordesUtil.quedaMaisDemorada(quedas);
        if (demorada != null)
            adicionar(R.string.recorde_queda_demorada, getString(R.string.recorde_valor, nomeTime(demorada.TimeVencedorID),
                    TempoUtil.formatar(requireContext(), demorada.duracao), data(demorada.PartidaID)));
        Mao tarde = RecordesUtil.ateMaisTarde(maos);
        Partida partidaTarde = tarde == null ? null : dbs.partidaDAO().getPartida(tarde.PartidaID);
        if (partidaTarde != null) {
            Date hora = new Date(tarde.DataHora);
            adicionar(R.string.recorde_mais_tarde, getString(R.string.recorde_mais_tarde_valor,
                    getString(R.string.placar_times, nomeTime(partidaTarde.getTime1ID()), partidaTarde.getVitoriaTime1(),
                            partidaTarde.getVitoriaTime2(), nomeTime(partidaTarde.getTime2ID())),
                    DateFormat.getTimeFormat(requireContext()).format(hora),
                    DateFormat.getDateFormat(requireContext()).format(hora)));
        }

        RecordesUtil.Recorde seis = RecordesUtil.maisSeisNumaPartida(dbs.pedidoTrucoDAO().getSeisOuMais());
        if (seis != null)
            adicionar(R.string.recorde_seis, getString(R.string.recorde_valor, calculo.nomeJogador(seis.JogadorID),
                    plural(R.plurals.qtde_pedidos_feitos, seis.valor), data(seis.PartidaID)));

        RecordesUtil.MaosDe12 doze = RecordesUtil.maosDe12(maos);
        if (doze != null) {
            StringBuilder nomes = new StringBuilder();
            for (int i = 0; i < doze.jogadores.size(); i++) {
                if (i > 0)
                    nomes.append(getString(i == doze.jogadores.size() - 1 ? R.string.retro_e : R.string.separador_nomes));
                nomes.append(calculo.nomeJogador(doze.jogadores.get(i)));
            }
            adicionar(R.string.recorde_doze, getString(R.string.recorde_doze_valor, nomes, doze.valor, data(doze.ultimaPartidaID)));
        }

        if (SharedPreferencesUtil.mostrarRecordesDestaques(requireContext()))
            adicionarRecordesDestaques(quedas);
        return binding.getRoot();
    }

    /** Seção "Recordes dos destaques": o maior valor de cada destaque numa partida. */
    private void adicionarRecordesDestaques(List<ViradasUtil.Queda> quedas) {
        int desvantagem = SharedPreferencesUtil.getDesvantagemVirada(getContext());
        TextView titulo = new TextView(requireContext());
        titulo.setText(R.string.recordes_destaques_titulo);
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        titulo.setTypeface(titulo.getTypeface(), android.graphics.Typeface.BOLD);
        titulo.setGravity(Gravity.CENTER);
        titulo.setPadding(0, dp(24), 0, 0);
        binding.recordesLista.addView(titulo);
        int antes = binding.recordesLista.getChildCount();

        adicionarDeTime(R.string.recorde_viradas, RecordesUtil.maisViradas(quedas, desvantagem), R.plurals.qtde_viradas);
        adicionarDeTime(R.string.recorde_viradas_sofridas, RecordesUtil.maisViradasSofridas(quedas, desvantagem), R.plurals.qtde_viradas_sofridas);
        adicionarDeTime(R.string.recorde_morreu_na_praia, RecordesUtil.maisMorreuNaPraia(quedas), R.plurals.qtde_quedas);
        adicionarDeTime(R.string.recorde_doze_a_zero, RecordesUtil.maisDozeAZero(quedas), R.plurals.qtde_quedas);
        adicionarDeTime(R.string.recorde_fregues, RecordesUtil.maiorFregues(quedas), R.plurals.qtde_quedas_seguidas_perdidas);
        RecordesUtil.Recorde carrasco = RecordesUtil.maiorCarrasco(quedas);
        if (carrasco != null)
            adicionar(R.string.recorde_carrasco, getString(R.string.recorde_valor, calculo.nomeJogador(carrasco.JogadorID),
                    plural(R.plurals.qtde_quedas_como_pe, carrasco.valor), data(carrasco.PartidaID)));
        adicionarDeTime(R.string.recorde_corridas, RecordesUtil.maisCorridas(dbs.pedidoTrucoDAO().getCorridas()), R.plurals.qtde_corridas);

        //nenhum recorde de destaque: some o título também
        if (binding.recordesLista.getChildCount() == antes)
            binding.recordesLista.removeView(titulo);
    }

    /** Recorde de destaque de time: time · quantidade · data. */
    private void adicionarDeTime(int titulo, RecordesUtil.Recorde recorde, int idPlural) {
        if (recorde != null)
            adicionar(titulo, getString(R.string.recorde_valor, nomeTime(recorde.TimeID),
                    plural(idPlural, recorde.valor), data(recorde.PartidaID)));
    }

    /** Queda mais rápida ou mais longa: time vencedor, quantas mãos e a data. */
    private void adicionarQueda(int titulo, ViradasUtil.Queda queda) {
        if (queda != null)
            adicionar(titulo, getString(R.string.recorde_queda_valor, nomeTime(queda.TimeVencedorID),
                    plural(R.plurals.qtde_maos, queda.maos), data(queda.PartidaID)));
    }

    /** Uma linha de recorde: título em negrito e o valor embaixo. */
    private void adicionar(int titulo, String valor) {
        TextView textTitulo = new TextView(requireContext());
        textTitulo.setText(titulo);
        textTitulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        textTitulo.setTypeface(textTitulo.getTypeface(), android.graphics.Typeface.BOLD);
        textTitulo.setPadding(0, dp(12), 0, 0);
        TextView textValor = new TextView(requireContext());
        textValor.setText(valor);
        textValor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        binding.recordesLista.addView(textTitulo);
        binding.recordesLista.addView(textValor);
    }

    private String data(long partidaID) {
        Partida partida = dbs.partidaDAO().getPartida(partidaID);
        return partida == null ? "" : DateFormat.getDateFormat(requireContext()).format(new Date(partida.getDataPartida()));
    }

    private String nomeTime(long timeID) {
        Time time = dbs.timeDAO().getTime(timeID);
        return time != null ? time.getNome() : getString(R.string.time_excluido);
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
