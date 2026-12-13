import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

public class TextAnalyzer {

    static HashSet<String> stopWords, positiveWords, negativeWords;
    static final String[] ABBREVIATIONS = {"dr", "mr", "mrs", "ms", "prof", "e.g", "i.e", "u.s", "a.m", "p.m"};
    static String readFile(String path) throws IOException {
        return Files.readString(Paths.get(path)).replace("\r", "").replace("\uFEFF", "");
    }

    static HashSet<String> loadWordList(String fileName) {
        try {
            return new HashSet<>(Files.readAllLines(Paths.get("data", fileName)));
        } catch (IOException e) {
            System.out.println("Warning: cannot read data/" + fileName);
            return new HashSet<>();
        }
    }

    // ---------- 2. Sentences ----------
    static boolean isAbbreviation(String text, int dotPos) {
        int start = dotPos;
        while (start > 0 && !Character.isWhitespace(text.charAt(start - 1))) start--;
        String word = cleanWord(text.substring(start, dotPos)).toLowerCase();
        for (String abbr : ABBREVIATIONS) {
            if (abbr.equals(word)) return true;
        }
        return false;
    }

    static ArrayList<String> splitSentences(String text) {
        ArrayList<String> sentences = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '.' && c != '!' && c != '?') continue;
            int end = i + 1;                                   // skip a closing quote: "Stop!"
            while (end < text.length() && "\"')".indexOf(text.charAt(end)) >= 0) end++;
            int next = end;                                    // first letter of the next sentence
            while (next < text.length() && Character.isWhitespace(text.charAt(next))) next++;

