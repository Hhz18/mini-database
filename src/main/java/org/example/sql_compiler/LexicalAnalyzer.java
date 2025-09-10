package org.example.sql_compiler;

import java.util.ArrayList;
import java.util.List;

public class LexicalAnalyzer {
    // Set of SQL keywords for identification (uppercase for consistency)
    private static final String[] KEYWORDS = {
            "SELECT", "FROM", "WHERE", "CREATE", "TABLE", "INSERT", "INTO", "VALUES", "DELETE"
    };

    // Tokenize the input SQL query into a list of token strings.
    public List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        int length = input.length();
        boolean inQuote = false;
        char quoteChar = '\0';
        StringBuilder token = new StringBuilder();

        for (int i = 0; i < length; i++) {
            char c = input.charAt(i);

            if (inQuote) {
                // Inside a quoted string, only close when matching quote found
                if (c == quoteChar) {
                    // End of quoted token
                    inQuote = false;
                    quoteChar = '\0';
                    // Add token (without quotes)
                    tokens.add(token.toString());
                    token.setLength(0);
                } else {
                    // Include any character (including spaces and punctuation) in quoted literal
                    token.append(c);
                }
            } else {
                // Not currently in a quote
                if (Character.isWhitespace(c)) {
                    // Whitespace: if we have an assembled token, finalize it
                    if (token.length() > 0) {
                        addToken(tokens, token.toString());
                        token.setLength(0);
                    }
                    continue;
                }
                if (c == '\"' || c == '\'') {
                    // Start of a quoted string
                    inQuote = true;
                    quoteChar = c;
                    // finalize any token built before quote
                    if (token.length() > 0) {
                        addToken(tokens, token.toString());
                        token.setLength(0);
                    }
                    // Start a new token for the quoted content (without adding the quote itself)
                    token.setLength(0);
                } else if (c == '(' || c == ')' || c == ',' || c == ';' || c == '*' || c == '='
                        || c == '>' || c == '<' || c == '!' ) {
                    // These punctuation characters are standalone tokens (operators, delimiters)
                    if (token.length() > 0) {
                        addToken(tokens, token.toString());
                        token.setLength(0);
                    }
                    tokens.add(String.valueOf(c));
                } else {
                    // Alphanumeric or underscore as part of a token
                    token.append(c);
                }
            }
        }
        // End of input: flush any token being built
        if (token.length() > 0) {
            addToken(tokens, token.toString());
            token.setLength(0);
        }
        // If still inside quote at end, it means missing closing quote
        if (inQuote) {
            throw new IllegalArgumentException("Unterminated quoted string literal");
        }
        return tokens;
    }

    // Helper to add a token after normalizing its case if appropriate
    private void addToken(List<String> tokens, String tok) {
        String normalized = tok;
        // If the token is composed of letters/digits/underscore (identifier/keyword), convert to uppercase for consistency
        if (isAlphanumeric(tok)) {
            normalized = tok.toUpperCase();
        }
        tokens.add(normalized);
    }

    // Check if a string consists only of letters, digits, or underscore (for identifier/keyword detection)
    private boolean isAlphanumeric(String s) {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (Character.isLetterOrDigit(ch) || ch == '_') {
                continue;
            }
            return false;
        }
        return true;
    }
}
