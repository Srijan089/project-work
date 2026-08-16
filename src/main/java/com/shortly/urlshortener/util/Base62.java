package com.shortly.urlshortener.util;

/**
 * Utility class for Base62 encoding and decoding.
 * <p>
 * Uses the 62 alphanumeric characters: 0-9, a-z, A-Z.
 * A 7-character Base62 string can represent 62^7 = 3.52 trillion unique combinations.
 */
public final class Base62 {

    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int BASE = ALPHABET.length(); // 62

    private Base62() {
        // Utility class; prevent instantiation
    }

    /**
     * Encodes a positive 64-bit integer into a Base62 string.
     *
     * @param value numeric value to encode (must be non-negative)
     * @return Base62 encoded string
     * @throws IllegalArgumentException if value is negative
     */
    public static String encode(long value) {
        if (value < 0) {
            throw new IllegalArgumentException("Value must be non-negative: " + value);
        }
        if (value == 0) {
            return String.valueOf(ALPHABET.charAt(0));
        }

        StringBuilder sb = new StringBuilder();
        long num = value;
        while (num > 0) {
            int remainder = (int) (num % BASE);
            sb.append(ALPHABET.charAt(remainder));
            num /= BASE;
        }

        return sb.reverse().toString();
    }

    /**
     * Decodes a Base62 string back into its numeric 64-bit integer value.
     *
     * @param str Base62 string
     * @return decoded numeric value
     * @throws IllegalArgumentException if str is null, empty, or contains invalid characters
     */
    public static long decode(String str) {
        if (str == null || str.isEmpty()) {
            throw new IllegalArgumentException("Base62 string must not be null or empty");
        }

        long result = 0;
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            int index = ALPHABET.indexOf(c);
            if (index == -1) {
                throw new IllegalArgumentException("Invalid Base62 character '" + c + "' in string: " + str);
            }
            result = result * BASE + index;
        }

        return result;
    }

    /**
     * Pads a Base62 string with leading '0' characters up to minLength.
     *
     * @param str       encoded string
     * @param minLength desired minimum string length
     * @return padded string
     */
    public static String padLeft(String str, int minLength) {
        if (str == null) {
            return null;
        }
        if (str.length() >= minLength) {
            return str;
        }
        return "0".repeat(minLength - str.length()) + str;
    }
}
