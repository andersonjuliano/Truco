package br.com.aj.truco;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.navigation.NavigationView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.ActivityMainBinding;
import br.com.aj.truco.ui.SettingsActivity;
import br.com.aj.truco.util.BackupUtil;
import br.com.aj.truco.util.CompartilharUtil;
import br.com.aj.truco.util.Constantes;
import br.com.aj.truco.util.SharedPreferencesUtil;

public class MainActivity extends AppCompatActivity {

    private AppBarConfiguration mAppBarConfiguration;
    private final String TAG = "TAG_TRUCO";

    //exportar: o usuário escolhe onde salvar o backup (Drive, Downloads...)
    private final ActivityResultLauncher<Intent> exportarLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() != RESULT_OK || resultado.getData() == null || resultado.getData().getData() == null)
                    return;
                try {
                    BackupUtil.exportar(this, resultado.getData().getData());
                    Toast.makeText(this, R.string.backup_exportado, Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Log.e(TAG, "Erro ao exportar backup", e);
                    Toast.makeText(this, R.string.backup_erro_exportar, Toast.LENGTH_LONG).show();
                }
            });

    //importar: o usuário escolhe o arquivo de backup e confirma a substituição dos dados
    private final ActivityResultLauncher<Intent> importarLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() != RESULT_OK || resultado.getData() == null || resultado.getData().getData() == null)
                    return;
                final android.net.Uri origem = resultado.getData().getData();
                new android.app.AlertDialog.Builder(MainActivity.this)
                        .setMessage(R.string.backup_importar_confirmar)
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, null)
                        .setPositiveButton(R.string.ok, (dialogInterface, i) -> importarBackup(origem))
                        .show();
            });


    private AppRoomDatabase dbs;

    //private final RoomBackup roomBackup = new RoomBackup(MainActivity.this);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        dbs = AppRoomDatabase.getDatabase(getBaseContext());

        if (SharedPreferencesUtil.getAppSharedPreferences(getBaseContext()).getBoolean(SharedPreferencesUtil.KEY_TEMA_ESCURO, false))
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        else
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        CarregarInicial();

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
                R.id.nav_historico_partida, R.id.nav_ranking)
                .setOpenableLayout(drawer)
                .build();
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
        NavigationUI.setupActionBarWithNavController(this, navController, mAppBarConfiguration);
        NavigationUI.setupWithNavController(navigationView, navController);

        this.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        //só ao abrir o app (não ao girar a tela ou trocar o tema)
        if (savedInstanceState == null)
            lembrarBackup();
    }

    ///Abre o seletor de arquivos para salvar o backup do banco
    private void exportarBackup() {
        String data = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/octet-stream");
        intent.putExtra(Intent.EXTRA_TITLE, getString(R.string.backup_nome_arquivo, data));
        exportarLauncher.launch(intent);
    }

    ///Sugere exportar o backup quando passou do intervalo configurado e houve jogo desde o último
    private void lembrarBackup() {
        if (!BackupUtil.precisaLembrar(this))
            return;
        int dias = BackupUtil.diasDesdeUltimoBackup(this);
        String mensagem = dias < 0
                ? getString(R.string.backup_lembrete_nunca)
                : getString(R.string.backup_lembrete, dias);
        new android.app.AlertDialog.Builder(this)
                .setMessage(mensagem)
                .setNegativeButton(R.string.backup_depois, null)
                .setPositiveButton(R.string.backup_exportar_agora, (dialog, which) -> exportarBackup())
                .show();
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


                            List<Time> times = dbs.timeDAO().getAtivos();

                            if (times.size() < 2) {
                                Toast.makeText(getBaseContext(), R.string.action_times_ativos, Toast.LENGTH_LONG).show();
                                return;
                            }

                            //partida que será encerrada, para mostrar o resumo depois
                            long partidaAnteriorID = SharedPreferencesUtil.getAppSharedPreferences(getBaseContext())
                                    .getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);

                            Calendar c = Calendar.getInstance();

                            Partida partida = new Partida();
                            partida.setDataPartida(c.getTime().getTime());

                            partida.setTime1ID(times.get(0).getTimeID());
                            partida.setNomeTime1(times.get(0).getNome());

                            partida.setTime2ID(times.get(1).getTimeID());
                            partida.setNomeTime2(times.get(1).getNome());

                            long id = dbs.partidaDAO().insert(partida);

                            SharedPreferences.Editor editor = SharedPreferencesUtil.getAppSharedPreferences(getBaseContext()).edit();
                            editor.putLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, id);
                            editor.apply();
                            editor.commit();

                            carregarPartidaJogador(id);
                            Toast.makeText(getBaseContext(), R.string.action_nova_partida_iniciada, Toast.LENGTH_LONG).show();

                            Intent receiverIntent = new Intent(Constantes.ACTION_NOVA_PARTIDA);
                            LocalBroadcastManager.getInstance(getApplicationContext()).sendBroadcast(receiverIntent);

                            CompartilharUtil.mostrarPartidaEncerrada(MainActivity.this, partidaAnteriorID);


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


        MenuItem mLimparEstatistica = menu.findItem(R.id.action_limpar_estatistica);
        mLimparEstatistica.setOnMenuItemClickListener(item -> {

            try {

                new android.app.AlertDialog.Builder(MainActivity.this)
                        .setMessage(getString(R.string.action_limpar_estatisticas_confirmar))
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, null)
                        .setPositiveButton(R.string.ok, (dialogInterface, i) -> {

                            long partidaID = SharedPreferencesUtil.getAppSharedPreferences(getBaseContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
                            int qtde = dbs.partidaJogadorDAO().deleteJogadorExcluido();
                            qtde += dbs.partidaJogadorDAO().deleteNull(partidaID);
                            qtde += dbs.partidaJogadorDAO().deleteZero();
                            qtde += dbs.partidaDAO().deleteNull(partidaID);
                            Toast.makeText(getBaseContext(), qtde + " estatísticas excluídas", Toast.LENGTH_LONG).show();

                        }).show();

            } catch (Exception e) {
                Log.e(TAG, "Erro ao executar a ação do menu", e);
            }

            return false;
        });

        MenuItem mCorrigirEstatistica = menu.findItem(R.id.action_corrigir_estatistica);
        mCorrigirEstatistica.setOnMenuItemClickListener(item -> {

            try {

                new android.app.AlertDialog.Builder(MainActivity.this)
                        .setMessage(getString(R.string.action_corrigir_estatisticas_confirmar))
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, null)
                        .setPositiveButton(R.string.ok, (dialogInterface, i) -> {

                            //partida atual selecionada
                            long partidaID = SharedPreferencesUtil.getAppSharedPreferences(getBaseContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);

                            //List<PartidaJogador> partidaJogadorList = dbs.partidaJogadorDAO().getByPartida(partidaID);
                            //todos os jogadores
                            List<Jogador> jogadorList = dbs.jogadorDAO().getAll();

                            int qtde = 0;
                            for (Jogador jogador : jogadorList) {

                                boolean incluir = false;

                                //verifica se tem partida para o jogador
                                PartidaJogador partidaJogador = dbs.partidaJogadorDAO().getByJogadorPartida(jogador.getJogadorID(), partidaID);
                                if (partidaJogador == null) {
                                    partidaJogador = new PartidaJogador();
                                    partidaJogador.setJogadorID(jogador.getJogadorID());
                                    partidaJogador.setPartidaID(partidaID);
                                    incluir = true;
                                }

                                PartidaJogador partidaJogadorNova = dbs.partidaJogadorDAO().getFromPartidaJogadaByPartidaJogador(partidaID, partidaJogador.getJogadorID());
                                if (partidaJogadorNova != null) {

                                    partidaJogador.setVitoria(partidaJogadorNova.getVitoria());
                                    partidaJogador.setDerrota(partidaJogadorNova.getDerrota());
                                    partidaJogador.setPontosPerdidos(partidaJogadorNova.getPontosPerdidos());
                                    partidaJogador.setPontosGanhos(partidaJogadorNova.getPontosGanhos());

                                    if (incluir)
                                        dbs.partidaJogadorDAO().insert(partidaJogador);
                                    else
                                        dbs.partidaJogadorDAO().update(partidaJogador);

                                    qtde++;

                                }

                            }

                            Toast.makeText(getBaseContext(), qtde + " estatísticas corrigidas.", Toast.LENGTH_LONG).show();
                        }).show();

            } catch (Exception e) {
                Log.e(TAG, "Erro ao executar a ação do menu", e);
                Toast.makeText(getBaseContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            }

            return false;
        });

        MenuItem mCompartilhar = menu.findItem(R.id.action_compartilhar);
        mCompartilhar.setOnMenuItemClickListener(item -> {
            long partidaID = SharedPreferencesUtil.getAppSharedPreferences(this).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
            CompartilharUtil.compartilhar(this, partidaID);
            return false;
        });

        MenuItem mExportar = menu.findItem(R.id.action_exportar);
        mExportar.setOnMenuItemClickListener(item -> {
            exportarBackup();
            return false;
        });

        MenuItem mImportar = menu.findItem(R.id.action_importar);
        mImportar.setOnMenuItemClickListener(item -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            importarLauncher.launch(intent);
            return false;
        });

        MenuItem mLimparBase = menu.findItem(R.id.action_limpar);
        mLimparBase.setOnMenuItemClickListener(item -> {

            try {

                new android.app.AlertDialog.Builder(MainActivity.this)
                        .setMessage(getString(R.string.action_apagar_confirmar))
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, null)
                        .setPositiveButton(R.string.ok, (dialogInterface, i) -> {

                            dbs.pedidoTrucoDAO().deleteAll();
                            dbs.partidaJogadaDAO().deleteAll();
                            dbs.partidaDAO().deleteAll();
                            dbs.partidaJogadorDAO().deleteAll();
                            dbs.jogadorDAO().deleteAll();

                        }).show();

            } catch (Exception e) {
                Log.e(TAG, "Erro ao executar a ação do menu", e);
                Toast.makeText(getBaseContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            }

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

    private void importarBackup(android.net.Uri origem) {
        switch (BackupUtil.importar(this, origem)) {
            case SUCESSO:
                Toast.makeText(this, R.string.backup_importado, Toast.LENGTH_LONG).show();
                reiniciarApp();
                break;
            case VERSAO_MAIS_NOVA:
                new android.app.AlertDialog.Builder(MainActivity.this)
                        .setMessage(R.string.backup_versao_nova)
                        .setPositiveButton(R.string.ok, null)
                        .show();
                break;
            case ARQUIVO_INVALIDO:
                Toast.makeText(this, R.string.backup_arquivo_invalido, Toast.LENGTH_LONG).show();
                break;
            default:
                //o banco pode ter sido fechado e restaurado: reinicia para reabrir
                Toast.makeText(this, R.string.backup_erro_importar, Toast.LENGTH_LONG).show();
                reiniciarApp();
                break;
        }
    }

    /**
     * Reinicia o app para que todas as telas abram o banco novamente.
     */
    private void reiniciarApp() {
        Intent intent = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }
        finish();
    }

    private void CarregarInicial() {

        if (dbs.timeDAO().CountAll() == 0) {
            Time time = new Time();
            time.setNome("Novos");
            dbs.timeDAO().insert(time);

            time = new Time();
            time.setNome("Velhos");
            dbs.timeDAO().insert(time);
        }
        if (dbs.jogadorDAO().CountAll() == 0)
            cargaInicialJogadores();

    }

    private List<Jogador> cargaInicialJogadores() {


        Jogador jogador = new Jogador();
        jogador.setOrdem(1);
        jogador.setTimeID(1);
        jogador.setNome("Juliano");
        jogador.setAtivo(true);
        dbs.jogadorDAO().insert(jogador);

        jogador = new Jogador();
        jogador.setOrdem(2);
        jogador.setTimeID(2);
        jogador.setNome("Genesio");
        jogador.setAtivo(true);
        dbs.jogadorDAO().insert(jogador);

        jogador = new Jogador();
        jogador.setOrdem(3);
        jogador.setTimeID(1);
        jogador.setNome("Eder");
        jogador.setAtivo(true);
        dbs.jogadorDAO().insert(jogador);

        jogador = new Jogador();
        jogador.setOrdem(4);
        jogador.setTimeID(2);
        jogador.setNome("Zé");
        jogador.setAtivo(true);
        dbs.jogadorDAO().insert(jogador);

        jogador = new Jogador();
        jogador.setOrdem(5);
        jogador.setTimeID(1);
        jogador.setNome("Gustavo");
        jogador.setAtivo(true);
        dbs.jogadorDAO().insert(jogador);

        jogador = new Jogador();
        jogador.setOrdem(6);
        jogador.setTimeID(2);
        jogador.setNome("Nelson");
        jogador.setAtivo(true);
        dbs.jogadorDAO().insert(jogador);

        return dbs.jogadorDAO().getAll();

    }

    private void carregarPartidaJogador(long partidaID) {

        List<Jogador> jogadorList = dbs.jogadorDAO().getAll();
        if (jogadorList == null || (long) jogadorList.size() == 0)
            jogadorList = cargaInicialJogadores();


        for (Jogador jogador : jogadorList) {

            PartidaJogador partidaJogador = new PartidaJogador();
            //partidaJogador.setTimeJogadorID(jogador.getTimeID());
            partidaJogador.setJogadorID(jogador.getJogadorID());
            partidaJogador.setPartidaID(partidaID);
            dbs.partidaJogadorDAO().insert(partidaJogador);


        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
        return NavigationUI.navigateUp(navController, mAppBarConfiguration)
                || super.onSupportNavigateUp();
    }

}