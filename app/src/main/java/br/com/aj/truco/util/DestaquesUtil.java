package br.com.aj.truco.util;

import android.content.Context;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Corrida;
import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.PartidaJogadaJogador;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Destaques dos jogadores e dos times (Pé de Ouro, Pé Frio, Garganta de Ouro, Só no Grito, Mão de
 * Vaca, Coração de Leão, Rei do 11, Carrasco, Dono da Mesa, Coração Valente, Mão de Sabão, Morreu na
 * Praia, Rei do Marreco e O Freguês), usados no Compartilhar placar, na tela de Estatística e na tela Destaques.
 */
public class DestaquesUtil {

    public static final String SELO_PE = "👑";
    public static final String SELO_PIOR_PE = "🥶";
    public static final String SELO_PEDIDOS = "🗣️";
    public static final String SELO_PIOR_PEDIDOS = "🙊";
    public static final String SELO_AMIGO_DA_ONCA = "🐆";
    public static final String SELO_MAO_DE_VACA = "🐄";
    public static final String SELO_CORACAO_DE_LEAO = "🦁";
    public static final String SELO_REI_DO_11 = "🤴";
    public static final String SELO_CARRASCO = "🪓";
    public static final String SELO_QUEDAS = "🪑";
    public static final String SELO_VIRADA = "⚔️";
    public static final String SELO_VIRADAS = "🔄";
    public static final String SELO_MAO_DE_SABAO = "🫠";
    public static final String SELO_REI_DO_MARRECO = "🦆";
    public static final String SELO_FREGUES = "🛒";
    public static final String SELO_ARREGAO = "🐔";
    public static final String SELO_SANGUE_FRIO = "🧊";
    public static final String SELO_MORREU_NA_PRAIA = "🏖️";

    /** Um destaque: selo, nome e explicação (legenda da Estatística e tela Destaques). */
    public static class Tipo {
        public final String selo;
        public final int nome, explicacao;
        public final boolean deTime;

        Tipo(String selo, int nome, int explicacao, boolean deTime) {
            this.selo = selo;
            this.nome = nome;
            this.explicacao = explicacao;
            this.deTime = deTime;
        }
    }

    public static final Tipo PE_DE_OURO = new Tipo(SELO_PE, R.string.destaque_pe_de_ouro, R.string.destaque_pe_de_ouro_exp, false);
    public static final Tipo PE_FRIO = new Tipo(SELO_PIOR_PE, R.string.destaque_pe_frio, R.string.destaque_pe_frio_exp, false);
    public static final Tipo GARGANTA_DE_OURO = new Tipo(SELO_PEDIDOS, R.string.destaque_garganta_de_ouro, R.string.destaque_garganta_de_ouro_exp, false);
    public static final Tipo SO_NO_GRITO = new Tipo(SELO_PIOR_PEDIDOS, R.string.destaque_so_no_grito, R.string.destaque_so_no_grito_exp, false);
    public static final Tipo AMIGO_DA_ONCA = new Tipo(SELO_AMIGO_DA_ONCA, R.string.destaque_amigo_da_onca, R.string.destaque_amigo_da_onca_exp, false);
    public static final Tipo MAO_DE_VACA = new Tipo(SELO_MAO_DE_VACA, R.string.destaque_mao_de_vaca, R.string.destaque_mao_de_vaca_exp, false);
    public static final Tipo CORACAO_DE_LEAO = new Tipo(SELO_CORACAO_DE_LEAO, R.string.destaque_coracao_de_leao, R.string.destaque_coracao_de_leao_exp, false);
    public static final Tipo REI_DO_11 = new Tipo(SELO_REI_DO_11, R.string.destaque_rei_do_11, R.string.destaque_rei_do_11_exp, false);
    public static final Tipo CARRASCO = new Tipo(SELO_CARRASCO, R.string.destaque_carrasco, R.string.destaque_carrasco_exp, false);
    public static final Tipo DONO_DA_MESA = new Tipo(SELO_QUEDAS, R.string.destaque_dono_da_mesa, R.string.destaque_dono_da_mesa_exp, false);
    public static final Tipo CORACAO_VALENTE = new Tipo(SELO_VIRADA, R.string.destaque_coracao_valente, R.string.destaque_coracao_valente_exp, true);
    public static final Tipo MAO_DE_SABAO = new Tipo(SELO_MAO_DE_SABAO, R.string.destaque_mao_de_sabao, R.string.destaque_mao_de_sabao_exp, true);
    public static final Tipo REI_DO_MARRECO = new Tipo(SELO_REI_DO_MARRECO, R.string.destaque_rei_do_marreco, R.string.destaque_rei_do_marreco_exp, true);
    public static final Tipo MORREU_NA_PRAIA = new Tipo(SELO_MORREU_NA_PRAIA, R.string.destaque_morreu_na_praia, R.string.destaque_morreu_na_praia_exp, true);
    public static final Tipo FREGUES = new Tipo(SELO_FREGUES, R.string.destaque_fregues, R.string.destaque_fregues_exp, true);
    public static final Tipo SANGUE_FRIO = new Tipo(SELO_SANGUE_FRIO, R.string.destaque_sangue_frio, R.string.destaque_sangue_frio_exp, true);
    public static final Tipo ARREGAO = new Tipo(SELO_ARREGAO, R.string.destaque_arregao, R.string.destaque_arregao_exp, true);

