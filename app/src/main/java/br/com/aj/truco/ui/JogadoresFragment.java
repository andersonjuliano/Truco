package br.com.aj.truco.ui;

import android.app.Activity;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.adapter.JogadoresAdapter;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.FragmentJogadoresBinding;
import br.com.aj.truco.generic.RecyclerViewListenerHack;
import br.com.aj.truco.util.PartidaUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;

public class JogadoresFragment extends Fragment {

    private FragmentJogadoresBinding binding;
    private List<Jogador> jogadores;
    private List<Time> times;
    private Jogador jogadorNovo;

    private RecyclerView recyclerView;
    private Activity activity;
    private JogadoresAdapter adapter;
    /** Argumento: abre a tela já no modo Montar mesa e volta ao placar ao confirmar. */
    public static final String ARG_MONTAR_MESA = "montar_mesa";

    private boolean ordenarJogadores = false;
    private boolean voltarAoPlacar = false;
    private AppRoomDatabase dbs;
    private int Ordem;
    //Montar mesa: jogadores tocados, na ordem; só vão para o banco no OK
    private final List<Jogador> mesa = new ArrayList<>();
    private int Time;
    private long partidaID;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        activity = getActivity();

        dbs = AppRoomDatabase.getDatabase(getContext());


        binding = FragmentJogadoresBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        recyclerView = binding.jogadoresRecycleview;

        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(activity);
        linearLayoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        recyclerView.setLayoutManager(linearLayoutManager);
        recyclerView.setHasFixedSize(true);

        carregar();

//        binding.buttonReordenarRecarregar.setOnClickListener(ReordenarRecarregarFiltroClick);
        binding.buttonReordenar.setOnClickListener(buttonReordenarClick);
        binding.buttonReordenarOk.setOnClickListener(buttonReordenarOkClick);
        binding.buttonReordenarCancelar.setOnClickListener(buttonReordenarCancelarClick);
        binding.buttonNovo.setOnClickListener(buttonNovoClick);
        binding.jogadoresGravar.setOnClickListener(jogadoresGravarClick);
        binding.jogadoresDeletar.setOnClickListener(jogadoresDeletarClick);
        binding.jogadoresCancelar.setOnClickListener(jogadoresCancelarClick);
        binding.jogadoresFiltro.setOnCheckedStateChangeListener((group, ids) -> carregar());

        partidaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);

        //vindo da escolha dos times ou do placar: já entra no Montar mesa (uma vez só)
        if (getArguments() != null && getArguments().getBoolean(ARG_MONTAR_MESA)) {
            getArguments().remove(ARG_MONTAR_MESA);
            voltarAoPlacar = true;
            binding.buttonReordenar.performClick();
        }

        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        binding = null;

    }


    public void carregar() {

        if (binding.jogadoresFiltroAtivos.isChecked())
            jogadores = dbs.jogadorDAO().getAllAtivosOrdem();
        else
            jogadores = dbs.jogadorDAO().getAllOrdem();

        //no Montar mesa a lista mostra a mesa sendo montada, ainda não gravada
        if (ordenarJogadores) {
            for (Jogador jogador : jogadores) {
                Jogador tocado = naMesa(jogador);
                jogador.setOrdem(tocado == null ? 0 : tocado.getOrdem());
                jogador.setTimeID(tocado == null ? 0 : tocado.getTimeID());
            }
        }

        adapter = new JogadoresAdapter(activity, jogadores, listClickListener, listLongClickListener);
        recyclerView.setAdapter(adapter);
        binding.jogadoresJogadores.setVisibility(View.VISIBLE);

    }

    public void deletar() {

        dbs.jogadorDAO().delete(jogadorNovo);
        dbs.partidaJogadorDAO().deleteByJogador(jogadorNovo.getJogadorID());
        dbs.partidaJogadaDAO().deleteByJogador(jogadorNovo.getJogadorID());
        dbs.partidaJogadaJogadorDAO().deleteByJogador(jogadorNovo.getJogadorID());
        dbs.pedidoTrucoDAO().deleteByJogador(jogadorNovo.getJogadorID());

        carregar();
        jogadorNovo = new Jogador();
        binding.jogadoresNovoJogador.setVisibility(View.GONE);

        ordenarJogadores = false;
        mesa.clear();
        AtualizarInstrucaoMesa();

    }


    //    private View.OnClickListener ReordenarRecarregarFiltroClick = new View.OnClickListener() {
