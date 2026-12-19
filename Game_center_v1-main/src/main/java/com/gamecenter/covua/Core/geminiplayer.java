//package com.example.demo1.Core;
package com.gamecenter.covua.Core;

//import com.example.demo1.quanco.Piece;
import com.gamecenter.covua.quanco.Piece;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Gọi Gemini qua API để chọn nước đi. Lỗi gì thì dùng choivoimay đánh thay. */
public class geminiplayer {
    /** Đổi thành tên model Gemini đang dùng được (xem ai.google.dev), ví dụ dòng "flash" cho nhanh */
    private static final String MODEL = "gemini-3.1-flash-lite";
    private static final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";
    private static final Pattern TEXT = Pattern.compile("\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern MOVE = Pattern.compile("[a-h][1-8][a-h][1-8]");

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private volatile String lastNote;

    public String getLastNote() { return lastNote; }

    public Move chooseMove(Board board, Side side, choivoimay fallback) {
        lastNote = null;
        List<Move> legal = Rules.allLegalMoves(board, side);
        if (legal.isEmpty()) return null;

        String key = System.getenv("GEMINI_API_KEY");
        if (key == null || key.isBlank()) {
            lastNote = "chưa có GEMINI_API_KEY, máy tự đi";
            return fallback.chooseMove(board, side);
        }

        try {
            Map<String, Move> byText = new LinkedHashMap<>();
            for (Move m : legal) byText.put(toText(m), m);

            String reply = ask(key, buildPrompt(board, side, byText.keySet()));
            Matcher mt = MOVE.matcher(reply);
            while (mt.find()) {
                Move m = byText.get(mt.group());
                if (m != null) return m;
            }
            lastNote = "Gemini trả nước không hợp lệ, máy tự đi";
        } catch (Exception e) {
            String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            lastNote = "lỗi Gemini (" + msg + "), máy tự đi";
        }
        return fallback.chooseMove(board, side);
    }

    // ---------- Gọi API ----------

    private String ask(String apiKey, String prompt) throws IOException, InterruptedException {
        String body = "{\"contents\":[{\"parts\":[{\"text\":\"" + escape(prompt) + "\"}]}],"
                + "\"generationConfig\":{\"maxOutputTokens\":1024}}";

        HttpRequest request = HttpRequest.newBuilder(URI.create(API_URL))
                .timeout(Duration.ofSeconds(40))
                .header("x-goog-api-key", apiKey)
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode());
        }

        // Ghép mọi đoạn "text" của phản hồi (tránh bắt nhầm các ID ngẫu nhiên trong JSON)
        StringBuilder sb = new StringBuilder();
        Matcher m = TEXT.matcher(response.body());
        while (m.find()) sb.append(m.group(1)).append(' ');
        if (sb.length() == 0) throw new IOException("phản hồi trống");
        return sb.toString();
    }

    private String buildPrompt(Board board, Side side, Set<String> legalMoves) {
        String color = (side == Side.WHITE) ? "White" : "Black";
        return "You are playing chess as " + color + ".\n"
                + "Position (FEN piece placement, rank 8 first; uppercase = White, lowercase = Black): "
                + toFen(board) + "\n"
                + "Legal moves: " + String.join(" ", legalMoves) + "\n"
                + "Choose the best move for " + color + ". "
                + "Reply with ONLY one move copied exactly from the legal moves list, nothing else.";
    }

    // ---------- Chuyển đổi bàn cờ / nước đi ----------

    private String toFen(Board board) {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < 8; r++) {
            int empty = 0;
            for (int c = 0; c < 8; c++) {
                Piece p = board.get(new Pos(r, c));
                if (p == null) {
                    empty++;
                } else {
                    if (empty > 0) { sb.append(empty); empty = 0; }
                    sb.append(letter(p));
                }
            }
            if (empty > 0) sb.append(empty);
            if (r < 7) sb.append('/');
        }
        return sb.toString();
    }

    private char letter(Piece p) {
        char ch = switch (p.getName()) {
            case "xe" -> 'r';
            case "ma" -> 'n';
            case "tuong" -> 'b';
            case "hau" -> 'q';
            case "vua" -> 'k';
            default -> 'p';
        };
        return p.getSide() == Side.WHITE ? Character.toUpperCase(ch) : ch;
    }

    private String toText(Move m) {
        return square(m.from()) + square(m.to());
    }

    private String square(Pos p) {
        return "" + (char) ('a' + p.col()) + (8 - p.row());
    }

    private String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