    /** Todos os destaques, na ordem em que aparecem. */
    public static final List<Tipo> TIPOS = Arrays.asList(PE_DE_OURO, PE_FRIO, GARGANTA_DE_OURO, SO_NO_GRITO,
            AMIGO_DA_ONCA, MAO_DE_VACA, CORACAO_DE_LEAO, REI_DO_11, CARRASCO, DONO_DA_MESA,
            CORACAO_VALENTE, MAO_DE_SABAO, MORREU_NA_PRAIA, REI_DO_MARRECO, FREGUES, SANGUE_FRIO, ARREGAO);

    public PartidaJogador melhorPe;
    public PartidaJogador piorPe;
    //truqueiros: pontos com peso (truco 1, seis 2, nove 3, doze 4) e quantidades para o texto
    public PedidoTrucoResumo melhorPedido;
    public int pontosGanhos, pedidosGanhos, pedidosTotal;
    public PedidoTrucoResumo piorPedido;
    public int pontosPerdidos, pedidosPerdidos, pedidosTotalPior;
    //Amigo da Onça: mais pontos perdidos pedindo com o parceiro no pé (empate: mais pedidos)
    public PedidoTrucoResumo amigoDaOnca;
    public int amigoDaOncaPontos, amigoDaOncaPedidos;
    //empatados no Rei do 11 (mesmas quedas e mesmas mãos de 11 dando as cartas)
    public final List<Long> reisDo11 = new ArrayList<>();
    public int reiDo11Quedas;
    //viradas por time vencedor, times envolvidos nelas e a maior virada
    public final Map<Long, Integer> viradasPorTime = new HashMap<>();
    public final Set<Long> timesNasViradas = new LinkedHashSet<>();
    public ViradasUtil.Queda maiorVirada;
    //empatados no melhor saldo (mesmo saldo e mesmas quedas ganhas)
    public final List<PartidaJogador> melhoresSaldo = new ArrayList<>();
    //Mão de Vaca: saldo positivo como pé pedindo menos truco que a média
    public PartidaJogador maoDeVaca;
    public int maoDeVacaPedidos;
    //Coração de Leão: mais pedidos de 9 ou 12
    public PedidoTrucoResumo coracaoDeLeao;
    public int coracaoDeLeaoPedidos, coracaoDeLeaoGanhos;
    //Carrasco: pés que mais fecharam quedas para o próprio time (empatados)
    public List<Long> carrascos = new ArrayList<>();
    public int carrascoQuedas;
    //times: mais viradas sofridas, mais quedas de 12 a 0 e mais quedas perdidas seguidas (só sem empate)
    public List<Long> maosDeSabao = new ArrayList<>();
    public int maoDeSabaoViradas;
    public List<Long> reisDoMarreco = new ArrayList<>();
    public int reiDoMarrecoQuedas;
    public List<Long> morreuNaPraia = new ArrayList<>();
    public int morreuNaPraiaQuedas;
    public List<Long> fregueses = new ArrayList<>();
    public int freguesSeguidas;
    public List<Long> sanguesFrios = new ArrayList<>();
    public int sangueFrioGanhas;
    //mãos de 11 que o time com 11 jogou e ganhou: {PartidaJogadaID, TimeID} (selo pela mesa)
    private final List<long[]> maosSangueFrio = new ArrayList<>();
    public List<Long> arregoes = new ArrayList<>();
    public int arregaoCorridas;
    private List<Corrida> corridas = new ArrayList<>();
    //quedas do cálculo e as da maior sequência de cada time (selos de time nos jogadores, com a mesa)
    private List<ViradasUtil.Queda> quedas = new ArrayList<>();
    private final Map<Long, List<Long>> maioresSequencias = new HashMap<>();
    private int desvantagemMinima;
    //selos de time de cada jogador que estava no time destacado
    private final Map<Long, Set<String>> selosDeTime = new HashMap<>();

    public static DestaquesUtil calcular(List<PartidaJogador> estatisticas, List<PedidoTrucoResumo> pedidos, boolean considerarQuedas) {
        return calcular(estatisticas, pedidos, null, considerarQuedas);
    }

    /**
     * @param maosDeOnze       mãos com algum time em 11 das partidas mostradas (Rei do 11); null = sem
     * @param considerarQuedas inclui o saldo de quedas (só faz sentido quando houve troca de
     *                         integrantes ou com várias partidas)
     */
    public static DestaquesUtil calcular(List<PartidaJogador> estatisticas, List<PedidoTrucoResumo> pedidos,
                                         List<MaoDeOnze> maosDeOnze, boolean considerarQuedas) {
        return calcular(estatisticas, pedidos, maosDeOnze, null, 0, considerarQuedas);
    }

