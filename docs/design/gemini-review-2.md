# Gemini の デザイン 助言（第 2 回・2026-12-13）：こもれび の ツリーハウス・カフェ

- 親 から「子ども が 好き な 世界観」として 絵本 の 画像 を 雰囲気 の 参考 に 見せた（著作物 なので リポジトリ には 入れない。キャラクター は 似せない 条件）
- モデル：gemini-3.1-pro-preview。完成 イメージ：mock-home-1.jpg、マスコット 案：mascots-1.jpg（gemini-3-pro-image）

親御さんからの具体的な参考画像、ありがとうございます！水彩の優しいタッチ、木のぬくもり、パステルカラーの動物たち、そして美味しそうなお菓子…とても魅力的で、子どもも親も夢中になる素晴らしい世界観ですね。

絵本の著作権に十分配慮し、**「うさぎ以外のオリジナルキャラクター」「絵本のような水彩・木の質感」**をテーマに、Android (Jetpack Compose) で実現しやすい形へデザインを再構築しました。

---

### 1. 世界観の名前とコンセプト

**『こもれびの ツリーハウス・カフェ』**
*   **コンセプト:** 大きな木の上にある、動物たちがひみつで開いている小さなカフェ。アプリ全体を「ツリーハウス」に見立て、各機能（おえかき、おみせやさん等）を「カフェのメニュー」や「お部屋での遊び」として表現します。
*   **ビジュアル:** 水彩絵の具のにじみ、白樺のような明るい木目、いちごやクッキーのモチーフ、手描き感のある優しい線。

---

### 2. オリジナルマスコット案（3つ）

絵本の「5匹のうさぎ」とは明確に区別しつつ、カフェや森に似合う動物たちを提案します。

1.  **ポロン（こぐま）**
    *   **役割:** カフェのパティシエ（おみせやさん・くくのひょう等に登場）
    *   **性格:** のんびりやで食いしん坊。
    *   **見た目・服:** もふもふの明るい茶色のこぐま。ミントグリーン（パステル）のスカーフを首に巻いている。
2.  **リリィ（シマリス）**
    *   **役割:** お手伝い・案内係（ホーム画面・タイピング等に登場）
    *   **性格:** すばしっこくて好奇心旺盛。
    *   **見た目・服:** しっぽがふっくらしたシマリス。パステルイエローのエプロンワンピースを着ている。
3.  **チクタク（ハリネズミ）**
    *   **役割:** 物知りな読書家（じしょ・わーぷろ等に登場）
    *   **性格:** ちょっとシャイだけど、なんでも知っている。
    *   **見た目・服:** 背中のトゲトゲが丸くて柔らかそう。ラベンダー色（薄紫）のベレー帽と蝶ネクタイ。

---

### 3. デザイン トークン（Compose実装用）

*   **色 (HEX):**
    *   **背景 (Background):** `#FDFBF7` （水彩紙のような、ほんのり温かい生成り色）
    *   **木 (Wood/Surface):** `#EAD9C4` （明るい白樺やパイン材のような木の色）
    *   **枠線 (Border):** `#8C6A50` （水彩の主線になじむセピアブラウン）
    *   **文字 (Text):** `#5C4633` （読みやすいダークブラウン）
    *   **アクセント (Accent):** `#F2B3B8` （いちごミルク色）、`#B5D8D6` （ミントブルー）
*   **タイトルバーの代わり:** レトロPC風のバーを廃止し、**「木の看板」**や、カフェ風の**「赤と白のストライプのひさし（オーニング）」**に見立てたデザインを上部に配置します。
*   **角丸 (Border Radius):** `16dp` 〜 `24dp`。木材の角をやすりで丸く落としたようなイメージ。
*   **影 (Shadow):** `Color(0xFFD1C4B5)` (茶色みがかった落ち影)、X:0, Y:4, Blur:8。水彩の透明感を邪魔しない、ふんわりとした影。
*   **線 (Stroke):** `2dp`。Composeの `border` で描画。少し細めにすることで水彩イラストの繊細さに合わせます。
*   **テクスチャ (質感の出し方):** Composeの背景に、白背景の代わりに「薄い水彩紙のテクスチャ画像」を `Image` (contentScale = ContentScale.Crop) で敷き詰めます。木のパーツには木目テクスチャを薄く重ねます。
*   **フォント (Google Fonts):**
    *   メイン: **Zen Maru Gothic** （読みやすく、絵本にも馴染む丸ゴシック）
    *   タイトル: **Kiwi Maru** （少し手書き感があり、看板の文字などにぴったり）

