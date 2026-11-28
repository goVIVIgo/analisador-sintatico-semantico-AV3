import java_cup.runtime.*;
import java.util.ArrayList;
import java.util.List;

%%
%class Lexer
%public
%cup
%line
%column

%{
    public List<String> errosLexicos = new ArrayList<>();

    private Symbol symbol(int type) {
        return new Symbol(type, yyline + 1, yycolumn + 1);
    }

    private Symbol symbol(int type, Object value) {
        return new Symbol(type, yyline + 1, yycolumn + 1, value);
    }
%}

%eofval{
    return symbol(sym.EOF, "EOF");
%eofval}

ESPACO     = [ \t\r\n]+
COMENTARIO = "//" [^\r\n]*
DIGITO     = [0-9]
LETRA      = [a-zA-Z_]
ID         = {LETRA}({LETRA}|{DIGITO})*
INT_LIT    = {DIGITO}+
FLOAT_LIT  = {DIGITO}+ "." {DIGITO}+

%%

/* Palavras reservadas da RPGLang */
"hp"       { return symbol(sym.HP, "hp"); }
"mp"       { return symbol(sym.MP, "mp"); }
"buff"     { return symbol(sym.BUFF, "buff"); }
"cast"     { return symbol(sym.CAST, "cast"); }
"counter"  { return symbol(sym.COUNTER, "counter"); }
"turn"     { return symbol(sym.TURN, "turn"); }
"battle"   { return symbol(sym.BATTLE, "battle"); }
"end"      { return symbol(sym.END, "end"); }
"true"     { return symbol(sym.BOOL_LIT, Boolean.TRUE); }
"false"    { return symbol(sym.BOOL_LIT, Boolean.FALSE); }

/* Operadores compostos */
"=="       { return symbol(sym.EQ, "=="); }
"!="       { return symbol(sym.NEQ, "!="); }
"<="       { return symbol(sym.LE, "<="); }
">="       { return symbol(sym.GE, ">="); }
"&&"       { return symbol(sym.AND, "&&"); }
"||"       { return symbol(sym.OR, "||"); }

/* Operadores simples e delimitadores */
"="        { return symbol(sym.ASSIGN, "="); }
"<"        { return symbol(sym.LT, "<"); }
">"        { return symbol(sym.GT, ">"); }
"+"        { return symbol(sym.PLUS, "+"); }
"-"        { return symbol(sym.MINUS, "-"); }
"*"        { return symbol(sym.TIMES, "*"); }
"/"        { return symbol(sym.DIV, "/"); }
"("        { return symbol(sym.LPAREN, "("); }
")"        { return symbol(sym.RPAREN, ")"); }
";"        { return symbol(sym.SEMI, ";"); }

/* Literais e identificadores */
{FLOAT_LIT} { return symbol(sym.FLOAT_LIT, Double.valueOf(yytext())); }
{INT_LIT}   { return symbol(sym.INT_LIT, Integer.valueOf(yytext())); }
{ID}        { return symbol(sym.ID, yytext()); }

/* Espacos e comentarios */
{ESPACO}     { /* ignora */ }
{COMENTARIO} { /* ignora */ }

/* Qualquer outro caractere = erro lexico */
. {
    errosLexicos.add("Erro Lexico [linha " + (yyline + 1) + ", coluna " + (yycolumn + 1)
            + "]: simbolo invalido '" + yytext() + "'");
}