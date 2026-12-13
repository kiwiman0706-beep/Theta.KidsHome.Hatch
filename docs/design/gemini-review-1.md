# Gemini の デザイン 助言（第 1 回・2026-12-13）

- 見せた 画面：ホーム・おえかき・くく・にっぽん パズル・タイピング・すごろく・おみせやさん・タッチ・わーぷろ・ひっさん（1.0.12、ShotsTest で 撮影。一覧 は shots-1.jpg）
- モデル：gemini-3.1-pro-preview。以下 は 返答 そのまま

キッズホームのビジュアルリニューアルについて、ご提案いたします。
現在の「レトロPC＋ドット＋絵文字」という少しギークでポップな路線から、ターゲット（未就学〜小低の女の子）と親御さんの要望に合わせ、**「温かみ」「手描き感」「もっちり・ゆるかわ」**を全面に押し出したデザインへシフトします。

---

### 1. 全体の方向性（3案）

**案A：ふんわりダイアリー（★おすすめ）**
*   **コンセプト：** 女の子が大好きな、シールやペンでデコレーションした「ひみつの手帳」。
*   **キーワード：** 手描き線、パステル、付箋、シール、もこもこ
*   **向いている理由：** 既存の「ウィンドウ」という概念を「ノートの切れ端」や「付箋」に置き換えやすく、UIの構造を大きく変えずに世界観を一新できます。文房具的な親しみやすさがあります。

**案B：もっちりアニマル・タウン**
*   **コンセプト：** 丸くてゆるい、オリジナルの動物たちが住むやさしい街。
*   **キーワード：** もっちり、アースカラー＋パステル、丸み、仲間たち
*   **向いている理由：** 「すみっコぐらし」のようなキャラクター性を好む層に直球で刺さります。ホーム画面の部屋や、各アプリのナビゲーターとして動物キャラを配置することで愛着が湧きます。

**案C：きらきら・ゆめかわマジック**
*   **コンセプト：** 魔法のアイテムや星、雲などをモチーフにしたファンタジーな世界。
*   **キーワード：** ゆめかわ、グラデーション、星、ユニコーンカラー
*   **向いている理由：** 小学生低学年の女の子が憧れる「少しお姉さん」なキラキラ感を出せます。ただし未就学児には少し複雑になる可能性があるため、バランス調整が必要です。

---

### 2. おすすめ案（案A＋Bのハイブリッド）のデザイン・トークン

「手帳の温かみ」と「もっちりしたキャラクター」を合わせたデザインを提案します。

*   **色（カラーパレット）：** 黒や濃いグレーを排除し、茶色で引き締めます。
    *   **背景 (Background):** `#FFF5F7` （ほんのりピンクがかったオフホワイト。方眼は極薄い茶色にするか、無地に）
    *   **面 (Surface):** `#FFFFFF` （白。コンテンツを邪魔しない）
    *   **枠線 (Border):** `#8C6A65` （温かみのあるココアブラウン）
    *   **文字 (Text):** `#594A47` （枠線より少し濃いダークブラウン。視認性確保）
    *   **アクセント (Accent):** `#FFB6C1` （やわらかいピンク）、`#AEC6CF` （パステルブルー）
    *   **タイトルバー (Titlebar):** `#FFE4E1` （ミスティローズ。または付箋のような淡い黄色 `#FFFACD`）
*   **角丸 (Border Radius):** `24dp` （現状よりかなり大きくし、カプセル型や完全な円を多用する）
*   **影 (Shadow):** ドロップシャドウは「薄く、広く」。色は黒ではなく薄いピンクブラウン（例: `#D8C6C4`, X:0, Y:6, Blur:16）。
*   **線の太さ:** `3dp` （少し太めにすることで、手描きのイラストのようなポップさと「ゆるさ」が出ます）
*   **フォント:** ドットフォントを廃止し、以下のGoogle Fonts（日本語対応）に変更。
    *   **Zen Maru Gothic (Zen丸ゴシック):** 視認性が高く、丸みがあって非常に優しい印象。太字（Bold）をUIに使うと可愛いです。
    *   **Kiwi Maru (キウイ丸):** 少し手書き感のある丸ゴシック。タイトルなどに最適。

---

### 3. 今の画面ごとの具体的な問題点と改善案