---

### 4. 画面ごとの見立てと変更点

*   **ホーム（ツリーハウスのエントランス）:**
    *   リアルな3Dアバターを削除し、マスコット（リリィなど）が立ってお出迎えするイラストに。
    *   時計は「木の掛け時計」、右側のメニュー（アプリ一覧）は「黒板のカフェメニュー」に変更。
*   **おえかき（カフェのアトリエ席）:**
    *   ウィンドウ枠を「スケッチブック」の形（上にリングがある）に変更。
    *   カラーパレットを「木製の絵の具パレット」に見立て、色は水彩絵の具がぽとっと落ちた形に。
*   **くくのひょう / たしざん（クッキーのオーブン）:**
    *   整然とした表をやめ、数字を「四角いアイシングクッキー」に見立てて鉄板の上に並べる。
*   **ひっさん でんたく（アンティークなレジスター）:**
    *   電卓全体を、木と真鍮でできたレジスターに見立てる。ボタンは丸い木製ボタン。
*   **にっぽんパズル（海辺の宝の地図）:**
    *   背景を「海辺の砂浜」にし、地図のベースを「羊皮紙」にする。
*   **タイピング（メニューのタイプライター）:**
    *   キーボードのキーを、パステルカラーの「マカロン」に見立てる。
*   **おみせやさん（カフェのカウンター）:**
    *   リアルな野菜を、水彩タッチの「いちご・ショートケーキ・プリン・サンドイッチ」などに変更。
    *   硬貨を、パステルカラーの星のコインや、どんぐりに変更。
*   **わーぷろ（お手紙セット）:**
    *   ウィンドウ枠を「可愛い便箋」に変更。絵文字ボタンは「シール帳」に見立てる。

---

### 5. 共通部品

*   **ウィンドウ（枠）:** 四角い枠をやめ、Composeの `Box` や `Surface` を使い、背景を「木の板」や「画用紙」のテクスチャにし、角丸＋セピア色の枠線で囲みます。
*   **ボタン:** 「ふっくらしたクッキー」や「木の立て札」。タップすると少し沈む（Scale 0.95）アニメーションをComposeで実装。
*   **タブ:** 四角いタブをやめ、布や革でできた「インデックスタグ」のような形（上部だけ角丸）にする。
*   **アイコン:** 水彩タッチ。主線はセピア色、塗りはパステルカラー。
*   **演出（Ripple）:** Composeの標準のグレーの波紋（Ripple）をカスタムし、タップした場所から「パステルカラーの小さな星」や「水彩の滲み」が広がるようなエフェクトに変更。

---

### 6. 画像生成用プロンプトと素材リスト

Gemini (gemini-3-pro-image) で一貫したテイストを出すため、プロンプトの先頭に必ず以下の「共通スタイル文」を入れます。

**【共通スタイル文】**
> `Children's picture book style, watercolor painting, soft pastel colors, warm wooden texture, sepia outlines, cozy and cute atmosphere, white background, simple design, no text.`
> （子ども向け絵本スタイル、水彩画、柔らかいパステルカラー、温かい木の質感、セピア色の輪郭線、居心地の良い可愛い雰囲気、白背景、シンプルなデザイン、文字なし）

※生成された白背景の画像を、Figma等で透過PNGにしてCompose（R.drawable）に組み込みます。

