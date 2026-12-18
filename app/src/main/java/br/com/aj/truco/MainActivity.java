package br.com.aj.truco;

import android.content.Intent;
import android.os.Bundle;
import android.content.Context;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.NavOptions;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.navigation.NavigationView;

import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.ActivityMainBinding;
import br.com.aj.truco.ui.SettingsActivity;
import br.com.aj.truco.ui.TimesFragment;
import br.com.aj.truco.util.BackupUtil;
import br.com.aj.truco.util.CompartilharUtil;
import br.com.aj.truco.util.PartidaUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;

public class MainActivity extends AppCompatActivity {

    private AppBarConfiguration mAppBarConfiguration;
    private final String TAG = "TAG_TRUCO";

    //exportar: o usuário escolhe onde salvar o backup (Drive, Downloads...)
    private final ActivityResultLauncher<Intent> exportarLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() != RESULT_OK || resultado.getData() == null || resultado.getData().getData() == null)
                    return;
                BackupUtil.concluirExportacao(this, resultado.getData().getData());
            });



    private AppRoomDatabase dbs;

    //private final RoomBackup roomBackup = new RoomBackup(MainActivity.this);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        dbs = AppRoomDatabase.getDatabase(getBaseContext());

        SharedPreferencesUtil.aplicarTema(getBaseContext());

        br.com.aj.truco.databinding.ActivityMainBinding objBinding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(objBinding.getRoot());

        setSupportActionBar(objBinding.appBarMain.toolbar);
        DrawerLayout drawer = objBinding.drawerLayout;
        NavigationView navigationView = objBinding.navView;
        // Passing each menu ID as a set of Ids because each
        // menu should be considered as top level destinations.
        mAppBarConfiguration = new AppBarConfiguration.Builder(
                R.id.nav_jogar, R.id.nav_times, R.id.nav_jogadores, R.id.nav_estatistica,
                R.id.nav_partidas, R.id.nav_estatistica_jogadores, R.id.nav_estatistica_jogador_partidas,
                R.id.nav_historico_partida, R.id.nav_ranking, R.id.nav_cara_a_cara, R.id.nav_retrospectiva, R.id.nav_recordes, R.id.nav_destaques, R.id.nav_conquistas,
                R.id.nav_sorteio)
                .setOpenableLayout(drawer)
                .build();
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
        NavigationUI.setupActionBarWithNavController(this, navController, mAppBarConfiguration);
        NavigationUI.setupWithNavController(navigationView, navController);

        this.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        //só ao abrir o app (não ao girar a tela ou trocar o tema)
        //banco vazio: convida a cadastrar o exemplo (não há o que lembrar de backup)
        if (savedInstanceState == null) {
            if (bancoVazio())
                convidarExemplo();
            else if (BackupUtil.automaticoLigado(this)) {
                if (BackupUtil.precisaBackup(this))
                    fazerBackupAutomatico();
            } else
                lembrarBackup();
        }
    }

    ///Abre o seletor de arquivos para salvar o backup do banco
    private void exportarBackup() {
        exportarLauncher.launch(BackupUtil.intentExportar(this));
    }

    /**
     * Grava o backup na pasta escolhida, fora da tela principal. Se falhar (pasta apagada,
     * permissão retirada...), oferece exportar manualmente.
     */
    private void fazerBackupAutomatico() {
        Context app = getApplicationContext();
        android.net.Uri pasta = SharedPreferencesUtil.getPastaBackup(app);
        new Thread(() -> {
            boolean salvo;
            try {
                BackupUtil.salvarNaPasta(app, pasta);
                salvo = true;
            } catch (Exception e) {
                Log.e("MainActivity", "Erro no backup automático", e);
                salvo = false;
            }
            final boolean sucesso = salvo;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed())
                    return;
                if (sucesso)
                    Toast.makeText(this, R.string.backup_automatico_salvo, Toast.LENGTH_SHORT).show();
                else
                    oferecerExportar(getString(R.string.backup_automatico_falhou));
            });
        }).start();
    }

    ///Sugere exportar o backup quando passou do intervalo configurado e houve jogo desde o último
    private void lembrarBackup() {
        if (!BackupUtil.precisaLembrar(this))
            return;
        int dias = BackupUtil.diasDesdeUltimoBackup(this);
        oferecerExportar(dias < 0
                ? getString(R.string.backup_lembrete_nunca)
                : getString(R.string.backup_lembrete, dias));
    }

    private void oferecerExportar(String mensagem) {
        new android.app.AlertDialog.Builder(this)
                .setMessage(mensagem)
                .setNegativeButton(R.string.backup_depois, null)
                .setPositiveButton(R.string.backup_exportar_agora, (dialog, which) -> exportarBackup())
                .show();
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        //o exemplo só pode ser cadastrado com o banco vazio
        MenuItem exemplo = menu.findItem(R.id.action_cadastrar_exemplo);
        if (exemplo != null)
            exemplo.setVisible(bancoVazio());
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {

        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.main, menu);

        MenuItem mNovaPartida = menu.findItem(R.id.action_nova_partida);
        mNovaPartida.setOnMenuItemClickListener(item -> {
            try {

                new android.app.AlertDialog.Builder(MainActivity.this)
                        .setMessage(getString(R.string.action_nova_partida_confirmar))
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, null)
                        .setPositiveButton(R.string.ok, (dialogInterface, i) -> {
                            long id = PartidaUtil.iniciarNovaPartida(MainActivity.this);
                            //abre o placar do zero com a partida nova (a tela aberta sem partida fica com os botões desligados)
                            if (id > 0)
                                Navigation.findNavController(this, R.id.nav_host_fragment_content_main).navigate(R.id.nav_jogar, null,
                                        new NavOptions.Builder().setPopUpTo(R.id.nav_jogar, true).build());
                        }).show();


            } catch (Exception e) {
                Log.e(TAG, "Erro ao executar a ação do menu", e);
                Toast.makeText(getBaseContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            }

            return true;
        });


//        MenuItem mLimparHistorico = menu.findItem(R.id.action_limpar_historico);
//        mLimparHistorico.setOnMenuItemClickListener(item -> {
//
//            try {
//
//                new android.app.AlertDialog.Builder(MainActivity.this)
//                        .setMessage(getString(R.string.action_limpar_historico_confirmar))
//                        .setCancelable(false)
//                        .setNegativeButton("Cancelar", null)
//                        .setPositiveButton("OK", (dialogInterface, i) -> Toast.makeText(getBaseContext(), "Limpeza ainda não implementada", Toast.LENGTH_LONG).show()).show();
//
//
//            } catch (Exception e) {
//                Log.e(TAG, e.getMessage());
//                Toast.makeText(getBaseContext(), e.getMessage(), Toast.LENGTH_LONG).show();
//            }
//
//            return false;
//        });


//        MenuItem mTemaEscuro = menu.findItem(R.id.action_tema_escuro);
//        if (SharedPreferencesUtil.getAppSharedPreferences(getBaseContext()).getBoolean(SharedPreferencesUtil.KEY_TEMA_ESCURO, false)) {
//            mTemaEscuro.setTitle(R.string.action_tema_claro);
//        } else {
//            mTemaEscuro.setTitle(R.string.action_tema_escuro);
//        }
//        mTemaEscuro.setOnMenuItemClickListener(item -> {
//            try {
//
//
//                boolean bTemaEscuro = !SharedPreferencesUtil.getAppSharedPreferences(getBaseContext()).getBoolean(SharedPreferencesUtil.KEY_TEMA_ESCURO, false);
//                SharedPreferences.Editor editor = SharedPreferencesUtil.getAppSharedPreferences(getBaseContext()).edit();
//                editor.putBoolean(SharedPreferencesUtil.KEY_TEMA_ESCURO, bTemaEscuro);
//                editor.apply();
//                editor.commit();
//
//                if (bTemaEscuro) {
//                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
//                    mTemaEscuro.setTitle(R.string.action_tema_claro);
//                } else {
//                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
//                    mTemaEscuro.setTitle(R.string.action_tema_escuro);
//                }
//
//            } catch (Exception e) {
//                Log.e(TAG, e.getMessage());
//                Toast.makeText(getBaseContext(), e.getMessage(), Toast.LENGTH_LONG).show();
//            }
//
//            return true;
//        });


        MenuItem mEncerrarPartida = menu.findItem(R.id.action_encerrar_partida);
        mEncerrarPartida.setOnMenuItemClickListener(item -> {
            if (!PartidaUtil.temPartidaEmAndamento(this)) {
                Toast.makeText(this, R.string.nao_ha_partida_em_andamento, Toast.LENGTH_LONG).show();
                return true;
            }
            new android.app.AlertDialog.Builder(MainActivity.this)
                    .setMessage(R.string.encerrar_partida_confirmar)
                    .setNegativeButton(R.string.cancelar, null)
                    .setPositiveButton(R.string.ok, (dialogInterface, i) -> {
                        PartidaUtil.encerrarPartida(MainActivity.this);
                        //o placar mostra "Nenhuma partida em andamento" com o atalho para escolher os times
                        Navigation.findNavController(this, R.id.nav_host_fragment_content_main).navigate(R.id.nav_jogar, null,
                                new NavOptions.Builder().setPopUpTo(R.id.nav_jogar, true).build());
                    }).show();
            return true;
        });

        MenuItem mCompartilhar = menu.findItem(R.id.action_compartilhar);
        mCompartilhar.setOnMenuItemClickListener(item -> {
            long partidaID = SharedPreferencesUtil.getAppSharedPreferences(this).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
            CompartilharUtil.compartilhar(this, partidaID);
            return false;
        });

        MenuItem mCadastrarExemplo = menu.findItem(R.id.action_cadastrar_exemplo);
        mCadastrarExemplo.setOnMenuItemClickListener(item -> {
            if (!bancoVazio()) {
                Toast.makeText(getBaseContext(), R.string.exemplo_ja_existe, Toast.LENGTH_LONG).show();
                return false;
            }
            new android.app.AlertDialog.Builder(MainActivity.this)
                    .setMessage(R.string.exemplo_confirmar)
                    .setNegativeButton(R.string.cancelar, null)
                    .setPositiveButton(R.string.sim, (dialog, which) -> cadastrarExemplo())
                    .show();
            return false;
        });

        MenuItem mConfiguracoes = menu.findItem(R.id.action_configuracoes);
        mConfiguracoes.setOnMenuItemClickListener(item -> {


            try {
                Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
                startActivity(intent);
            } catch (Exception e) {
                Log.e(TAG, "Erro ao executar a ação do menu", e);
                Toast.makeText(getBaseContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            }

            return false;
        });


        return true;
    }


    private boolean bancoVazio() {
        return dbs.timeDAO().CountAll() == 0 && dbs.jogadorDAO().CountAll() == 0;
    }

    private void convidarExemplo() {
        new android.app.AlertDialog.Builder(MainActivity.this)
                .setMessage(R.string.exemplo_convite)
                .setNegativeButton(R.string.nao, null)
                .setPositiveButton(R.string.sim, (dialog, which) -> cadastrarExemplo())
                .show();
    }

    /**
     * Cadastro de exemplo (função de ajuda do menu): 2 times inativos e 6 jogadores ativos,
     * sem time e sem posição. Só com o banco sem times nem jogadores, para não misturar com
     * dados reais.
     */
    private void cadastrarExemplo() {
        if (!bancoVazio()) {
            Toast.makeText(getBaseContext(), R.string.exemplo_ja_existe, Toast.LENGTH_LONG).show();
            return;
        }
        dbs.runInTransaction(() -> {
            String[] nomes = getResources().getStringArray(R.array.exemplo_times);
            int[] cores = getResources().getIntArray(R.array.exemplo_times_cores);
            for (int i = 0; i < nomes.length; i++) {
                Time time = new Time();
                time.setNome(nomes[i]);
                time.setCor(cores[i]);   //índice da paleta (CorTimeUtil.CORES)
                dbs.timeDAO().insert(time);
            }
            for (String nome : getResources().getStringArray(R.array.exemplo_jogadores)) {
                Jogador jogador = new Jogador();
                jogador.setNome(nome);
                jogador.setAtivo(true);
                dbs.jogadorDAO().insert(jogador);
            }
        });
        Toast.makeText(getBaseContext(), R.string.exemplo_cadastrado, Toast.LENGTH_LONG).show();

        //próximo passo: escolher os dois times (e depois montar a mesa)
        Bundle argumentos = new Bundle();
        argumentos.putBoolean(TimesFragment.ARG_ESCOLHER, true);
        Navigation.findNavController(this, R.id.nav_host_fragment_content_main).navigate(R.id.nav_times, argumentos,
                new NavOptions.Builder().setPopUpTo(R.id.nav_jogar, false).build());
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
        return NavigationUI.navigateUp(navController, mAppBarConfiguration)
                || super.onSupportNavigateUp();
    }

}