#### ホーム（へや）
*   **問題点:** 3Dのアバターがリアルすぎて「ゆるかわ」な世界観から浮いている。時計や黒板の枠が直線的で硬い。
*   **改善案:**
    1.  アバターを「2Dのデフォルメされたもっちりした女の子」または「オリジナル動物キャラ」のイラストに変更。
    2.  時計や看板の枠を、フリーハンド風の少し歪みのある丸みを帯びた枠（太めの茶色線）にする。
    3.  背景の壁紙を、パステルカラーのストライプや、小さな星・水玉模様のシームレスパターンに変更。
    4.  棚の上の本（アプリ起動ボタン）を、背表紙ではなく「可愛いアイコンが描かれたクッション」や「おもちゃ箱の中身」のような形にする。

#### おえかき
*   **問題点:** 上部のボタンが絵文字ベースで統一感がない。カラーパレットが四角く、事務的。
*   **改善案:**
    1.  上部ボタンの絵文字を、太線＋ベタ塗りの「ゆるかわオリジナルアイコン」に描き直す。
    2.  カラーパレットの色ボタンを「絵の具がぽとっと落ちたような、少し不定形な丸」にする。
    3.  キャンバスの枠を「スケッチブック」や「画板」を模したデザイン（上部にリングがあるなど）に変更。

#### くくのひょう
*   **問題点:** Excelの表のように四角が整然と並びすぎていて、お勉強感が強い。
*   **改善案:**
    1.  各数字のセルを、角を大きく丸めた「ビスケット」や「マカロン」のような形にする。
    2.  右側の「3×4=12」の表示エリアを、もこもこした「ふきだし」や「雲の形」にする。
    3.  右下の青い丸（3が4こぶん）を、イチゴやアメ玉などの可愛いイラストにする。

#### にっぽんパズル
*   **問題点:** 地図の点線が細くて見えづらい。右側のピースがリアルな地形で少し無骨。
*   **改善案:**
    1.  地図のベースを、コルクボードや画用紙のような質感の背景にする。
    2.  各都道府県のピースに、ゆるい「顔（目と口）」をつけて、キャラクター化する（はめこむと喜ぶ）。
    3.  上部のタブ（北海道、東北…）を、インデックスシールのような丸みのあるデザインにする。

#### タイピング
*   **問題点:** キーボードの色分けが彩度が高くチカチカする。キーが四角い。
*   **改善案:**
    1.  キーボードのキーを「角丸のぷっくりしたボタン（ゼリーのような質感）」にする。
    2.  色分けを、彩度を落としたパステルマカロンカラーに統一する。
    3.  上部の文字表示エリア（「け ke」）を、大きな黒板やホワイトボードを動物キャラが持っているようなデザインにする。

#### すごろく
*   **問題点:** 画面が白くて殺風景。コマがApple等の標準絵文字で世界観に合っていない。
*   **改善案:**
    1.  背景に、薄いパステルカラーで「草原」や「道」のテクスチャを敷く。
    2.  コマを、絵文字から「オリジナルで描いた丸っこい動物の顔アイコン」に統一する。
    3.  「はじめる」ボタンを、キラキラした装飾をつけた、押したくなる大きなゼリー状のボタンにする。

#### おみせやさん
*   **問題点:** 野菜や果物のイラストがリアル/3D調。お金（硬貨）がリアルすぎる。黒板の色が暗い。
*   **改善案:**
    1.  商品をすべて「太い茶色線＋パステルカラー塗り」のゆるかわ2Dイラストに統一。
    2.  硬貨を「おもちゃのお金」のように、星マークが入っていたり、色がパステルイエローやピンクの可愛いコインにする。
    3.  中央の黒板（レジ画面）を、ピンクやクリーム色の「レシート」や「可愛いレジスターの画面」に変更。

#### タッチ で あそぼ
*   **問題点:** アイコンのテイスト（顔があるもの、ないもの、リアルなもの）がバラバラ。
*   **改善案:**
    1.  すべてのアイコンに、同じテイストの「ゆるい顔（・x・ や ◡̈ など）」をつける。
    2.  アイコンの背景の四角を、少し歪みのある「手描き風の角丸四角」にする。
    3.  タップしたときの波紋エフェクトを、お花や星が弾けるアニメーションにする。