| 優先度 | ファイル名 | 用途 | サイズ/透過 | 個別プロンプト（共通スタイル文に足す部分） |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `bg_paper` | アプリ全体の背景 | 1024x1024 非透過 | Seamless texture of high-quality watercolor paper, very light cream color. |
| 2 | `mascot_bear` | マスコット（ポロン） | 512x512 透過 | A cute fluffy brown baby bear wearing a pastel mint green scarf, standing and smiling. |
| 3 | `mascot_squirrel`| マスコット（リリィ） | 512x512 透過 | A cute chipmunk with a fluffy tail wearing a pastel yellow apron dress, standing and smiling. |
| 4 | `bg_wood_board` | ウィンドウ・看板の背景 | 1024x1024 非透過 | Seamless texture of light colored wood grain, like white birch or pine wood. |
| 5 | `ui_awning` | 画面上部の装飾 | 1024x256 透過 | A cafe awning with pastel red and white stripes, scalloped edge. |
| 6 | `icon_home` | ホームボタン | 256x256 透過 | A cute little wooden treehouse icon. |
| 7 | `icon_pencil` | おえかきアイコン | 256x256 透過 | A cute short pencil icon. |
| 8 | `item_strawberry`| おみせやさん商品 | 256x256 透過 | A cute fresh red strawberry with a tiny happy face. |
| 9 | `item_cake` | おみせやさん商品 | 256x256 透過 | A cute slice of strawberry shortcake on a small plate. |
| 10 | `item_pudding` | おみせやさん商品 | 256x256 透過 | A cute custard pudding with caramel sauce and a cherry on top. |
| 11 | `icon_coin_star` | おみせやさんお金 | 256x256 透過 | A cute pastel yellow coin with a star symbol. |
| 12 | `ui_cookie_btn` | 電卓・くくのボタン | 256x256 透過 | A cute square icing cookie, pastel color. |
| 13 | `bg_beach` | にっぽんパズル背景 | 1024x1024 非透過 | A beautiful gentle beach and sea landscape, soft light. |
| 14 | `ui_parchment` | にっぽんパズル台紙 | 1024x1024 透過 | An old but cute blank parchment paper map unrolled. |
| 15 | `mascot_hedgehog`| マスコット（チクタク） | 512x512 透過 | A cute round hedgehog wearing a lavender beret and a bowtie, reading a book. |
| 16 | `ui_sketchbook` | おえかきの背景枠 | 1024x1024 透過 | A blank sketchbook with spiral binding at the top. |
| 17 | `icon_palette` | 色選択アイコン | 256x256 透過 | A wooden painter's palette with some colorful paint drops. |
| 18 | `ui_macaron` | タイピングのキー | 256x256 透過 | A cute round pastel pink macaron viewed from top. |
| 19 | `bg_forest_path` | すごろく背景 | 1024x1024 非透過 | A cute winding path through a green forest, overhead view. |
| 20 | `icon_dice` | すごろくのサイコロ | 256x256 透過 | A cute wooden dice with pastel colored dots. |
| 21 | `ui_blackboard` | ホームのメニュー板 | 512x512 透過 | A cute wooden frame blackboard. |
| 22 | `icon_camera` | 保存アイコン | 256x256 透過 | A cute wooden toy camera. |
| 23 | `icon_trash` | 消すアイコン | 256x256 透過 | A cute woven basket serving as a trash can. |
| 24 | `ui_letter` | わーぷろの背景 | 1024x1024 透過 | A cute blank letter paper with a subtle floral border. |
| 25 | `deco_leaf` | UIのアクセント装飾 | 256x256 透過 | A cute small green leaf. |

---

### 7. 実装の順番（5段階）

Jetpack Composeの強みを活かし、段階的に世界観を塗り替えていきます。

*   **第1段階：テーマカラーとフォントの刷新（コードのみ）**
    *   Composeの `MaterialTheme` の ColorPalette を上記のデザイントークン（背景色、木の色、セピアの線）に変更。
    *   フォントを `Zen Maru Gothic` に一括変更。これだけで画面の印象が激変します。
*   **第2段階：ウィンドウ枠とボタンのCompose化（コードのみ）**
    *   レトロPC風のタイトルバー（黄色いバーとドット）を描画しているコンポーネントを削除。
    *   代わりに `Surface` の `shape = RoundedCornerShape(24.dp)`、`border = BorderStroke(2.dp, Color(0xFF8C6A50))` を適用し、角丸とセピア枠線を持った新しいウィンドウのベースコンポーネントを作ります。
*   **第3段階：背景テクスチャとマスコットの配置（画像組み込み）**
    *   `bg_paper` (水彩紙) や `bg_wood_board` (木目) の画像をComposeのModifierで背景に敷き詰めます。
    *   ホーム画面の3Dアバターを削除し、マスコット（ポロンやリリィ）のPNG画像を配置します。
*   **第4段階：各アプリの特化ビジュアル実装（画像組み込み）**
    *   「おみせやさん」のリアルな野菜画像を、いちごやケーキのイラストに差し替え。
    *   「くくのひょう」のセルをクッキー画像（またはComposeの角丸＋影）に変更。
*   **第5段階：アイコンの刷新と演出の追加**
    *   既存の絵文字（🍎、✏️など）を、すべて水彩タッチのオリジナルアイコン画像に差し替え。
    *   ボタンタップ時のRippleエフェクトをカスタマイズし、星が弾けるような柔らかな演出を追加。