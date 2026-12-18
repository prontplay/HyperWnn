#!/usr/bin/env python3
"""
Build compact zero-copy binary Japanese dictionary (sys_dic_ja.bin) for nicoWnnG
from Mozc OSS dictionary files (dictionary00..09.txt, id.def, reading_correction.tsv,
suggestion_filter.txt) and optional SKK/UT TSV supplements.

Binary format: "NWGD" v1 (Big-Endian)
Header (36 bytes):
  0x00: magic[4]          = b"NWGD"
  0x04: version           = 1 (uint32)
  0x08: yomiCount         = N (uint32)
  0x0C: entryCount        = M (uint32)
  0x10: normCount         = K (uint32)
  0x14: entryTableOffset  = uint32
  0x18: normTableOffset   = uint32
  0x1C: normIdsOffset     = uint32
  0x20: stringPoolOffset  = uint32

Section 1: yomi_index[N] (12 bytes each, sorted by UTF-8 unsigned bytes of yomi)
  +0: yomiStrOffset (uint32, relative to stringPoolOffset)
  +4: yomiByteLen   (uint16)
  +6: entryCount    (uint16)
  +8: entryStart    (uint32, index into entries[])

Section 2: entries[M] (12 bytes each, sorted by freq DESC within each yomi)
  +0: candStrOffset (uint32, relative to stringPoolOffset)
  +4: candByteLen   (uint8)
  +5: flags         (uint8)  bit0=JIRITSU, bit1=PREDICT, bit2=READING_CORRECTION, bit3=PROPER
  +6: posLeft       (uint16)
  +8: posRight      (uint16)
  +10: freq         (uint16, 0..1000)

Section 3: norm_yomi_index[K] (12 bytes each, sorted by UTF-8 unsigned bytes of normalized yomi)
  +0: normStrOffset (uint32, relative to stringPoolOffset)
  +4: normByteLen   (uint16)
  +6: yomiIdCount   (uint16)
  +8: yomiIdStart   (uint32, index into norm_yomi_ids[])

Section 4: norm_yomi_ids[P] (4 bytes each, uint32 index into yomi_index[])

Section 5: string_pool (deduplicated UTF-8 bytes)
"""

import argparse
import collections
import glob
import os
import re
import struct
import sys

FLAG_JIRITSU = 0x01
FLAG_PREDICT = 0x02
FLAG_READING_CORRECTION = 0x04
FLAG_PROPER = 0x08

# OpenWnn con_01_data verified POS IDs (posLeft is uniformly 190 for independent words)
WNN_POS_LEFT_DEFAULT = 190
POS_R_NOUN = 37           # 一般名詞・固有名詞一般・組織・名詞接尾
POS_R_PROPER_NAME = 40    # 人名・地名
POS_R_PRONOUN = 42        # 代名詞
POS_R_PLACE_COUNTRY = 45  # 国・都道府県
POS_R_ADVERB = 61         # 副詞一般
POS_R_ADVERB_FZK = 63     # 副詞(助詞接続)
POS_R_RENTAISI = 64       # 連体詞
POS_R_INTERJECTION = 66   # 感動詞
POS_R_CONJUNCTION = 67    # 接続詞
POS_R_ADJ_A = 76          # 形容詞ア段語幹 (あか, はや)
POS_R_ADJ_I = 77          # 形容詞イ段/シク語幹 (あたらし, たのし)
POS_R_ADJ_UO = 78         # 形容詞ウ/オ段語幹 (あお, あかる, すご)
POS_R_COUNTER = 80        # 助数詞
POS_R_V5_K = 85           # 五段・カ行イ音便語幹 (か-く)
POS_R_V5_G = 86           # 五段・ガ行語幹 (およ-ぐ)
POS_R_V5_S = 87           # 五段・サ行語幹 (はな-す)
POS_R_V5_T = 88           # 五段・タ行語幹 (ま-つ)
POS_R_V5_N = 89           # 五段・ナ行語幹 (し-ぬ)
POS_R_V5_B = 90           # 五段・バ行語幹 (あそ-ぶ)
POS_R_V5_M = 91           # 五段・マ行語幹 (よ-む)
POS_R_V5_R = 92           # 五段・ラ行語幹 (わか-る)
POS_R_V5_W = 93           # 五段・ワ行促音便語幹 (あ-う, か-う)
POS_R_V1_I = 94           # 一段(イ段語幹: み-る, おち-る)
POS_R_V1_E = 95           # 一段(エ段語幹: たべ-る, しらべ-る)
POS_R_V5_KS = 99          # 五段・カ行促音便語幹 (い-く)
POS_R_SAHEN_NOUN = 101    # サ変接続名詞 (開発, ログイン)
POS_R_SAHEN_SURU = 107    # サ変スル語幹 (関-する)
POS_R_SAHEN_ZURU = 108    # サ変ズル語幹 (演-ずる)
POS_R_V5_RS = 118         # 五段・ラ行特殊語幹 (くださ-る, いらっしゃ-る)
POS_R_ADJ_VERB = 120      # 形容動詞語幹 (簡単, 便利, 静か)