//        @Override
//        public void onClick(View v) {
//
//
//                times = dbs.timeDAO().getAtivos();
//
//
//            if (times.size() < 2) {
//                new android.app.AlertDialog.Builder(getContext())
//                        .setMessage("É necessário que 2 time esteja ativo.")
//                        .setCancelable(false)
//                        .setPositiveButton("OK", null).show();
//                return;
//            } else if (times.size() > 2) {
//                new android.app.AlertDialog.Builder(getContext())
//                        .setMessage("Mais de 2 time estão ativos.")
//                        .setCancelable(false)
//                        .setPositiveButton("OK", null).show();
//                return;
//            }
//
//            Toast.makeText(getContext(), "Time 1 - " + times.get(0).getNome() + "\n\rTime 2 - " + times.get(1).getNome(), Toast.LENGTH_SHORT).show();
//
//        }
//    };
    private View.OnClickListener buttonReordenarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {


            times = dbs.timeDAO().getAtivos();


            if (times.size() < 2) {
                new android.app.AlertDialog.Builder(getContext())
                        .setMessage(getString(R.string.aviso_dois_times_ativos))
                        .setCancelable(false)
                        .setPositiveButton(R.string.ok, null).show();
                return;
            } else if (times.size() > 2) {
                new android.app.AlertDialog.Builder(getContext())
                        .setMessage(getString(R.string.aviso_mais_de_dois_times))
                        .setCancelable(false)
                        .setPositiveButton(R.string.ok, null).show();
                return;
            }


            //a mesa só é gravada no OK; até lá muda apenas a lista da tela
            ordenarJogadores = true;
            mesa.clear();

            binding.buttonReordenar.setVisibility(View.GONE);
            binding.buttonNovo.setVisibility(View.GONE);
            binding.buttonReordenarOk.setVisibility(View.VISIBLE);
            binding.buttonReordenarCancelar.setVisibility(View.VISIBLE);
//            binding.buttonReordenarRecarregar.setVisibility(View.VISIBLE);

            Ordem = 1;
            Time = 0;
            carregar();
            AtualizarInstrucaoMesa();

        }
    };
    private View.OnClickListener buttonReordenarOkClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            List<Jogador> ordem = new ArrayList<>(mesa);
            SairDoMontarMesa();
            if (ordem.isEmpty())
                return;   //ninguém foi tocado: a mesa anterior continua

            //tem partida ativa e é para times diferentes: grava só se confirmar a nova partida
            Partida partidaAtiva = dbs.partidaDAO().getPartida(partidaID);
            if (partidaAtiva != null && !PartidaUtil.partidaAtivaDosTimes(requireContext(), times.get(0), times.get(1))) {
                new android.app.AlertDialog.Builder(getActivity())
                        .setMessage(getString(R.string.action_nova_partida_confirmar_times))
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, null)
                        .setPositiveButton(R.string.ok, (dialogInterface, i) -> GravarMesa(ordem)).show();
            } else
                GravarMesa(ordem);
        }
    };
    private View.OnClickListener buttonReordenarCancelarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            //nada foi gravado: a mesa anterior volta como estava
            SairDoMontarMesa();
        }
    };

    /** Sai do modo Montar mesa, descartando os toques, e recarrega a lista do banco. */
    private void SairDoMontarMesa() {
        ordenarJogadores = false;
        mesa.clear();
        binding.buttonReordenar.setVisibility(View.VISIBLE);
        binding.buttonNovo.setVisibility(View.VISIBLE);
        binding.buttonReordenarOk.setVisibility(View.GONE);
        binding.buttonReordenarCancelar.setVisibility(View.GONE);
        carregar();
        AtualizarInstrucaoMesa();
    }

    /** Grava a mesa (mesma regra do Sortear times); inicia nova partida se for de outros times. */
    private void GravarMesa(List<Jogador> ordem) {
        long anterior = partidaID;
        try {
            long id = PartidaUtil.aplicarMesa(requireActivity(), times.get(0), times.get(1), ordem);
            if (id > 0)
                partidaID = id;   //a tela passa a usar a partida da mesa
        } catch (Exception e) {
            Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_LONG).show();
        }
        carregar();
        //partida nova (ou vindo do placar): vai direto marcar os pontos
        if (partidaID > 0 && (partidaID != anterior || voltarAoPlacar)) {
            voltarAoPlacar = false;
            Navigation.findNavController(requireView()).navigate(R.id.nav_jogar, null,
                    new NavOptions.Builder().setPopUpTo(R.id.nav_jogar, true).build());
        }
    }

    private Jogador naMesa(Jogador jogador) {
        for (Jogador tocado : mesa)
            if (tocado.getJogadorID() == jogador.getJogadorID())
                return tocado;
        return null;
    }


    private View.OnClickListener buttonNovoClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            jogadorNovo = new Jogador();
            binding.jogadoresNome.setText("");
            binding.jogadoresNovoJogador.setVisibility(View.VISIBLE);
            binding.jogadoresDeletar.setVisibility(View.GONE);

            binding.jogadoresJogadores.setVisibility(View.GONE);

        }
    };
    private View.OnClickListener jogadoresGravarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {

            if (jogadorNovo == null)
                jogadorNovo = new Jogador();

            jogadorNovo.setNome(binding.jogadoresNome.getText().toString());
            jogadorNovo.setAtivo(binding.jogadoresAtivo.isChecked());

            if (jogadorNovo.getJogadorID() == 0) {
                dbs.jogadorDAO().insert(jogadorNovo);
            } else {
                dbs.jogadorDAO().update(jogadorNovo);
            }
            carregar();
            jogadorNovo = new Jogador();
            binding.jogadoresNovoJogador.setVisibility(View.GONE);
            ordenarJogadores = false;
            AtualizarInstrucaoMesa();

        }
    };
    private View.OnClickListener jogadoresDeletarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            if (jogadorNovo != null) {

                long jogadas = dbs.partidaJogadaDAO().getCountByJogador(jogadorNovo.getJogadorID());


                new android.app.AlertDialog.Builder(getContext())
                        .setMessage(getString(jogadas > 0 ? R.string.msg_dialog_exclusao_jogador_registro : R.string.msg_dialog_exclusao_jogador))
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, null)
                        .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialogInterface, int i) {

                                deletar();

                            }
                        }).show();


            } else {
                Toast.makeText(getContext(), "Erro o excluir jogador", Toast.LENGTH_LONG).show();
            }
        }
    };
    private View.OnClickListener jogadoresCancelarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            carregar();
            jogadorNovo = new Jogador();
            binding.jogadoresNovoJogador.setVisibility(View.GONE);
            ordenarJogadores = false;
            AtualizarInstrucaoMesa();
        }
    };


    /**
     * Mostra a faixa do modo Montar mesa com o próximo jogador a tocar (posição e time);
     * fora desse modo, esconde a faixa.
     */
    private void AtualizarInstrucaoMesa() {
        if (!ordenarJogadores || times == null || times.size() < 2) {
            binding.jogadoresInstrucao.setVisibility(View.GONE);
            return;
        }
        binding.jogadoresInstrucao.setText(getString(R.string.montar_mesa_instrucao, Ordem, times.get(Time).getNome()));
        binding.jogadoresInstrucao.setVisibility(View.VISIBLE);
    }

    private RecyclerViewListenerHack.OnClickListener listClickListener = new RecyclerViewListenerHack.OnClickListener<Jogador>() {
        @Override
        public void onClickListener(View view, int position, Jogador jogador) {


            if (ordenarJogadores) {

                if (naMesa(jogador) != null)
                    return;   //já sentou
                jogador.setOrdem(Ordem);
                jogador.setTimeID(times.get(Time).getTimeID());
                mesa.add(jogador);

                Ordem += 1;
                if (Time == 0)
                    Time = 1;
                else
                    Time = 0;

                adapter = new JogadoresAdapter(activity, jogadores, listClickListener, listLongClickListener);
                recyclerView.setAdapter(adapter);
                AtualizarInstrucaoMesa();

            }
        }
    };
    private RecyclerViewListenerHack.OnLongClickListener listLongClickListener = new RecyclerViewListenerHack.OnLongClickListener<Jogador>() {
        @Override
        public void onLongPressClickListener(View view, int position, Jogador jogador) {

            jogadorNovo = jogador;
            binding.jogadoresNovoJogador.setVisibility(View.VISIBLE);
            binding.jogadoresNome.setText(jogadorNovo.getNome());
            binding.jogadoresAtivo.setChecked(jogadorNovo.isAtivo() == null ? false : jogadorNovo.isAtivo());
            binding.jogadoresDeletar.setVisibility(View.VISIBLE);
            binding.jogadoresJogadores.setVisibility(View.GONE);

        }
    };


}