package com.example.docxextract.core;

import com.example.docxextract.core.model.NumLvl;

/**
 * Dung chuoi nhan hien thi cua mot muc danh sach tu {@code w:lvlText} + {@code w:numFmt}.
 *
 * <p>Dung cho hai muc dich:
 * <ul>
 *   <li>Chien luoc {@code FLATTEN}: bien so thanh text that trong file ket qua.</li>
 *   <li>Kiem thu: sinh nhan ky vong de assert.</li>
 * </ul>
 */
public final class LevelTextFormatter {

    private LevelTextFormatter() {
    }

    /**
     * @param engine may numbering
     * @param numId  numId cua paragraph
     * @param ilvl   cap cua paragraph
     * @param label  gia tri bo dem tung cap, {@code label[l]} ung voi %(l+1)
     * @return chuoi nhan, vd "2.3.5." hoac "Dieu 7." hoac "b)"
     */
    public static String format(NumberingEngine engine, int numId, int ilvl, int[] label) {
        NumLvl lvl = engine.level(numId, ilvl);
        if (lvl == null) {
            return "";
        }
        String pattern = lvl.lvlText == null ? "" : lvl.lvlText;
        if ("bullet".equals(lvl.numFmt)) {
            return pattern;
        }
        if ("none".equals(lvl.numFmt) && !pattern.contains("%")) {
            return pattern;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pattern.length(); i++) {
            char ch = pattern.charAt(i);
            if (ch == '%' && i + 1 < pattern.length() && Character.isDigit(pattern.charAt(i + 1))) {
                int refLevel = pattern.charAt(i + 1) - '1';
                i++;
                if (refLevel < 0 || refLevel >= label.length) {
                    // Tham chieu toi cap chua bat dau -> Word hien thi gia tri start.
                    if (refLevel >= 0 && refLevel < NumberingEngine.MAX_LEVELS) {
                        sb.append(render(engine, numId, refLevel, engine.startOf(numId, refLevel), lvl.isLgl));
                    }
                    continue;
                }
                sb.append(render(engine, numId, refLevel, label[refLevel], lvl.isLgl));
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    /** Hau to giua nhan va noi dung: tab (mac dinh) | space | nothing. */
    public static String suffix(NumberingEngine engine, int numId, int ilvl) {
        NumLvl lvl = engine.level(numId, ilvl);
        if (lvl == null) {
            return "\t";
        }
        return switch (lvl.suff == null ? "tab" : lvl.suff) {
            case "space" -> " ";
            case "nothing" -> "";
            default -> "\t";
        };
    }

    private static String render(NumberingEngine engine, int numId, int refLevel, int value, boolean isLgl) {
        if (isLgl) {
            // w:isLgl ep MOI cap trong nhan ve dang thap phan.
            return String.valueOf(value);
        }
        NumLvl refLvl = engine.level(numId, refLevel);
        String fmt = refLvl == null ? "decimal" : refLvl.numFmt;
        return format(fmt, value);
    }

    public static String format(String numFmt, int n) {
        if (numFmt == null) {
            return String.valueOf(n);
        }
        return switch (numFmt) {
            case "decimal" -> String.valueOf(n);
            case "decimalZero" -> (n >= 0 && n < 10 ? "0" : "") + n;
            case "upperRoman" -> roman(n).toUpperCase();
            case "lowerRoman" -> roman(n).toLowerCase();
            case "upperLetter" -> letter(n).toUpperCase();
            case "lowerLetter" -> letter(n).toLowerCase();
            case "ordinal" -> ordinal(n);
            case "cardinalText" -> capitalize(cardinalText(n));
            case "ordinalText" -> capitalize(ordinalText(n));
            case "decimalEnclosedCircle", "decimalEnclosedCircleChinese" -> enclosedCircle(n);
            case "decimalEnclosedParen" -> "(" + n + ")";
            case "decimalEnclosedFullstop" -> n + ".";
            case "none" -> "";
            default -> String.valueOf(n);
        };
    }

    private static final int[] RN_VAL = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] RN_SYM = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    static String roman(int n) {
        if (n <= 0) {
            return String.valueOf(n);
        }
        StringBuilder sb = new StringBuilder();
        int v = n;
        for (int i = 0; i < RN_VAL.length; i++) {
            while (v >= RN_VAL[i]) {
                sb.append(RN_SYM[i]);
                v -= RN_VAL[i];
            }
        }
        return sb.toString();
    }

    /** Word dung kieu "A..Z, AA, BB, CC" (lap ky tu) chu khong phai co so 26. */
    static String letter(int n) {
        if (n <= 0) {
            return String.valueOf(n);
        }
        int idx = (n - 1) % 26;
        int repeat = (n - 1) / 26 + 1;
        char c = (char) ('A' + idx);
        return String.valueOf(c).repeat(repeat);
    }

    static String ordinal(int n) {
        int mod100 = n % 100;
        int mod10 = n % 10;
        String suf;
        if (mod100 >= 11 && mod100 <= 13) {
            suf = "th";
        } else {
            suf = switch (mod10) {
                case 1 -> "st";
                case 2 -> "nd";
                case 3 -> "rd";
                default -> "th";
            };
        }
        return n + suf;
    }

    private static final String[] ONES = {"zero", "one", "two", "three", "four", "five", "six", "seven",
            "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
            "seventeen", "eighteen", "nineteen"};
    private static final String[] TENS = {"", "", "twenty", "thirty", "forty", "fifty", "sixty",
            "seventy", "eighty", "ninety"};
    private static final String[] ORD_ONES = {"zeroth", "first", "second", "third", "fourth", "fifth",
            "sixth", "seventh", "eighth", "ninth", "tenth", "eleventh", "twelfth", "thirteenth",
            "fourteenth", "fifteenth", "sixteenth", "seventeenth", "eighteenth", "nineteenth"};
    private static final String[] ORD_TENS = {"", "", "twentieth", "thirtieth", "fortieth", "fiftieth",
            "sixtieth", "seventieth", "eightieth", "ninetieth"};

    static String cardinalText(int n) {
        if (n < 0 || n > 999) {
            return String.valueOf(n);
        }
        if (n < 20) {
            return ONES[n];
        }
        if (n < 100) {
            return TENS[n / 10] + (n % 10 == 0 ? "" : "-" + ONES[n % 10]);
        }
        return ONES[n / 100] + " hundred" + (n % 100 == 0 ? "" : " " + cardinalText(n % 100));
    }

    static String ordinalText(int n) {
        if (n < 0 || n > 999) {
            return ordinal(n);
        }
        if (n < 20) {
            return ORD_ONES[n];
        }
        if (n < 100) {
            return n % 10 == 0 ? ORD_TENS[n / 10] : TENS[n / 10] + "-" + ORD_ONES[n % 10];
        }
        return ONES[n / 100] + " hundred" + (n % 100 == 0 ? "th" : " " + ordinalText(n % 100));
    }

    private static String enclosedCircle(int n) {
        if (n >= 1 && n <= 20) {
            return String.valueOf((char) ('①' + n - 1));
        }
        return String.valueOf(n);
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
