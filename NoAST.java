import java.util.ArrayList;
import java.util.List;

public class NoAST {
    public String rotulo;
    public String tipo;
    public List<NoAST> filhos = new ArrayList<>();

    public NoAST(String rotulo) {
        this(rotulo, "void");
    }

    public NoAST(String rotulo, String tipo) {
        this.rotulo = rotulo;
        this.tipo = tipo;
    }

    public void adicionarFilho(NoAST filho) {
        if (filho != null) {
            filhos.add(filho);
        }
    }

    public void imprimir() {
        imprimir("", true);
    }

    private void imprimir(String prefixo, boolean ehUltimo) {
        String infoTipo = (!"void".equals(tipo) && !"erro".equals(tipo))
                ? " [tipo: " + tipo + "]"
                : "";
        System.out.println(prefixo + (ehUltimo ? "\\-- " : "|-- ") + rotulo + infoTipo);
        for (int i = 0; i < filhos.size(); i++) {
            filhos.get(i).imprimir(prefixo + (ehUltimo ? "    " : "|   "), i == filhos.size() - 1);
        }
    }
}
