# HyperWnn

**HyperWnn** は、物理テンキー搭載 Android 端末およびコンパクト画面端末での快適な日本語入力を目指して開発された、オープンソースの Android 日本語 IME（キーボードアプリ）です。

[nicoWnnG](http://GORRY.hauN.org/android/nicownng/)（GORRY 氏）／ nicoWnn（hiroshica 氏）／ OpenWnn（オムロン ソフトウェア株式会社）をベースにフォークし、変換辞書・UI・ハードウェアキー操作・設定画面を全面的にモダナイズしています。

- **紹介・使い方サイト（GitHub Pages）**: https://prontplay.github.io/HyperWnn/
- **最新リリース（APK ダウンロード）**: https://github.com/prontplay/HyperWnn/releases

---

## 主な特徴

### 1. 変換エンジン強化・Mozc OSS 由来システム辞書
- **Mozc オープンソース辞書**をベースに生成したゼロコピー圧縮バイナリ辞書（`assets/sys_dic_ja.bin`）を内蔵し、現代語・固有名詞・日常表現の変換精度と予測候補を大幅に向上しました。
- 日付・時刻・西暦/和暦などのルール変換や濁点・学習スコア補正を強化しています。
- ターゲット ABI を `arm64-v8a` / `armeabi-v7a` に最適化し、辞書込みで **約 17 MB** の軽量な APK サイズを維持しています。

### 2. モダン初期設定ウィザード＆文字種別キーボード選択
- **初回起動セットアップウィザード**：キーボード有効化 → IME選択 → 日本語／英字／数字ごとのキーボード選択（グラフィカルサンプル付き） → カスタムハードキー割り当てまでを対話形式で案内します（設定画面の「その他 ＞ 初期設定ウィザード」からいつでも再実行可能）。
- **文字種ごとの柔軟な組み合わせ**：日本語・英字・数字それぞれで「ソフトウェアQWERTY」「ソフトウェア10キー」「ミニキー」を個別に選べ、日本語ミニキー時は入力方式（トグル／ニコタッチ／ニコ２／ベル／２タッチ）もプルダウンで選択できます。
- **スライド式端末のハードキーボード接続時設定と両立**：閉じている時はウィザード設定、物理キーボード展開時のみハードキー接続時設定＋省スペースミニキーへ自動切替できます。

### 3. 物理テンキー・ハードウェアキーボード向け機能
- **カスタムハードキー割り当て**（全 7 項目を個別に ON/OFF・長押し判定時間 150〜1000ms 調整可能）：
  - `[戻る]` 短押し → クリア / 1文字削除（長押しで通常の戻る）
  - `[メニュー]` 短押し → 入力モード（あ / A / 1）の順送り切替
  - `[メニュー]` 長押し → 入力モード簡易メニュー表示（`あA1` 長押しと同等）
  - `[0]` 長押し → スペース入力
  - `[発話]` 短押し → 逆トグル（例：`か→こ→け`、カーソル移動・自動移動後も対応）
  - `[発話]` 長押し → Shift キー（押下中ホールド／単独長押しで Shift ロック切替、ロック機能も個別 ON/OFF 可）
- **十字キーフル操作**：入力モード簡易メニュー、展開時の変換候補グリッド、記号・顔文字・絵文字ピッカーをすべてハードウェア十字キーで操作できます。
- **自動カーソル移動の待機秒数カスタマイズ**：トグル入力時の自動カーソル移動タイマー（0.3秒〜2.0秒、既定 1.0秒）を設定画面から変更可能です。
- **キーコードテスト**：物理キーのキーコード・スキャンコード・メタキー状態をリアルタイム確認できる診断画面を内蔵しています。

### 4. モダン DayNight UI・ソフトキーボード・記号ピッカー刷新
- **モダン10列ソフトキーボード**：QWERTY レイアウトを全面刷新。スペースキーは変換中のみ「変換」（通常時は「スペース」）、エンターキーは変換中のみ「確定」（通常時は `↵`）と動的に変化し、レガシーなキー押下ポップアップも廃止しました。
- **記号・顔文字・絵文字ピッカー**：「記号」「顔文字」「絵文字」タブと入力履歴、文字種連動の全角／半角切替を搭載。絵文字は 8 カテゴリ（表情・人／動物・自然／食べ物・飲み物／旅行・場所／遊び／物と道具／記号／旗）を一括縦スクロールで閲覧でき、`[逆トグル]` で分類切替、`[メニュー]` でタブ切替ができます。
- **ハード／ソフト別管理の変換候補バー**：ハードウェアキー優先時（最大 5 行、既定 5 行）とソフトウェアキーボード時（最大 2 行、既定 1 行）で候補バー設定を個別管理。1〜2 行は横スクロール、3〜5 行は縦スクロールグリッドになります。
- **ライト／ダークモード＆ステータスバー表示**：端末追従＋手動切替の DayNight テーマ、ブルー系ハイライト、透過 1 文字ステータスアイコン（Shift ON 時は下段に丸角「Shift」バッジ表示）を備えています。

### 5. プライバシー
- ネットワーク権限（`INTERNET`）を持たず、完全にオフラインで動作します。入力内容や学習データを外部へ送信・収集することはありません。

---

## インストール

1. [Releases](https://github.com/prontplay/HyperWnn/releases) ページから最新の APK（`HyperWnn-debug.apk` 等）をダウンロードしてインストールします。
2. アプリ一覧から **HyperWnn** を開くと、初回は **初期設定ウィザード** が自動で起動します。
3. ウィザードの案内に沿ってキーボードの有効化・選択・文字種別のキーボード設定を完了してください。

---

## ビルド方法

### 必要環境
- JDK 17 以上（動作確認済み：JDK 21）
- Android SDK（`compileSdk 36` / `minSdk 24`）
- Android NDK `26.3.11579264`
- Gradle 8.8（または `./gradlew`）

### デバッグ APK のビルド・単体テスト
```bash
ANDROID_HOME=/path/to/android-sdk ./gradlew assembleDevelopDebug testDevelopDebugUnitTest
```

ビルド成果物は以下に出力されます：
- `app/build/outputs/apk/develop/debug/app-develop-debug.apk`

### システム辞書（`assets/sys_dic_ja.bin`）の再生成
Mozc オープンソース辞書データから `app/src/main/assets/sys_dic_ja.bin` を再生成するスクリプトを [`tools/build_sys_dic.py`](tools/build_sys_dic.py) に同梱しています。

---

## ライセンスとクレジット

HyperWnn 本体は **Apache License, Version 2.0** のもとで公開されています。

本アプリは以下のオープンソースソフトウェアおよび辞書データに基づいています：
- **nicoWnnG** — Copyright (C) 2010-2025 Hiroaki Goto (GORRY) / Apache License 2.0
- **nicoWnn** — Copyright (C) hiroshica / Apache License 2.0
- **OpenWnn** — Copyright (C) 2008, 2009 OMRON SOFTWARE Co., Ltd. / Copyright (C) 2008-2009 Google Inc. / Apache License 2.0
- **AndroidX / Kotlin Libraries** — Apache License 2.0
- **Mozc Open Source Dictionary**（`assets/sys_dic_ja.bin` の生成元）：
  - Mozc: Copyright 2010-2018, Google Inc.（BSD-3-Clause）
  - IPAdic: Copyright 2000, 2001, 2002, 2003 Nara Institute of Science and Technology (NAIST)
  - ICOT Free Software（`NO WARRANTY` 条項適用）
  - 沖縄辞書（Public Domain）

各ライセンスの全文および免責条項については、以下をご参照ください：
- [`LICENSE`](LICENSE)（Apache License 2.0 全文）
- [`NOTICE`](NOTICE)（帰属・変更概要）
- [`THIRD_PARTY_LICENSES.txt`](THIRD_PARTY_LICENSES.txt)（全サードパーティライセンス・免責条項全文。APK 内にも `assets/licenses.txt` として同梱されており、アプリ内「設定 ＞ その他・バックアップ ＞ HyperWnnについて ＞ オープンソースライセンス」から確認できます）
