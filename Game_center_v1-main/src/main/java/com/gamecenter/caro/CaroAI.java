package com.gamecenter.caro;

import java.util.Arrays;
import java.util.Random;

// AI cho Caro (luật tự do: >= 5 quân liên tiếp là thắng), tách khỏi JavaFX để test được không cần giao diện.
// Dễ: heuristic + ngẫu nhiên.
// Vừa/Khó: ăn ngay -> chặn ngay -> tìm thắng cưỡng bức VCF (toàn nước tứ) / VCT (tứ + ba mở)
//          -> loại các nước để đối phương có VCF/VCT -> alpha-beta lặp sâu dần trong thời gian cho phép.
//          Alpha-beta có bảng băm Zobrist (transposition table) để không tính lại thế cờ đã gặp.
// Mỗi lần đi tạo một CaroAI mới (trạng thái tìm kiếm nằm trong đối tượng, không dùng chung giữa các luồng).
public class CaroAI {
    public enum Level {
        EASY("Dễ"), MEDIUM("Vừa"), HARD("Khó");
        private final String label;
        Level(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    private static final int N = CaroBoard.N;
    private static final int W = N + 8;                     // bàn có viền tường 4 ô mỗi phía, khỏi kiểm tra biên
    private static final int WALL = 3;
    private static final int[] DIRS = {1, W, W + 1, W - 1};
    private static final int[] ALL = new int[N * N];        // vị trí (trong mảng có viền) của 225 ô thật
    private static final int[] NO_MOVES = new int[0];

    // Hình của 1 hướng đi qua ô đang xét (coi ô đó là quân mình), xếp theo độ mạnh
    private static final int NONE = 0, ONE = 1, TWO = 2, OPEN_TWO = 3, THREE = 4, OPEN_THREE = 5, FOUR = 6, OPEN_FOUR = 7, FIVE = 8;
    private static final int[] VAL = {0, 1, 6, 20, 40, 400, 500, 0, 0};
    private static final int V_FIVE = 10_000_000, V_WIN_FOUR = 1_000_000, V_FOUR_THREE = 200_000, V_THREE_THREE = 50_000;
    private static final int WIN = 1_000_000_000, INF = 2_000_000_000;
    private static final int MAX_THREATS = 12;
    private static final byte[] SHAPE = new byte[6561];    // tra bảng theo 3^8 trạng thái của 8 ô lân cận (trống/mình/chặn)
    private static final long[][] ZOBRIST = new long[W * W][3];
    private static final long SIDE_KEY;
    private static final int TT_SIZE = 1 << 18, TT_MASK = TT_SIZE - 1;
    private static final byte EXACT = 0, LOWER = 1, UPPER = 2;

    private record Cfg(int vcfDepth, int vctDepth, int defVcfDepth, int defVctDepth, int safetyK,
                       long checkMs, long threatMs, long searchMs, int branch, int maxDepth) {}
    private static final Cfg HARD = new Cfg(20, 12, 16, 10, 14, 120, 1000, 1200, 10, 12);
    private static final Cfg MEDIUM = new Cfg(14, 8, 12, 6, 10, 50, 400, 400, 8, 6);

    static {
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) ALL[r * N + c] = (r + 4) * W + c + 4;
        int[] line = new int[9];
        for (int idx = 0; idx < SHAPE.length; idx++) {
            int x = idx;
            for (int k = 0; k < 8; k++) { line[k < 4 ? k : k + 1] = x % 3; x /= 3; }
            line[4] = 1;
            SHAPE[idx] = (byte) classify(line);
        }
        Random z = new Random(20260611);
        for (long[] k : ZOBRIST) { k[1] = z.nextLong(); k[2] = z.nextLong(); }
        SIDE_KEY = z.nextLong();
    }

    private final int me, opp;
    private final Random rng;
    private final int[] cell = new int[W * W];
    private final int[] near = new int[W * W];             // số quân trong bán kính 2, > 0 nghĩa là ô đáng xét
    // Hình đã tính sẵn của mỗi ô theo [ô][hướng][bên]; đặt/gỡ 1 quân chỉ tính lại 32 ô cùng hàng trong bán kính 4
    private final byte[] shapes = new byte[W * W * 8];
    private long nodes, deadline, hash;
    private boolean stopped;
    private volatile boolean cancelled;
    private int winMove, branch, reachedDepth;
    // Bảng băm: cấp phát khi vào alpha-beta (mức Dễ không cần)
    private long[] ttKey;
    private int[] ttVal, ttMove, ttDepth;
    private byte[] ttFlag;

