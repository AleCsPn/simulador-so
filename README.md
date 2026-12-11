# Simulador de Escalonamento em Dois Níveis (Processos e Threads)

Projeto desenvolvido em **Java puro** para a disciplina de **Sistemas Operacionais 1** do Instituto Federal do Sul de Minas (IFSULDEMINAS) — Campus Machado.

O objetivo do simulador é modelar e comparar políticas de escalonamento aplicadas simultaneamente em dois níveis: **nível externo** (seleção de processos) e **nível interno** (seleção de threads dentro do processo ativo), coletando métricas individuais, agregadas e tempo real de execução.

---

## 📋 Políticas de Escalonamento Implementadas

Todas as cinco políticas estão disponíveis para ambos os níveis (totalizando **25 combinações** possíveis):

1. **FCFS (First-Come, First-Served):** Não preemptivo, ordem FIFO.
2. **SJF (Shortest Job First):** Não preemptivo; para processos, considera a soma da demanda restante de todas as suas threads (inclusive futuras).
3. **Prioridade:** Não preemptivo; valores numéricos menores indicam maior prioridade.
4. **Round Robin (RR):** Preemptivo por quantum configurável separadamente para processos e threads, com preservação do saldo de quantum interno em caso de suspensão da thread pelo nível externo.
5. **Múltiplas Filas:** Duas filas fixas — prioridade `1` na fila alta (RR) e demais prioridades na fila normal (FCFS), com preferência para a fila alta na próxima seleção.

---

## 🗂️ Estrutura do Projeto

```text
.
├── Modelos.java    # Enums (Politica, Estado), PCB, TCB, Intervalo e ResultadoSimulacao
├── Simulador.java  # Motor de simulação em dois níveis, cálculo de métricas e medição de tempo real
├── Cargas.java     # Casos de validação manual (Seções 3.1 e 5) e cargas de benchmark (Cargas 1 e 2)
└── Main.java       # Menu interativo, validações, tabela das 25 combinações e teste de quantum
```

---

## ⚙️ Pré-requisitos

* **Java JDK 14 ou superior** (utiliza *switch expressions* padrão do Java moderno).
* Nenhuma biblioteca externa é necessária.

---

## 🚀 Como Compilar e Executar

1. Clone o repositório ou acesse a pasta com os arquivos `.java`:
   ```bash
   git clone <url-do-seu-repositorio>
   cd <pasta-do-projeto>
   ```

2. Compile todos os arquivos:
   ```bash
   javac *.java
   ```

3. Execute o programa principal:
   ```bash
   java Main
   ```

---

## 🖥️ Funcionalidades do Menu

Ao executar `java Main`, o terminal exibirá as seguintes opções:

* **1. Executar Validações Manuais:** Roda os casos de teste de referência (FCFS/FCFS e RR/RR com preservação de saldo de quantum) para conferência direta da linha do tempo e das métricas.
* **2. Gerar Tabela das 25 Combinações:** Executa todas as combinações de políticas externas e internas para a **Carga 1** (concorrente) e **Carga 2** (distribuída com threads futuras e ociosidade).
* **3. Teste de Sensibilidade de Quantum:** Avalia o impacto da variação do quantum de processo (`Q = 1, 2, 4, 6`) no algoritmo `RR / RR` sobre tempo de resposta, espera, retorno e trocas.
* **4. Modo Demonstração Interativo:** Permite escolher a carga, as políticas externa e interna e os valores de quantum livremente, exibindo a linha do tempo detalhada e todas as métricas.

---

## 📊 Métricas Calculadas

* **Individuais (por Processo e por Thread):** Tempo de resposta, tempo de espera e tempo de retorno (*turnaround*).
* **Agregadas:** Médias separadas por nível, duração total da simulação, tempo de CPU ocupada e ociosa, utilização da CPU (%), vazão (*throughput*) de processos e threads, contagem de trocas de processo e de thread.
* **Desempenho Real:** Mediana do tempo de execução do núcleo da simulação (em ms) obtida com `System.nanoTime()` em 5 repetições, isolando operações de entrada e saída.