# Hiragana normalization table matching predef_table.h approxPatternJAJP12keyNormal
NORM_MAP = str.maketrans({
    "ぁ": "あ", "ぃ": "い", "ぅ": "う", "ぇ": "え", "ぉ": "お",
    "が": "か", "ぎ": "き", "ぐ": "く", "げ": "け", "ご": "こ",
    "ざ": "さ", "じ": "し", "ず": "す", "ぜ": "せ", "ぞ": "そ",
    "だ": "た", "ぢ": "ち", "っ": "つ", "づ": "つ", "で": "て", "ど": "と",
    "ば": "は", "ぱ": "は", "び": "ひ", "ぴ": "ひ", "ぶ": "ふ", "ぷ": "ふ",
    "べ": "へ", "ぺ": "へ", "ぼ": "ほ", "ぽ": "ほ",
    "ゃ": "や", "ゅ": "ゆ", "ょ": "よ",
    "ゎ": "わ", "ゔ": "う",
})

HIRAGANA_YOMI_RE = re.compile(r"^[\u3041-\u3096\u30fc\u3001\u30020-9a-zA-Z]+$")
A_DAN = set("あかがさざただなはばぱまやらわぁゃゎ")
I_DAN = set("いきぎしじちぢにひびぴみりぃ")

V5_ENDING_MAP = {
    "く": POS_R_V5_K,
    "ぐ": POS_R_V5_G,
    "す": POS_R_V5_S,
    "つ": POS_R_V5_T,
    "ぬ": POS_R_V5_N,
    "ぶ": POS_R_V5_B,
    "む": POS_R_V5_M,
    "る": POS_R_V5_R,
    "う": POS_R_V5_W,
}


def normalize_12key_yomi(yomi: str) -> str:
    return yomi.translate(NORM_MAP)


def cost_to_freq(cost: int, bonus: int = 0) -> int:
    """Map Mozc cost (lower = more frequent, roughly 1000..11000) to 1..950."""
    # Smooth piecewise mapping preserving strong separation among high-frequency words
    # cost <= 1500 -> ~900, cost=3000 -> ~760, cost=5000 -> ~580, cost=7000 -> ~400, cost=9000 -> ~200
    f = int(round(1030 - (cost / 10.8))) + bonus
    if f < 10:
        return 10
    if f > 950:
        return 950
    return f


