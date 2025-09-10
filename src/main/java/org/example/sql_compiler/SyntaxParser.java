package org.example.sql_compiler;

import java.util.ArrayList;
import java.util.List;
import org.example.utils.Condition;
import org.example.utils.StatementType;

public class SyntaxParser {
    // Token list and current position (used during parsing)
    private List<String> tokens;
    private int pos;

    // Parse the input SQL string and return a SQLStatement (abstract syntax tree).
    public SQLStatement parse(String sql) {
        // Use LexicalAnalyzer to tokenize the input
        LexicalAnalyzer lexer = new LexicalAnalyzer();
        this.tokens = lexer.tokenize(sql);
        this.pos = 0;
        // Remove trailing semicolon token if present
        if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).equals(";")) {
            tokens.remove(tokens.size() - 1);
        }
        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("Empty SQL statement.");
        }
        // Determine statement type by first token
        String first = tokens.get(0);
        SQLStatement stmt;
        if (first.equalsIgnoreCase("SELECT")) {
            stmt = parseSelect();
        } else if (first.equalsIgnoreCase("CREATE")) {
            stmt = parseCreateTable();
        } else if (first.equalsIgnoreCase("INSERT")) {
            stmt = parseInsert();
        } else if (first.equalsIgnoreCase("DELETE")) {
            stmt = parseDelete();
        } else {
            throw new IllegalArgumentException("Unsupported SQL statement: " + first);
        }
        // Ensure all tokens are consumed (extra tokens indicate syntax error)
        if (pos < tokens.size()) {
            throw new IllegalArgumentException("Syntax error: Unexpected token '" + tokens.get(pos) + "'");
        }
        return stmt;
    }

    // Parse a SELECT statement (assumes current token is "SELECT")
    private SQLStatement parseSelect() {
        expect("SELECT");
        List<String> columns = new ArrayList<>();
        if (checkToken("*")) {
            // '*' means select all columns
            nextToken(); // consume '*'
            // Use empty list to denote "all columns"
        } else {
            // Parse one or more column names
            columns.add(parseIdentifier("column name"));
            while (checkToken(",")) {
                nextToken(); // consume comma
                columns.add(parseIdentifier("column name"));
            }
        }
        expect("FROM");
        String tableName = parseIdentifier("table name");
        // Optional WHERE clause
        Condition condition = null;
        if (checkToken("WHERE")) {
            nextToken(); // consume WHERE
            condition = parseCondition();
        }
        // Build SQLStatement
        SQLStatement stmt = new SQLStatement();
        stmt.type = StatementType.SELECT;
        stmt.tableName = tableName;
        // If columns list is empty (because of '*'), leave it empty to indicate all columns
        stmt.columns = columns.isEmpty() ? new ArrayList<>() : columns;
        stmt.condition = condition;
        return stmt;
    }

    // Parse a CREATE TABLE statement
    private SQLStatement parseCreateTable() {
        expect("CREATE");
        expect("TABLE");
        String tableName = parseIdentifier("table name");
        expect("(");
        List<String> columns = new ArrayList<>();
        List<String> colTypes = new ArrayList<>();
        // Parse first column definition
        String colName = parseIdentifier("column name");
        columns.add(colName);
        // Parse data type
        String typeName = parseIdentifier("data type");
        // If type is followed by "(N)" (e.g., VARCHAR(20)), consume the length specifier
        if (checkToken("(")) {
            nextToken(); // consume '('
            String length = parseNumber("type length");
            expect(")");
            typeName = typeName + "(" + length + ")";
        }
        colTypes.add(typeName);
        // Parse additional columns separated by commas
        while (checkToken(",")) {
            nextToken(); // consume comma
            colName = parseIdentifier("column name");
            columns.add(colName);
            typeName = parseIdentifier("data type");
            if (checkToken("(")) {
                nextToken();
                String length = parseNumber("type length");
                expect(")");
                typeName = typeName + "(" + length + ")";
            }
            colTypes.add(typeName);
        }
        expect(")");
        // Build SQLStatement
        SQLStatement stmt = new SQLStatement();
        stmt.type = StatementType.CREATE_TABLE;
        stmt.tableName = tableName;
        stmt.columns = columns;
        stmt.columnTypes = colTypes;
        return stmt;
    }

    // Parse an INSERT statement
    private SQLStatement parseInsert() {
        expect("INSERT");
        expect("INTO");
        String tableName = parseIdentifier("table name");
        List<String> columns = new ArrayList<>();
        // Optional column list after table name
        if (checkToken("(")) {
            nextToken(); // consume '('
            columns.add(parseIdentifier("column name"));
            while (checkToken(",")) {
                nextToken();
                columns.add(parseIdentifier("column name"));
            }
            expect(")");
        }
        expect("VALUES");
        expect("(");
        List<String> values = new ArrayList<>();
        // Parse first value
        values.add(parseValue());
        while (checkToken(",")) {
            nextToken();
            values.add(parseValue());
        }
        expect(")");
        // Build SQLStatement
        SQLStatement stmt = new SQLStatement();
        stmt.type = StatementType.INSERT;
        stmt.tableName = tableName;
        // If no column list specified, use empty list to denote all columns in order
        stmt.columns = columns.isEmpty() ? new ArrayList<>() : columns;
        stmt.values = values;
        return stmt;
    }

    // Parse a DELETE statement
    private SQLStatement parseDelete() {
        expect("DELETE");
        expect("FROM");
        String tableName = parseIdentifier("table name");
        Condition condition = null;
        if (checkToken("WHERE")) {
            nextToken();
            condition = parseCondition();
        }
        SQLStatement stmt = new SQLStatement();
        stmt.type = StatementType.DELETE;
        stmt.tableName = tableName;
        stmt.condition = condition;
        return stmt;
    }

    // Parse a condition (after WHERE): format "<column> <operator> <value>"
    private Condition parseCondition() {
        String colName = parseIdentifier("column name");
        // Operator may be one or two tokens (like "=", "<=", "<>", "!=")
        String op = nextToken();
        if ((op.equals("<") || op.equals(">")) && checkToken("=")) {
            // Combine with '=' to form <= or >=
            op = op + nextToken();
        } else if (op.equals("<") && checkToken(">")) {
            // Combine '<' and '>' to form '<>' (not equal)
            op = "<>";
            nextToken();
        } else if (op.equals("!") && checkToken("=")) {
            // Combine '!' and '=' to form '!=' (not equal)
            op = "!=";
            nextToken();
        }
        // Next token is the comparison value
        String val = parseValue();
        return new Condition(colName, op, val);
    }

    // Parse a literal value (number or quoted string)
    private String parseValue() {
        if (pos >= tokens.size()) {
            throw new IllegalArgumentException("Expected a literal value but found end of input");
        }
        String tok = nextToken();
        // We return the token string; further interpretation (numeric vs string) is done in semantic analysis
        return tok;
    }

    // Parse an identifier (table/column name or data type token)
    private String parseIdentifier(String what) {
        if (pos >= tokens.size()) {
            throw new IllegalArgumentException("Expected " + what + " but reached end of input");
        }
        String tok = nextToken();
        // Identifiers must start with letter or underscore
        if (!(Character.isLetter(tok.charAt(0)) || tok.charAt(0) == '_')) {
            throw new IllegalArgumentException("Expected " + what + ", but found '" + tok + "'");
        }
        return tok;
    }

    // Parse a numeric literal (digits only), used for type length specifications
    private String parseNumber(String what) {
        if (pos >= tokens.size()) {
            throw new IllegalArgumentException("Expected " + what + " but reached end of input");
        }
        String tok = nextToken();
        for (int i = 0; i < tok.length(); i++) {
            if (!Character.isDigit(tok.charAt(i))) {
                throw new IllegalArgumentException("Expected " + what + ", but found '" + tok + "'");
            }
        }
        return tok;
    }

    // Check if current token matches expected string (without consuming it)
    private boolean checkToken(String expected) {
        return pos < tokens.size() && tokens.get(pos).equalsIgnoreCase(expected);
    }

    // Consume and return the current token
    private String nextToken() {
        if (pos >= tokens.size()) {
            throw new IllegalArgumentException("Unexpected end of input");
        }
        return tokens.get(pos++);
    }

    // Expect the current token to match a specific string, otherwise throw a syntax error
    private void expect(String expected) {
        if (!checkToken(expected)) {
            throw new IllegalArgumentException("Expected '" + expected + "' but found "
                    + (pos < tokens.size() ? "'" + tokens.get(pos) + "'" : "end of input"));
        }
        pos++;
    }
}
