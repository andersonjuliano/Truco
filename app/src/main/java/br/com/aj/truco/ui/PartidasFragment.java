package br.com.aj.truco.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.NumberPicker;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.adapter.PartidasAdapter;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaPesquisa;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.FragmentPartidasBinding;
import br.com.aj.truco.generic.RecyclerViewListenerHack;
import br.com.aj.truco.util.Constantes;
import br.com.aj.truco.util.PartidaUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;


public class PartidasFragment extends Fragment {


    private FragmentPartidasBinding binding;

    private RecyclerView recyclerView;
    private Activity activity;
    private PartidasAdapter adapter;
    private AppRoomDatabase dbs;

    public PartidasFragment() {
        // Required empty public constructor
    }


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentPartidasBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        activity = getActivity();

        recyclerView = binding.partidasRecycleview;


        dbs = AppRoomDatabase.getDatabase(getContext());

        List<PartidaPesquisa> partidaList = dbs.partidaDAO().getAllP();

        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(activity);
        linearLayoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        recyclerView.setLayoutManager(linearLayoutManager);
        recyclerView.setHasFixedSize(true);

        adapter = new PartidasAdapter(activity, partidaList, listClickListener, null);
        recyclerView.setAdapter(adapter);

        binding.partidasExcluirSemMaos.setOnClickListener(v -> ExcluirSemMaos());
        AtualizarExcluirSemMaos();


        binding.partidasButtomTotal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                List<PartidaPesquisa> partidaList = dbs.partidaDAO().getTotalPartidas();

