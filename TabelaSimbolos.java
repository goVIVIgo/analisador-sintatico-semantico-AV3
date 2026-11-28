import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TabelaSimbolos {

    public static class Simbolo {
        public String nome;
        public String tipo;
        public int escopo;
        public int linha;
        public int coluna;

        public Simbolo(String nome, String tipo, int escopo, int linha, int coluna) {
            this.nome = nome;
            this.tipo = tipo;
            this.escopo = escopo;
            this.linha = linha;
            this.coluna = coluna;
        }
    }

    private static class Escopo {
        Map<String, Simbolo> simbolos = new HashMap<>();
    }

    private final Deque<Escopo> pilhaEscopos = new ArrayDeque<>();
    private final List<Simbolo> historico = new ArrayList<>();

    public TabelaSimbolos() {
        pilhaEscopos.push(new Escopo()); // Escopo 0 = Global
    }

    public void entrarEscopo() {
        pilhaEscopos.push(new Escopo());
    }

    public void sairEscopo() {
        if (pilhaEscopos.size() > 1) {
            pilhaEscopos.pop();
        }
    }

    public int getNivelEscopo() {
        return pilhaEscopos.size() - 1;
    }

    public boolean declarar(String nome, String tipo, int linha, int coluna) {
        Map<String, Simbolo> escopoAtual = pilhaEscopos.peek().simbolos;
        if (escopoAtual.containsKey(nome)) {
            return false;
        }
        Simbolo simbolo = new Simbolo(nome, tipo, getNivelEscopo(), linha, coluna);
        escopoAtual.put(nome, simbolo);
        historico.add(simbolo);
        return true;
    }

    public Simbolo buscar(String nome) {
        for (Escopo escopo : pilhaEscopos) {
            if (escopo.simbolos.containsKey(nome)) {
                return escopo.simbolos.get(nome);
            }
        }
        return null;
    }

    public void imprimir() {
        System.out.println("+-----------------+---------+--------+-------+--------+");
        System.out.printf("| %-15s | %-7s | %-6s | %-5s | %-6s |%n",
                "Identificador", "Tipo", "Escopo", "Linha", "Coluna");
        System.out.println("+-----------------+---------+--------+-------+--------+");
        if (historico.isEmpty()) {
            System.out.printf("| %-51s |%n", "(Nenhum simbolo declarado)");
        } else {
            for (Simbolo s : historico) {
                System.out.printf("| %-15s | %-7s | %-6d | %-5d | %-6d |%n",
                        s.nome, s.tipo, s.escopo, s.linha, s.coluna);
            }
        }
        System.out.println("+-----------------+---------+--------+-------+--------+");
    }
}