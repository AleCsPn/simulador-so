import java.util.*;

public class Simulador {

    public static ResultadoSimulacao executarComMedicao(
            String nomeCarga, List<PCB> processos, Politica polExterna, Politica polInterna,
            int qProc, int qThread, int repeticoes) {

        long[] temposNs = new long[repeticoes];
        ResultadoSimulacao resultado = null;

        for (int i = 0; i < repeticoes; i++) {
            for (PCB p : processos) p.reiniciar();
            long inicio = System.nanoTime();
            resultado = simular(nomeCarga, processos, polExterna, polInterna, qProc, qThread);
            long fim = System.nanoTime();
            temposNs[i] = fim - inicio;
        }

        Arrays.sort(temposNs);
        double medianaNs = (repeticoes % 2 == 1)
                ? temposNs[repeticoes / 2]
                : (temposNs[repeticoes / 2 - 1] + temposNs[repeticoes / 2]) / 2.0;

        resultado.medianaTempoRealMs = medianaNs / 1_000_000.0;
        return resultado;
    }

    public static ResultadoSimulacao simular(
            String nomeCarga, List<PCB> processos, Politica polExterna, Politica polInterna,
            int qProc, int qThread) {

        int relogio = 0;
        Deque<PCB> filaExterna = new ArrayDeque<>();
        Deque<PCB> filaExternaAlta = new ArrayDeque<>();
        Deque<PCB> filaExternaNormal = new ArrayDeque<>();

        List<Intervalo> linhaDoTempo = new ArrayList<>();

        PCB procAtual = null;
        TCB threadAtual = null;
        int quantumProcRestante = 0;
        int quantumThreadRestante = 0;

        int totalThreads = 0;
        for (PCB p : processos) totalThreads += p.threads.size();
        int threadsConcluidas = 0;

        // 1. Admitir chegadas no instante 0
        admitirChegadas(0, processos, polExterna, polInterna, filaExterna, filaExternaAlta, filaExternaNormal);

        while (threadsConcluidas < totalThreads) {
            // 2. Despacho externo (se nenhum processo estiver ativo)
            if (procAtual == null) {
                procAtual = selecionarProcesso(polExterna, filaExterna, filaExternaAlta, filaExternaNormal);
                if (procAtual != null) {
                    procAtual.estado = Estado.EM_EXECUCAO;
                    quantumProcRestante = usarQuantum(polExterna, procAtual.prioridade) ? qProc : Integer.MAX_VALUE;
                }
            }

            // 3. Despacho interno (se houver processo ativo e nenhuma thread ativa)
            if (procAtual != null && threadAtual == null) {
                if (procAtual.threadSuspensa != null) {
                    threadAtual = procAtual.threadSuspensa;
                    procAtual.threadSuspensa = null;
                    threadAtual.estado = Estado.EM_EXECUCAO;
                    quantumThreadRestante = usarQuantum(polInterna, threadAtual.prioridade)
                            ? threadAtual.saldoQuantum : Integer.MAX_VALUE;
                } else {
                    threadAtual = selecionarThread(procAtual, polInterna);
                    if (threadAtual != null) {
                        threadAtual.estado = Estado.EM_EXECUCAO;
                        quantumThreadRestante = usarQuantum(polInterna, threadAtual.prioridade)
                                ? qThread : Integer.MAX_VALUE;
                    }
                }
            }

            // 4. Executar 1 u.t. ou registrar ociosidade
            if (procAtual != null && threadAtual != null) {
                if (procAtual.primeiraExecucao == -1) procAtual.primeiraExecucao = relogio;
                if (threadAtual.primeiraExecucao == -1) threadAtual.primeiraExecucao = relogio;

                registrarIntervalo(linhaDoTempo, relogio, relogio + 1, procAtual.pid, threadAtual.tid);

                // Acumular espera das entidades prontas
                for (PCB p : processos) {
                    if (p.estado == Estado.PRONTO) p.tempoEspera++;
                    for (TCB t : p.threads) {
                        if (t.estado == Estado.PRONTO) t.tempoEspera++;
                    }
                }

                threadAtual.cpuRestante--;
                if (quantumProcRestante != Integer.MAX_VALUE) quantumProcRestante--;
                if (quantumThreadRestante != Integer.MAX_VALUE) quantumThreadRestante--;
            } else {
                registrarIntervalo(linhaDoTempo, relogio, relogio + 1, null, null);
            }

            relogio++;

            // 5. Tratar eventos ao final do tick na ordem exata da Seção 3:
            // (a) Conclusões -> (b) Chegadas -> (c) Expirações de quantum
            StringBuilder evento = new StringBuilder();
            boolean threadTerminou = false;
            boolean procTerminou = false;
            boolean procPerdeuCondicao = false;

            // (a) Conclusões
            if (threadAtual != null && threadAtual.cpuRestante == 0) {
                threadAtual.estado = Estado.CONCLUIDO;
                threadAtual.conclusao = relogio;
                threadsConcluidas++;
                threadTerminou = true;
                evento.append(threadAtual.pid).append("/").append(threadAtual.tid).append(" concluiu; ");
                threadAtual = null;

                if (procAtual.todasThreadsConcluidas()) {
                    procAtual.estado = Estado.CONCLUIDO;
                    procAtual.conclusao = relogio;
                    procTerminou = true;
                    evento.append(procAtual.pid).append(" concluiu; ");
                    procAtual = null;
                }
            }

            // (b) Chegadas no novo instante
            admitirChegadas(relogio, processos, polExterna, polInterna, filaExterna, filaExternaAlta, filaExternaNormal);

            // Verifica se o processo atual ficou sem threads prontas (aguardando threads futuras)
            if (procAtual != null && threadTerminou && !procTerminou && !procAtual.temThreadPronta()) {
                procAtual.estado = Estado.INDISPONIVEL;
                procAtual = null;
                procPerdeuCondicao = true;
            }

            // (c) Expirações de quantum
            if (procAtual != null && !procTerminou && !procPerdeuCondicao) {
                boolean qProcExpirou = (quantumProcRestante == 0);
                boolean qThreadExpirou = (threadAtual != null && quantumThreadRestante == 0);

                if (qProcExpirou) {
                    evento.append("Fim Q-Proc(").append(procAtual.pid).append("); ");
                    if (threadAtual != null) {
                        if (qThreadExpirou) {
                            evento.append("Fim Q-Thread(").append(threadAtual.tid).append("); ");
                            threadAtual.estado = Estado.PRONTO;
                            threadAtual.saldoQuantum = 0;
                            enfileirarThread(procAtual, threadAtual, polInterna);
                        } else {
                            // Suspende thread preservando saldo interno
                            threadAtual.estado = Estado.PRONTO;
                            threadAtual.saldoQuantum = quantumThreadRestante;
                            procAtual.threadSuspensa = threadAtual;
                        }
                        threadAtual = null;
                    }
                    procAtual.estado = Estado.PRONTO;
                    enfileirarProcesso(procAtual, polExterna, filaExterna, filaExternaAlta, filaExternaNormal);
                    procAtual = null;
                } else if (qThreadExpirou) {
                    evento.append("Fim Q-Thread(").append(threadAtual.tid).append("); ");
                    threadAtual.estado = Estado.PRONTO;
                    threadAtual.saldoQuantum = 0;
                    enfileirarThread(procAtual, threadAtual, polInterna);
                    threadAtual = null;
                }
            }

            if (evento.length() > 0 && !linhaDoTempo.isEmpty()) {
                Intervalo ultimo = linhaDoTempo.get(linhaDoTempo.size() - 1);
                ultimo.eventoFim = evento.toString().trim();
            }
        }

        return calcularMetricas(nomeCarga, processos, polExterna, polInterna, qProc, qThread, linhaDoTempo, relogio);
    }

