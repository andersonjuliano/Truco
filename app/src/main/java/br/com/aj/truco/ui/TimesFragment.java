package br.com.aj.truco.ui;

import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.adapter.TimesAdapter;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.FragmentTimesBinding;
import br.com.aj.truco.generic.RecyclerViewListenerHack;
import br.com.aj.truco.util.CorTimeUtil;
import br.com.aj.truco.util.PartidaUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;


public class TimesFragment extends Fragment {

    private FragmentTimesBinding binding;
    private RecyclerView recyclerView;
    private TimesAdapter adapter;
    private AppRoomDatabase dbs;
    private Time timeNovo;
    private int corSelecionada;


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentTimesBinding.inflate(inflater, container, false);

        dbs = AppRoomDatabase.getDatabase(getContext());

        recyclerView = binding.timesRecycleview;

        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(getActivity());
        linearLayoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        recyclerView.setLayoutManager(linearLayoutManager);
        recyclerView.setHasFixedSize(true);

        binding.buttonNovo.setOnClickListener(novoClick);
        binding.timesGravar.setOnClickListener(timesGravarClick);
        binding.timesDeletar.setOnClickListener(timesDeletarClick);
        binding.timesCancelar.setOnClickListener(timessCancelarClick);

        carregar();

        return binding.getRoot();

    }


    private void carregar() {
        List<Time> objTimes = dbs.timeDAO().getAll();
        adapter = new TimesAdapter(getActivity(), objTimes, listClickListener, listLongClickListener);
        recyclerView.setAdapter(adapter);
    }

    /**
     * Avisa (sem bloquear) quando os dois times ativos ficam com a mesma cor.
     */
    private void avisarMesmaCor() {
        List<Time> ativos = dbs.timeDAO().getAtivos();
        if (ativos.size() < 2)
            return;
        int cor1 = CorTimeUtil.getCor(getContext(), ativos.get(0));
        int cor2 = CorTimeUtil.getCor(getContext(), ativos.get(1));
        if (cor1 != 0 && cor1 == cor2)
            Toast.makeText(getContext(), R.string.aviso_mesma_cor, Toast.LENGTH_LONG).show();
    }

    /**
     * Monta os círculos da paleta; a cor selecionada mostra o ✓. Tocar na selecionada tira a seleção
     * (o time volta a usar a cor padrão pela ordem).
     */
    private void montarCores() {
        LinearLayout layoutCores = binding.timesCores;
        layoutCores.removeAllViews();

        float densidade = getResources().getDisplayMetrics().density;
        int tamanho = (int) (36 * densidade);
        int margem = (int) (6 * densidade);
        int espaco = (int) (6 * densidade);

        for (int indice = 1; indice <= CorTimeUtil.CORES.length; indice++) {
            final int cor = indice;

            ImageView circulo = new ImageView(getContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(tamanho, tamanho);
            params.setMarginStart(margem);
            circulo.setLayoutParams(params);
            circulo.setPadding(espaco, espaco, espaco, espaco);
            circulo.setBackgroundResource(R.drawable.circulo_cor);
            circulo.setBackgroundTintList(ColorStateList.valueOf(CorTimeUtil.getCorPorIndice(getContext(), cor)));
            circulo.setContentDescription(getString(R.string.cor) + " " + cor);
            if (cor == corSelecionada)
                circulo.setImageResource(R.drawable.baseline_check_24);

            circulo.setOnClickListener(v -> {
                corSelecionada = (corSelecionada == cor) ? 0 : cor;
                montarCores();
            });

            layoutCores.addView(circulo);
        }
    }

    private RecyclerViewListenerHack.OnClickListener listClickListener = new RecyclerViewListenerHack.OnClickListener<Time>() {
        @Override
        public void onClickListener(View view, int position, Time time) {

            //time que está na partida ativa: não desativa, oferece a troca por outro time
            Partida partida = getPartidaAtiva();
            if (partida != null && (partida.getTime1ID() == time.getTimeID() || partida.getTime2ID() == time.getTimeID())) {
                escolherTimeSubstituto(partida, time);
                return;
            }

            int count = dbs.timeDAO().CountAtivos(time.getTimeID());
            //se já tiver +2 times ativos, deverá desativar um time antes de iniciar
            //não é para acontecer isso, porém já deixei tratado caso ocorra
            if (count >= 2 && !time.isAtivo()) {
                new android.app.AlertDialog.Builder(getContext())
                        .setMessage(getString(R.string.msg_dialog_times_ativos))
                        .setCancelable(false)
                        .setPositiveButton(R.string.ok, null).show();

            } else {


                time.setAtivo(!time.isAtivo());

                if (time.isAtivo()) {
                    if (count == 0)
                        time.setOrdem(1);
                    else {
                        int ordem = 1;

                        if (dbs.timeDAO().getAtivos().get(0).getOrdem() == 1)
                            ordem = 2;

                        time.setOrdem(ordem);
                    }
                } else
                    time.setOrdem(0);


                dbs.timeDAO().update(time);
                carregar();
                avisarMesmaCor();
            }

        }
    };
    private Partida getPartidaAtiva() {
        long partidaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        return partidaID > 0 ? dbs.partidaDAO().getPartida(partidaID) : null;
    }

    /**
     * Lista os times fora da partida para substituir o time tocado; se a partida já tem mãos,
     * pergunta se corrige a partida atual ou inicia uma nova.
     */
    private void escolherTimeSubstituto(Partida partida, Time antigo) {
        List<Time> opcoes = new ArrayList<>();
        for (Time t : dbs.timeDAO().getAll()) {
            if (t.getTimeID() != partida.getTime1ID() && t.getTimeID() != partida.getTime2ID())
                opcoes.add(t);
        }
        if (opcoes.isEmpty()) {
            Toast.makeText(getContext(), R.string.trocar_time_sem_opcao, Toast.LENGTH_LONG).show();
            return;
        }
        String[] nomes = new String[opcoes.size()];
        for (int i = 0; i < opcoes.size(); i++)
            nomes[i] = opcoes.get(i).getNome();

        new android.app.AlertDialog.Builder(getContext())
                .setTitle(getString(R.string.trocar_time_titulo, antigo.getNome()))
                .setItems(nomes, (dialog, which) -> {
                    Time novo = opcoes.get(which);
                    if (dbs.partidaJogadaDAO().getLast(partida.getPartidaID()) == null) {
                        //partida sem mãos: não há histórico a proteger
                        PartidaUtil.trocarTimeNaPartida(getContext(), partida, antigo, novo);
                        carregar();
                        avisarMesmaCor();
                        return;
                    }
                    new android.app.AlertDialog.Builder(getContext())
                            .setMessage(R.string.trocar_time_como)
                            .setNeutralButton(R.string.cancelar, null)
                            .setNegativeButton(R.string.trocar_nova_partida, (d, w) -> {
                                PartidaUtil.trocarTimeENovaPartida(requireActivity(), partida, antigo, novo);
                                carregar();
                                avisarMesmaCor();
                            })
                            .setPositiveButton(R.string.trocar_corrigir, (d, w) -> {
                                PartidaUtil.trocarTimeNaPartida(getContext(), partida, antigo, novo);
                                carregar();
                                avisarMesmaCor();
                            }).show();
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private RecyclerViewListenerHack.OnLongClickListener listLongClickListener = new RecyclerViewListenerHack.OnLongClickListener<Time>() {
        @Override
        public void onLongPressClickListener(View view, int position, Time time) {
            timeNovo = time;
            binding.timesNovoTime.setVisibility(View.VISIBLE);
            binding.timesNome.setText(timeNovo.getNome());
            corSelecionada = timeNovo.getCor();
            montarCores();
        }
    };

    private View.OnClickListener novoClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            timeNovo = new Time();
            binding.timesNome.setText("");
            binding.timesNovoTime.setVisibility(View.VISIBLE);
            corSelecionada = 0;
            montarCores();
            binding.timesDeletar.setVisibility(View.GONE);
        }
    };
    private View.OnClickListener timesGravarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {

            if (timeNovo == null)
                timeNovo = new Time();

            timeNovo.setNome(binding.timesNome.getText().toString());
            timeNovo.setCor(corSelecionada);

            if (timeNovo.getTimeID() == 0) {
                dbs.timeDAO().insert(timeNovo);
            } else {
                dbs.timeDAO().update(timeNovo);
            }

//se tiver uma partida iniciada, atualiza o nome do time
            long partidaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
            if (partidaID > 0) {
                Partida partida = dbs.partidaDAO().getPartida(partidaID);
                //só pergunta se o time está na partida ativa e o nome mudou
                String nomeNaPartida = null;
                if (partida != null && timeNovo.getTimeID() == partida.getTime1ID())
                    nomeNaPartida = partida.getNomeTime1();
                else if (partida != null && timeNovo.getTimeID() == partida.getTime2ID())
                    nomeNaPartida = partida.getNomeTime2();
                if (partida != null && timeNovo.getTimeID() != 0
                        && (partida.getTime1ID() == timeNovo.getTimeID() || partida.getTime2ID() == timeNovo.getTimeID())
                        && !timeNovo.getNome().equals(nomeNaPartida)) {
                    new android.app.AlertDialog.Builder(getContext())
                            .setMessage(getString(R.string.msg_dialog_alterar_time))
                            .setCancelable(false)
                            .setNegativeButton(R.string.nao, null)
                            .setPositiveButton(R.string.sim, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialogInterface, int i) {

                                    if (timeNovo.getTimeID() == partida.getTime1ID()) {
                                        partida.setNomeTime1(timeNovo.getNome());
                                    } else if (timeNovo.getTimeID() == partida.getTime2ID()) {
                                        partida.setNomeTime2(timeNovo.getNome());
                                    }
                                    dbs.partidaDAO().update(partida);
                                }
                            }).show();
                }
            }

            carregar();
            binding.timesNovoTime.setVisibility(View.GONE);
            avisarMesmaCor();

        }
    };
    private View.OnClickListener timesDeletarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            if (timeNovo != null) {

                long jogadas = dbs.timeDAO().getCountByTime(timeNovo.getTimeID());

                new android.app.AlertDialog.Builder(getContext())
                        .setMessage(getString(jogadas > 0 ? R.string.msg_dialog_exclusao_time_registro : R.string.msg_dialog_exclusao_time))
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, null)
                        .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialogInterface, int i) {

                                dbs.timeDAO().delete(timeNovo);

                                carregar();
                                binding.timesNovoTime.setVisibility(View.GONE);
                            }
                        }).show();


            } else {
                Toast.makeText(getContext(), "Erro o excluir time", Toast.LENGTH_LONG).show();
            }
        }
    };
    private View.OnClickListener timessCancelarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            carregar();
            binding.timesNovoTime.setVisibility(View.GONE);
        }
    };
}