    /**
     * @param maos              todas as mãos das partidas mostradas, em ordem (viradas); null = sem
     * @param desvantagemMinima pontos atrás para a queda ser uma virada
     */
    public static DestaquesUtil calcular(List<PartidaJogador> estatisticas, List<PedidoTrucoResumo> pedidos,
                                         List<MaoDeOnze> maosDeOnze, List<Mao> maos, int desvantagemMinima,
                                         boolean considerarQuedas) {
        DestaquesUtil d = new DestaquesUtil();
        if (estatisticas == null)
            estatisticas = new ArrayList<>();

        //saldo de pontos das mãos em que o jogador era o pé (ganhos - perdidos)
        //melhor pé: maior saldo positivo (empate: mais pontos ganhos)
        //pior pé: saldo mais negativo (empate: mais pontos perdidos)
        for (PartidaJogador p : estatisticas) {
            int saldo = p.SaldoPontos();
            if (saldo > 0 && (d.melhorPe == null || saldo > d.melhorPe.SaldoPontos()
                    || (saldo == d.melhorPe.SaldoPontos() && p.getPontosGanhos() > d.melhorPe.getPontosGanhos())))
                d.melhorPe = p;
            if (saldo < 0 && (d.piorPe == null || saldo < d.piorPe.SaldoPontos()
                    || (saldo == d.piorPe.SaldoPontos() && p.getPontosPerdidos() > d.piorPe.getPontosPerdidos())))
                d.piorPe = p;
        }

        //melhor truqueiro: mais pontos ganhos (empate: menos pontos pedidos)
        //pior truqueiro: mais pontos perdidos (empate: menos pontos ganhos)
        //Coração de Leão: mais pedidos de 9 ou 12 (empate: mais desses ganhos)
        if (pedidos != null) {
            int pedidosMelhor = 0, ganhosPior = 0;
            for (PedidoTrucoResumo p : pedidos) {
                int ganhos = pontosGanhos(p), pedidosPontos = pontosPedidos(p), perdidos = pedidosPontos - ganhos;
                //Garganta de Ouro: só pedido aceito (corrida não conta como ganho nem como pedido)
                int ganhosAceitos = ganhos - p.PontosCorridos, pedidosAceitos = pedidosPontos - p.PontosCorridos;
                if (ganhosAceitos > 0 && (d.melhorPedido == null || ganhosAceitos > d.pontosGanhos
                        || (ganhosAceitos == d.pontosGanhos && pedidosAceitos < pedidosMelhor))) {
                    d.melhorPedido = p;
                    d.pontosGanhos = ganhosAceitos;
                    pedidosMelhor = pedidosAceitos;
                    d.pedidosGanhos = p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos - p.Corridas;
                    d.pedidosTotal = p.Truco + p.Seis + p.Nove + p.Doze - p.Corridas;
                }
                if (perdidos > 0 && (d.piorPedido == null || perdidos > d.pontosPerdidos
                        || (perdidos == d.pontosPerdidos && ganhos < ganhosPior))) {
                    d.piorPedido = p;
                    d.pontosPerdidos = perdidos;
                    ganhosPior = ganhos;
                    //só pedido aceito, como na Garganta de Ouro (a corrida conta como ganho, então sai dos dois lados)
                    d.pedidosTotalPior = p.Truco + p.Seis + p.Nove + p.Doze - p.Corridas;
                    d.pedidosPerdidos = d.pedidosTotalPior
                            - (p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos - p.Corridas);
                }
                int noPe = p.PontosPerdidosNoPeDoParceiro;
                if (noPe > 0 && (d.amigoDaOnca == null || noPe > d.amigoDaOncaPontos
                        || (noPe == d.amigoDaOncaPontos && p.PerdidosNoPeDoParceiro > d.amigoDaOncaPedidos))) {
                    d.amigoDaOnca = p;
                    d.amigoDaOncaPontos = noPe;
                    d.amigoDaOncaPedidos = p.PerdidosNoPeDoParceiro;
                }
                int altos = p.Nove + p.Doze, altosGanhos = p.NoveGanhos + p.DozeGanhos;
                if (altos > 0 && (d.coracaoDeLeao == null || altos > d.coracaoDeLeaoPedidos
                        || (altos == d.coracaoDeLeaoPedidos && altosGanhos > d.coracaoDeLeaoGanhos))) {
                    d.coracaoDeLeao = p;
                    d.coracaoDeLeaoPedidos = altos;
                    d.coracaoDeLeaoGanhos = altosGanhos;
                }
            }

            //Mão de Vaca: saldo positivo como pé e menos pedidos que a média (empate: maior saldo)
            Map<Long, Integer> feitosPorJogador = new HashMap<>();
            int totalPedidos = 0;
            for (PedidoTrucoResumo p : pedidos) {
                int feitos = p.Truco + p.Seis + p.Nove + p.Doze;
                feitosPorJogador.merge(p.JogadorID, feitos, Integer::sum);
                totalPedidos += feitos;
            }
            double media = estatisticas.isEmpty() ? 0 : (double) totalPedidos / estatisticas.size();
            for (PartidaJogador p : estatisticas) {
                Integer qtde = feitosPorJogador.get(p.getJogadorID());
                int feitos = qtde == null ? 0 : qtde;
                if (p.SaldoPontos() <= 0 || feitos >= media)
                    continue;
                if (d.maoDeVaca == null || feitos < d.maoDeVacaPedidos
                        || (feitos == d.maoDeVacaPedidos && p.SaldoPontos() > d.maoDeVaca.SaldoPontos())) {
                    d.maoDeVaca = p;
                    d.maoDeVacaPedidos = feitos;
                }
            }
        }

        //Rei do 11: mais quedas fechadas dando as cartas com 11 na mesa
        //(empate: menos mãos; persistindo, todos os empatados)
        if (maosDeOnze != null) {
            int menosMaos = 0;
            List<Map.Entry<Long, MaoDeOnzeUtil.Placar>> placares = new ArrayList<>(MaoDeOnzeUtil.reiDo11(maosDeOnze).entrySet());
            placares.sort(Map.Entry.comparingByKey());   //ordem estável dos nomes
            for (Map.Entry<Long, MaoDeOnzeUtil.Placar> e : placares) {
                MaoDeOnzeUtil.Placar p = e.getValue();
                if (p.ganhas == 0)
                    continue;
                int comparacao = d.reisDo11.isEmpty() ? 1 : p.ganhas != d.reiDo11Quedas
                        ? Integer.compare(p.ganhas, d.reiDo11Quedas)
                        : Integer.compare(menosMaos, p.total());
                if (comparacao > 0) {
                    d.reisDo11.clear();
                    d.reiDo11Quedas = p.ganhas;
                    menosMaos = p.total();
                }
                if (comparacao >= 0)
                    d.reisDo11.add(e.getKey());
            }
        }

        //viradas: quantas cada time fez e a maior (empate: a primeira)
        if (maos != null) {
            List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(maos);
            d.quedas = quedas;
            d.desvantagemMinima = desvantagemMinima;
            Map<Long, List<Long>> sequencias = new HashMap<>();
            Map<Long, Integer> viradasSofridas = new HashMap<>(), fechadas = new HashMap<>(),
                    dozeAZero = new HashMap<>(), maioresSeguidas = new HashMap<>(), seguidas = new HashMap<>(),
                    praia = new HashMap<>();
            long partida = -1;
            for (ViradasUtil.Queda q : quedas) {
                //Carrasco: o pé fechou a queda para o próprio time
                if (q.peVenceu)
                    fechadas.merge(q.PeID, 1, Integer::sum);
                //Morreu na Praia: buscou do 6 ou menos até os dois terem 10 ou 11 e perdeu
                if (q.morreuNaPraia)
                    praia.merge(q.TimePerdedorID, 1, Integer::sum);
                //Rei do Marreco: perdeu de 12 a 0
                if (q.perdedorFinal == 0)
                    dozeAZero.merge(q.TimePerdedorID, 1, Integer::sum);
                //O Freguês: quedas perdidas seguidas, dentro da mesma partida
                if (q.PartidaID != partida) {
                    partida = q.PartidaID;
                    seguidas.clear();
                    sequencias.clear();
                }
                seguidas.put(q.TimeVencedorID, 0);
                sequencias.put(q.TimeVencedorID, new ArrayList<>());
                int perdidas = seguidas.merge(q.TimePerdedorID, 1, Integer::sum);
                List<Long> sequencia = sequencias.computeIfAbsent(q.TimePerdedorID, k -> new ArrayList<>());
                sequencia.add(q.PartidaJogadaID);
                if (perdidas > maioresSeguidas.getOrDefault(q.TimePerdedorID, 0))
                    d.maioresSequencias.put(q.TimePerdedorID, new ArrayList<>(sequencia));
                maioresSeguidas.merge(q.TimePerdedorID, perdidas, Math::max);

                if (!q.virada(desvantagemMinima))
                    continue;
                d.viradasPorTime.merge(q.TimeVencedorID, 1, Integer::sum);
                viradasSofridas.merge(q.TimePerdedorID, 1, Integer::sum);
                d.timesNasViradas.add(q.TimeVencedorID);
                d.timesNasViradas.add(q.TimePerdedorID);
            }
            d.maiorVirada = RecordesUtil.maiorVirada(quedas, desvantagemMinima);
            d.carrascos = maiores(fechadas, 2);
            d.carrascoQuedas = valor(fechadas, d.carrascos);
            //destaques de time: com empate (numa partida, os dois times) não há destaque
            d.maosDeSabao = unico(viradasSofridas, 1);
            d.maoDeSabaoViradas = valor(viradasSofridas, d.maosDeSabao);
            d.morreuNaPraia = unico(praia, 1);
            d.morreuNaPraiaQuedas = valor(praia, d.morreuNaPraia);
            d.reisDoMarreco = unico(dozeAZero, 1);
            d.reiDoMarrecoQuedas = valor(dozeAZero, d.reisDoMarreco);
            d.fregueses = unico(maioresSeguidas, 2);
            d.freguesSeguidas = valor(maioresSeguidas, d.fregueses);

            //Sangue Frio: o time com 11 jogou a mão de 11 e ganhou (mãos antigas não têm a marca)
            Map<Long, Integer> sangueFrio = new HashMap<>();
            for (Mao m : maos) {
                if (m.MaoDeOnze != PartidaJogada.MAO_DE_ONZE_JOGOU)
                    continue;
                long timeComOnze = m.PontosTime1 == 11 ? m.Time1ID : m.Time2ID;
                if (m.TimeVencedorID != timeComOnze)
                    continue;
                sangueFrio.merge(timeComOnze, 1, Integer::sum);
                d.maosSangueFrio.add(new long[]{m.PartidaJogadaID, timeComOnze});
            }
            d.sanguesFrios = unico(sangueFrio, 1);
            d.sangueFrioGanhas = valor(sangueFrio, d.sanguesFrios);
        }

        //melhor saldo de quedas (empate: mais quedas ganhas; persistindo, todos os empatados)
        if (considerarQuedas) {
            for (PartidaJogador p : estatisticas) {
                if (p.SaldoQuedas() <= 0)
                    continue;
                PartidaJogador lider = d.melhoresSaldo.isEmpty() ? null : d.melhoresSaldo.get(0);
                int comparacao = lider == null ? 1 : p.SaldoQuedas() != lider.SaldoQuedas()
                        ? Integer.compare(p.SaldoQuedas(), lider.SaldoQuedas())
                        : Integer.compare(p.getQuedasGanhas(), lider.getQuedasGanhas());
                if (comparacao > 0)
                    d.melhoresSaldo.clear();
                if (comparacao >= 0)
                    d.melhoresSaldo.add(p);
            }
        }
        return d;
    }