    public CaroAI(int me, int opp, Random rng) {
        this.me = me;
        this.opp = opp;
        this.rng = rng;
    }

    /** Dừng tìm kiếm sớm (ván mới, đi lại, đóng cửa sổ); gọi được từ luồng khác. */
    public void cancel() { cancelled = true; }

    /** Độ sâu alpha-beta đã tìm xong ở nước vừa rồi (0 nếu không cần tìm). */
    public int reachedDepth() { return reachedDepth; }

    /** Nước đi {hàng, cột}, hoặc null nếu bàn đã kín. */
    public int[] move(CaroBoard board, Level level) {
        Arrays.fill(cell, WALL);
        Arrays.fill(near, 0);
        hash = 0;
        for (int p : ALL) cell[p] = 0;
        boolean empty = true;
        for (int i = 0; i < N * N; i++) {
            int v = board.get(i / N, i % N);
            if (v != 0) { put(ALL[i], v); empty = false; }
        }
        if (empty) return new int[]{N / 2, N / 2};
        for (int p : ALL) for (int di = 0; di < 4; di++) refreshShape(p, di);
        int[] area = area();
        if (area.length == 0) return null;
        int pos = level == Level.EASY ? easyMove(area) : strongMove(area, level == Level.HARD ? HARD : MEDIUM);
        return new int[]{pos / W - 4, pos % W - 4};
    }

    // Mức Dễ: một nửa số lần đi ngẫu nhiên gần quân, còn lại chọn ngẫu nhiên trong 3 nước tốt nhất
    private int easyMove(int[] area) {
        if (rng.nextDouble() < 0.5) return area[rng.nextInt(area.length)];
        int[] sorted = sortByScore(area, me);
        return sorted[rng.nextInt(Math.min(3, sorted.length))];
    }

    // Mức Vừa/Khó: lần lượt thử các bước theo thứ tự ở chú thích đầu file
    private int strongMove(int[] area, Cfg cfg) {
        for (int p : area) if (makesFive(p, me)) return p;              // đi là thắng ngay
        for (int p : area) if (makesFive(p, opp)) return p;             // đối phương sắp thắng: chặn ngay

        begin(cfg.threatMs() / 3);
        if (vcf(me, cfg.vcfDepth(), 0)) return winMove;
        begin(cfg.threatMs());
        if (vct(me, cfg.vctDepth(), 0)) return winMove;

        // Lọc an toàn: bỏ các nước mà sau đó đối phương có chuỗi thắng cưỡng bức
        int[] cands = sortByScore(area, me);
        int[] safe = new int[cands.length], vcfSafe = new int[cands.length];
        int ns = 0, nv = 0;
        long window = cfg.checkMs() * cfg.safetyK() * 1_000_000L;
        long soft = System.nanoTime() + window, hard = soft + window;
        for (int i = 0; i < cands.length; i++) {
            long now = System.nanoTime();
            if ((ns > 0 && (i >= cfg.safetyK() || now > soft)) || now > hard) break;
            int m = cands[i];
            put(m, me);
            // Nước tứ chỉ câu giờ: cho đối phương chặn rồi xét như thể đối phương lại được đi
            int[] mine = fivePoints(me);
            if (mine.length == 1) put(mine[0], opp);
            begin(cfg.checkMs());
            boolean lost = vcf(opp, cfg.defVcfDepth(), 1);
            if (!lost) {
                vcfSafe[nv++] = m;
                begin(cfg.checkMs());
                lost = vct(opp, cfg.defVctDepth(), 1);
            }
            if (mine.length == 1) take(mine[0]);
            take(m);
            if (!lost) safe[ns++] = m;
        }
        int[] roots = ns > 0 ? Arrays.copyOf(safe, Math.min(ns, cfg.branch()))
                : nv > 0 ? Arrays.copyOf(vcfSafe, Math.min(nv, cfg.branch()))
                : Arrays.copyOf(cands, Math.min(cands.length, cfg.branch()));
        return alphaBeta(roots, cfg);
    }

    // ---------- Tìm thắng cưỡng bức ----------