    private static boolean usarQuantum(Politica pol, int prioridade) {
        return pol == Politica.RR || (pol == Politica.MULTIPLAS_FILAS && prioridade == 1);
    }

    private static void admitirChegadas(
            int tempo, List<PCB> processos, Politica polExterna, Politica polInterna,
            Deque<PCB> filaExterna, Deque<PCB> filaExternaAlta, Deque<PCB> filaExternaNormal) {

        for (PCB p : processos) {
            boolean novaThreadChegou = false;
            for (TCB t : p.threads) {
                if (t.chegada == tempo && t.estado == Estado.INDISPONIVEL) {
                    t.estado = Estado.PRONTO;
                    enfileirarThread(p, t, polInterna);
                    novaThreadChegou = true;
                }
            }
            if (novaThreadChegou && p.estado == Estado.INDISPONIVEL && p.chegada <= tempo) {
                p.estado = Estado.PRONTO;
                enfileirarProcesso(p, polExterna, filaExterna, filaExternaAlta, filaExternaNormal);
            }
        }
    }

    private static void enfileirarProcesso(
            PCB p, Politica pol, Deque<PCB> fila, Deque<PCB> alta, Deque<PCB> normal) {
        if (pol == Politica.MULTIPLAS_FILAS) {
            if (p.prioridade == 1) alta.addLast(p);
            else normal.addLast(p);
        } else {
            fila.addLast(p);
        }
    }

    private static void enfileirarThread(PCB p, TCB t, Politica pol) {
        if (pol == Politica.MULTIPLAS_FILAS) {
            if (t.prioridade == 1) p.filaAlta.addLast(t);
            else p.filaNormal.addLast(t);
        } else {
            p.filaProntas.addLast(t);
        }
    }

