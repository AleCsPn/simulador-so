import java.util.*;

public class Cargas {

    // Seção 5: Validação Manual (FCFS / FCFS)
    public static List<PCB> validacaoManualSecao5() {
        List<PCB> lista = new ArrayList<>();
        lista.add(new PCB("P1", 0, 1, Arrays.asList(
                new TCB("T1", "P1", 0, 1, 3),
                new TCB("T2", "P1", 0, 1, 2)
        )));
        lista.add(new PCB("P2", 1, 1, Arrays.asList(
                new TCB("T1", "P2", 1, 1, 1)
        )));
        return lista;
    }

    // Seção 3.1: Exemplo de interação entre quanta (RR Q=2 / RR Q=3)
    public static List<PCB> validacaoRRSecao31() {
        List<PCB> lista = new ArrayList<>();
        lista.add(new PCB("P1", 0, 1, Arrays.asList(
                new TCB("T1", "P1", 0, 1, 4),
                new TCB("T2", "P1", 0, 1, 2)
        )));
        lista.add(new PCB("P2", 0, 1, Arrays.asList(
                new TCB("T1", "P2", 0, 1, 2)
        )));
        return lista;
    }

    // Carga 1: Concorrência alta, demandas variadas, prioridades variadas e múltiplas threads
    public static List<PCB> carga1Concorrente() {
        List<PCB> lista = new ArrayList<>();
        lista.add(new PCB("P1", 0, 2, Arrays.asList(
                new TCB("T1", "P1", 0, 2, 6),
                new TCB("T2", "P1", 0, 1, 3),
                new TCB("T3", "P1", 0, 3, 2)
        )));
        lista.add(new PCB("P2", 0, 1, Arrays.asList(
                new TCB("T1", "P2", 0, 1, 4),
                new TCB("T2", "P2", 0, 2, 2)
        )));
        lista.add(new PCB("P3", 1, 3, Arrays.asList(
                new TCB("T1", "P3", 1, 2, 5),
                new TCB("T2", "P3", 1, 1, 1)
        )));
        lista.add(new PCB("P4", 2, 1, Arrays.asList(
                new TCB("T1", "P4", 2, 1, 2)
        )));
        return lista;
    }

    // Carga 2: Chegadas distribuídas, thread chegando após o processo e intervalo de ociosidade
    public static List<PCB> carga2DistribuidaComOciosidade() {
        List<PCB> lista = new ArrayList<>();
        lista.add(new PCB("P1", 0, 2, Arrays.asList(
                new TCB("T1", "P1", 0, 2, 2),
                new TCB("T2", "P1", 6, 1, 3) // Chega após P1 e gera ociosidade entre [2, 6)
        )));
        lista.add(new PCB("P2", 7, 1, Arrays.asList(
                new TCB("T1", "P2", 7, 1, 4),
                new TCB("T2", "P2", 8, 2, 2)
        )));
        lista.add(new PCB("P3", 10, 3, Arrays.asList(
                new TCB("T1", "P3", 10, 1, 3),
                new TCB("T2", "P3", 12, 3, 2)
        )));
        return lista;
    }
}