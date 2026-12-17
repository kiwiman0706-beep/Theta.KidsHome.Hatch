# 🐰 うさぎ の きせかえ キット

ChatGPT や Gemini（ふつう の アプリ）で、うさぎ の しまい の 服 を つくる ための セット。
できた 絵 を Claude に わたせば、切りぬいて アプリ に いれます。

![しまい](sisters.jpg)

| なまえ | ファイル の なまえ | 毛 の いろ・とくちょう |
|---|---|---|
| ミルク | `milk` | しろ、水色 の 大きな リボン |
| モカ | `moka` | ベージュ、たれ耳、ピンク の 水玉 リボン |
| プリン | `purin` | クリーム色、片耳 が おれてる、チェック の リボン |
| ソーダ | `soda` | グレー、ミント の ちょうネクタイ |
| ショコラ | `chocolat` | こげ茶、たれ耳、ラベンダー の リボン 2 こ |

## わたす 画像

- `base/<なまえ>_hadaka.jpg`：服 なし（きせかえ人形 の もと）。**ふつう は これ**
- `base/<なまえ>_slip.jpg`：白い スリップ の ワンピース（服 なし だと AI が いやがる とき）
- `example/<なまえ>_1.jpg`：いま アプリ で きている 服（見本）

## プロンプト（英語 の ほう が きれい に なりやすい）

画像 を 1 まい つけて、`{ふく}` の ところ だけ かえて おくる。

```
Edit this image of a bunny character. Keep EXACTLY its face and expression, head, ears, fur color, the ribbon or accessory on the head, body proportions, pose, size, position in the frame, watercolor picture-book style with delicate sepia pencil outlines, and the plain cream background.
ONLY dress it in {ふく}. The outfit must fit the same body and pose naturally, pastel colors, soft watercolor. The feet stay visible. Original design, no text, no letters, no logos.
Output the same size and aspect ratio (3:4) as the input image.
```

日本語 で いう なら：

```
この うさぎ の 絵 を 編集して。顔・表情・頭・耳・毛の色・頭のリボン・体の形・ポーズ・大きさ・画面の中の位置・水彩の絵本タッチ（うすいセピアの線）・無地のクリーム色の背景は、ぜったいに そのまま。
服 だけ を {ふく} に して。同じ体とポーズに自然に合う服で、パステルカラー、やわらかい水彩。足は見えるように。文字・ロゴなし。
入力と同じ大きさ・縦横比（3:4）で出力して。
```

### {ふく} の れい

- a sky blue gingham pinafore dress with a strawberry pocket（ギンガム の ジャンパースカート）
- a red winter coat with white fluffy trim and a matching knit hat（冬 の コート）
- a pink yukata with a cherry blossom pattern and a yellow obi（ゆかた）
- a yellow raincoat with rain boots（レインコート）
- a white chef's apron and a small chef hat（コックさん）
- a pastel pink party dress with a big bow at the back（パーティー ドレス）
- pajamas with star pattern and a nightcap（パジャマ）
- a little witch costume with a purple cape and a small hat（ハロウィン の まじょ）
- a Santa dress with white fur trim（クリスマス）
- a school smock in light blue with a name badge, no letters（ようちえん の スモック）

## コツ

- **1 まい に 1 ぴき・1 ちゃく**。まわり に もの を ふやさない（背景 は 無地 の まま）
- 顔 が かわったら「顔 は ぜったい に かえない で」と もういちど いう
- 足 が 切れたり、うさぎ が 小さく なったり した もの は つかえない（位置 と 大きさ を そろえる ため）
- 帽子 や 大きな スカート で はみだす の は OK（こちら で 切りぬく）
- 絵本 や キャラクター の 服 を まねる のは さける（オリジナル に）

## 服 や 小物 の シート を つくる とき

服 だけ の 絵（シート）を わたす とき の コツ。色 かえ の ところ は こちら で 自動 で わける ので、特別 な 色 で ぬって もらう ひつよう は ない。

- 背景 は **まっしろ か 無地 の 1 色**（透明 PNG に しない。ふち に ゴミ が のこりやすい）
- **5 れつ × 2 だん** など マス に ならべ、となり と かさならない よう に すきま を あける
- 白い 服 は ふち の 線 を はっきり（白い うさぎ と まざらない よう に）
- プロンプト の れい：`A sheet of 10 separate children's outfits for a small bunny doll, laid flat, front view, arranged in a 5x2 grid with generous spacing, on a plain solid white background, soft watercolor picture-book style with delicate sepia pencil outlines, no text, no characters.`

## できたら

ファイル名 を `<なまえ>_<服>.png`（れい：`milk_yukata.png`）に して Claude に わたす。
背景 を ぬいて、ほか の しまい と おなじ 大きさ に そろえて アプリ に いれます。