    // VCF: bên tấn công đi toàn nước tứ, bên phòng thủ buộc phải chặn
    private boolean vcf(int att, int depth, int ply) {
        if (stop()) return false;
        int def = 3 - att;
        int[] af = fivePoints(att);
        if (af.length > 0) { if (ply == 0) winMove = af[0]; return true; }
        if (depth == 0) return false;
        int[] df = fivePoints(def);
        if (df.length >= 2) return false;
        int[] moves = df.length == 1 ? (isFour(df[0], att) ? df : NO_MOVES) : fourMoves(att);
        for (int m : moves) {
            put(m, att);
            int[] pts = fivePoints(att);
            boolean win = pts.length >= 2;
            if (pts.length == 1) {
                put(pts[0], def);
                win = vcf(att, depth - 1, ply + 1);
                take(pts[0]);
            }
            take(m);
            if (stopped) return false;
            if (win) { if (ply == 0) winMove = m; return true; }
        }
        return false;
    }

    // VCT: thêm nước ba mở; khi đó bên phòng thủ được chọn mọi cách chặn hoặc phản công bằng tứ
    private boolean vct(int att, int depth, int ply) {
        if (stop()) return false;
        int def = 3 - att;
        int[] af = fivePoints(att);
        if (af.length > 0) { if (ply == 0) winMove = af[0]; return true; }
        if (depth == 0) return false;
        int[] df = fivePoints(def);
        if (df.length >= 2) return false;
        int[] moves = df.length == 1 ? df : threatMoves(att);   // bị phản công bằng tứ thì buộc chặn trước
        for (int m : moves) {
            put(m, att);
            boolean win = afterAttack(att, depth, ply);
            take(m);
            if (stopped) return false;
            if (win) { if (ply == 0) winMove = m; return true; }
        }
        return false;
    }

    // Bên tấn công vừa đi, tới lượt bên phòng thủ: thắng nếu mọi cách đỡ đều vẫn thua
    private boolean afterAttack(int att, int depth, int ply) {
        int def = 3 - att;
        int[] pts = fivePoints(att);
        if (pts.length >= 2) return true;
        if (pts.length == 1) {
            put(pts[0], def);
            boolean w = vct(att, depth - 1, ply + 1);
            take(pts[0]);
            return w;
        }
        int[] defs = defenses(att, def);
        if (defs == null) return false;                          // không còn đe dọa tứ mở: mất quyền chủ động
        for (int d : defs) {
            put(d, def);
            boolean w = vct(att, depth - 1, ply + 1);
            take(d);
            if (!w) return false;
        }
        return true;
    }

    // Các nước đỡ: ô làm mất mọi điểm tứ mở/tứ đôi của bên tấn công, cộng mọi nước tứ phản công; null nếu không có đe dọa
    private int[] defenses(int att, int def) {
        int[] area = area(), wins = new int[area.length];
        int w = 0;
        for (int p : area) if (moveValue(p, att) >= V_WIN_FOUR) wins[w++] = p;
        if (w == 0) return null;
        boolean[] seen = new boolean[W * W];
        int[] res = new int[W * W];
        int r = 0;
        for (int i = 0; i < w; i++)                              // muốn đổi hình tại điểm w thì phải đặt quân trong cửa sổ ±4 của nó
            for (int d : DIRS)
                for (int k = -4; k <= 4; k++) {
                    int e = wins[i] + k * d;
                    if (cell[e] != 0 || seen[e]) continue;
                    seen[e] = true;
                    put(e, def);
                    boolean ok = true;
                    for (int j = 0; j < w && ok; j++) if (wins[j] != e && moveValue(wins[j], att) >= V_WIN_FOUR) ok = false;
                    take(e);
                    if (ok) res[r++] = e;
                }
        for (int f : fourMoves(def)) if (!contains(res, r, f)) res[r++] = f;
        return Arrays.copyOf(res, r);
    }

    private static boolean contains(int[] a, int n, int v) {
        for (int i = 0; i < n; i++) if (a[i] == v) return true;
        return false;
    }

    // ---------- Alpha-beta ----------

