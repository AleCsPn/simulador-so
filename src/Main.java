import java.util.*;

public class Main {
    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        while (true) {
            System.out.println("\n=== SIMULADOR DE ESCALONAMENTO EM DOIS NÍVEIS ===");
            System.out.println("1. Executar Validações Manuais (Seção 5 e Seção 3.1)");
            System.out.println("2. Gerar Tabela das 25 Combinações (Carga 1 e Carga 2)");
            System.out.println("3. Teste de Sensibilidade de Quantum (RR/RR)");
            System.out.println("4. Modo Demonstração Interativo (Para Apresentação)");
            System.out.println("0. Sair");
            System.out.print("Escolha: ");

            int op = sc.nextInt();
            if (op == 0) break;
            switch (op) {
                case 1 -> executarValidacoes();
                case 2 -> executarBenchmark25();
                case 3 -> executarTesteQuantum();
                case 4 -> modoInterativo();
                default -> System.out.println("Opção inválida.");
            }
        }
    }

    private static void executarValidacoes() {
        System.out.println("\n--- VALIDAÇÃO 1: Seção 5 (FCFS / FCFS) ---");
        ResultadoSimulacao r1 = Simulador.executarComMedicao(
                "Validação Seção 5", Cargas.validacaoManualSecao5(),
                Politica.FCFS, Politica.FCFS, 2, 2, 5);
        imprimirDetalhado(r1);

        System.out.println("\n--- VALIDAÇÃO 2: Seção 3.1 (RR Q=2 / RR Q=3) ---");
        ResultadoSimulacao r2 = Simulador.executarComMedicao(
                "Validação Seção 3.1", Cargas.validacaoRRSecao31(),
                Politica.RR, Politica.RR, 2, 3, 5);
        imprimirDetalhado(r2);
    }

    private static void executarBenchmark25() {
        int qProc = 3, qThread = 2;
        rodarTabela25("CARGA 1 (Concorrente)", Cargas.carga1Concorrente(), qProc, qThread);
        rodarTabela25("CARGA 2 (Distribuída + Ociosidade)", Cargas.carga2DistribuidaComOciosidade(), qProc, qThread);
    }

    private static void rodarTabela25(String titulo, List<PCB> carga, int qProc, int qThread) {
        System.out.printf("\n=== TABELA COMPARATIVA: %s (QProc=%d, QThread=%d) ===\n", titulo, qProc, qThread);
        System.out.printf("%-15s %-15s | %6s %6s %6s | %6s %6s %6s | %4s %5s %5s %5s %7s\n",
                "Pol. Externa", "Pol. Interna", "RespP", "EspP", "RetP", "RespT", "EspT", "RetT",
                "Dur", "Util%", "TrP", "TrT", "Med(ms)");
        System.out.println("-".repeat(120));

        for (Politica ext : Politica.values()) {
            for (Politica inn : Politica.values()) {
                ResultadoSimulacao r = Simulador.executarComMedicao(titulo, carga, ext, inn, qProc, qThread, 5);
                System.out.printf("%-15s %-15s | %6.2f %6.2f %6.2f | %6.2f %6.2f %6.2f | %4d %5.1f %5d %5d %7.4f\n",
                        ext, inn, r.mediaRespProc, r.mediaEspProc, r.mediaRetProc,
                        r.mediaRespThread, r.mediaEspThread, r.mediaRetThread,
                        r.duracao, r.utilizacaoCpu, r.trocasProcesso, r.trocasThread, r.medianaTempoRealMs);
            }
        }
    }

    private static void executarTesteQuantum() {
        System.out.println("\n=== TESTE DE QUANTUM (RR / RR na Carga 1, variando QProc com QThread=2) ===");
        System.out.printf("%-8s | %6s %6s %6s | %5s %5s\n", "QProc", "RespP", "EspP", "RetP", "TrP", "TrT");
        for (int q : new int[]{1, 2, 4, 6}) {
            ResultadoSimulacao r = Simulador.executarComMedicao(
                    "Carga 1", Cargas.carga1Concorrente(), Politica.RR, Politica.RR, q, 2, 5);
            System.out.printf("Q = %-4d | %6.2f %6.2f %6.2f | %5d %5d\n",
                    q, r.mediaRespProc, r.mediaEspProc, r.mediaRetProc, r.trocasProcesso, r.trocasThread);
        }
    }

    private static void modoInterativo() {
        System.out.println("\nEscolha a carga: 1-Validação Sec5 | 2-Validação RR | 3-Carga 1 | 4-Carga 2");
        int c = sc.nextInt();
        List<PCB> carga = switch (c) {
            case 1 -> Cargas.validacaoManualSecao5();
            case 2 -> Cargas.validacaoRRSecao31();
            case 3 -> Cargas.carga1Concorrente();
            default -> Cargas.carga2DistribuidaComOciosidade();
        };

        Politica ext = escolherPolitica("EXTERNA (Processos)");
        Politica inn = escolherPolitica("INTERNA (Threads)");
        System.out.print("Quantum de Processo: ");
        int qp = sc.nextInt();
        System.out.print("Quantum de Thread: ");
        int qt = sc.nextInt();

        ResultadoSimulacao r = Simulador.executarComMedicao("Demo", carga, ext, inn, qp, qt, 5);
        imprimirDetalhado(r);
    }

    private static Politica escolherPolitica(String nivel) {
        System.out.println("Política " + nivel + ": 0-FCFS, 1-SJF, 2-PRIORIDADE, 3-RR, 4-MULTIPLAS_FILAS");
        return Politica.values()[sc.nextInt()];
    }

    private static void imprimirDetalhado(ResultadoSimulacao r) {
        System.out.printf("\nConfiguração: %s / %s (QProc=%d, QThread=%d)\n",
                r.polExterna, r.polInterna, r.qProc, r.qThread);

        System.out.println("\nLinha do Tempo:");
        for (Intervalo iv : r.linhaDoTempo) System.out.println("  " + iv);

        System.out.println("\nMétricas por Processo:");
        System.out.printf("  %-5s %4s %4s %4s %4s %5s %5s %5s\n", "PID", "Cheg", "Dem", "Prim", "Conc", "Resp", "Esp", "Ret");
        for (PCB p : r.processos) {
            System.out.printf("  %-5s %4d %4d %4d %4d %5d %5d %5d\n",
                    p.pid, p.chegada, p.demandaTotalCpu, p.primeiraExecucao, p.conclusao,
                    p.getTempoResposta(), p.tempoEspera, p.getTempoRetorno());
        }

        System.out.println("\nMétricas por Thread:");
        System.out.printf("  %-8s %4s %4s %4s %4s %5s %5s %5s\n", "Entidade", "Cheg", "Dem", "Prim", "Conc", "Resp", "Esp", "Ret");
        for (PCB p : r.processos) {
            for (TCB t : p.threads) {
                System.out.printf("  %-8s %4d %4d %4d %4d %5d %5d %5d\n",
                        p.pid + "/" + t.tid, t.chegada, t.demandaCpu, t.primeiraExecucao, t.conclusao,
                        t.getTempoResposta(), t.tempoEspera, t.getTempoRetorno());
            }
        }

        System.out.printf("\nAgregados: Duração=%d u.t. | Ocupado=%d | Ocioso=%d | Util=%.1f%% | VazãoP=%.3f | VazãoT=%.3f\n",
                r.duracao, r.tempoOcupado, r.tempoOcioso, r.utilizacaoCpu, r.vazaoProcessos, r.vazaoThreads);
        System.out.printf("Trocas: Processos=%d | Threads=%d | Mediana Tempo Real=%.4f ms\n",
                r.trocasProcesso, r.trocasThread, r.medianaTempoRealMs);
        System.out.printf("Médias Processos -> Resp=%.2f | Esp=%.2f | Ret=%.2f\n",
                r.mediaRespProc, r.mediaEspProc, r.mediaRetProc);
        System.out.printf("Médias Threads   -> Resp=%.2f | Esp=%.2f | Ret=%.2f\n",
                r.mediaRespThread, r.mediaEspThread, r.mediaRetThread);
    }
}