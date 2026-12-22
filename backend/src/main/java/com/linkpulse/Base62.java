package com.linkpulse;
import java.security.SecureRandom;
final class Base62 {
    private static final String ALPHABET="0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final SecureRandom RANDOM=new SecureRandom();
    private static final long SPACE=3_521_614_606_208L; // 62^7
    private Base62() {}
    static String encode(long number) {
        if(number<0) throw new IllegalArgumentException("Expected nonnegative number");
        StringBuilder out=new StringBuilder();
        do { out.append(ALPHABET.charAt((int)(number%62))); number/=62; } while(number!=0);
        return out.reverse().toString();
    }
    static String nextCode() {
        String value=encode(RANDOM.nextLong(SPACE));
        return "0".repeat(7-value.length())+value;
    }
}
