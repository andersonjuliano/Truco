package br.com.aj.truco.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.FragmentCaraACaraBinding;
import br.com.aj.truco.util.BaseFragment;
import br.com.aj.truco.util.CaraACaraUtil;
import br.com.aj.truco.util.CorridasUtil;
import br.com.aj.truco.util.PeriodoUtil;
import br.com.aj.truco.util.RankingUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;

///Cara a cara: dois jogadores, um contra o outro e jogando juntos
public class CaraACaraFragment extends BaseFragment {

    private FragmentCaraACaraBinding binding;
    private AppRoomDatabase dbs;
    private final List<Jogador> jogadores = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentCaraACaraBinding.inflate(inflater, container, false);
        dbs = AppRoomDatabase.getDatabase(getContext());

        jogadores.addAll(dbs.jogadorDAO().getAllOrdem());
        List<String> nomes = new ArrayList<>();
        for (Jogador j : jogadores)
            nomes.add(j.getNome());
        for (android.widget.Spinner spinner : new android.widget.Spinner[]{binding.caraJogadorA, binding.caraJogadorB}) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, nomes);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);
        }
        //padrão: os dois primeiros da mesa (posições 1 e 2, adversários)
        if (jogadores.size() > 1)
            binding.caraJogadorB.setSelection(1);

        AdapterView.OnItemSelectedListener aoEscolher = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                carregar();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        binding.caraJogadorA.setOnItemSelectedListener(aoEscolher);
        binding.caraJogadorB.setOnItemSelectedListener(aoEscolher);
        binding.caraPeriodo.setOnCheckedStateChangeListener((group, ids) -> carregar());

        carregar();
        return binding.getRoot();
    }

    private void carregar() {
        int a = binding.caraJogadorA.getSelectedItemPosition(), b = binding.caraJogadorB.getSelectedItemPosition();
        if (a < 0 || b < 0 || a == b) {
            mostrarAviso(jogadores.size() < 2 ? R.string.cara_sem_jogadores : R.string.cara_mesmo_jogador);
            return;
        }
        Jogador jogadorA = jogadores.get(a), jogadorB = jogadores.get(b);

        int periodo = binding.caraPeriodo.getCheckedChipId();
        long partidaAtual = periodo == R.id.cara_periodo_atual
                ? SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0)
                : 0;
        List<Long> partidas = (periodo == R.id.cara_periodo_mes || periodo == R.id.cara_periodo_ano)
                ? dbs.partidaDAO().getIDsDesde(PeriodoUtil.inicio(Calendar.getInstance(), periodo == R.id.cara_periodo_ano))
                : periodo == R.id.cara_periodo_atual ? new ArrayList<>() : null;

        RankingUtil calculo = new RankingUtil(requireContext(), dbs, partidaAtual, partidas);
        CaraACaraUtil.Resultado r = CaraACaraUtil.calcular(calculo.quedasFechadas(), calculo.timesPorPartida(),
                jogadorA.getJogadorID(), jogadorB.getJogadorID());

        if (r.partidasContra == 0 && r.partidasJuntos == 0) {
            mostrarAviso(R.string.cara_sem_dados);
            return;
        }
        binding.caraAviso.setVisibility(View.GONE);

        binding.caraContraCard.setVisibility(r.partidasContra > 0 ? View.VISIBLE : View.GONE);
        binding.caraContraPlacar.setText(getString(R.string.placar_times, jogadorA.getNome(), r.ganhasA, r.ganhasB, jogadorB.getNome()));
        String detalheContra = getString(R.string.cara_contra_detalhe,
                plural(R.plurals.qtde_partidas_contra, r.partidasContra),
                jogadorA.getNome(), plural(R.plurals.qtde_seguidas, r.maiorSequenciaA),
                jogadorB.getNome(), plural(R.plurals.qtde_seguidas, r.maiorSequenciaB));
        //vezes em que o time de cada um correu do outro (os dois na mesa, em times opostos)
        int[] corridas = CorridasUtil.caraACara(calculo.corridas(), calculo.mesaPorMao(),
                jogadorA.getJogadorID(), jogadorB.getJogadorID());
        if (corridas[0] + corridas[1] > 0)
            detalheContra += "\n" + getString(R.string.cara_contra_corridas,
                    jogadorA.getNome(), corridas[0], corridas[1], jogadorB.getNome());
        binding.caraContraDetalhe.setText(detalheContra);

        binding.caraJuntosCard.setVisibility(r.partidasJuntos > 0 ? View.VISIBLE : View.GONE);
        binding.caraJuntosPlacar.setText(getString(R.string.cara_juntos_placar, r.ganhasJuntos, r.perdidasJuntos));
        binding.caraJuntosDetalhe.setText(getString(R.string.cara_juntos_detalhe,
                plural(R.plurals.qtde_ganhas, r.ganhasJuntos), plural(R.plurals.qtde_perdidas, r.perdidasJuntos),
                plural(R.plurals.qtde_partidas_juntos, r.partidasJuntos)));
    }

    private void mostrarAviso(int texto) {
        binding.caraAviso.setText(texto);
        binding.caraAviso.setVisibility(View.VISIBLE);
        binding.caraContraCard.setVisibility(View.GONE);
        binding.caraJuntosCard.setVisibility(View.GONE);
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
