# Game Center

Ứng dụng JavaFX gom nhiều mini game. Hiện có **Cờ caro**, **Cờ vua** và **Cờ tướng**.

## Chạy

Cần JDK 27 (theo `maven.compiler.release` trong `pom.xml`) (`JAVA_HOME` phải trỏ tới JDK đó). Không cần cài Maven, dùng wrapper có sẵn:

```
mvnw.cmd clean javafx:run      (Windows, cmd)
.\mvnw.cmd clean javafx:run    (Windows, PowerShell)
./mvnw clean javafx:run        (Git Bash / macOS / Linux)
```

Chạy test: `mvnw.cmd test`

Chơi với Claude / Gemini cần đặt biến môi trường `ANTHROPIC_API_KEY` / `GEMINI_API_KEY`;
thiếu key hoặc lỗi mạng thì máy (minimax) tự đi thay.

## Cấu trúc

```
src/main/java/com/gamecenter/
├── GameCenterApp.java        mở cửa sổ menu
├── Launcher.java             main() để chạy từ IDE
├── menu/MenuController.java  băng chuyền chọn game
├── caro/                     cờ caro 15x15 (ghép từ project FirstJavaFX)
│   ├── CaroBoard             bàn cờ + kiểm tra thắng, không phụ thuộc JavaFX
│   ├── CaroAI                máy: VCF/VCT + alpha-beta có bảng băm, hình cờ tính tăng dần
│   └── CaroController        giao diện: GridPane 15x15, mỗi ô là Pane chứa hình X/O; hiệu ứng, đi lại, tỉ số
├── cotuong/                  cờ tướng
│   ├── model/                luật chơi, không phụ thuộc JavaFX
│   │   ├── Side, PieceType, Piece, Move   bên Đỏ/Đen, 7 loại quân, quân cờ, nước đi
│   │   ├── Board             bàn 10x9, cách đi từng quân, chiếu tướng, lộ mặt tướng
│   │   └── Game              lượt đi, lịch sử đi lại, thắng thua
│   ├── ai/CoTuongAI          máy: alpha-beta + tìm kiếm tĩnh, 3 mức Dễ / Vừa / Khó
│   └── CoTuongController     giao diện: quân gỗ chữ Hán, bấm chọn quân, chấm gợi ý, quân bị ăn, máy nghĩ ở luồng riêng
└── covua/                    cờ vua
    ├── Core/                 Board, Game, Rules, Move, Pos, Side, Promotion, choivoimay (máy), claudeplayer, geminiplayer
    ├── quanco/               Piece, SilidingPiece, vua, hau, xe, tuong, ma, tot
    └── ui/BoardController

src/main/resources/com/gamecenter/
├── menu/menu.fxml, menu/images/   ảnh thẻ game
├── caro/caro.fxml
├── cotuong/cotuong.fxml       bàn cờ (đường kẻ, cung, dấu hoa thị, 楚河 漢界) vẽ sẵn bằng Line/Polyline/Label, GridPane 10x9 đè lên
└── covua/banco.fxml
```

Thêm game mới: tạo package `com.gamecenter.<tengame>` (+ `opens ... to javafx.fxml` trong `module-info.java`),
FXML trong `resources/com/gamecenter/<tengame>/`, rồi mở nó trong `MenuController.openGame()`.

## Cờ caro

- Chế độ: chơi với máy (chọn bạn hay máy đi trước) hoặc 2 người; độ khó Dễ / Vừa / Khó.
- Luật tự do: từ 5 quân liên tiếp trở lên là thắng. X luôn đi trước.
- Phím tắt: `Ctrl+Z` đi lại (chơi với máy thì lùi về lượt của bạn), `F2` ván mới.
- Đổi chế độ hoặc người đi trước sẽ bắt đầu ván mới; đổi độ khó có hiệu lực từ nước tiếp theo của máy.

| FirstJavaFX (cũ) | game-center-v1 |
|---|---|
| `Main` | bỏ, mở từ thẻ "CỜ CARO" trong menu |
| `CaroBoard` | `caro/CaroBoard` (+ `remove`, `winLine`) |
| `CaroAI` (độ khó là chuỗi) | `caro/CaroAI` (`CaroAI.Level`, `cancel()`) |
| `CaroGameController` + `Carogame.fxml` | `caro/CaroController` + `caro/caro.fxml` |

## Cờ tướng

- Chế độ: chơi với máy (chọn cầm Đỏ hoặc Đen) hoặc 2 người; độ khó Dễ / Vừa / Khó (máy nhìn trước 1 / 2 / 3 nước).
- Quân cờ khắc chữ Hán như quân thật (Đỏ: 帥 仕 相 傌 俥 炮 兵, Đen: 將 士 象 馬 車 砲 卒), font Microsoft JhengHei có sẵn trên Windows.
- Bấm quân của mình để chọn (dòng trạng thái hiện tên tiếng Việt của quân): chấm xanh là ô đi được, vòng xanh là quân ăn được; bấm vào đó để đi.
- Cột bên phải hiện các quân mỗi bên đã bị ăn.
- Đủ luật đi của 7 loại quân, cản chân Mã, mắt Tượng, ngòi Pháo, Tốt qua sông đi ngang, không được để 2 tướng lộ mặt.
- Bên tới lượt mà hết nước đi hợp lệ (bị chiếu bí hoặc bị vây hết nước) thì thua.
  Chưa có luật hòa và luật cấm chiếu dai / đuổi dai.
- Phím tắt: `Ctrl+Z` đi lại (chơi với máy thì lùi về lượt của bạn), `F2` ván mới.
- `CoTuongTest` kiểm tra luật bằng perft: số thế cờ sau 1, 2, 3 nước từ khai cuộc phải là 44, 1 920, 79 666 (số chuẩn của cờ tướng).
