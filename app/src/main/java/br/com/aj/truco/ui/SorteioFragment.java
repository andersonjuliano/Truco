package br.com.aj.truco.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.FragmentSorteioBinding;
import br.com.aj.truco.util.BaseFragment;
import br.com.aj.truco.util.CorTimeUtil;
import br.com.aj.truco.util.PartidaUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;
import br.com.aj.truco.util.SorteioUtil;

/**
 * Sorteio das duplas: escolhe os dois times e os jogadores, sorteia quem joga com quem e, na mesma
 * tela, o usuário informa a ordem em que estão sentados (o app espelha a mesa real).
 */
public class SorteioFragment extends BaseFragment {

    private FragmentSorteioBinding binding;
    private AppRoomDatabase dbs;
    private final SecureRandom random = new SecureRandom();

    private final List<Time> times = new ArrayList<>();
    private final List<Jogador> jogadores = new ArrayList<>();
    private final List<CheckBox> caixas = new ArrayList<>();

    //resultado do sorteio: time de cada jogador e a ordem informada
    private final Map<Long, Time> timeDoJogador = new HashMap<>();
    private final List<Jogador> sorteados = new ArrayList<>();
    private final List<Jogador> ordem = new ArrayList<>();
    private final Map<Long, TextView> quadros = new HashMap<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSorteioBinding.inflate(inflater, container, false);
        dbs = AppRoomDatabase.getDatabase(getContext());

        prepararTimes();
        prepararJogadores();