    /**
     * Com a mesa de cada mão, os jogadores que estavam no time destacado (na mão que fechou a
     * queda) ganham o selo do destaque de time. Mãos sem mesa gravada (antigas) ficam de fora.
     */
    public DestaquesUtil comMesa(Map<Long, List<PartidaJogadaJogador>> mesaPorMao) {
        for (long[] mt : maosSangueFrio) {
            List<PartidaJogadaJogador> mesa = mesaPorMao.get(mt[0]);
            if (mesa != null && sanguesFrios.contains(mt[1]))
                marcar(mesa, mt[1], SELO_SANGUE_FRIO);
        }
        for (Corrida c : corridas) {
            List<PartidaJogadaJogador> mesa = mesaPorMao.get(c.PartidaJogadaID);
            if (mesa != null && arregoes.contains(c.TimeID))
                marcar(mesa, c.TimeID, SELO_ARREGAO);
        }
        List<Long> sequenciaFregues = fregueses.isEmpty() ? new ArrayList<>()
                : maioresSequencias.getOrDefault(fregueses.get(0), new ArrayList<>());
        for (ViradasUtil.Queda q : quedas) {
            List<PartidaJogadaJogador> mesa = mesaPorMao.get(q.PartidaJogadaID);
            if (mesa == null)
                continue;
            long perdedor = q.TimePerdedorID;
            if (maosDeSabao.contains(perdedor) && q.virada(desvantagemMinima))
                marcar(mesa, perdedor, SELO_MAO_DE_SABAO);
            if (morreuNaPraia.contains(perdedor) && q.morreuNaPraia)
                marcar(mesa, perdedor, SELO_MORREU_NA_PRAIA);
            if (reisDoMarreco.contains(perdedor) && q.perdedorFinal == 0)
                marcar(mesa, perdedor, SELO_REI_DO_MARRECO);
            if (fregueses.contains(perdedor) && sequenciaFregues.contains(q.PartidaJogadaID))
                marcar(mesa, perdedor, SELO_FREGUES);
        }
        return this;
    }