                adapter = new PartidasAdapter(activity, partidaList, null, null);
                recyclerView.setAdapter(adapter);

            }
        });

        binding.partidasButtomTodas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                List<PartidaPesquisa> partidaList = dbs.partidaDAO().getAllP();

                adapter = new PartidasAdapter(activity, partidaList, listClickListener, null);
                recyclerView.setAdapter(adapter);

            }
        });

        binding.partidasButtomUltimas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {


                final AlertDialog.Builder d = new AlertDialog.Builder(getContext());
                LayoutInflater inflater = getLayoutInflater();
                View dialogView = inflater.inflate(R.layout.number_picker_dialog, null);
                d.setTitle(getString(R.string.selecione_qtde_partidas));
                d.setView(dialogView);
                final NumberPicker numberPicker = (NumberPicker) dialogView.findViewById(R.id.dialog_number_picker);
                numberPicker.setMaxValue(99);
                numberPicker.setMinValue(1);
                numberPicker.setWrapSelectorWheel(false);
                numberPicker.setOnValueChangedListener(new NumberPicker.OnValueChangeListener() {
                    @Override
                    public void onValueChange(NumberPicker numberPicker, int i, int i1) {
                        //Log.d(TAG, "onValueChange: ");
                    }
                });
                d.setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {

                        List<PartidaPesquisa> partidaList = dbs.partidaDAO().getLastPartidas(numberPicker.getValue());

                        adapter = new PartidasAdapter(activity, partidaList, null, null);
                        recyclerView.setAdapter(adapter);
                    }
                });
                d.setNegativeButton(R.string.cancelar, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                    }
                });
                AlertDialog alertDialog = d.create();
                alertDialog.show();


            }
        });


        return root;
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    //tocar numa partida abre o menu: estatística, continuar, mãos jogadas e excluir
    private RecyclerViewListenerHack.OnClickListener listClickListener = new RecyclerViewListenerHack.OnClickListener<Object>() {
        @Override
        public void onClickListener(View view, int position, Object object) {
            if (!(object instanceof Partida) || ((Partida) object).getPartidaID() == 0)
                return;
            Partida partida = (Partida) object;
            boolean ativa = partida.getPartidaID() == PartidaAtiva();
            new AlertDialog.Builder(getContext())
                    .setTitle(partida.getTitulo())
                    .setItems(new CharSequence[]{getString(R.string.partida_ver_estatistica),
                            getString(ativa ? R.string.partida_ir_para_o_jogo : R.string.partida_continuar),
                            getString(R.string.partida_ver_maos), getString(R.string.partida_excluir)}, (d, opcao) -> {
                        if (opcao == 0) {
                            //estatística desta partida sem trocar a ativa (encerrada mostra "Vencedor")
                            Bundle args = new Bundle();
                            args.putLong(EstatisticaFragment.ARG_PARTIDA_ID, partida.getPartidaID());
                            Navigation.findNavController(view).navigate(R.id.nav_estatistica, args);
                        } else if (opcao == 1) {
                            ContinuarPartida(view, partida);
                        } else if (opcao == 2) {
                            Intent intent = new Intent(getActivity(), PartidaPontosActivity.class);
                            intent.putExtra(Partida.EXTRA_KEY, partida.getPartidaID());
                            startActivity(intent);
                        } else
                            ExcluirPartida(partida);
                    })
                    .show();
        }
    };

    /** Deixa a partida como ativa e vai para o jogo. */
    private void ContinuarPartida(View view, Partida partida) {
        if (partida.getTime1ID() == 0 || partida.getTime2ID() == 0) {
            partida.setTime1ID(1);
            partida.setTime2ID(2);
            dbs.partidaDAO().update(partida);
        }

        SharedPreferences.Editor editor = SharedPreferencesUtil.getAppSharedPreferences(getContext()).edit();
        editor.putLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, partida.getPartidaID());
        editor.commit();

        Toast.makeText(getContext(), "Partida carregada", Toast.LENGTH_LONG).show();

        Intent receiverIntent = new Intent(Constantes.ACTION_NOVA_PARTIDA);
        LocalBroadcastManager.getInstance(getContext()).sendBroadcast(receiverIntent);

        NavController navController = Navigation.findNavController(view);
        navController.navigate(R.id.nav_jogar);
    }

    private long PartidaAtiva() {
        return SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
    }

    /** Confirma e exclui uma partida; a ativa não pode ser excluída. */
    private void ExcluirPartida(Partida partida) {
        if (partida.getPartidaID() == PartidaAtiva()) {
            new AlertDialog.Builder(getContext())
                    .setMessage(R.string.partida_excluir_ativa)
                    .setPositiveButton(R.string.ok, null)
                    .show();
            return;
        }
        int maos = dbs.partidaJogadaDAO().contarByPartida(partida.getPartidaID());
        String placar = getString(R.string.placar_times, partida.getNomeTime1(), partida.getVitoriaTime1(),
                partida.getVitoriaTime2(), partida.getNomeTime2());
        new AlertDialog.Builder(getContext())
                .setMessage(getString(R.string.partida_excluir_confirmar, partida.getTitulo(), placar,
                        getResources().getQuantityString(R.plurals.qtde_maos, maos, maos)))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.excluir, (d, w) -> {
                    PartidaUtil.excluirPartida(requireContext(), partida.getPartidaID());
                    Toast.makeText(getContext(), R.string.partida_excluida, Toast.LENGTH_LONG).show();
                    Recarregar();
                })
                .show();
    }

    /** Confirma e exclui todas as partidas sem mãos marcadas (menos a ativa). */
    private void ExcluirSemMaos() {
        List<Long> ids = dbs.partidaDAO().getSemMaos(PartidaAtiva());
        if (ids.isEmpty())
            return;
        new AlertDialog.Builder(getContext())
                .setMessage(getResources().getQuantityString(R.plurals.partidas_sem_maos_confirmar, ids.size(), ids.size()))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.excluir, (d, w) -> {
                    for (long id : ids)
                        PartidaUtil.excluirPartida(requireContext(), id);
                    Toast.makeText(getContext(), getResources().getQuantityString(R.plurals.partidas_excluidas, ids.size(), ids.size()),
                            Toast.LENGTH_LONG).show();
                    Recarregar();
                })
                .show();
    }

    /** Botão "Excluir partidas sem mãos (N)": só aparece quando há alguma. */
    private void AtualizarExcluirSemMaos() {
        int qtde = dbs.partidaDAO().getSemMaos(PartidaAtiva()).size();
        binding.partidasExcluirSemMaos.setVisibility(qtde > 0 ? View.VISIBLE : View.GONE);
        binding.partidasExcluirSemMaos.setText(getString(R.string.partidas_excluir_sem_maos, qtde));
    }

    /** Recarrega a lista de todas as partidas depois de excluir. */
    private void Recarregar() {
        adapter = new PartidasAdapter(activity, dbs.partidaDAO().getAllP(), listClickListener, null);
        recyclerView.setAdapter(adapter);
        AtualizarExcluirSemMaos();
    }
}