        binding.sorteioSortear.setOnClickListener(v -> sortear());
        binding.sorteioDeNovo.setOnClickListener(v -> sortear());
        binding.sorteioLimpar.setOnClickListener(v -> {
            ordem.clear();
            atualizarOrdem();
        });
        binding.sorteioConfirmar.setOnClickListener(v -> confirmar());
        return binding.getRoot();
    }

    private void prepararTimes() {
        times.addAll(dbs.timeDAO().getAll());
        List<String> nomes = new ArrayList<>();
        for (Time t : times)
            nomes.add(t.getNome());
        for (android.widget.Spinner spinner : new android.widget.Spinner[]{binding.sorteioTime1, binding.sorteioTime2}) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, nomes);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);
        }
        //padrão: os dois times ativos, na ordem
        List<Time> ativos = dbs.timeDAO().getAtivos();
        binding.sorteioTime1.setSelection(indiceDoTime(ativos.size() > 0 ? ativos.get(0) : null, 0));
        binding.sorteioTime2.setSelection(indiceDoTime(ativos.size() > 1 ? ativos.get(1) : null, Math.min(1, times.size() - 1)));

        AdapterView.OnItemSelectedListener aoEscolher = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                descartarSorteio();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        binding.sorteioTime1.setOnItemSelectedListener(aoEscolher);
        binding.sorteioTime2.setOnItemSelectedListener(aoEscolher);
    }

    private int indiceDoTime(Time time, int padrao) {
        if (time != null)
            for (int i = 0; i < times.size(); i++)
                if (times.get(i).getTimeID() == time.getTimeID())
                    return i;
        return Math.max(padrao, 0);
    }

    /** Jogadores ativos; já vêm marcados os que estão na mesa. */
    private void prepararJogadores() {
        jogadores.addAll(dbs.jogadorDAO().getAllAtivosOrdem());
        for (Jogador j : jogadores) {
            CheckBox caixa = new CheckBox(requireContext());
            caixa.setText(j.getNome());
            caixa.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            caixa.setChecked(j.getOrdem() > 0 && j.getOrdem() < 99);
            caixa.setOnCheckedChangeListener((b, marcado) -> descartarSorteio());
            caixas.add(caixa);
            binding.sorteioLista.addView(caixa);
        }
    }

    private Time time1() {
        return times.isEmpty() ? null : times.get(binding.sorteioTime1.getSelectedItemPosition());
    }

    private Time time2() {
        return times.isEmpty() ? null : times.get(binding.sorteioTime2.getSelectedItemPosition());
    }

    private void sortear() {
        if (times.size() < 2 || time1().getTimeID() == time2().getTimeID()) {
            Toast.makeText(getContext(), times.size() < 2 ? R.string.sorteio_sem_times : R.string.sorteio_times_iguais, Toast.LENGTH_LONG).show();
            return;
        }
        List<Jogador> marcados = new ArrayList<>();
        for (int i = 0; i < jogadores.size(); i++)
            if (caixas.get(i).isChecked())
                marcados.add(jogadores.get(i));
        if (!SorteioUtil.quantidadeValida(marcados.size())) {
            Toast.makeText(getContext(), R.string.sorteio_qtde, Toast.LENGTH_LONG).show();
            return;
        }

        List<List<Jogador>> lados = SorteioUtil.dividir(marcados, random);
        timeDoJogador.clear();
        sorteados.clear();
        ordem.clear();
        for (Jogador j : lados.get(0))
            timeDoJogador.put(j.getJogadorID(), time1());
        for (Jogador j : lados.get(1))
            timeDoJogador.put(j.getJogadorID(), time2());
        sorteados.addAll(marcados);

        montarLado(binding.sorteioLado1, time1(), lados.get(0));
        montarLado(binding.sorteioLado2, time2(), lados.get(1));
        binding.sorteioResultado.setVisibility(View.VISIBLE);
        atualizarOrdem();
    }

    /** Coluna de um time: nome do time e um quadro por jogador (toque informa a ordem). */
    private void montarLado(LinearLayout lado, Time time, List<Jogador> lista) {
        lado.removeAllViews();
        int cor = CorTimeUtil.getCor(requireContext(), time);
        TextView titulo = new TextView(requireContext());
        titulo.setText(time.getNome());
        titulo.setGravity(Gravity.CENTER);
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        titulo.setTypeface(titulo.getTypeface(), android.graphics.Typeface.BOLD);
        lado.addView(titulo);
        for (Jogador j : lista) {
            TextView quadro = new TextView(requireContext());
            quadro.setGravity(Gravity.CENTER);
            quadro.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            quadro.setMinHeight(dp(48));
            quadro.setPadding(dp(8), dp(8), dp(8), dp(8));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = dp(8);
            quadro.setLayoutParams(params);
            CorTimeUtil.aplicarQuadro(quadro, cor, false);
            quadro.setOnClickListener(v -> sentar(j));
            quadros.put(j.getJogadorID(), quadro);
            lado.addView(quadro);
        }
    }

    /** Toque no jogador: senta na próxima posição (os times se alternam); tocar no último desfaz. */
    private void sentar(Jogador jogador) {
        if (ordem.contains(jogador)) {
            if (ordem.get(ordem.size() - 1) == jogador) {
                ordem.remove(ordem.size() - 1);
                atualizarOrdem();
            }
            return;
        }
        long timeAnterior = ordem.isEmpty() ? 0 : timeDoJogador.get(ordem.get(ordem.size() - 1).getJogadorID()).getTimeID();
        long timeJogador = timeDoJogador.get(jogador.getJogadorID()).getTimeID();
        if (!SorteioUtil.podeSentar(timeAnterior, timeJogador)) {
            Toast.makeText(getContext(), getString(R.string.sorteio_vez_time, outroTime(timeAnterior).getNome()), Toast.LENGTH_SHORT).show();
            return;
        }
        ordem.add(jogador);
        atualizarOrdem();
    }

    private Time outroTime(long timeID) {
        return time1().getTimeID() == timeID ? time2() : time1();
    }

    /** Números das posições, faixa de instrução e o botão Confirmar. */
    private void atualizarOrdem() {
        for (Jogador j : sorteados) {
            TextView quadro = quadros.get(j.getJogadorID());
            if (quadro == null)
                continue;
            int posicao = ordem.indexOf(j);
            quadro.setText(posicao >= 0 ? getString(R.string.sorteio_posicao, posicao + 1, j.getNome()) : j.getNome());
            quadro.setTypeface(null, posicao >= 0 ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
        boolean completa = ordem.size() == sorteados.size();
        if (completa) {
            binding.sorteioInstrucao.setText(R.string.sorteio_mesa_completa);
        } else {
            String proximo = ordem.isEmpty()
                    ? getString(R.string.sorteio_qualquer_time)
                    : outroTime(timeDoJogador.get(ordem.get(ordem.size() - 1).getJogadorID()).getTimeID()).getNome();
            binding.sorteioInstrucao.setText(getString(R.string.sorteio_instrucao, ordem.size() + 1, proximo));
        }
        binding.sorteioConfirmar.setEnabled(completa);
    }

    /** Mudou time ou jogador marcado: o sorteio anterior deixa de valer. */
    private void descartarSorteio() {
        if (binding == null || sorteados.isEmpty())
            return;
        sorteados.clear();
        ordem.clear();
        timeDoJogador.clear();
        quadros.clear();
        binding.sorteioResultado.setVisibility(View.GONE);
    }

    private void confirmar() {
        if (ordem.size() != sorteados.size() || ordem.isEmpty())
            return;
        Time time1 = time1(), time2 = time2();
        boolean temPartida = temPartidaAtiva();
        if (temPartida && !PartidaUtil.partidaAtivaDosTimes(requireContext(), time1, time2)) {
            new AlertDialog.Builder(requireContext())
                    .setMessage(getString(R.string.sorteio_nova_partida, time1.getNome(), time2.getNome()))
                    .setNegativeButton(R.string.cancelar, null)
                    .setPositiveButton(R.string.ok, (d, w) -> aplicar(time1, time2))
                    .show();
        } else {
            aplicar(time1, time2);
        }
    }

    private boolean temPartidaAtiva() {
        return SharedPreferencesUtil.getAppSharedPreferences(requireContext())
                .getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0) > 0;
    }

    private void aplicar(Time time1, Time time2) {
        List<Jogador> mesa = new ArrayList<>();
        for (Jogador j : ordem) {
            j.setTimeID(timeDoJogador.get(j.getJogadorID()).getTimeID());
            mesa.add(j);
        }
        PartidaUtil.aplicarMesa(requireActivity(), time1, time2, mesa);
        Toast.makeText(getContext(), R.string.sorteio_mesa_gravada, Toast.LENGTH_SHORT).show();
        Navigation.findNavController(requireView()).navigate(R.id.nav_jogar, null,
                new NavOptions.Builder().setPopUpTo(R.id.nav_jogar, true).build());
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