    /**
     * Arregão: o time que mais correu de pedidos (só sem empate). Chamar antes do comMesa,
     * para o selo ir também para os jogadores que estavam no time.
     *
     * @param corridas corridas das partidas mostradas
     */
    public DestaquesUtil comCorridas(List<Corrida> corridas) {
        this.corridas = corridas == null ? new ArrayList<>() : corridas;
        Map<Long, Integer> porTime = new HashMap<>();
        for (Corrida c : this.corridas)
            porTime.merge(c.TimeID, 1, Integer::sum);
        arregoes = unico(porTime, 1);
        arregaoCorridas = valor(porTime, arregoes);
        return this;
    }

    private void marcar(List<PartidaJogadaJogador> mesa, long timeID, String selo) {
        for (PartidaJogadaJogador linha : mesa)
            if (linha.getTimeID() == timeID)
                selosDeTime.computeIfAbsent(linha.getJogadorID(), k -> new HashSet<>()).add(selo);
    }

    /** IDs com o maior valor (todos os empatados, em ordem de ID); vazio se o maior não chega ao mínimo. */
    static List<Long> maiores(Map<Long, Integer> valores, int minimo) {
        int maior = 0;
        for (int v : valores.values())
            maior = Math.max(maior, v);
        List<Long> ids = new ArrayList<>();
        if (maior < minimo)
            return ids;
        for (Map.Entry<Long, Integer> e : valores.entrySet())
            if (e.getValue() == maior)
                ids.add(e.getKey());
        Collections.sort(ids);
        return ids;
    }