def load_id_def(mozc_dir: str):
    id_desc = {}
    with open(os.path.join(mozc_dir, "id.def"), encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line:
                continue
            k, v = line.split(" ", 1)
            id_desc[int(k)] = v.split(",")
    return id_desc


def load_suggestion_filter(mozc_dir: str):
    blocked = set()
    path = os.path.join(mozc_dir, "suggestion_filter.txt")
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            for line in f:
                s = line.strip()
                if s and not s.startswith("#"):
                    blocked.add(s)
    return blocked


def classify_mozc_entry(yomi: str, cand: str, cost: int, pos_fields: list):
    """
    Returns list of tuples: (yomi, cand, posL, posR, freq, flags)
    May emit both a stem entry (for OpenWnn clause conjugation) and a full-form
    prediction entry for verbs/adjectives.
    """
    if not pos_fields or len(pos_fields) < 6:
        return []

    p0, p1, p2, p3, p4, p5 = pos_fields[0], pos_fields[1], pos_fields[2], pos_fields[3], pos_fields[4], pos_fields[5]
    out = []

    # 1. Nouns
    if p0 == "名詞":
        if p1 == "一般":
            pos_r = POS_R_NOUN
            flags = FLAG_JIRITSU | FLAG_PREDICT
        elif p1 == "サ変接続":
            pos_r = POS_R_SAHEN_NOUN
            flags = FLAG_JIRITSU | FLAG_PREDICT
        elif p1 == "形容動詞語幹" or p1 == "ナイ形容詞語幹":
            pos_r = POS_R_ADJ_VERB
            flags = FLAG_JIRITSU | FLAG_PREDICT
        elif p1 == "固有名詞":
            flags = FLAG_JIRITSU | FLAG_PREDICT | FLAG_PROPER
            if p2 == "人名":
                pos_r = POS_R_PROPER_NAME
            elif p2 == "地域":
                pos_r = POS_R_PLACE_COUNTRY if p3 == "国" else POS_R_PROPER_NAME
            else:
                pos_r = POS_R_NOUN
        elif p1 == "代名詞":
            pos_r = POS_R_PRONOUN
            flags = FLAG_JIRITSU | FLAG_PREDICT
        elif p1 == "副詞可能":
            pos_r = POS_R_NOUN
            flags = FLAG_JIRITSU | FLAG_PREDICT
        elif p1 == "接尾":
            if p2 == "助数詞":
                pos_r = POS_R_COUNTER
                flags = FLAG_JIRITSU
            elif p2 == "サ変接続":
                pos_r = POS_R_SAHEN_NOUN
                flags = FLAG_JIRITSU
            elif p2 == "形容動詞語幹":
                pos_r = POS_R_ADJ_VERB
                flags = FLAG_JIRITSU
            elif p2 in ("一般", "副詞可能", "地域", "人名"):
                pos_r = POS_R_NOUN
                flags = FLAG_JIRITSU
            else:
                return []
            # Suffixes should not overpower true independent words in standalone clauses
            suffix_penalty = -220 if len(yomi) == 1 else -120
            freq = cost_to_freq(cost, bonus=suffix_penalty)
            out.append((yomi, cand, WNN_POS_LEFT_DEFAULT, pos_r, freq, flags))
            return out
        elif p1 == "数":
            pos_r = POS_R_NOUN
            flags = FLAG_JIRITSU | FLAG_PREDICT
        else:
            return []

        bonus = 0
        if yomi == cand and len(yomi) >= 2:
            bonus -= 140
        elif len(yomi) == 1 and p1 in ("一般", "サ変接続") and cand != yomi:
            # Avoid single-char nouns overly splitting multi-char clauses
            bonus -= 40
        if p1 == "固有名詞" and p2 == "人名":
            # Prevent rare surnames/given names (e.g. 知念) from splitting common phrases (e.g. はちねん)
            bonus -= 65
        freq = cost_to_freq(cost, bonus=bonus)
        out.append((yomi, cand, WNN_POS_LEFT_DEFAULT, pos_r, freq, flags))
        return out

    # 2. Verbs (自立, 基本形 -> stem for clause conjugation + full form for prediction)
    if p0 == "動詞" and p1 == "自立" and p5 == "基本形":
        if len(yomi) < 2 or len(cand) < 2:
            return []

        stem_pos_r = None
        cut_len = 1

        if p4 == "五段・カ行イ音便" and yomi.endswith("く") and cand.endswith("く"):
            stem_pos_r = POS_R_V5_K
        elif p4 in ("五段・カ行促音便", "五段・カ行促音便ユク") and yomi.endswith("く") and cand.endswith("く"):
            stem_pos_r = POS_R_V5_KS
        elif p4 in ("五段・ワ行促音便", "五段・ワ行ウ音便") and yomi.endswith("う") and cand.endswith("う"):
            stem_pos_r = POS_R_V5_W
        elif p4 == "五段・ラ行特殊" and yomi.endswith("る") and cand.endswith("る"):
            stem_pos_r = POS_R_V5_RS
        elif p4 == "五段・ラ行" and yomi.endswith("る") and cand.endswith("る"):
            stem_pos_r = POS_R_V5_R
        elif p4 == "五段動詞" and yomi[-1] == cand[-1] and yomi[-1] in V5_ENDING_MAP:
            stem_pos_r = V5_ENDING_MAP[yomi[-1]]
        elif p4 in ("一段", "一段・クレル") and yomi.endswith("る") and cand.endswith("る"):
            prev_ch = yomi[-2]
            stem_pos_r = POS_R_V1_I if prev_ch in I_DAN else POS_R_V1_E
        elif p4 == "サ変・スル" and yomi.endswith("する") and cand.endswith("する") and len(yomi) >= 3 and len(cand) >= 3:
            stem_pos_r = POS_R_SAHEN_SURU
            cut_len = 2
        elif p4 == "サ変・−ズル" and yomi.endswith("ずる") and cand.endswith("ずる") and len(yomi) >= 3 and len(cand) >= 3:
            stem_pos_r = POS_R_SAHEN_ZURU
            cut_len = 2

        freq = cost_to_freq(cost, bonus=20)
        if stem_pos_r is not None:
            stem_yomi = yomi[:-cut_len]
            stem_cand = cand[:-cut_len]
            if stem_yomi and stem_cand:
                out.append((stem_yomi, stem_cand, WNN_POS_LEFT_DEFAULT, stem_pos_r, freq, FLAG_JIRITSU))

        # Full dictionary form for prediction (e.g. たべる -> 食べる, かく -> 書く)
        if cost <= 7200:
            out.append((yomi, cand, WNN_POS_LEFT_DEFAULT, POS_R_NOUN, cost_to_freq(cost), FLAG_PREDICT))
        return out

    # 3. Adjectives (自立, 基本形 -> stem for conjugation + full form for prediction)
    if p0 == "形容詞" and p1 == "自立" and p5 == "基本形":
        if len(yomi) >= 2 and len(cand) >= 2 and yomi.endswith("い") and cand.endswith("い"):
            stem_yomi = yomi[:-1]
            stem_cand = cand[:-1]
            if p4 == "形容詞・イ段" or stem_yomi.endswith("し"):
                stem_pos_r = POS_R_ADJ_I
            elif stem_yomi[-1] in A_DAN:
                stem_pos_r = POS_R_ADJ_A
            else:
                stem_pos_r = POS_R_ADJ_UO
            freq = cost_to_freq(cost, bonus=20)
            out.append((stem_yomi, stem_cand, WNN_POS_LEFT_DEFAULT, stem_pos_r, freq, FLAG_JIRITSU))
            if cost <= 7500:
                out.append((yomi, cand, WNN_POS_LEFT_DEFAULT, POS_R_NOUN, cost_to_freq(cost), FLAG_PREDICT))
        return out

    # 4. Adverbs, Conjunctions, Adnominals, Interjections
    if p0 == "副詞":
        pos_r = POS_R_ADVERB_FZK if p1 == "助詞類接続" else POS_R_ADVERB
        out.append((yomi, cand, WNN_POS_LEFT_DEFAULT, pos_r, cost_to_freq(cost, bonus=15), FLAG_JIRITSU | FLAG_PREDICT))
        return out
    if p0 == "接続詞":
        out.append((yomi, cand, WNN_POS_LEFT_DEFAULT, POS_R_CONJUNCTION, cost_to_freq(cost, bonus=15), FLAG_JIRITSU | FLAG_PREDICT))
        return out
    if p0 == "連体詞":
        out.append((yomi, cand, WNN_POS_LEFT_DEFAULT, POS_R_RENTAISI, cost_to_freq(cost, bonus=15), FLAG_JIRITSU | FLAG_PREDICT))
        return out
    if p0 == "感動詞":
        out.append((yomi, cand, WNN_POS_LEFT_DEFAULT, POS_R_INTERJECTION, cost_to_freq(cost, bonus=10), FLAG_JIRITSU | FLAG_PREDICT))
        return out

    return []


# Curated everyday smartphone phrases & modern vocabulary to guarantee high-quality top-1 predictions
MODERN_BOOST_WORDS = [
    ("おはよう", "おはよう", POS_R_INTERJECTION, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("おはようございます", "おはようございます", POS_R_INTERJECTION, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("こんにちは", "こんにちは", POS_R_INTERJECTION, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("こんばんは", "こんばんは", POS_R_INTERJECTION, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("ありがとう", "ありがとう", POS_R_INTERJECTION, 930, FLAG_JIRITSU | FLAG_PREDICT),
    ("ありがとうございます", "ありがとうございます", POS_R_INTERJECTION, 940, FLAG_JIRITSU | FLAG_PREDICT),
    ("ありがとうございました", "ありがとうございました", POS_R_INTERJECTION, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("よろしく", "よろしく", POS_R_ADVERB, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("よろしくおねがいします", "よろしくお願いします", POS_R_INTERJECTION, 940, FLAG_JIRITSU | FLAG_PREDICT),
    ("よろしくおねがいいたします", "よろしくお願いいたします", POS_R_INTERJECTION, 930, FLAG_JIRITSU | FLAG_PREDICT),
    ("おつかれさま", "お疲れ様", POS_R_NOUN, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("おつかれさまです", "お疲れ様です", POS_R_INTERJECTION, 935, FLAG_JIRITSU | FLAG_PREDICT),
    ("おつかれさまでした", "お疲れ様でした", POS_R_INTERJECTION, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("すみません", "すみません", POS_R_INTERJECTION, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("ごめんなさい", "ごめんなさい", POS_R_INTERJECTION, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("もうしわけありません", "申し訳ありません", POS_R_INTERJECTION, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("りょうかい", "了解", POS_R_SAHEN_NOUN, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("りょうかいです", "了解です", POS_R_INTERJECTION, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("しょうちしました", "承知しました", POS_R_INTERJECTION, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("かしこまりました", "かしこまりました", POS_R_INTERJECTION, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("おねがいします", "お願いします", POS_R_INTERJECTION, 930, FLAG_JIRITSU | FLAG_PREDICT),
    ("おせわになっております", "お世話になっております", POS_R_INTERJECTION, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("おやすみ", "おやすみ", POS_R_INTERJECTION, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("おやすみなさい", "おやすみなさい", POS_R_INTERJECTION, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("ただいま", "ただいま", POS_R_INTERJECTION, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("おかえり", "おかえり", POS_R_INTERJECTION, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("いってきます", "行ってきます", POS_R_INTERJECTION, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("いってらっしゃい", "行ってらっしゃい", POS_R_INTERJECTION, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("すまほ", "スマホ", POS_R_NOUN, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("すまーとふぉん", "スマートフォン", POS_R_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("あぷり", "アプリ", POS_R_NOUN, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("あんどろいど", "Android", POS_R_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("あいふぉん", "iPhone", POS_R_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("らいん", "LINE", POS_R_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("わいふぁい", "Wi-Fi", POS_R_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("ぶるーとぅーす", "Bluetooth", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("ばってりー", "バッテリー", POS_R_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("じゅうでん", "充電", POS_R_SAHEN_NOUN, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("めーる", "メール", POS_R_SAHEN_NOUN, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("ろぐいん", "ログイン", POS_R_SAHEN_NOUN, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("ぱすわーど", "パスワード", POS_R_NOUN, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("あかうんと", "アカウント", POS_R_NOUN, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("あっぷでーと", "アップデート", POS_R_SAHEN_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("だうんろーど", "ダウンロード", POS_R_SAHEN_NOUN, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("いんすとーる", "インストール", POS_R_SAHEN_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("すくりーんしょっと", "スクリーンショット", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("すくしょ", "スクショ", POS_R_SAHEN_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("てれわーく", "テレワーク", POS_R_SAHEN_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("りもーとわーく", "リモートワーク", POS_R_SAHEN_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("おんらいん", "オンライン", POS_R_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("おふらいん", "オフライン", POS_R_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("きゃっしゅれす", "キャッシュレス", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("れいわ", "令和", POS_R_NOUN, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("へいせい", "平成", POS_R_NOUN, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("しょうわ", "昭和", POS_R_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("せいせいあい", "生成AI", POS_R_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("えーあい", "AI", POS_R_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("ちゃっと", "チャット", POS_R_SAHEN_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("ぎっとはぶ", "GitHub", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("ぷろぐらみんぐ", "プログラミング", POS_R_SAHEN_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("えんじにあ", "エンジニア", POS_R_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("がらけー", "ガラケー", POS_R_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("がらほ", "ガラホ", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("てんきー", "テンキー", POS_R_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("とぐる", "トグル", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("ふりっく", "フリック", POS_R_SAHEN_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("へんかん", "変換", POS_R_SAHEN_NOUN, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("よそくへんかん", "予測変換", POS_R_SAHEN_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("だいじょうぶ", "大丈夫", POS_R_ADJ_VERB, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("ほんとう", "本当", POS_R_ADJ_VERB, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("ほんとに", "本当に", POS_R_ADVERB, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("ほんとうに", "本当に", POS_R_ADVERB, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("ちょっと", "ちょっと", POS_R_ADVERB, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("やっぱり", "やっぱり", POS_R_ADVERB, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("やはり", "やはり", POS_R_ADVERB, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("これから", "これから", POS_R_ADVERB, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("いまから", "今から", POS_R_ADVERB, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("きょう", "今日", POS_R_NOUN, 930, FLAG_JIRITSU | FLAG_PREDICT),
    ("あした", "明日", POS_R_NOUN, 930, FLAG_JIRITSU | FLAG_PREDICT),
    ("きのう", "昨日", POS_R_NOUN, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("あさって", "明後日", POS_R_NOUN, 890, FLAG_JIRITSU | FLAG_PREDICT),
    ("おととい", "一昨日", POS_R_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("こんしゅう", "今週", POS_R_NOUN, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("らいしゅう", "来週", POS_R_NOUN, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("せんしゅう", "先週", POS_R_NOUN, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("こんげつ", "今月", POS_R_NOUN, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("らいげつ", "来月", POS_R_NOUN, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("せんげつ", "先月", POS_R_NOUN, 900, FLAG_JIRITSU | FLAG_PREDICT),
    ("ことし", "今年", POS_R_NOUN, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("らいねん", "来年", POS_R_NOUN, 920, FLAG_JIRITSU | FLAG_PREDICT),
    ("きょねん", "去年", POS_R_NOUN, 910, FLAG_JIRITSU | FLAG_PREDICT),
    ("おつかれ", "お疲れ", POS_R_NOUN, 905, FLAG_JIRITSU | FLAG_PREDICT),
    ("おくれ", "遅れ", POS_R_V1_E, 900, FLAG_JIRITSU),
    ("おくれる", "遅れる", POS_R_NOUN, 880, FLAG_PREDICT),
    ("いちじ", "1時", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("にじ", "2時", POS_R_NOUN, 850, FLAG_JIRITSU | FLAG_PREDICT),
    ("さんじ", "3時", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("よじ", "4時", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("ごじ", "5時", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("ろくじ", "6時", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("しちじ", "7時", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("はちじ", "8時", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("くじ", "9時", POS_R_NOUN, 880, FLAG_JIRITSU | FLAG_PREDICT),
    ("くじ", "九時", POS_R_NOUN, 840, FLAG_JIRITSU | FLAG_PREDICT),
    ("じゅうじ", "10時", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("じゅういちじ", "11時", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("じゅうにじ", "12時", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("いちねん", "一年", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
    ("にねん", "二年", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("さんねん", "三年", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("よねん", "四年", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("ごねん", "五年", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("ろくねん", "六年", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("ななねん", "七年", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("はちねん", "八年", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("きゅうねん", "九年", POS_R_NOUN, 860, FLAG_JIRITSU | FLAG_PREDICT),
    ("じゅうねん", "十年", POS_R_NOUN, 870, FLAG_JIRITSU | FLAG_PREDICT),
]


def build_dictionary(mozc_dir: str, out_path: str, max_entries: int, max_cost: int, proper_max_cost: int):
    id_desc = load_id_def(mozc_dir)
    suggestion_blocked = load_suggestion_filter(mozc_dir)

    # Deduplicate by (yomi, cand, posR) keeping highest freq and merged flags
    # Key: (yomi, cand, posR) -> [posL, freq, flags]
    merged = {}

    def add_entry(yomi, cand, pos_l, pos_r, freq, flags):
        if not yomi or not cand:
            return
        if len(yomi) > 30 or len(cand) > 40:
            return
        yb = yomi.encode("utf-8")
        cb = cand.encode("utf-8")
        if len(yb) > 250 or len(cb) > 250:
            return
        if cand in suggestion_blocked:
            flags &= ~FLAG_PREDICT
        key = (yomi, cand, pos_r)
        cur = merged.get(key)
        if cur is None:
            merged[key] = [pos_l, freq, flags]
        else:
            if freq > cur[1]:
                cur[1] = freq
            cur[2] |= flags

    # 1. Process Mozc OSS dictionaries
    dic_files = sorted(glob.glob(os.path.join(mozc_dir, "dictionary*.txt")))
    if not dic_files:
        raise FileNotFoundError(f"No dictionary*.txt found in {mozc_dir}")

    raw_count = 0
    for path in dic_files:
        with open(path, encoding="utf-8") as f:
            for line in f:
                parts = line.rstrip("\n").split("\t")
                if len(parts) < 5:
                    continue
                yomi, lid_s, rid_s, cost_s, cand = parts[0], parts[1], parts[2], parts[3], parts[4]
                raw_count += 1
                if not HIRAGANA_YOMI_RE.match(yomi):
                    continue
                cost = int(cost_s)
                if cost > max_cost:
                    continue
                rid = int(rid_s)
                pos_fields = id_desc.get(rid)
                if not pos_fields:
                    continue
                # Tighter cost threshold for proper nouns to avoid bloating with obscure names
                if pos_fields[0] == "名詞" and pos_fields[1] == "固有名詞" and cost > proper_max_cost:
                    continue

                for ey, ec, pl, pr, fr, fl in classify_mozc_entry(yomi, cand, cost, pos_fields):
                    add_entry(ey, ec, pl, pr, fr, fl)

    # 2. Add Mozc reading_correction.tsv (misreading -> intended word, prediction-only with moderate score)
    rc_path = os.path.join(mozc_dir, "reading_correction.tsv")
    rc_count = 0
    if os.path.exists(rc_path):
        with open(rc_path, encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if not line or line.startswith("#"):
                    continue
                parts = line.split("\t")
                if len(parts) >= 2:
                    word, err_yomi = parts[0], parts[1]
                    if HIRAGANA_YOMI_RE.match(err_yomi):
                        add_entry(
                            err_yomi,
                            word,
                            WNN_POS_LEFT_DEFAULT,
                            POS_R_NOUN,
                            460,
                            FLAG_PREDICT | FLAG_READING_CORRECTION,
                        )
                        rc_count += 1

    # 3. Add curated everyday smartphone phrases & modern vocabulary
    for yomi, cand, pos_r, freq, flags in MODERN_BOOST_WORDS:
        add_entry(yomi, cand, WNN_POS_LEFT_DEFAULT, pos_r, freq, flags)

    print(f"Scanned {raw_count} Mozc rows + {rc_count} reading corrections -> {len(merged)} unique entries")

    # Trim to max_entries by prioritizing non-proper / higher frequency entries
    items = []
    for (yomi, cand, pos_r), (pos_l, freq, flags) in merged.items():
        # Slight tie-break preference for core non-proper vocabulary
        rank_score = freq + (40 if (flags & FLAG_PROPER) == 0 else 0) + (30 if (flags & FLAG_READING_CORRECTION) else 0)
        items.append((rank_score, yomi, cand, pos_l, pos_r, freq, flags))

    if len(items) > max_entries:
        items.sort(key=lambda x: -x[0])
        items = items[:max_entries]
        print(f"Trimmed to top {len(items)} entries (min rank_score={items[-1][0]})")

    # Group by yomi
    by_yomi = collections.defaultdict(list)
    for _, yomi, cand, pos_l, pos_r, freq, flags in items:
        by_yomi[yomi].append((cand, pos_l, pos_r, freq, flags))

    # Sort yomi keys by UTF-8 unsigned byte order (exact binary-search order in Java!)
    sorted_yomis = sorted(by_yomi.keys(), key=lambda s: s.encode("utf-8"))

    # String pool with deduplication
    str_offsets = {}
    str_pool = bytearray()

    def intern_str(s: str):
        b = s.encode("utf-8")
        off = str_offsets.get(b)
        if off is None:
            off = len(str_pool)
            str_offsets[b] = off
            str_pool.extend(b)
        return off, len(b)

    yomi_index_buf = bytearray()
    entries_buf = bytearray()
    norm_to_yomi_ids = collections.defaultdict(list)

    entry_cursor = 0
    for yomi_id, yomi in enumerate(sorted_yomis):
        elist = by_yomi[yomi]
        # Sort candidates within same yomi by freq DESC, then cand
        elist.sort(key=lambda e: (-e[3], e[0]))
        if len(elist) > 65535:
            elist = elist[:65535]

        y_off, y_len = intern_str(yomi)
        yomi_index_buf.extend(struct.pack(">IHHI", y_off, y_len, len(elist), entry_cursor))

        has_predict = False
        for cand, pos_l, pos_r, freq, flags in elist:
            c_off, c_len = intern_str(cand)
            entries_buf.extend(struct.pack(">IBBHHH", c_off, c_len, flags, pos_l, pos_r, freq))
            if flags & FLAG_PREDICT:
                has_predict = True
            entry_cursor += 1

        if has_predict:
            norm = normalize_12key_yomi(yomi)
            norm_to_yomi_ids[norm].append(yomi_id)

    sorted_norms = sorted(norm_to_yomi_ids.keys(), key=lambda s: s.encode("utf-8"))
    norm_index_buf = bytearray()
    norm_ids_buf = bytearray()
    norm_cursor = 0
    for norm in sorted_norms:
        yids = norm_to_yomi_ids[norm]
        if len(yids) > 65535:
            yids = yids[:65535]
        n_off, n_len = intern_str(norm)
        norm_index_buf.extend(struct.pack(">IHHI", n_off, n_len, len(yids), norm_cursor))
        for yid in yids:
            norm_ids_buf.extend(struct.pack(">I", yid))
        norm_cursor += len(yids)

    header_size = 36
    yomi_table_offset = header_size
    entry_table_offset = yomi_table_offset + len(yomi_index_buf)
    norm_table_offset = entry_table_offset + len(entries_buf)
    norm_ids_offset = norm_table_offset + len(norm_index_buf)
    string_pool_offset = norm_ids_offset + len(norm_ids_buf)

    header = struct.pack(
        ">4sIIIIIIII",
        b"NWGD",
        1,
        len(sorted_yomis),
        entry_cursor,
        len(sorted_norms),
        entry_table_offset,
        norm_table_offset,
        norm_ids_offset,
        string_pool_offset,
    )

    os.makedirs(os.path.dirname(os.path.abspath(out_path)), exist_ok=True)
    with open(out_path, "wb") as f:
        f.write(header)
        f.write(yomi_index_buf)
        f.write(entries_buf)
        f.write(norm_index_buf)
        f.write(norm_ids_buf)
        f.write(str_pool)

    total_size = os.path.getsize(out_path)
    print(f"Wrote {out_path}:")
    print(f"  yomis={len(sorted_yomis)}, entries={entry_cursor}, norm_buckets={len(sorted_norms)}")
    print(f"  yomi_index={len(yomi_index_buf)/1024:.1f}KB, entries={len(entries_buf)/1024:.1f}KB, "
          f"norm={((len(norm_index_buf)+len(norm_ids_buf))/1024):.1f}KB, strings={len(str_pool)/1024:.1f}KB")
    print(f"  TOTAL={total_size/1024/1024:.2f} MB ({total_size} bytes)")


def main():
    parser = argparse.ArgumentParser(description="Build nicoWnnG sys_dic_ja.bin from Mozc OSS dictionary")
    parser.add_argument("--mozc-dir", required=True, help="Path to mozc/src/data/dictionary_oss")
    parser.add_argument("--out", required=True, help="Output path for sys_dic_ja.bin")
    parser.add_argument("--max-entries", type=int, default=160000, help="Maximum dictionary entries")
    parser.add_argument("--max-cost", type=int, default=8200, help="Maximum Mozc cost for general entries")
    parser.add_argument("--proper-max-cost", type=int, default=6500, help="Maximum Mozc cost for proper nouns")
    args = parser.parse_args()
    build_dictionary(args.mozc_dir, args.out, args.max_entries, args.max_cost, args.proper_max_cost)


if __name__ == "__main__":
    main()
