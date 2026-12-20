# Text Analyzer

A Java console program that reads a text file (article, essay or review) and shows how many sentences and words it has, how easy it is to read, which words and phrases repeat, and whether the tone is positive or negative.

**Author:** _Your Name_ · **Course:** _Your course_

| Deliverable | Link |
|---|---|
| GitHub repository | _paste link_ |
| Presentation | _paste link_ |
| Video |https://drive.google.com/file/d/1l4jJ78ya-ThBldc_d8LBTTA3Hvp70V6J/view?usp=sharing|

## 1. Overview

### Features

| Task | How it works |
|---|---|
| Sentence splitting | Split at `.` `!` `?` but not after `Dr.` `Mr.` `e.g.` `U.S.`, not inside `2.5`, not at `...` |
| Syllables | Count groups of vowels, remove silent `-e` (keep `-le`, like *table*) and silent `-ed`, minimum 1 |
| Readability | Flesch Reading Ease and Flesch-Kincaid Grade Level |
| Vocabulary | Type-Token Ratio, top keywords without stop-words, repeated 2-word and 3-word phrases |
| Sentiment | Word lists in `data/`. A negation (`not`, `never`, `no`, `hardly`) up to 2 words before a sentiment word flips it |
| KWIC (bonus) | Every place a word appears with 4 words on each side |
| Custom option | Menu 8: reading time and speaking time |

### Menu

```
 1. Total word count          6. Longest word
 2. Unique word count         7. Shortest word
 3. Average word length       8. Custom: reading time and speaking time
 4. Sentence count            9. Full report (saved to analysis_report.txt)
 5. Most frequent words      10. KWIC: word in context
                             11. Run all tests      0. Exit
```

### Design

The program is one file, `src/TextAnalyzer.java`, with about 30 small functions. Each function does one job:
files (`readFile`, `loadWordList`), sentences (`splitSentences`, `isAbbreviation`), words (`getWords`, `cleanWord`),
statistics (`averageWordLength`, `longestWord`), syllables and readability (`countSyllables`, `readingEase`, `gradeLevel`),
keywords (`removeStopWords`, `makePhrases`, `topItems`), sentiment (`sentimentSection`, `isNegation`),
KWIC (`kwic`), report (`buildReport` and 4 section functions), tests (`runTests`) and the menu (`main`).

### Challenges

- A dot is not always the end of a sentence (`Dr.`, `2.5`, `...`). I check 4 rules before I cut the text.
- Counting syllables with a simple rule is only an estimate, so I added rules for silent `e` and silent `ed`.
- Negation: "not worried" must count as positive, so I look back 2 words and flip the sign.
- Empty file: the program must not divide by zero, so every formula checks the word count first.

### Improvements

Add more abbreviations, a bigger sentiment dictionary, and handle words like "not very happy" with a longer window.

## 2. Algorithms and data structures

| What | Used for |
|---|---|
| `ArrayList<String>` | sentences, words, phrases, signals |
| `HashSet<String>` | stop-words, positive and negative words, unique words (fast `contains`) |
| `TreeMap<String,Integer>` | counting words; alphabetical order decides ties |
| Character loop | sentence splitting and counting vowel groups |
| Look-behind window (2 words) | negation |
| `String.format` with `Locale.US` | report columns, dot in decimals |

Formulas:
- Reading Ease = 206.835 − 1.015 × (words / sentences) − 84.6 × (syllables / words)
- Grade Level = 0.39 × (words / sentences) + 11.8 × (syllables / words) − 15.59
- TTR = unique words / total words × 100

## 3. How to run

You need JDK 11 or newer.

**IntelliJ IDEA:** `File > Open` the project folder, right-click `src` > `Mark Directory as` > `Sources Root`, choose a JDK in `Project Structure`, open `TextAnalyzer.java` and press the green arrow. Type `article_input.txt` when the program asks for a file.

**Terminal** (from the project folder):

```
java src/TextAnalyzer.java
```

The folders `data` and `tests` must be next to `src`.

## 4. Tests

Menu 11 runs every `tests/input_XX.txt`, builds the report and compares it with `tests/output_XX.txt`.

| # | What is tested |
|---|---|
| 01 | The sample from the assignment |
| 02 | Abbreviations: Dr. Mr. Ms. e.g. i.e. U.S. p.m. |
| 03 | Decimal numbers: 2.5, 3.14, 1,000.50 |
| 04 | Ellipsis `...` and `…` |
| 05 | Quotes and brackets after `!` and `?` |
| 06 | Negation: not, never, hardly, no |
| 07 | Negation with 2 words in between |
| 08 | Empty file |
| 09 | Real customer review |
| 10 | Repeated 2-word and 3-word phrases |
| 11 | Syllables: table, mile, walked, wanted |
| 12 | One sentence without end punctuation |
| 13 | Contractions: don't, can't, isn't |
| 14 | Long academic words |

All 14 tests pass.

## 5. Screenshots

Add your screenshots to `screenshots/`: menu, full report, KWIC, tests passed.

## 6. Note about the sample report

In the assignment sample the report shows `Unique Words: 17` and `"the plan" (2)`. The sentence really has 16 different words, and "the plan" is a stop-word phrase that appears once, so my program prints 16 and `"plan clear" (2)`. Everything else matches the sample (130 / 107 characters, 23 words, 3 sentences, 29 syllables, 92.38, 2.28, +3).