    /** O único ID com o maior valor; vazio se houver empate ou se o maior não chega ao mínimo. */
    static List<Long> unico(Map<Long, Integer> valores, int minimo) {
        List<Long> ids = maiores(valores, minimo);
        return ids.size() == 1 ? ids : new ArrayList<>();
    }

    private static int valor(Map<Long, Integer> valores, List<Long> ids) {
        return ids.isEmpty() ? 0 : valores.get(ids.get(0));
    }

    /** Destaques que apareceram neste cálculo, na ordem de TIPOS. */
    public List<Tipo> presentes() {
        List<Tipo> tipos = new ArrayList<>();
        if (melhorPe != null) tipos.add(PE_DE_OURO);
        if (piorPe != null) tipos.add(PE_FRIO);
        if (melhorPedido != null) tipos.add(GARGANTA_DE_OURO);
        if (piorPedido != null) tipos.add(SO_NO_GRITO);
        if (amigoDaOnca != null) tipos.add(AMIGO_DA_ONCA);
        if (maoDeVaca != null) tipos.add(MAO_DE_VACA);
        if (coracaoDeLeao != null) tipos.add(CORACAO_DE_LEAO);
        if (!reisDo11.isEmpty()) tipos.add(REI_DO_11);
        if (!carrascos.isEmpty()) tipos.add(CARRASCO);
        if (!melhoresSaldo.isEmpty()) tipos.add(DONO_DA_MESA);
        if (maiorVirada != null) tipos.add(CORACAO_VALENTE);
        if (!maosDeSabao.isEmpty()) tipos.add(MAO_DE_SABAO);
        if (!morreuNaPraia.isEmpty()) tipos.add(MORREU_NA_PRAIA);
        if (!reisDoMarreco.isEmpty()) tipos.add(REI_DO_MARRECO);
        if (!fregueses.isEmpty()) tipos.add(FREGUES);
        if (!sanguesFrios.isEmpty()) tipos.add(SANGUE_FRIO);
        if (!arregoes.isEmpty()) tipos.add(ARREGAO);
        return tipos;
    }

    /** "🥶 Pé Frio: quem mais perdeu pontos dando as cartas." */
    public static String explicacao(Context context, Tipo tipo) {
        return context.getString(R.string.destaque_legenda_linha, tipo.selo, context.getString(tipo.nome),
                context.getString(tipo.explicacao));
    }

    /** Explicação só dos destaques que apareceram; vazia se não houver. */
    public List<String> legenda(Context context) {
        List<String> linhas = new ArrayList<>();
        for (Tipo tipo : presentes())
            linhas.add(explicacao(context, tipo));
        return linhas;
    }

    /** Pontos dos pedidos ganhos, com peso: truco 1, seis 2, nove 3, doze 4. */
    public static int pontosGanhos(PedidoTrucoResumo p) {
        return p.TrucoGanhos + 2 * p.SeisGanhos + 3 * p.NoveGanhos + 4 * p.DozeGanhos;
    }

    /** Pontos de todos os pedidos feitos, com o mesmo peso. */
    public static int pontosPedidos(PedidoTrucoResumo p) {
        return p.Truco + 2 * p.Seis + 3 * p.Nove + 4 * p.Doze;
    }

    /** Linhas de texto dos destaques ("• Melhor pé: ..."); vazia se não houver. */
    public List<String> linhas(Context context) {
        return linhas(context, false);
    }

