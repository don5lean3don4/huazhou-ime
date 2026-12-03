package com.huazhou.ime;

import java.util.ArrayList;
import java.util.List;

/** 本地常用英语词表，只做前缀联想，不联网。 */
public final class English {

    private English() {
    }

    /** 按大致常用程度排的常见词，前 100 多个足够日常短句。 */
    public static final String[] COMMON = {
            "the", "be", "to", "of", "and", "a", "in", "that",
            "have", "i", "it", "for", "not", "on", "with", "he",
            "as", "you", "do", "at", "this", "but", "his", "by",
            "from", "they", "we", "say", "her", "she", "or", "an",
            "will", "my", "one", "all", "would", "there", "their", "what",
            "so", "up", "out", "if", "about", "who", "get", "which",
            "go", "me", "when", "make", "can", "like", "time", "no",
            "just", "him", "know", "take", "people", "into", "year", "your",
            "good", "some", "could", "them", "see", "other", "than", "then",
            "now", "look", "only", "come", "over", "think", "also", "back",
            "after", "use", "two", "how", "our", "work", "first", "well",
            "way", "even", "new", "want", "because", "any", "these", "give",
            "day", "most", "us", "is", "are", "was", "were", "been",
            "has", "had", "did", "does", "doing", "done", "hello", "hi",
            "thanks", "thank", "please", "sorry", "yes", "ok", "okay", "great",
            "goodbye", "bye", "welcome", "today", "tomorrow", "yesterday", "morning", "night",
            "water", "food", "home", "house", "school", "friend", "family", "mother",
            "father", "brother", "sister", "child", "children", "book", "phone", "computer",
            "message", "email", "name", "number", "address", "city", "country", "world",
            "help", "need", "love", "happy", "fine", "nice", "bad", "big",
            "small", "more", "very", "really", "maybe", "sure", "right", "left",
            "next", "last", "again", "before", "still", "here", "where", "why",
            "while", "much", "many", "little", "long", "short", "high", "low",
            "early", "late", "keep", "let", "put", "run", "walk", "talk",
            "read", "write", "send", "call", "buy", "pay", "open", "close",
            "start", "stop", "wait", "play", "watch", "eat", "drink", "sleep",
            "live", "office", "hotel", "station", "airport", "market", "shop", "restaurant",
            "english", "chinese", "language", "word", "sentence", "question", "answer", "problem",
            "idea", "thing", "life", "money", "price", "free", "application", "app",
            "data", "network", "browser", "search", "click", "install", "version", "system",
            "device", "screen", "keyboard", "battery", "charge", "camera", "picture", "video",
            "music", "movie", "news", "weather", "map", "direction", "ticket", "train",
            "bus", "car", "bike", "travel", "room", "order", "delivery", "customer",
            "service", "discount", "payment", "cash", "card", "bank", "meeting", "project",
            "team", "manager", "business", "store", "coffee", "tea", "breakfast", "lunch",
            "dinner", "afternoon", "evening", "week", "month", "holiday", "birthday", "best",
            "better", "fast", "slow", "easy", "hard", "busy", "understand", "remember",
            "forget", "learn", "teach", "speak", "listen", "study", "drive", "sell",
            "receive", "meet", "visit", "return", "leave", "arrive", "find", "lose",
            "tell", "ask", "congratulations", "luck", "safe", "danger", "careful", "quiet",
            "loud", "clean", "dirty", "hot", "cold", "warm", "cool", "dry",
            "wet", "light", "dark", "full", "empty", "same", "different", "important",
            "possible", "impossible", "ready", "tired", "hungry", "thirsty", "beautiful", "difficult",
            "simple", "strong", "weak", "healthy", "sick", "doctor", "medicine", "hospital",
            "police", "fire", "passport", "menu", "delicious", "taste", "conversation", "dictionary",
            "pronunciation", "translate", "translation", "practice", "example", "paragraph", "mistake", "correct",
            "typing", "input", "meaning", "explain", "repeat", "improve", "flight", "gate",
            "boarding", "luggage", "suitcase", "visa", "platform", "subway", "taxi", "driver",
            "route", "distance", "corner", "north", "south", "east", "west", "near",
            "far", "inside", "outside", "entrance", "exit", "floor", "elevator", "stairs",
            "postcode", "location", "journey", "schedule", "timetable", "appointment", "calendar", "deadline",
            "delay", "traffic", "reservation", "booking", "checkin", "checkout", "reception", "key",
            "bed", "shower", "snack", "beer", "juice", "soup", "rice", "noodle",
            "bread", "meat", "fish", "chicken", "beef", "pork", "vegetable", "fruit",
            "apple", "banana", "orange", "egg", "milk", "sugar", "salt", "spicy",
            "sweet", "sour", "bitter", "fresh", "bill", "receipt", "change", "tip",
            "waiter", "waitress", "takeaway", "package", "parcel", "letter", "stamp", "envelope",
            "account", "password", "login", "logout", "register", "profile", "setting", "settings",
            "update", "upgrade", "download", "upload", "uninstall", "delete", "save", "copy",
            "paste", "share", "reply", "forward", "attach", "attachment", "contact", "group",
            "channel", "notification", "voice", "photo", "gallery", "album", "shot", "record",
            "pause", "resume", "volume", "sound", "noise", "silent", "vibrate", "charger",
            "cable", "adapter", "plug", "socket", "power", "wifi", "signal", "online",
            "offline", "internet", "website", "link", "result", "page", "button", "window",
            "folder", "file", "document", "sheet", "slide", "report", "note", "memo",
            "draft", "template", "format", "software", "hardware", "program", "machine", "laptop",
            "desktop", "tablet", "headphone", "speaker", "printer", "scanner", "mouse", "monitor",
            "projector", "conference", "company", "factory", "workshop", "warehouse", "mall", "counter",
            "staff", "worker", "engineer", "nurse", "teacher", "student", "farmer", "cook",
            "salesman", "boss", "colleague", "partner", "task", "plan", "goal", "solution",
            "reason", "opinion", "advice", "support", "quality", "cost", "value", "sale",
            "cheap", "expensive", "wallet", "dollar", "yuan", "budget", "salary", "income",
            "tax", "invoice", "contract", "agreement", "signature", "date", "hour", "minute",
            "second", "midnight", "weekend", "vacation", "festival", "wedding", "party", "gift",
            "present", "parent", "husband", "wife", "son", "daughter", "grandfather", "grandmother",
            "uncle", "aunt", "cousin", "neighbor", "guest", "visitor", "stranger", "person",
            "man", "woman", "boy", "girl", "baby", "age", "wechat", "sad",
            "angry", "afraid", "sleepy", "excited", "bored", "nervous", "proud", "lonely",
            "comfortable", "interested", "surprised", "worried", "relaxed", "hate", "hope", "wish",
            "feel", "believe", "try", "finish", "continue", "hurry", "prepare", "agree",
            "disagree", "accept", "refuse", "allow", "promise", "decide", "choose", "move",
            "stay", "follow", "lead", "join", "invite", "introduce", "apologize", "congratulate",
            "excuse", "forgive", "protect", "rescue", "repair", "fix", "build", "create",
            "design", "draw", "paint", "sing", "dance", "laugh", "cry", "smile",
            "wake", "wash", "rent", "borrow", "lend", "bring", "carry", "hold",
            "throw", "catch", "push", "pull", "turn", "press", "type", "hear",
            "text", "chat", "check", "confirm", "cancel", "reserve", "refund", "exchange",
            "complain", "recommend", "compare", "organize", "manage", "rest", "ride", "fly",
            "swim", "climb", "jump", "fall", "stand", "sit", "lie", "enter",
            "cross", "pass", "reach", "depart", "quick", "sudden", "careless", "dangerous",
            "complex", "useful", "useless", "necessary", "enough", "heavy", "tall", "wide",
            "narrow", "deep", "shallow", "old", "young", "ugly", "pretty", "handsome",
            "cute", "funny", "serious", "rich", "poor", "lucky", "unlucky", "famous",
            "common", "special", "real", "fake", "true", "false", "wrong", "similar",
            "opposite", "whole", "part", "half", "double", "single", "third", "previous",
            "final", "main", "another", "each", "every", "both", "none", "few",
            "less", "least", "several", "too", "quite", "almost", "nearly", "already",
            "yet", "once", "twice", "always", "often", "sometimes", "never", "usually",
            "seldom", "soon", "later", "during", "until", "since", "although", "however",
            "therefore", "perhaps", "probably", "certainly", "surely", "exactly", "actually", "finally",
            "firstly", "secondly", "instead", "otherwise", "anyway", "besides", "moreover"
    };