#### わーぷろ
*   **問題点:** レトロPC風のウィンドウ枠（上部の黄色いバーと3つのドット）が目立ちすぎる。
*   **改善案:**
    1.  ウィンドウ枠を「可愛い便箋」や「ノート」のデザインに変更（3つのドットは削除し、リボンやクリップの飾りに）。
    2.  絵文字入力ボタン群を、カテゴリごとにスワイプできる「シール帳」のようなUIにまとめる。
    3.  罫線を、ただの直線ではなく、手書き風の少し揺れた線にする。

#### ひっさん でんたく
*   **問題点:** 電卓のボタンが事務的で、隙間が均等すぎて硬い。
*   **改善案:**
    1.  テンキーを「クッキー」や「チョコレート」のような形にし、押すと沈み込むアニメーションをつける。
    2.  右側の計算エリアを、もこもこした雲の形のホワイトボードにする。
    3.  「＋」「－」などの記号を少し大きめ・太めの丸ゴシックにし、色をパステルピンクやミントグリーンにする。

---

### 4. 共通部品の改善案

*   **ウィンドウ枠:** レトロOS風のタイトルバーと「●●●」を廃止。代わりに、上部が波線になっていたり、角に「マスキングテープ」や「クリップ」が留めてあるような、文房具モチーフに変更。
*   **ボタン:** 枠線を太め（3dp）の茶色にし、背景をパステルカラーに。タップ時に「ぽよん」と縮むスケールアニメーションを入れる。
*   **タブ:** 四角いタブではなく、ノートの「インデックス（見出し）シール」のように、上が丸い形にする。アクティブなタブは少し上に飛び出させる。
*   **アイコン:** OS標準の絵文字を一切使わず、すべて「太い茶色の輪郭線＋パステルベタ塗り」のオリジナルSVGアイコンに置き換える。
*   **背景:** 無機質な方眼紙から、「水玉模様」「小さな星柄」「画用紙のようなテクスチャ」など、温かみのあるパターンへ変更。
*   **マスコット:** 各画面の隅で「がんばれ！」と応援してくれたり、使い方を教えてくれる「もっちりした白うさぎ」や「垂れ耳の犬」などの2Dキャラを配置する。
*   **効果音的演出:** タップ音を「ポチッ」から「ぽぽっ」「きらりん」という柔らかい音に変更。正解した時は、画面にパステルカラーの紙吹雪や星が舞う演出を入れる。

---

### 5. 画像生成AIで作るとよい素材のリスト

MidjourneyやDALL-E 3等でベース素材を作り、Figma等でベクター化・調整する想定です。
（※プロンプトは `flat vector illustration, kawaii style, pastel colors, thick brown outlines, white background, simple, cute --no shading` などの共通スタイルを付与する前提）

