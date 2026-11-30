package com.huazhou.ime;

/** 候选记忆：记录每个候选被选过几次，用来把常用的排到前面。 */
public interface Memory {

    int score(String key);

    void bump(String key);
}
