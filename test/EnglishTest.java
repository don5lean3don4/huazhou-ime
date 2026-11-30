import com.huazhou.ime.English;
import java.util.List;

public class EnglishTest {
    public static void main(String[] args) {
        List<String> top = English.top(6);
        if (top.size() != 6) throw new AssertionError("top size " + top.size());
        List<String> th = English.suggest("th");
        if (th.isEmpty()) throw new AssertionError("th empty");
        for (String w : th) {
            if (!w.startsWith("th")) throw new AssertionError("bad prefix " + w);
        }
        List<String> none = English.suggest("zzzz");
        if (!none.isEmpty()) throw new AssertionError("unexpected " + none);
        for (int i = 0; i < top.size(); i++) {
            for (int j = i + 1; j < top.size(); j++) {
                if (top.get(i).equals(top.get(j))) throw new AssertionError("dup");
            }
        }
        System.out.println("top=" + top + " th=" + th);
        System.out.println("ENGLISH TESTS PASSED");
    }
}
