
import java.io.FileReader;
import java_cup.runtime.Symbol;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {

            System.out.println("Uso: java -cp \".;lib/java-cup-11b-runtime.jar\" Main <arquivo.rpg>");
            return;
        }

        String arquivo = args[0];
        System.out.println("ANALISANDO ARQUIVO: " + arquivo);

        try {
            Lexer lexer = new Lexer(new FileReader(arquivo));
            Parser parser = new Parser(lexer);
            Symbol resultado = parser.parse();

            System.out.println("ARVORE SINTATICA (AST)");
            if (resultado != null && resultado.value instanceof NoAST) {
                ((NoAST) resultado.value).imprimir();
            } else {
                System.out.println("(Nao foi possivel gerar a arvore completa devido a erro sintatico)");
            }

            System.out.println("SIMBOLOS");
            parser.tabela.imprimir();

            System.out.println("ERROS");
            boolean temErro = false;

            for (String erro : lexer.errosLexicos) {
                System.out.println(erro);
                temErro = true;
            }
            for (String erro : parser.errosSintaticos) {
                System.out.println(erro);
                temErro = true;
            }
            for (String erro : parser.errosSemanticos) {
                System.out.println(erro);
                temErro = true;
            }

            if (!temErro) {
                System.out.println("Nenhum erro encontrado! Codigo RPGLang valido.");
            }
        } catch (Exception e) {
            System.out.println("Erro inesperado durante a analise: " + e.getMessage());
        }
    }
}