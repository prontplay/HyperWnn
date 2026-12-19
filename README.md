# HyperWnn

**HyperWnn** は、物理テンキー搭載 Android 端末およびコンパクト画面端末での快適な日本語入力を目指して開発された、オープンソースの Android 日本語 IME（キーボードアプリ）です。

[nicoWnnG](http://GORRY.hauN.org/android/nicownng/)（GORRY 氏）／ nicoWnn（hiroshica 氏）／ OpenWnn（オムロン ソフトウェア株式会社）をベースにフォークし、変換辞書・UI・ハードウェアキー操作・設定画面を全面的にモダナイズしています。

- **紹介・使い方サイト（GitHub Pages）**: https://prontplay.github.io/HyperWnn/
- **最新リリース（APK ダウンロード）**: https://github.com/prontplay/HyperWnn/releases

---

## 主な特徴

### 1. 変換エンジン強化・Mozc OSS 由来システム辞書
- **Mozc オープンソース辞書**をベースに生成したゼロコピー圧縮バイナリ辞書（`assets/sys_dic_ja.bin`）を内蔵し、現代語・固有名詞・日常表現の変換精度と予測候補を大幅に向上しました。
- 日付・時刻・西暦/和暦などのルール変換や学習スコア補正を強化しています。
- ターゲット ABI を `arm64-v8a` / `armeabi-v7a` に最適化し、辞書込みで **約 16 MB** の軽量な APK サイズを維持しています。

### 2. 物理テンキー・ハードウェアキーボード向け機能
- **カスタムハードキー割り当て**（設定から個別に ON/OFF および長押し判定時間 150〜1000ms を調整可能）：
  - `[戻る]` 短押し → クリア / 1文字削除（長押しで通常の戻る）
  - `[メニュー]` 短押し → 入力モード（あ / A / 1）の順送り切替
  - `[メニュー]` 長押し → 入力モード簡易メニュー表示（`あA1` 長押しと同等）
  - `[0]` 長押し → スペース入力
  - `[発話]` 短押し → 逆トグル（例：`か→こ→け`）
  - `[発話]` 長押し → Shift キー（押下中ホールド）
- **入力モード簡易メニューの十字キー操作**：ハードウェア十字キー（上下左右・決定・戻る）で入力モード・キーボード種別・IME切替・設定を操作できます。
- **自動カーソル移動の待機秒数カスタマイズ**：トグル入力時の自動カーソル移動タイマー（0.3秒〜2.0秒、既定 1.0秒）を設定画面から変更可能です。
- **キーコードテスト**：物理キーのキーコード・スキャンコード・メタキー状態をリアルタイム確認できる診断画面を内蔵しています。

### 3. モダン DayNight UI・高精細アイコン
- **ライト／ダークモード対応**：端末設定への自動追従に加え、設定画面から手動でライト／ダークを切り替えられます。選択中候補・フォーカス枠には視認性の高いブルー系ハイライトを採用しています。
- **ネイティブ解像度キー描画**：`あA1`・`記号🍄` をはじめ、ソフトキーボード上のボタンアイコン・入力モード簡易メニューアイコンをベクターおよびネイティブ解像度 Canvas で描画し、小型 `hdpi` 端末でもくっきり表示されます。
- **ステータスバー文字種アイコン**：現在の入力モード（`あ` / `カ` / `ｶ` / `A` / `1` 等）を透過1文字アイコンでステータスバーに表示します。
- **OS 入力方法選択（IME切替）**：入力モード簡易メニュー右上のキーボード切替アイコンおよび設定画面最上部から、ワンタップで OS 標準の IME 選択ダイアログを呼び出せます。
- **Unicode 絵文字デフォルト対応**：絵文字入力形式の既定値を Unicode に設定しています。

### 4. プライバシー
- ネットワーク権限（`INTERNET`）を持たず、完全にオフラインで動作します。入力内容や学習データを外部へ送信・収集することはありません。

---

## インストール

1. [Releases](https://github.com/prontplay/HyperWnn/releases) ページから最新の APK（`HyperWnn-debug.apk` 等）をダウンロードしてインストールします。
2. アプリ一覧から **HyperWnn** を開きます。
3. 最上部の **「使用するキーボードを選択」** から HyperWnn を有効化・選択します。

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