    // Tìm sâu dần (2, 3, 4... nước) tới khi hết giờ; trả về nước tốt nhất của độ sâu đã tìm xong
    private int alphaBeta(int[] roots, Cfg cfg) {
        if (roots.length == 1) return roots[0];
        begin(cfg.searchMs());
        branch = cfg.branch();
        ttKey = new long[TT_SIZE];
        ttVal = new int[TT_SIZE];
        ttMove = new int[TT_SIZE];
        ttDepth = new int[TT_SIZE];
        ttFlag = new byte[TT_SIZE];
        int best = roots[0];
        for (int depth = 2; depth <= cfg.maxDepth(); depth++) {
            int alpha = -INF, iterBest = roots[0];
            for (int m : roots) {
                put(m, me);
                int v = -negamax(opp, depth - 1, -INF, -alpha, 1);
                take(m);
                if (stopped) break;
                if (v > alpha) { alpha = v; iterBest = m; }
            }
            if (stopped) break;
            best = iterBest;
            reachedDepth = depth;
            for (int i = 0; i < roots.length; i++)       // đưa nước tốt nhất lên đầu cho vòng sâu hơn
                if (roots[i] == best) { System.arraycopy(roots, 0, roots, 1, i); roots[0] = best; break; }
            if (Math.abs(alpha) >= WIN / 2) break;
        }
        return best;
    }

    // Điểm theo góc nhìn bên p đang tới lượt
    private int negamax(int p, int depth, int alpha, int beta, int ply) {
        if (stop()) return 0;
        long key = hash ^ (p == 1 ? SIDE_KEY : 0);
        int slot = (int) key & TT_MASK, ttBest = -1;
        if (ttKey[slot] == key) {
            ttBest = ttMove[slot];
            if (ttDepth[slot] >= depth) {
                int v = fromTT(ttVal[slot], ply);
                byte f = ttFlag[slot];
                if (f == EXACT || (f == LOWER && v >= beta) || (f == UPPER && v <= alpha)) return v;
            }
        }
        int q = 3 - p;
        int[] area = area();
        int n = area.length;
        if (n == 0) return 0;
        int[] score = new int[n];
        long mine = 0, theirs = 0;
        int myBest = 0, block = -1, blocks = 0;
        for (int i = 0; i < n; i++) {
            int a = moveValue(area[i], p);
            if (a >= V_FIVE) return WIN - ply;
            int d = moveValue(area[i], q);
            if (d >= V_FIVE) { blocks++; block = area[i]; }
            mine += a;
            theirs += d;
            myBest = Math.max(myBest, a);
            score[i] = a + d;
        }
        if (blocks >= 2) return -(WIN - ply - 1);
        if (blocks == 0 && myBest >= V_WIN_FOUR) return WIN - ply - 2;
        if (blocks == 0 && (depth <= 0 || ply >= 30)) return (int) (mine * 3 / 2 - theirs);
        int[] moves = blocks == 1 ? new int[]{block} : topK(area, score, branch);   // bị tứ thì buộc chặn (không trừ độ sâu hết)
        if (blocks == 0 && ttBest >= 0) moves = ttFirst(moves, ttBest);
        int best = -INF, bestMove = moves[0], alpha0 = alpha;
        for (int m : moves) {
            put(m, p);
            int v = -negamax(q, depth - 1, -beta, -alpha, ply + 1);
            take(m);
            if (stopped) return 0;
            if (v > best) { best = v; bestMove = m; }
            if (v > alpha) alpha = v;
            if (alpha >= beta) break;
        }
        ttKey[slot] = key;
        ttDepth[slot] = depth;
        ttMove[slot] = bestMove;
        ttVal[slot] = toTT(best, ply);
        ttFlag[slot] = best <= alpha0 ? UPPER : best >= beta ? LOWER : EXACT;
        return best;
    }

    // Nước tốt nhất lần trước của thế này đi đầu tiên (thêm vào nếu nó nằm ngoài top-k)
    private int[] ttFirst(int[] moves, int m) {
        if (cell[m] != 0) return moves;
        int i = 0;
        while (i < moves.length && moves[i] != m) i++;
        int[] res = i < moves.length ? moves.clone() : Arrays.copyOf(moves, moves.length + 1);
        System.arraycopy(res, 0, res, 1, Math.min(i, res.length - 1));
        res[0] = m;
        return res;
    }

    // Điểm thắng/thua phụ thuộc ply: lưu theo khoảng cách từ thế đang xét để dùng lại được ở ply khác
    private static int toTT(int v, int ply) { return v > WIN / 2 ? v + ply : v < -WIN / 2 ? v - ply : v; }

