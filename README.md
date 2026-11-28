# RPGLang — Analisador Léxico, Sintático e Semântico (JFlex + JCup)

Implementação de um analisador léxico, sintático e semântico integrado em Java utilizando os geradores **JFlex** e **Java CUP (JCup)** para a mini-linguagem **RPGLang**, inspirada em mecânicas de combate de jogos RPG clássicos.

O compilador processa códigos-fonte escritos em RPGLang, constrói a **Árvore Sintática Abstrata (AST)** com propagação de tipos, gerencia a **Tabela de Símbolos** com controle de escopos aninhados e reporta erros léxicos, sintáticos e semânticos com linha e coluna exatas.

---

## 1. Visão Geral da Linguagem (RPGLang)

| Palavra-chave / Símbolo | Equivalente Tradicional | Descrição |
| :--- | :--- | :--- |
| `hp` | `int` | Tipo inteiro (pontos de vida, dano, contadores) |
| `mp` | `float` | Tipo ponto flutuante (mana, multiplicadores) |
| `buff` | `bool` | Tipo booleano (`true` / `false`) |
| `cast` / `counter` | `if` / `else` | Estrutura condicional |
| `turn` | `while` | Estrutura de repetição |
| `battle` ... `end` | `{` ... `}` | Delimitadores de bloco e escopo |
| `+`, `-`, `*`, `/` | Aritméticos | Operações numéricas |
| `<`, `>`, `<=`, `>=`, `==`, `!=` | Relacionais / Igualdade | Comparações que resultam em `buff` |
| `&&`, `\|\|` | Lógicos | Operações booleanas sobre `buff` |
| `// ...` | Comentário | Comentário de linha única |

---

## 2. Especificação Formal da Gramática Livre de Contexto (GLC)

A Gramática Livre de Contexto da RPGLang é definida formalmente pela 4-upla $G = (V, T, P, S)$:

* **Conjunto de Variáveis ($V$):**
  $$V = \{\text{programa}, \text{lista\_comandos}, \text{comando}, \text{declaracao}, \text{tipo}, \text{atribuicao}, \text{condicional}, \text{repeticao}, \text{bloco}, \text{expr}\}$$

* **Conjunto de Terminais ($T$):**
  $$T = \{\text{hp}, \text{mp}, \text{buff}, \text{cast}, \text{counter}, \text{turn}, \text{battle}, \text{end}, \text{ID}, \text{INT\_LIT}, \text{FLOAT\_LIT}, \text{BOOL\_LIT}, +, -, *, /, =, ==, !=, <, >, <=, >=, \&\&, \vert{}\vert{}, (, ), ;\}$$

* **Símbolo Inicial ($S$):**
  $$S = \text{programa}$$

* **Conjunto de Produções ($P$):**

```bnf
programa       → lista_comandos
lista_comandos → lista_comandos comando | ε
comando        → declaracao | atribuicao | condicional | repeticao | bloco
declaracao     → tipo ID ; | tipo ID = expr ;
tipo           → hp | mp | buff
atribuicao     → ID = expr ;
condicional    → cast ( expr ) bloco | cast ( expr ) bloco counter bloco
repeticao      → turn ( expr ) bloco
bloco          → battle lista_comandos end
expr           → expr + expr  | expr - expr  | expr * expr  | expr / expr
               | expr < expr  | expr > expr  | expr <= expr | expr >= expr
               | expr == expr | expr != expr | expr && expr | expr || expr
               | ( expr ) | ID | INT_LIT | FLOAT_LIT | BOOL_LIT
```

**Precedência e Associatividade de Operadores (da menor para a maior, associativos à esquerda):**
1. `||`
2. `&&`
3. `==`, `!=`
4. `<`, `>`, `<=`, `>=`
5. `+`, `-`
6. `*`, `/`

> **Nota sobre ambiguidade:** Como toda estrutura condicional (`cast` / `counter`) exige obrigatoriamente um `bloco` delimitado por `battle ... end`, a gramática elimina o problema clássico do *dangling else*, sendo compilada pelo JCup com **0 conflitos shift/reduce e reduce/reduce**.