    private static PCB selecionarProcesso(
            Politica pol, Deque<PCB> fila, Deque<PCB> alta, Deque<PCB> normal) {
        if (pol == Politica.MULTIPLAS_FILAS) {
            if (!alta.isEmpty()) return alta.pollFirst();
            return normal.pollFirst();
        }
        if (fila.isEmpty()) return null;
        if (pol == Politica.FCFS || pol == Politica.RR) {
            return fila.pollFirst();
        }
        PCB melhor = null;
        for (PCB p : fila) {
            if (melhor == null) {
                melhor = p;
            } else if (pol == Politica.SJF && p.getCpuRestanteTotal() < melhor.getCpuRestanteTotal()) {
                melhor = p;
            } else if (pol == Politica.PRIORIDADE && p.prioridade < melhor.prioridade) {
                melhor = p;
            }
        }
        fila.remove(melhor);
        return melhor;
    }

    private static TCB selecionarThread(PCB p, Politica pol) {
        if (pol == Politica.MULTIPLAS_FILAS) {
            if (!p.filaAlta.isEmpty()) return p.filaAlta.pollFirst();
            return p.filaNormal.pollFirst();
        }
        if (p.filaProntas.isEmpty()) return null;
        if (pol == Politica.FCFS || pol == Politica.RR) {
            return p.filaProntas.pollFirst();
        }
        TCB melhor = null;
        for (TCB t : p.filaProntas) {
            if (melhor == null) {
                melhor = t;
            } else if (pol == Politica.SJF && t.cpuRestante < melhor.cpuRestante) {
                melhor = t;
            } else if (pol == Politica.PRIORIDADE && t.prioridade < melhor.prioridade) {
                melhor = t;
            }
        }
        p.filaProntas.remove(melhor);
        return melhor;
    }

    private static void registrarIntervalo(List<Intervalo> lista, int inicio, int fim, String pid, String tid) {
        if (!lista.isEmpty()) {
            Intervalo ultimo = lista.get(lista.size() - 1);
            if (ultimo.mesmoPar(pid, tid) && ultimo.eventoFim.isEmpty()) {
                ultimo.fim = fim;
                return;
            }
        }
        lista.add(new Intervalo(inicio, fim, pid, tid));
    }

    private static ResultadoSimulacao calcularMetricas(
            String nomeCarga, List<PCB> processos, Politica polExterna, Politica polInterna,
            int qProc, int qThread, List<Intervalo> linhaDoTempo, int duracao) {

        ResultadoSimulacao r = new ResultadoSimulacao();
        r.nomeCarga = nomeCarga;
        r.polExterna = polExterna;
        r.polInterna = polInterna;
        r.qProc = qProc;
        r.qThread = qThread;
        r.processos = processos;
        r.linhaDoTempo = linhaDoTempo;
        r.duracao = duracao;

        int ocupado = 0, ocioso = 0;
        int trocasProc = 0, trocasThread = 0;
        String pidAnterior = null, tidAnterior = null;

        for (Intervalo iv : linhaDoTempo) {
            int d = iv.fim - iv.inicio;
            if (iv.pid == null) {
                ocioso += d;
                pidAnterior = null;
                tidAnterior = null;
            } else {
                ocupado += d;
                if (pidAnterior != null) {
                    if (!iv.pid.equals(pidAnterior)) {
                        trocasProc++;
                        trocasThread++;
                    } else if (!iv.tid.equals(tidAnterior)) {
                        trocasThread++;
                    }
                }
                pidAnterior = iv.pid;
                tidAnterior = iv.tid;
            }
        }

        r.tempoOcupado = ocupado;
        r.tempoOcioso = ocioso;
        r.utilizacaoCpu = duracao > 0 ? (100.0 * ocupado / duracao) : 0.0;
        r.trocasProcesso = trocasProc;
        r.trocasThread = trocasThread;

        double sRespP = 0, sEspP = 0, sRetP = 0;
        double sRespT = 0, sEspT = 0, sRetT = 0;
        int nThreads = 0;

        for (PCB p : processos) {
            sRespP += p.getTempoResposta();
            sEspP += p.tempoEspera;
            sRetP += p.getTempoRetorno();
            for (TCB t : p.threads) {
                sRespT += t.getTempoResposta();
                sEspT += t.tempoEspera;
                sRetT += t.getTempoRetorno();
                nThreads++;
            }
        }

        r.vazaoProcessos = duracao > 0 ? ((double) processos.size() / duracao) : 0;
        r.vazaoThreads = duracao > 0 ? ((double) nThreads / duracao) : 0;
        r.mediaRespProc = sRespP / processos.size();
        r.mediaEspProc = sEspP / processos.size();
        r.mediaRetProc = sRetP / processos.size();
        r.mediaRespThread = sRespT / nThreads;
        r.mediaEspThread = sEspT / nThreads;
        r.mediaRetThread = sRetT / nThreads;

        return r;
    }
}