    private static int fromTT(int v, int ply) { return v > WIN / 2 ? v - ply : v < -WIN / 2 ? v + ply : v; }

    // ---------- Nhận dạng hình ----------

    private int shape(int pos, int di, int side) {
        return shapes[(pos << 3) | (di << 1) | (side - 1)];
    }

    // Tính lại hình của ô pos theo hướng di cho cả 2 bên (không phụ thuộc chính ô pos)
    private void refreshShape(int pos, int di) {
        int d = DIRS[di], i1 = 0, i2 = 0, mul = 1;
        for (int k = -4; k <= 4; k++) {
            if (k == 0) continue;
            int v = cell[pos + k * d];
            if (v != 0) {
                i1 += (v == 1 ? 1 : 2) * mul;
                i2 += (v == 2 ? 1 : 2) * mul;
            }
            mul *= 3;
        }
        int b = (pos << 3) | (di << 1);
        shapes[b] = SHAPE[i1];
        shapes[b + 1] = SHAPE[i2];
    }

    private void refreshAround(int pos) {
        for (int di = 0; di < 4; di++)
            for (int k = -4; k <= 4; k++) {
                int e = pos + k * DIRS[di];
                if (k != 0 && cell[e] != WALL) refreshShape(e, di);
            }
    }

    // Giá trị nếu side đặt quân vào ô trống pos
    private int moveValue(int pos, int side) {
        int fours = 0, threes = 0, sum = 0;
        for (int di = 0; di < 4; di++) {
            int s = shape(pos, di, side);
            if (s == FIVE) return V_FIVE;
            if (s == OPEN_FOUR) fours += 2;
            else if (s == FOUR) fours++;
            else if (s == OPEN_THREE) threes++;
            sum += VAL[s];
        }
        if (fours >= 2) return V_WIN_FOUR;
        if (fours == 1 && threes > 0) return V_FOUR_THREE;
        if (threes >= 2) return V_THREE_THREE;
        return sum;
    }

    // Đặt quân vào pos có thành 5 không
    private boolean makesFive(int pos, int side) {
        for (int di = 0; di < 4; di++) if (shape(pos, di, side) == FIVE) return true;
        return false;
    }

    // Đặt quân vào pos có thành tứ (4 quân, thêm 1 là thắng) không
    private boolean isFour(int pos, int side) {
        for (int di = 0; di < 4; di++) if (shape(pos, di, side) >= FOUR) return true;
        return false;
    }

    // Tối đa 2 điểm thành 5 (chỉ cần biết 0, 1 hay nhiều)
    private int[] fivePoints(int side) {
        int first = -1;
        for (int p : ALL)
            if (cell[p] == 0 && near[p] > 0 && makesFive(p, side)) {
                if (first >= 0) return new int[]{first, p};
                first = p;
            }
        return first < 0 ? NO_MOVES : new int[]{first};
    }

    // Mọi nước tạo thành tứ của side
    private int[] fourMoves(int side) {
        int[] area = area(), res = new int[area.length];
        int n = 0;
        for (int p : area) if (isFour(p, side)) res[n++] = p;
        return Arrays.copyOf(res, n);
    }

    // Nước tứ trước, rồi nước ba mở, mạnh trước yếu sau
    private int[] threatMoves(int side) {
        int[] area = area(), res = new int[area.length], score = new int[area.length];
        int n = 0;
        for (int p : area) {
            boolean four = false, three = false;
            for (int di = 0; di < 4; di++) {
                int s = shape(p, di, side);
                if (s >= FOUR) four = true;
                else if (s == OPEN_THREE) three = true;
            }
            if (four || three) { res[n] = p; score[n++] = (four ? V_FIVE : 0) + moveValue(p, side); }
        }
        return topK(Arrays.copyOf(res, n), Arrays.copyOf(score, n), MAX_THREATS);
    }

    // Xếp các ô theo điểm tấn công + phòng thủ, cao trước
    private int[] sortByScore(int[] area, int side) {
        int[] score = new int[area.length];
        for (int i = 0; i < area.length; i++) score[i] = moveValue(area[i], side) + moveValue(area[i], 3 - side);
        return topK(area, score, area.length);
    }