    /** 常用短句：英文页没有前缀时显示，点一下整句上屏。 */
    public static final String[] PHRASES = {
            "thank you", "good morning", "good afternoon", "good evening", "good night", "how are you", "i am fine", "see you",
            "see you later", "see you tomorrow", "excuse me", "i am sorry", "no problem", "no worries", "you are welcome", "how much",
            "where is it", "i need help", "can you help me", "what is this", "nice to meet you", "have a nice day", "good luck", "take care",
            "on my way", "be right back", "i don't know", "i understand", "of course", "maybe later", "happy birthday", "happy new year",
            "merry christmas", "let's go", "hurry up", "wait a moment", "come here", "i love you", "i miss you", "what happened",
            "are you okay", "that's great", "sounds good", "i agree", "i disagree", "good job", "well done", "congratulations",
            "thank you very much", "please wait", "how have you been", "long time no see", "what do you do", "where are you from", "i am from china", "do you speak english",
            "please speak slowly", "could you repeat that", "i don't understand", "can you say that again", "how do i get there", "how far is it", "how much is this", "i would like this",
            "please give me", "keep the change", "have a safe trip", "get well soon", "see you next time", "let's keep in touch", "i will call you", "send me a message",
            "can i help you", "what is your name", "my name is", "nice weather today", "i am hungry", "i am thirsty", "where is the toilet", "how old are you",
            "i am learning chinese", "please help me", "where are you", "i am here", "i am on the way", "please wait a moment", "can you help me please", "i need a doctor",
            "call the police", "where is the hospital", "where is the station", "how do i get to the airport", "is it far from here", "how long does it take", "which bus should i take", "please take me to this address",
            "i want to book a room", "do you have any rooms", "how much per night", "i would like to check in", "i would like to check out", "can i pay by card", "can i pay by phone", "please give me a receipt",
            "i am just looking", "do you have a bigger size", "do you have another color", "how much discount", "i will take it", "please wrap it up", "can i try it on", "it fits me well",
            "i am not feeling well", "i have a headache", "i have a fever", "i need some medicine", "is there a pharmacy nearby", "please call an ambulance", "i lost my phone", "i lost my passport",
            "please help me find it", "what should i do", "can you speak slower", "please write it down", "what does this mean", "how do you say this in english", "i am still learning", "thank you for your patience",
            "let me think about it", "i will let you know", "keep me updated", "sounds like a plan", "no need to worry", "take your time", "it is up to you", "i am not sure",
            "that makes sense", "i could be wrong", "as far as i know", "by the way", "see you around", "have a good weekend", "enjoy your meal", "drive safely",
            "get home safe", "happy to help", "nice talking to you", "let us stay in touch"
    };

    /** 空前缀给常用词，有前缀时按字母开头匹配，最多 6 个。 */
    public static List<String> suggest(String prefix) {
        ArrayList<String> out = new ArrayList<>();
        String p = prefix == null ? "" : prefix.toLowerCase();
        if (p.isEmpty()) return top(6);
        for (String w : COMMON) {
            if (w.startsWith(p) && !out.contains(w)) {
                out.add(w);
                if (out.size() >= 6) break;
            }
        }
        return out;
    }

    public static List<String> top(int n) {
        ArrayList<String> out = new ArrayList<>();
        for (String w : COMMON) {
            if (!out.contains(w)) {
                out.add(w);
                if (out.size() >= n) break;
            }
        }
        return out;
    }

    /** 没有英文前缀时展示的常用短句，最多 n 条。 */
    public static List<String> topPhrases(int n) {
        ArrayList<String> out = new ArrayList<>();
        for (String p : PHRASES) {
            if (!out.contains(p)) {
                out.add(p);
                if (out.size() >= n) break;
            }
        }
        return out;
    }
}
