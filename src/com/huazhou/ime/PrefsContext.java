package com.huazhou.ime;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用 SharedPreferences 存上下文数据（文件 hz_context），内存里留一份，读的时候不碰磁盘。
 *
 * 键格式（字形里不会出现 |）：
 *   b|上一个|这一个   二元词频
 *   u|字形            单字词频
 *   s|读音|字形       自造词的「连着打了几次」
 *   w|读音|字形       已收录的自造词
 */
public class PrefsContext implements Context {

    private static final String FILE = "hz_context";

    private final SharedPreferences sp;
    private final Map<String, Integer> bigram = new HashMap<>();
    private final Map<String, Integer> hanziBi = new HashMap<>();
    private final Map<String, Integer> unigram = new HashMap<>();
    private final Map<String, Integer> occur = new HashMap<>();
    private final Map<String, Integer> user = new HashMap<>();
    private final Map<String, List<String[]>> followerCache = new HashMap<>();
    private final Map<String, List<String[]>> hanziFollowerCache = new HashMap<>();

    public PrefsContext(android.content.Context ctx) {
        sp = ctx.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE);
        load();
    }

    /** 安装页删除/清空自造词后，输入法重新聚焦时读一次最新数据。 */
    public void reload() {
        bigram.clear();
        hanziBi.clear();
        unigram.clear();
        occur.clear();
        user.clear();
        followerCache.clear();
        hanziFollowerCache.clear();
        load();
    }

    /** 删除一条自造词。 */
    public void removeUserWord(String pron, String glyph) {
        if (pron == null || glyph == null) return;
        String full = pron + "|" + glyph;
        user.remove(full);
        try {
            sp.edit().remove("w|" + full).apply();
        } catch (Exception ignored) {
        }
    }

    /** 清空全部自造词。 */
    public void clearUserWords() {
        try {
            Map<String, ?> all = sp.getAll();
            SharedPreferences.Editor e = sp.edit();
            for (String k : all.keySet()) {
                if (k.startsWith("w|")) e.remove(k);
            }
            e.apply();
        } catch (Exception ignored) {
        }
        user.clear();
    }

    private void load() {
        try {
            Map<String, ?> all = sp.getAll();
            for (Map.Entry<String, ?> e : all.entrySet()) {
                String k = e.getKey();
                Object v = e.getValue();
                if (!(v instanceof Integer) || !k.startsWith("b|") && !k.startsWith("u|")
                        && !k.startsWith("s|") && !k.startsWith("w|") && !k.startsWith("h|")) {
                    continue;
                }
                int n = (Integer) v;
                if (k.startsWith("b|")) bigram.put(k.substring(2), n);
                else if (k.startsWith("h|")) hanziBi.put(k.substring(2), n);
                else if (k.startsWith("u|")) unigram.put(k.substring(2), n);
                else if (k.startsWith("s|")) occur.put(k.substring(2), n);
                else user.put(k.substring(2), n);
            }
        } catch (Exception ignored) {
        }
    }

    private static void put(Map<String, Integer> map, String key, int n) {
        map.put(key, n);
    }

    @Override
    public int bigram(String prev, String cur) {
        if (prev == null || cur == null) return 0;
        Integer v = bigram.get(prev + "|" + cur);
        return v == null ? 0 : v;
    }

    @Override
    public void bumpBigram(String prev, String cur) {
        if (prev == null || cur == null || prev.isEmpty()) return;
        String full = prev + "|" + cur;
        int n = Math.min(9999, or0(bigram.get(full)) + 1);
        put(bigram, full, n);
        followerCache.remove(prev);
        save("b|" + full, n);
    }

    @Override
    public int unigram(String glyph) {
        Integer v = glyph == null ? null : unigram.get(glyph);
        return v == null ? 0 : v;
    }

    @Override
    public void bumpUnigram(String glyph) {
        if (glyph == null || glyph.isEmpty()) return;
        int n = Math.min(9999, or0(unigram.get(glyph)) + 1);
        put(unigram, glyph, n);
        save("u|" + glyph, n);
    }

    @Override
    public List<String[]> followers(String prev) {
        if (prev == null) return Collections.emptyList();
        List<String[]> cached = followerCache.get(prev);
        if (cached != null) return cached;
        List<String[]> out = new ArrayList<>();
        String head = prev + "|";
        for (Map.Entry<String, Integer> e : bigram.entrySet()) {
            if (e.getKey().startsWith(head)) {
                out.add(new String[]{e.getKey().substring(head.length()), String.valueOf(e.getValue())});
            }
        }
        Collections.sort(out, new Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                int x = Integer.parseInt(a[1]);
                int y = Integer.parseInt(b[1]);
                if (x != y) return y - x;
                return a[0].compareTo(b[0]);
            }
        });
        followerCache.put(prev, out);
        return out;
    }

    @Override
    public int hanziBigram(String prev, String cur) {
        if (prev == null || cur == null) return 0;
        Integer v = hanziBi.get(prev + "|" + cur);
        return v == null ? 0 : v;
    }

    @Override
    public void bumpHanziBigram(String prev, String cur) {
        if (prev == null || cur == null || prev.isEmpty() || cur.isEmpty()) return;
        String full = prev + "|" + cur;
        int n = Math.min(9999, or0(hanziBi.get(full)) + 1);
        put(hanziBi, full, n);
        hanziFollowerCache.remove(prev);
        save("h|" + full, n);
    }

    @Override
    public List<String[]> hanziFollowers(String prev) {
        if (prev == null) return Collections.emptyList();
        List<String[]> cached = hanziFollowerCache.get(prev);
        if (cached != null) return cached;
        List<String[]> out = new ArrayList<>();
        String head = prev + "|";
        for (Map.Entry<String, Integer> e : hanziBi.entrySet()) {
            if (e.getKey().startsWith(head)) {
                out.add(new String[]{e.getKey().substring(head.length()), String.valueOf(e.getValue())});
            }
        }
        Collections.sort(out, new Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                int x = Integer.parseInt(a[1]);
                int y = Integer.parseInt(b[1]);
                if (x != y) return y - x;
                return a[0].compareTo(b[0]);
            }
        });
        hanziFollowerCache.put(prev, out);
        return out;
    }

    @Override
    public int occurrence(String pron, String glyph) {
        Integer v = occur.get(pron + "|" + glyph);
        return v == null ? 0 : v;
    }

    @Override
    public void bumpOccurrence(String pron, String glyph) {
        String full = pron + "|" + glyph;
        int n = Math.min(999, or0(occur.get(full)) + 1);
        put(occur, full, n);
        save("s|" + full, n);
    }

    @Override
    public List<String[]> userWords(String firstPron) {
        List<String[]> out = new ArrayList<>();
        boolean all = firstPron == null || firstPron.isEmpty();
        for (Map.Entry<String, Integer> e : user.entrySet()) {
            String key = e.getKey();
            int bar = key.indexOf('|');
            if (bar <= 0) continue;
            String p = key.substring(0, bar);
            String g = key.substring(bar + 1);
            String head = p.indexOf('-') > 0 ? p.substring(0, p.indexOf('-')) : p;
            if (all || head.equals(firstPron)) {
                out.add(new String[]{p, g, String.valueOf(e.getValue())});
            }
        }
        Collections.sort(out, new Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                int x = Integer.parseInt(a[2]);
                int y = Integer.parseInt(b[2]);
                if (x != y) return y - x;
                return a[1].compareTo(b[1]);
            }
        });
        return out;
    }

    @Override
    public void addUserWord(String pron, String glyph) {
        String full = pron + "|" + glyph;
        int n = Math.min(999, or0(user.get(full)) + 1);
        put(user, full, n);
        save("w|" + full, n);
    }

    private static int or0(Integer v) {
        return v == null ? 0 : v;
    }

    private void save(String key, int n) {
        try {
            sp.edit().putInt(key, n).apply();
        } catch (Exception ignored) {
        }
    }
}