    // Lấy k ô có điểm cao nhất (sắp xếp chọn một phần)
    private static int[] topK(int[] area, int[] score, int k) {
        int n = area.length;
        k = Math.min(k, n);
        int[] a = area.clone(), s = score.clone();
        for (int i = 0; i < k; i++) {
            int bi = i;
            for (int j = i + 1; j < n; j++) if (s[j] > s[bi]) bi = j;
            int t = a[i]; a[i] = a[bi]; a[bi] = t;
            t = s[i]; s[i] = s[bi]; s[bi] = t;
        }
        return Arrays.copyOf(a, k);
    }

    // ---------- Bàn cờ & ngân sách thời gian ----------

    // Các ô trống ở gần quân đã đặt (bán kính 2): chỉ xét những ô này cho nhanh
    private int[] area() {
        int[] res = new int[ALL.length];
        int n = 0;
        for (int p : ALL) if (cell[p] == 0 && near[p] > 0) res[n++] = p;
        return Arrays.copyOf(res, n);
    }

    // Đặt / gỡ quân trong bàn nội bộ của AI, cập nhật mã băm, vùng lân cận và hình cờ xung quanh
    private void put(int pos, int side) {
        cell[pos] = side;
        hash ^= ZOBRIST[pos][side];
        for (int dr = -2; dr <= 2; dr++) for (int dc = -2; dc <= 2; dc++) near[pos + dr * W + dc]++;
        refreshAround(pos);
    }

    private void take(int pos) {
        hash ^= ZOBRIST[pos][cell[pos]];
        cell[pos] = 0;
        for (int dr = -2; dr <= 2; dr++) for (int dc = -2; dc <= 2; dc++) near[pos + dr * W + dc]--;
        refreshAround(pos);
    }

    // Bắt đầu tính giờ cho một lượt tìm kiếm
    private void begin(long ms) {
        nodes = 0;
        stopped = false;
        deadline = System.nanoTime() + ms * 1_000_000L;
    }

    // Hết giờ hoặc bị hủy thì dừng (cứ 64 nút mới xem đồng hồ một lần cho đỡ tốn)
    private boolean stop() {
        if ((++nodes & 63) == 0 && (cancelled || System.nanoTime() > deadline)) stopped = true;
        return stopped;
    }

    // ---------- Bảng hình (tính 1 lần khi nạp lớp) ----------
    // line[9]: 0 trống, 1 mình, 2 chặn; ô giữa (4) là quân vừa đặt. Mọi cửa sổ 5 ô trong 9 ô đều chứa ô giữa.

    private static boolean five(int[] line) {
        for (int s = 0; s <= 4; s++) {
            int i = s;
            while (i < s + 5 && line[i] == 1) i++;
            if (i == s + 5) return true;
        }
        return false;
    }

    private static int fivePts(int[] line) {
        int n = 0;
        for (int i = 0; i < 9; i++)
            if (line[i] == 0) { line[i] = 1; if (five(line)) n++; line[i] = 0; }
        return n;
    }

    // 2 = thêm 1 quân là thành tứ mở, 1 = thêm 1 quân thành tứ, 0 = không
    private static int threeLevel(int[] line) {
        int best = 0;
        for (int i = 0; i < 9; i++)
            if (line[i] == 0) {
                line[i] = 1;
                int f = fivePts(line);
                line[i] = 0;
                if (f >= 2) return 2;
                if (f == 1) best = 1;
            }
        return best;
    }

    // Phân loại hình của 9 ô trên một đường: năm, tứ mở, tứ, ba mở, ba, hai mở, hai, một
    private static int classify(int[] line) {
        if (five(line)) return FIVE;
        int f = fivePts(line);
        if (f >= 2) return OPEN_FOUR;
        if (f == 1) return FOUR;
        int t = threeLevel(line);
        if (t == 2) return OPEN_THREE;
        if (t == 1) return THREE;
        int best = 0;
        for (int i = 0; i < 9; i++)
            if (line[i] == 0) {
                line[i] = 1;
                int t2 = threeLevel(line);
                line[i] = 0;
                if (t2 == 2) return OPEN_TWO;
                if (t2 == 1) best = 1;
            }
        if (best == 1) return TWO;
        for (int s = 0; s <= 4; s++) {
            int i = s;
            while (i < s + 5 && line[i] != 2) i++;
            if (i == s + 5) return ONE;
        }
        return NONE;
    }
}