| 優先度 | ファイル名案 | 用途 | サイズ/透過 | 生成用プロンプト（英語） |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `mascot_rabbit_smile` | メインマスコット（喜ぶ） | 512x512, 透過 | Cute chubby white bunny smiling happily, flat vector illustration, kawaii style, pastel colors, thick brown outlines, simple --v 6.0 |
| 2 | `mascot_rabbit_idle` | メインマスコット（待機） | 512x512, 透過 | Cute chubby white bunny standing normally, flat vector illustration, kawaii style, pastel colors, thick brown outlines, simple --v 6.0 |
| 3 | `icon_home` | ホームボタン | 256x256, 透過 | A cute small house icon, flat vector illustration, kawaii style, pastel pink roof, thick brown outlines, simple --v 6.0 |
| 4 | `icon_pencil` | おえかき/わーぷろ用 | 256x256, 透過 | A cute short pencil icon, flat vector illustration, kawaii style, thick brown outlines, simple --v 6.0 |
| 5 | `icon_eraser` | けしごむアイコン | 256x256, 透過 | A cute block eraser icon, flat vector illustration, kawaii style, thick brown outlines, simple --v 6.0 |
| 6 | `bg_pattern_dots` | 共通背景パターン | 1024x1024, 非透過 | Seamless pattern, very light pastel pink background with small white polka dots, cute kawaii style, soft colors --tile --v 6.0 |
| 7 | `frame_notebook` | ウィンドウ背景 | 1024x1024, 透過 | An open cute notebook page with rounded corners, flat vector illustration, light cream color, thick brown outlines, simple --v 6.0 |
| 8 | `item_apple` | おみせやさん等 | 256x256, 透過 | A cute round red apple with a tiny happy face, flat vector illustration, kawaii style, thick brown outlines, simple --v 6.0 |
| 9 | `item_carrot` | おみせやさん等 | 256x256, 透過 | A cute carrot with a tiny happy face, flat vector illustration, kawaii style, thick brown outlines, simple --v 6.0 |
| 10 | `icon_coin` | おみせやさんお金 | 256x256, 透過 | A cute round coin with a star symbol in the middle, pastel yellow, flat vector illustration, kawaii style, thick brown outlines --v 6.0 |
| 11 | `deco_ribbon` | ウィンドウ装飾 | 256x256, 透過 | A cute pastel pink ribbon bow, flat vector illustration, kawaii style, thick brown outlines, simple --v 6.0 |
| 12 | `deco_maskingtape` | ウィンドウ装飾 | 256x256, 透過 | A piece of cute pastel blue masking tape, flat vector illustration, kawaii style, simple --v 6.0 |
| 13 | `icon_camera` | 写真/保存アイコン | 256x256, 透過 | A cute toy camera icon, flat vector illustration, kawaii style, thick brown outlines, simple --v 6.0 |
| 14 | `icon_trash` | ゴミ箱/消すアイコン | 256x256, 透過 | A cute small trash can icon, pastel blue, flat vector illustration, kawaii style, thick brown outlines, simple --v 6.0 |
| 15 | `bg_sugoroku` | すごろく背景 | 1280x800, 非透過 | A cute simple landscape background with green grass and light blue sky, soft pastel colors, flat vector illustration, kawaii style --ar 16:10 --v 6.0 |
| 16 | `avatar_girl` | ホーム画面アバター | 512x1024, 透過 | A cute chibi anime girl standing, wearing casual clothes, flat vector illustration, kawaii style, pastel colors, thick brown outlines --v 6.0 |
| 17 | `button_start` | はじめるボタン | 512x256, 透過 | A cute pill-shaped button, pastel green color, glossy jelly texture, flat vector illustration, kawaii style, thick brown outlines --v 6.0 |
| 18 | `icon_music` | 音/よみあげる | 256x256, 透過 | A cute musical note icon, pastel yellow, flat vector illustration, kawaii style, thick brown outlines, simple --v 6.0 |
| 19 | `frame_cloud` | ひっさん等の表示枠 | 512x512, 透過 | A cute fluffy cloud shape frame, flat vector illustration, kawaii style, light blue color, thick brown outlines, simple --v 6.0 |
| 20 | `icon_settings` | 設定アイコン | 256x256, 透過 | A cute gear icon shaped like a flower, flat vector illustration, kawaii style, pastel colors, thick brown outlines, simple --v 6.0 |

---

### 6. 実装の優先順位（小さな変更で効果が大きい順）

開発工数を抑えつつ、一気に「ゆるかわ」な雰囲気に変えるためのステップです。

1.  **フォントの変更（効果：特大 / 工数：小）**
    *   ドットフォントを「Zen丸ゴシック」などの丸ゴシックに変更するだけで、アプリ全体の硬さが一気に取れ、優しい印象になります。
2.  **カラーコードと枠線の一括置換（効果：大 / 工数：小〜中）**
    *   黒やグレーの線を `#8C6A65` (茶色) に、線の太さを `3dp` に変更。背景の原色や強い色をパステルカラーのデザイントークンに置き換えます。
3.  **ウィンドウ枠の装飾変更（効果：大 / 工数：中）**
    *   レトロPC風のタイトルバーと「●●●」を非表示にし、角丸を `24dp` と大きく取ります。これだけで「PCソフト」から「子ども向けアプリ」へ脱却できます。
4.  **絵文字アイコンのオリジナルイラスト化（効果：大 / 工数：中〜大）**
    *   UI上の絵文字（特に各画面上部のナビゲーションや、おえかきのツール群）を、AI生成→ベクター化した「太線＋パステル」のアイコンに差し替えます。
5.  **ホーム画面のアバター変更（効果：中 / 工数：中）**
    *   アプリの顔となるホーム画面のリアルな3Dアバターを、2Dのゆるかわイラスト（マスコットキャラやデフォルメ女の子）に差し替えます。世界観のミスマッチが解消されます。