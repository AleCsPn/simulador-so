import java.util.*;

enum Politica {
    FCFS, SJF, PRIORIDADE, RR, MULTIPLAS_FILAS
}

enum Estado {
    INDISPONIVEL, PRONTO, EM_EXECUCAO, CONCLUIDO
}

class TCB {
    final String tid;
    final String pid;
    final int chegada;
    final int prioridade;
    final int demandaCpu;

    int cpuRestante;
    Estado estado;
    int primeiraExecucao = -1;
    int conclusao = -1;
    int tempoEspera = 0;
    int saldoQuantum = 0; // Preserva quantum interno se o processo sofrer preempção

    public TCB(String tid, String pid, int chegada, int prioridade, int demandaCpu) {
        this.tid = tid;
        this.pid = pid;
        this.chegada = chegada;
        this.prioridade = prioridade;
        this.demandaCpu = demandaCpu;
        reiniciar();
    }

    public void reiniciar() {
        this.cpuRestante = this.demandaCpu;
        this.estado = Estado.INDISPONIVEL;
        this.primeiraExecucao = -1;
        this.conclusao = -1;
        this.tempoEspera = 0;
        this.saldoQuantum = 0;
    }

    public int getTempoResposta() {
        return primeiraExecucao - chegada;
    }

    public int getTempoRetorno() {
        return conclusao - chegada;
    }
}

class PCB {
    final String pid;
    final int chegada;
    final int prioridade;
    final List<TCB> threads;
    final int demandaTotalCpu;

    Estado estado;
    int primeiraExecucao = -1;
    int conclusao = -1;
    int tempoEspera = 0;

    // Estruturas internas do processo
    final Deque<TCB> filaProntas = new ArrayDeque<>();
    final Deque<TCB> filaAlta = new ArrayDeque<>();   // Usada em MULTIPLAS_FILAS (prio == 1)
    final Deque<TCB> filaNormal = new ArrayDeque<>(); // Usada em MULTIPLAS_FILAS (prio > 1)
    TCB threadSuspensa = null;

    public PCB(String pid, int chegada, int prioridade, List<TCB> threads) {
        if (threads == null || threads.isEmpty()) {
            throw new IllegalArgumentException("Processo " + pid + " deve ter ao menos uma thread.");
        }
        this.pid = pid;
        this.chegada = chegada;
        this.prioridade = prioridade;
        this.threads = threads;
        int soma = 0;
        for (TCB t : threads) {
            if (t.chegada < chegada) {
                throw new IllegalArgumentException("Thread " + t.tid + " chega antes do processo " + pid);
            }
            soma += t.demandaCpu;
        }
        this.demandaTotalCpu = soma;
        reiniciar();
    }

    public void reiniciar() {
        this.estado = Estado.INDISPONIVEL;
        this.primeiraExecucao = -1;
        this.conclusao = -1;
        this.tempoEspera = 0;
        this.filaProntas.clear();
        this.filaAlta.clear();
        this.filaNormal.clear();
        this.threadSuspensa = null;
        for (TCB t : threads) {
            t.reiniciar();
        }
    }

    public int getCpuRestanteTotal() {
        int soma = 0;
        for (TCB t : threads) {
            soma += t.cpuRestante;
        }
        return soma;
    }

    public boolean temThreadPronta() {
        return threadSuspensa != null || !filaProntas.isEmpty() || !filaAlta.isEmpty() || !filaNormal.isEmpty();
    }

    public boolean todasThreadsConcluidas() {
        for (TCB t : threads) {
            if (t.estado != Estado.CONCLUIDO) return false;
        }
        return true;
    }

    public int getTempoResposta() {
        return primeiraExecucao - chegada;
    }

    public int getTempoRetorno() {
        return conclusao - chegada;
    }
}

class Intervalo {
    int inicio;
    int fim;
    String pid; // null se ocioso
    String tid; // null se ocioso
    String eventoFim = "";

    public Intervalo(int inicio, int fim, String pid, String tid) {
        this.inicio = inicio;
        this.fim = fim;
        this.pid = pid;
        this.tid = tid;
    }

    public boolean mesmoPar(String outroPid, String outroTid) {
        return Objects.equals(this.pid, outroPid) && Objects.equals(this.tid, outroTid);
    }

    @Override
    public String toString() {
        String ent = (pid == null) ? "OCIOSO" : (pid + "/" + tid);
        String ev = eventoFim.isEmpty() ? "" : " | " + eventoFim;
        return String.format("[%2d, %2d) %-8s%s", inicio, fim, ent, ev);
    }
}

class ResultadoSimulacao {
    String nomeCarga;
    Politica polExterna;
    Politica polInterna;
    int qProc;
    int qThread;

    List<PCB> processos;
    List<Intervalo> linhaDoTempo;

    int duracao;
    int tempoOcupado;
    int tempoOcioso;
    double utilizacaoCpu;
    double vazaoProcessos;
    double vazaoThreads;
    int trocasProcesso;
    int trocasThread;

    double mediaRespProc, mediaEspProc, mediaRetProc;
    double mediaRespThread, mediaEspThread, mediaRetThread;
    double medianaTempoRealMs;
}