            if (end < text.length() && next == end) continue;                    // no space after: 2.5, U.S., ...
            if (c == '.' && i > 0 && text.charAt(i - 1) == '.') continue;        // end of an ellipsis
            if (c == '.' && isAbbreviation(text, i)) continue;                   // Dr. Mr. e.g.
            if (next < text.length() && Character.isLowerCase(text.charAt(next))) continue;
            sentences.add(text.substring(start, end).trim());
            start = end;
        }
        if (!text.substring(start).trim().isEmpty()) sentences.add(text.substring(start).trim());
        return sentences;
    }

    // ---------- 3. Words ----------
    static String cleanWord(String s) {                        // "(Sure.)" -> "Sure"
        int start = 0, end = s.length();
        while (start < end && !Character.isLetterOrDigit(s.charAt(start))) start++;
        while (end > start && !Character.isLetterOrDigit(s.charAt(end - 1))) end--;
        return s.substring(start, end);
    }

    static ArrayList<String> getTokens(String text, boolean wantNumbers) {
        text = text.replace("...", " ").replace("…", " ").replace("—", " ").replace("’", "'");
        ArrayList<String> tokens = new ArrayList<>();
        for (String piece : text.split("\\s+")) {
            String token = cleanWord(piece).toLowerCase();
            if (!token.isEmpty() && Character.isDigit(token.charAt(0)) == wantNumbers) tokens.add(token);
        }
        return tokens;
    }

    static ArrayList<String> getWords(String text) { return getTokens(text, false); }

    static ArrayList<String> getNumbers(String text) { return getTokens(text, true); }

    static double averageWordLength(ArrayList<String> words) {
        int total = 0;
        for (String word : words) total += word.length();
        return words.isEmpty() ? 0 : (double) total / words.size();
    }

    static String longestWord(ArrayList<String> words) {
        String best = "none";
        for (String word : words) if (best.equals("none") || word.length() > best.length()) best = word;
        return best;
    }

    static String shortestWord(ArrayList<String> words) {
        String best = "none";
        for (String word : words) if (best.equals("none") || word.length() < best.length()) best = word;
        return best;
    }

    // ---------- 4. Syllables and readability ----------
    static boolean isVowel(char c) { return "aeiouy".indexOf(c) >= 0; }

    static int countSyllables(String word) {
        int count = 0;
        for (int i = 0; i < word.length(); i++) {              // 1) count groups of vowels
            if (isVowel(word.charAt(i)) && (i == 0 || !isVowel(word.charAt(i - 1)))) count++;
        }
        int n = word.length();
        if (n > 2 && count > 1 && word.endsWith("e") && !isVowel(word.charAt(n - 2))) {   // 2) silent e, but not "table"
            boolean consonantLe = word.charAt(n - 2) == 'l' && !isVowel(word.charAt(n - 3));
            if (!consonantLe) count--;
        }
        if (n > 3 && count > 1 && word.endsWith("ed")) {       // 3) silent ed: "walked", but not "wanted"
            char before = word.charAt(n - 3);
            if (!isVowel(before) && before != 't' && before != 'd') count--;
        }
        return Math.max(1, count);                             // 4) at least 1
    }

    static int countAllSyllables(ArrayList<String> words) {
        int total = 0;
        for (String word : words) total += countSyllables(word);
        return total;
    }

    static double readingEase(int words, int sentences, int syllables) {
        return 206.835 - 1.015 * words / sentences - 84.6 * syllables / words;
    }

    static double gradeLevel(int words, int sentences, int syllables) {
        return 0.39 * words / sentences + 11.8 * syllables / words - 15.59;
    }

    static String readingLevel(double score) {
        if (score >= 90) return "Very Easy";
        if (score >= 80) return "Easy";
        if (score >= 70) return "Fairly Easy";
        if (score >= 60) return "Standard";
        if (score >= 50) return "Fairly Difficult";
        if (score >= 30) return "Difficult";
        return "Very Difficult";
    }

    // ---------- 5. Keywords and phrases ----------
    static ArrayList<String> removeStopWords(ArrayList<String> words) {
        ArrayList<String> result = new ArrayList<>();
        for (String word : words) if (!stopWords.contains(word)) result.add(word);
        return result;
    }

    static ArrayList<String> makePhrases(ArrayList<String> sentences, int n) {
        ArrayList<String> phrases = new ArrayList<>();
        for (String sentence : sentences) {                    // one sentence at a time: no phrase crosses a sentence end
            ArrayList<String> words = removeStopWords(getWords(sentence));
            for (int i = 0; i + n <= words.size(); i++) {
                phrases.add("\"" + String.join(" ", words.subList(i, i + n)) + "\"");
            }
        }
        return phrases;
    }

    static String topItems(ArrayList<String> items, int n, int minCount) {
        TreeMap<String, Integer> counts = new TreeMap<>();     // TreeMap: alphabetical order for equal counts
        for (String item : items) counts.put(item, counts.getOrDefault(item, 0) + 1);
        ArrayList<String> parts = new ArrayList<>();
        for (int round = 0; round < n; round++) {
            String best = null;
            for (String key : counts.keySet()) if (best == null || counts.get(key) > counts.get(best)) best = key;
            if (best == null || counts.get(best) < minCount) break;
            parts.add(best + " (" + counts.get(best) + ")");
            counts.remove(best);
        }
        return parts.isEmpty() ? "None" : String.join(", ", parts);
    }

    // ---------- 6. Sentiment ----------
    static boolean isNegation(String w) {
        return w.equals("not") || w.equals("never") || w.equals("no") || w.equals("hardly") || w.equals("cannot") || w.endsWith("n't");
    }

    static String sentimentSection(String text) {
        ArrayList<String> positive = new ArrayList<>(), negative = new ArrayList<>();
        int score = 0;
        for (String sentence : splitSentences(text)) {         // a negation never jumps to the next sentence
            ArrayList<String> words = getWords(sentence);
            for (int i = 0; i < words.size(); i++) {
                int value = 0;
                if (positiveWords.contains(words.get(i))) value = 1;
                if (negativeWords.contains(words.get(i))) value = -1;
                if (value == 0) continue;
                int negator = -1;                              // look back up to 2 words
                if (i >= 1 && isNegation(words.get(i - 1))) negator = i - 1;
                else if (i >= 2 && isNegation(words.get(i - 2))) negator = i - 2;
                String shown = words.get(i);
                if (negator >= 0) {
                    value = -value;
                    shown = String.join(" ", words.subList(negator, i + 1));
                }
                String signal = "\"" + shown + "\" (" + (value > 0 ? "+1" : "-1") + (negator >= 0 ? ", negated" : "") + ")";
                if (value > 0) positive.add(signal); else negative.add(signal);
                score += value;
            }
        }
        String label = score > 0 ? "POSITIVE" : (score < 0 ? "NEGATIVE" : "NEUTRAL");
        return "\n--- 4. SENTIMENT & TONE ANALYSIS ---\n"
                + "Positive Signals: " + (positive.isEmpty() ? "None" : String.join(", ", positive)) + "\n"
                + "Negative Signals: " + (negative.isEmpty() ? "None" : String.join(", ", negative)) + "\n"
                + "Net Sentiment Score: " + (score > 0 ? "+" : "") + score + " (" + label + ").\n";
    }

    // ---------- 7. KWIC ----------
    static void kwic(ArrayList<String> words, String target) {
        int found = 0;
        for (int i = 0; i < words.size(); i++) {
            if (!words.get(i).equals(target)) continue;
            String before = String.join(" ", words.subList(Math.max(0, i - 4), i));
            String after = String.join(" ", words.subList(i + 1, Math.min(words.size(), i + 5)));
            System.out.println(++found + ". " + before + " [" + target + "] " + after);
        }
        if (found == 0) System.out.println("\"" + target + "\" was not found.");
    }

    // ---------- 8. Report ----------
    static String f2(double number) { return String.format(Locale.US, "%.2f", number); }

    static String row(String label, Object value, String suffix) {
        return String.format("%-26s %5s%s\n", label, value, suffix);
    }

    static String structureSection(String text) {
        ArrayList<String> words = getWords(text), numbers = getNumbers(text);
        int sentences = splitSentences(text).size();
        String first = String.join(", ", numbers.subList(0, Math.min(5, numbers.size())));
        String s = "--- 1. STRUCTURAL METRICS ---\n";
        s += row("Characters (with spaces):", text.length(), "");
        s += row("Characters (no spaces):", text.replaceAll("\\s", "").length(), "");
        s += row("Alphabetic Words:", words.size(), "");
        s += row("Numeric Tokens:", numbers.size(), numbers.isEmpty() ? "" : " (" + first + ")");
        s += row("Sentences:", sentences, "");
        if (sentences > 0) s += row("Avg. Sentence Length:", f2((double) words.size() / sentences), " words");
        return s;
    }

    static String readabilitySection(String text) {
        ArrayList<String> words = getWords(text);
        int sentences = splitSentences(text).size(), syllables = countAllSyllables(words);
        String s = "\n--- 2. READABILITY & VOCABULARY ---\n";
        s += row("Estimated Syllables:", syllables, "");
        if (!words.isEmpty()) {                                // empty text: no division by zero
            double ease = readingEase(words.size(), sentences, syllables);
            s += row("Flesch Reading Ease:", f2(ease), " / 100 (" + readingLevel(ease) + ")");
            s += row("Flesch-Kincaid Grade:", f2(gradeLevel(words.size(), sentences, syllables)), "");
        }
        int unique = new HashSet<>(words).size();
        s += row("Unique Words:", unique, "");
        if (!words.isEmpty()) s += row("Vocabulary Richness (TTR):", f2(100.0 * unique / words.size()), "%");
        return s;
    }

    static String keywordSection(String text) {
        ArrayList<String> sentences = splitSentences(text);
        String s = "\n--- 3. TOP KEYWORDS & PHRASES (EXCLUDING STOP-WORDS) ---\n";
        s += String.format("%-14s%s\n", "Top Words:", topItems(removeStopWords(getWords(text)), 5, 1));
        s += String.format("%-14s%s\n", "Top 2-Grams:", topItems(makePhrases(sentences, 2), 5, 2));
        s += String.format("%-14s%s\n", "Top 3-Grams:", topItems(makePhrases(sentences, 3), 5, 2));
        return s;
    }

    static String buildReport(String fileName, String text) {
        return "=== TEXT ANALYSIS REPORT ===\nSource File: " + fileName + "\n\n"
                + structureSection(text) + readabilitySection(text) + keywordSection(text) + sentimentSection(text);
    }

    static void saveReport(String fileName, String text) {
        String report = buildReport(Paths.get(fileName).getFileName().toString(), text);
        try {
            Files.writeString(Paths.get("analysis_report.txt"), report);
            System.out.println(report + "\nSaved to analysis_report.txt");
        } catch (IOException e) {
            System.out.println("Cannot save the report.");
        }
    }

    // ---------- 9. Tests ----------
    static void runTests() {
        int total = 0, passed = 0;
        try {
            while (Files.exists(Paths.get(String.format("tests/input_%02d.txt", total + 1)))) {
                total++;
                String name = String.format("input_%02d.txt", total);
                String expected = readFile("tests/" + name.replace("input", "output")).trim();
                boolean ok = buildReport(name, readFile("tests/" + name).trim()).trim().equals(expected);
                if (ok) passed++;
                System.out.println((ok ? "PASS  " : "FAIL  ") + name);
            }
        } catch (IOException e) {
            System.out.println("Cannot read a test file.");
        }
        System.out.println(total == 0 ? "No tests found. Run from the project folder." : passed + " / " + total + " tests passed");
    }

    // ---------- 10. Menu ----------
    static String ask(Scanner input, String question) {
        System.out.print(question);
        return input.hasNextLine() ? input.nextLine().trim() : "0";
    }

    static void printMenu() {
        System.out.println("\n========= TEXT ANALYZER =========\n 1. Total word count\n 2. Unique word count\n 3. Average word length"
                + "\n 4. Sentence count\n 5. Most frequent words\n 6. Longest word\n 7. Shortest word"
                + "\n 8. Custom: reading time and speaking time\n 9. Full report (saved to analysis_report.txt)"
                + "\n10. KWIC: word in context\n11. Run all tests\n 0. Exit");
    }

    public static void main(String[] args) {
        stopWords = loadWordList("stopwords.txt");
        positiveWords = loadWordList("positive.txt");
        negativeWords = loadWordList("negative.txt");
        Scanner input = new Scanner(System.in);

        String fileName = "", text = null;
        while (text == null) {                                 // ask until the file can be read
            fileName = ask(input, "Enter the path of the text file (0 = exit): ").replace("\"", "");
            if (fileName.equals("0")) return;
            try {
                text = readFile(fileName).trim();
            } catch (IOException e) {
                System.out.println("Cannot read this file. Try again.");
            }
        }
        ArrayList<String> words = getWords(text);
        ArrayList<String> sentences = splitSentences(text);

        while (true) {
            printMenu();
            String choice = ask(input, "Your choice: ");
            System.out.println();
            switch (choice) {
                case "1": System.out.println("Total words: " + words.size()); break;
                case "2": System.out.println("Unique words: " + new HashSet<>(words).size()); break;
                case "3": System.out.println("Average word length: " + f2(averageWordLength(words)) + " letters"); break;
                case "4": System.out.println("Sentences: " + sentences.size()); break;
                case "5":
                    System.out.println("Top words:                 " + topItems(words, 10, 1));
                    System.out.println("Top words (no stop-words): " + topItems(removeStopWords(words), 10, 1));
                    break;
                case "6": System.out.println("Longest word: " + longestWord(words)); break;
                case "7": System.out.println("Shortest word: " + shortestWord(words)); break;
                case "8":
                    System.out.println("Reading time:  " + f2(words.size() / 238.0) + " minutes (238 words per minute)");
                    System.out.println("Speaking time: " + f2(words.size() / 150.0) + " minutes (150 words per minute)");
                    break;
                case "9": saveReport(fileName, text); break;
                case "10": kwic(words, ask(input, "Word to search: ").toLowerCase()); break;
                case "11": runTests(); break;
                case "0": System.out.println("Goodbye!"); return;
                default: System.out.println("Invalid choice. Enter a number from the menu.");
            }
        }
    }
}