---

## 3. Tabela de Símbolos e Regras Semânticas

### 3.1 Estrutura da Tabela de Símbolos
Implementada em [`TabelaSimbolos.java`](./TabelaSimbolos.java) como uma **pilha de tabelas hash** (`Deque<Escopo>`, onde cada escopo contém um `HashMap<String, Simbolo>`):
* **Escopo `0`:** escopo global, inicializado no início da análise.
* **Escopos aninhados (`1`, `2`, ...):** ao reconhecer o token `battle`, um novo escopo é empilhado (`entrarEscopo()`); ao reconhecer `end`, o escopo é desempilhado (`sairEscopo()`).
* **Busca léxica:** percorre a pilha do topo (escopo mais interno) até a base (escopo global).
* **Histórico:** mantém uma lista auxiliar com todas as declarações realizadas para exibição completa ao final da análise, registrando **Identificador**, **Tipo**, **Nível de Escopo**, **Linha** e **Coluna**.

### 3.2 Regras Semânticas Verificadas
1. **Declaração prévia obrigatória:** impede o uso ou atribuição de variáveis não declaradas no escopo atual ou em escopos ancestrais.
2. **Controle de redeclaração e escopo:** bloqueia declarações duplicadas com o mesmo identificador no mesmo nível de escopo e invalida o acesso a variáveis locais após o encerramento de seu bloco `battle ... end`.
3. **Verificação de tipos em declarações e atribuições:** exige compatibilidade entre o tipo declarado da variável e o tipo inferido da expressão. Permite promoção implícita de `hp` para `mp` (inteiro para ponto flutuante), mas rejeita `mp` em `hp` ou atribuições envolvendo `buff` com tipos numéricos.
4. **Verificação de tipos em expressões:**
   * **Aritméticas (`+`, `-`, `*`, `/`):** exigem operandos `hp` ou `mp`. Retornam `mp` se ao menos um operando for `mp`; caso contrário, retornam `hp`.
   * **Relacionais (`<`, `>`, `<=`, `>=`):** exigem operandos `hp` ou `mp` e retornam `buff`.
   * **Igualdade (`==`, `!=`):** exigem tipos iguais ou ambos numéricos (`hp`/`mp`) e retornam `buff`.
   * **Lógicas (`&&`, `||`):** exigem ambos os operandos do tipo `buff` e retornam `buff`.
5. **Tipagem das condições de controle:** as expressões condicionais de `cast (...)` e `turn (...)` devem obrigatoriamente avaliar para o tipo `buff`.

---

## 4. Arquitetura e Arquivos do Projeto

```text
.
├── lib/
│   ├── jflex-full-1.9.1.jar       # Gerador de analisador léxico (JFlex)
│   ├── java-cup-11b.jar           # Gerador de analisador sintático (Java CUP)
│   └── java-cup-11b-runtime.jar   # Runtime necessário para execução do parser
├── testes/
│   ├── valido.rpg                 # Caso de teste válido (escopo, tipos, fluxo)
│   ├── erro_lexico.rpg            # Caso de teste com símbolos inválidos
│   ├── erro_sintatico.rpg         # Caso de teste com erros de sintaxe
│   └── erro_semantico.rpg         # Caso de teste com violações semânticas
├── lexer.flex                     # Especificação léxica (JFlex)
├── parser.cup                     # Especificação sintática e ações semânticas (JCup)
├── Lexer.java                     # Analisador léxico gerado pelo JFlex
├── Parser.java                    # Analisador sintático/semântico gerado pelo JCup
├── sym.java                       # Constantes de tokens geradas pelo JCup
├── NoAST.java                     # Estrutura da Árvore Sintática Abstrata (AST)
├── TabelaSimbolos.java            # Tabela de símbolos com pilha de escopos
└── Main.java                      # Ponto de entrada integrando todo o pipeline
```