    /**
     * @param comSelos troca o "•" do início pelo selo do destaque, o mesmo mostrado no card do jogador
     */
    public List<String> linhas(Context context, boolean comSelos) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(context);
        List<String> linhas = new ArrayList<>();
        if (melhorPe != null)
            linhas.add(selo(comSelos, SELO_PE, context.getString(R.string.compartilhar_destaque_maos,
                    nomeJogador(context, dbs, melhorPe.getJogadorID()), melhorPe.SaldoPontos())));
        if (piorPe != null)
            linhas.add(selo(comSelos, SELO_PIOR_PE, context.getString(R.string.compartilhar_destaque_pior_pe,
                    nomeJogador(context, dbs, piorPe.getJogadorID()), -piorPe.SaldoPontos())));
        if (melhorPedido != null)
            linhas.add(selo(comSelos, SELO_PEDIDOS, context.getString(R.string.compartilhar_destaque_pedidos,
                    nomeJogador(context, dbs, melhorPedido.JogadorID), pontosGanhos, pedidosGanhos, pedidosTotal)));
        if (piorPedido != null)
            linhas.add(selo(comSelos, SELO_PIOR_PEDIDOS, context.getString(R.string.compartilhar_destaque_pior_pedidos,
                    nomeJogador(context, dbs, piorPedido.JogadorID), pontosPerdidos, pedidosPerdidos, pedidosTotalPior)));
        if (amigoDaOnca != null)
            linhas.add(selo(comSelos, SELO_AMIGO_DA_ONCA, context.getString(R.string.compartilhar_destaque_amigo_da_onca,
                    nomeJogador(context, dbs, amigoDaOnca.JogadorID), amigoDaOncaPontos, amigoDaOncaPedidos)));
        if (maoDeVaca != null)
            linhas.add(selo(comSelos, SELO_MAO_DE_VACA, context.getString(R.string.compartilhar_destaque_mao_de_vaca,
                    nomeJogador(context, dbs, maoDeVaca.getJogadorID()), maoDeVaca.SaldoPontos(),
                    plural(context, R.plurals.qtde_pedidos_feitos, maoDeVacaPedidos))));
        if (coracaoDeLeao != null)
            linhas.add(selo(comSelos, SELO_CORACAO_DE_LEAO, context.getString(R.string.compartilhar_destaque_coracao_de_leao,
                    nomeJogador(context, dbs, coracaoDeLeao.JogadorID),
                    plural(context, R.plurals.qtde_pedidos_feitos, coracaoDeLeaoPedidos))));
        if (!reisDo11.isEmpty())
            linhas.add(selo(comSelos, SELO_REI_DO_11, context.getString(R.string.compartilhar_destaque_rei_do_11,
                    nomes(context, dbs, reisDo11),
                    context.getResources().getQuantityString(R.plurals.qtde_quedas, reiDo11Quedas, reiDo11Quedas))));
        if (!carrascos.isEmpty())
            linhas.add(selo(comSelos, SELO_CARRASCO, context.getString(R.string.compartilhar_destaque_carrasco,
                    nomes(context, dbs, carrascos), plural(context, R.plurals.qtde_quedas, carrascoQuedas))));
        if (maiorVirada != null) {
            //times com mais viradas primeiro; dois times: "Novos 2 x 1 Velhos"
            List<Long> times = new ArrayList<>(timesNasViradas);
            times.sort((a, b) -> viradas(b) - viradas(a));
            String placar;
            if (times.size() == 2) {
                placar = context.getString(R.string.placar_times, nomeTime(context, dbs, times.get(0)), viradas(times.get(0)),
                        viradas(times.get(1)), nomeTime(context, dbs, times.get(1)));
            } else {
                List<String> partes = new ArrayList<>();
                for (long time : times)
                    partes.add(context.getString(R.string.viradas_time, nomeTime(context, dbs, time), viradas(time)));
                placar = String.join(context.getString(R.string.separador_ponto), partes);
            }
            linhas.add(selo(comSelos, SELO_VIRADAS, context.getString(R.string.compartilhar_destaque_viradas, placar)));
            linhas.add(selo(comSelos, SELO_VIRADA, context.getString(R.string.compartilhar_destaque_maior_virada,
                    nomeTime(context, dbs, maiorVirada.TimeVencedorID), maiorVirada.vencedorNaDesvantagem,
                    maiorVirada.perdedorNaDesvantagem, maiorVirada.perdedorFinal, nomeJogador(context, dbs, maiorVirada.PeID))));
        }
        if (!melhoresSaldo.isEmpty()) {
            List<Long> ids = new ArrayList<>();
            for (PartidaJogador p : melhoresSaldo)
                ids.add(p.getJogadorID());
            linhas.add(selo(comSelos, SELO_QUEDAS, context.getString(R.string.compartilhar_destaque_quedas,
                    nomes(context, dbs, ids), melhoresSaldo.get(0).SaldoQuedas())));
        }
        if (!maosDeSabao.isEmpty())
            linhas.add(selo(comSelos, SELO_MAO_DE_SABAO, context.getString(R.string.compartilhar_destaque_mao_de_sabao,
                    nomesTimes(context, dbs, maosDeSabao), plural(context, R.plurals.qtde_viradas_sofridas, maoDeSabaoViradas))));
        if (!morreuNaPraia.isEmpty())
            linhas.add(selo(comSelos, SELO_MORREU_NA_PRAIA, context.getString(R.string.compartilhar_destaque_morreu_na_praia,
                    nomesTimes(context, dbs, morreuNaPraia), plural(context, R.plurals.qtde_quedas, morreuNaPraiaQuedas))));
        if (!reisDoMarreco.isEmpty())
            linhas.add(selo(comSelos, SELO_REI_DO_MARRECO, context.getString(R.string.compartilhar_destaque_rei_do_marreco,
                    nomesTimes(context, dbs, reisDoMarreco), plural(context, R.plurals.qtde_quedas, reiDoMarrecoQuedas))));
        if (!fregueses.isEmpty())
            linhas.add(selo(comSelos, SELO_FREGUES, context.getString(R.string.compartilhar_destaque_fregues,
                    nomesTimes(context, dbs, fregueses), plural(context, R.plurals.qtde_quedas_perdidas_seguidas, freguesSeguidas))));
        if (!sanguesFrios.isEmpty())
            linhas.add(selo(comSelos, SELO_SANGUE_FRIO, context.getString(R.string.compartilhar_destaque_sangue_frio,
                    nomesTimes(context, dbs, sanguesFrios), plural(context, R.plurals.qtde_maos_de_onze_ganhas, sangueFrioGanhas))));
        if (!arregoes.isEmpty())
            linhas.add(selo(comSelos, SELO_ARREGAO, context.getString(R.string.compartilhar_destaque_arregao,
                    nomesTimes(context, dbs, arregoes), plural(context, R.plurals.qtde_corridas, arregaoCorridas))));
        return linhas;
    }

    private static String plural(Context context, int plural, int qtde) {
        return context.getResources().getQuantityString(plural, qtde, qtde);
    }

    /** Nomes dos times empatados: "Patos" ou "Patos e Marrecos". */
    private static String nomesTimes(Context context, AppRoomDatabase dbs, List<Long> times) {
        List<String> nomes = new ArrayList<>();
        for (long time : times)
            nomes.add(nomeTime(context, dbs, time));
        return juntar(context, nomes);
    }

    /** Nomes dos empatados: "Ana", "Ana e Bia", "Ana, Bia e Caio". */
    private static String nomes(Context context, AppRoomDatabase dbs, List<Long> jogadores) {
        List<String> nomes = new ArrayList<>();
        for (long jogador : jogadores)
            nomes.add(nomeJogador(context, dbs, jogador));
        return juntar(context, nomes);
    }

    private static String juntar(Context context, List<String> nomes) {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < nomes.size(); i++) {
            if (i > 0)
                texto.append(context.getString(i == nomes.size() - 1 ? R.string.retro_e : R.string.separador_nomes));
            texto.append(nomes.get(i));
        }
        return texto.toString();
    }

    private int viradas(long timeID) {
        Integer qtde = viradasPorTime.get(timeID);
        return qtde == null ? 0 : qtde;
    }

    private static String nomeTime(Context context, AppRoomDatabase dbs, long timeID) {
        Time time = dbs.timeDAO().getTime(timeID);
        return time != null ? time.getNome() : context.getString(R.string.time_excluido);
    }

    private static String selo(boolean comSelos, String selo, String linha) {
        return comSelos && linha.startsWith("• ") ? selo + " " + linha.substring(2) : linha;
    }

    /** Selos do jogador (ex.: "👑 🎯"); vazio se ele não tiver destaque. */
    public String selos(long jogadorID) {
        StringBuilder s = new StringBuilder();
        if (melhorPe != null && melhorPe.getJogadorID() == jogadorID)
            s.append(SELO_PE).append(' ');
        if (piorPe != null && piorPe.getJogadorID() == jogadorID)
            s.append(SELO_PIOR_PE).append(' ');
        if (melhorPedido != null && melhorPedido.JogadorID == jogadorID)
            s.append(SELO_PEDIDOS).append(' ');
        if (piorPedido != null && piorPedido.JogadorID == jogadorID)
            s.append(SELO_PIOR_PEDIDOS).append(' ');
        if (amigoDaOnca != null && amigoDaOnca.JogadorID == jogadorID)
            s.append(SELO_AMIGO_DA_ONCA).append(' ');
        if (maoDeVaca != null && maoDeVaca.getJogadorID() == jogadorID)
            s.append(SELO_MAO_DE_VACA).append(' ');
        if (coracaoDeLeao != null && coracaoDeLeao.JogadorID == jogadorID)
            s.append(SELO_CORACAO_DE_LEAO).append(' ');
        if (reisDo11.contains(jogadorID))
            s.append(SELO_REI_DO_11).append(' ');
        if (carrascos.contains(jogadorID))
            s.append(SELO_CARRASCO).append(' ');
        for (PartidaJogador p : melhoresSaldo)
            if (p.getJogadorID() == jogadorID)
                s.append(SELO_QUEDAS).append(' ');
        if (maiorVirada != null && maiorVirada.PeID == jogadorID)
            s.append(SELO_VIRADA).append(' ');
        //selos de time, na ordem dos destaques
        Set<String> deTime = selosDeTime.get(jogadorID);
        if (deTime != null)
            for (String selo : new String[]{SELO_MAO_DE_SABAO, SELO_MORREU_NA_PRAIA, SELO_REI_DO_MARRECO, SELO_FREGUES, SELO_SANGUE_FRIO, SELO_ARREGAO})
                if (deTime.contains(selo))
                    s.append(selo).append(' ');
        return s.toString().trim();
    }

    private static String nomeJogador(Context context, AppRoomDatabase dbs, long jogadorID) {
        Jogador jogador = dbs.jogadorDAO().getJogador(jogadorID);
        return (jogador != null) ? jogador.getNome() : context.getString(R.string.jogador_excluido);
    }
}