* Especificação do gerador léxico: [`lexer.flex`](./lexer.flex)
* Especificação do gerador sintático/semântico: [`parser.cup`](./parser.cup)

---

## 5. Como Compilar e Executar

**Pré-requisitos:** JDK 11 ou superior instalado e configurado no `PATH`.

No terminal (PowerShell no Windows):

```powershell
# 1. Gerar o analisador léxico (Lexer.java) a partir do lexer.flex
java -jar lib/jflex-full-1.9.1.jar lexer.flex

# 2. Gerar o analisador sintático (Parser.java e sym.java) a partir do parser.cup
java -cp "lib/java-cup-11b.jar" java_cup.Main -parser Parser -symbols sym parser.cup

# 3. Compilar todos os arquivos Java
javac -encoding UTF-8 -cp ".;lib/java-cup-11b-runtime.jar" *.java

# 4. Executar nos arquivos de teste
java -cp ".;lib/java-cup-11b-runtime.jar" Main testes/valido.rpg
java -cp ".;lib/java-cup-11b-runtime.jar" Main testes/erro_lexico.rpg
java -cp ".;lib/java-cup-11b-runtime.jar" Main testes/erro_sintatico.rpg
java -cp ".;lib/java-cup-11b-runtime.jar" Main testes/erro_semantico.rpg
```

> **No Linux/macOS:** substitua `;` por `:` no parâmetro `-cp` (ex.: `.:lib/java-cup-11b-runtime.jar`).

---

## 6. Testes e Exemplos de Execução

### 6.1 Código Válido (`testes/valido.rpg`)

**Entrada:**
```text
hp vida = 100;
mp mana = 25.5;
buff escudo = true;

turn (vida > 0 && escudo) battle
    hp dano = 15;
    cast (mana >= 10.0) battle
        mana = mana - 10;
        dano = dano + 5;
    end counter battle
        escudo = false;
    end
    vida = vida - dano;
end
```

**Saída (AST, Tabela de Símbolos e Verificação):**
```text
ANALISANDO ARQUIVO: testes/valido.rpg
ARVORE SINTATICA (AST)
\-- Programa (RPGLang)
    \-- ListaComandos
        |-- DeclaracaoComInit (hp vida)
        |   \-- Int(100) [tipo: hp]
        |-- DeclaracaoComInit (mp mana)
        |   \-- Float(25.5) [tipo: mp]
        |-- DeclaracaoComInit (buff escudo)
        |   \-- Bool(true) [tipo: buff]
        \-- Turn (while)
            |-- AND (&&) [tipo: buff]
            |   |-- Maior (>) [tipo: buff]
            |   |   |-- ID(vida) [tipo: hp]
            |   |   \-- Int(0) [tipo: hp]
            |   \-- ID(escudo) [tipo: buff]
            \-- Bloco (battle...end)
                \-- ListaComandos
                    |-- DeclaracaoComInit (hp dano)
                    |   \-- Int(15) [tipo: hp]
                    |-- Cast-Counter (if-else)
                    |   |-- MaiorIgual (>=) [tipo: buff]
                    |   |   |-- ID(mana) [tipo: mp]
                    |   |   \-- Float(10.0) [tipo: mp]
                    |   |-- Bloco (battle...end)
                    |   |   \-- ListaComandos
                    |   |       |-- Atribuicao (mana =)
                    |   |       |   \-- Subtracao (-) [tipo: mp]
                    |   |       |       |-- ID(mana) [tipo: mp]
                    |   |       |       \-- Int(10) [tipo: hp]
                    |   |       \-- Atribuicao (dano =)
                    |   |           \-- Soma (+) [tipo: hp]
                    |   |               |-- ID(dano) [tipo: hp]
                    |   |               \-- Int(5) [tipo: hp]
                    |   \-- Bloco (battle...end)
                    |       \-- ListaComandos
                    |           \-- Atribuicao (escudo =)
                    |               \-- Bool(false) [tipo: buff]
                    \-- Atribuicao (vida =)
                        \-- Subtracao (-) [tipo: hp]
                            |-- ID(vida) [tipo: hp]
                            \-- ID(dano) [tipo: hp]
SIMBOLOS
+-----------------+---------+--------+-------+--------+
| Identificador   | Tipo    | Escopo | Linha | Coluna |
+-----------------+---------+--------+-------+--------+
| vida            | hp      | 0      | 1     | 4      |
| mana            | mp      | 0      | 2     | 4      |
| escudo          | buff    | 0      | 3     | 6      |
| dano            | hp      | 1      | 6     | 8      |
+-----------------+---------+--------+-------+--------+
ERROS
Nenhum erro encontrado! Codigo RPGLang valido.
```

---

### 6.2 Erro Léxico (`testes/erro_lexico.rpg`)

**Entrada:**
```text
hp vida = 100@;
mp mana = 20.5#;
```

**Saída:**
```text
ANALISANDO ARQUIVO: testes/erro_lexico.rpg
...
ERROS
Erro Lexico [linha 1, coluna 14]: simbolo invalido '@'
Erro Lexico [linha 2, coluna 15]: simbolo invalido '#'
```

---

### 6.3 Erro Sintático (`testes/erro_sintatico.rpg`)

**Entrada:**
```text
hp vida = 100
cast (vida > 50) battle
    vida = vida - ;
end
```

**Saída:**
```text
ANALISANDO ARQUIVO: testes/erro_sintatico.rpg
ARVORE SINTATICA (AST)
(Nao foi possivel gerar a arvore completa devido a erro sintatico)
SIMBOLOS
+-----------------+---------+--------+-------+--------+
| Identificador   | Tipo    | Escopo | Linha | Coluna |
+-----------------+---------+--------+-------+--------+
| (Nenhum simbolo declarado)                          |
+-----------------+---------+--------+-------+--------+
ERROS
Erro Sintatico [linha 2, coluna 1]: token inesperado ('cast')
Erro Sintatico Fatal [linha 4, coluna 4]: nao foi possivel recuperar a analise a partir deste ponto.
```

---

### 6.4 Erros Semânticos (`testes/erro_semantico.rpg`)

**Entrada:**
```text
hp vida = 100;
hp vida = 50;             // Erro: redeclaracao no mesmo escopo
buff escudo = 10 + 5;     // Erro: tipo incompativel (esperado buff, obtido hp)
dano = vida - 10;         // Erro: variavel 'dano' nao declarada
hp bug = vida + escudo;   // Erro: soma entre hp e buff

cast (vida + 5) battle    // Erro: condicao do cast nao e buff
    hp bonus = 20;
end

bonus = 30;               // Erro: 'bonus' fora de escopo
```

**Saída:**
```text
ANALISANDO ARQUIVO: testes/erro_semantico.rpg
SIMBOLOS
+-----------------+---------+--------+-------+--------+
| Identificador   | Tipo    | Escopo | Linha | Coluna |
+-----------------+---------+--------+-------+--------+
| vida            | hp      | 0      | 1     | 4      |
| escudo          | buff    | 0      | 3     | 6      |
| bug             | hp      | 0      | 5     | 4      |
| bonus           | hp      | 1      | 8     | 8      |
+-----------------+---------+--------+-------+--------+
ERROS
Erro Semantico [linha 2, coluna 4]: Variavel 'vida' ja declarada neste escopo.
Erro Semantico [linha 3, coluna 6]: Tipo incompativel na inicializacao de 'escudo' (esperado: buff, obtido: hp).
Erro Semantico [linha 4, coluna 1]: Variavel 'dano' nao declarada.
Erro Semantico [linha 5, coluna 10]: Operador '+' exige operandos numericos hp/mp (obtido: hp e buff).
Erro Semantico [linha 7, coluna 14]: Condicao do 'cast' deve ser do tipo buff (obtido: hp).
Erro Semantico [linha 11, coluna 1]: Variavel 'bonus' nao declarada.
```
