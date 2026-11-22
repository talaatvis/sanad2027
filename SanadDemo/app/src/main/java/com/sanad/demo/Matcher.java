package com.sanad.demo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Turns OCR text into a verdict. Says "matches"/"does not match"/"not sure" - never "safe". */
public class Matcher {
    public enum Status { MATCH, STRENGTH_MISMATCH, NOT_PRESCRIBED, UNSURE }

    public static class Result {
        public Status status; public String scannedDrug; public Double scannedMg; public Rx rx;
    }

    // Extra names so we can still identify a medicine that is NOT in the prescription.
    private static final String[] OTHER = {"paracetamol", "panadol", "ibuprofen", "aspirin", "diclofenac",
            "omeprazole", "warfarin", "simvastatin", "rosuvastatin", "insulin", "amoxicillin"};
    private static final Pattern MG = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*mg");

    public static Result match(String ocr, List<Rx> prescriptions) {
        Result r = new Result();
        String text = ocr == null ? "" : ocr.toLowerCase().replaceAll("[^a-z0-9. ]", " ");
        String[] tokens = text.trim().split("\\s+");

        // 1) drug name: prescription names first, then the extra list (fuzzy, tolerant to OCR noise)
        for (Rx rx : prescriptions) if (found(tokens, rx.drug.toLowerCase())) { r.rx = rx; r.scannedDrug = rx.drug; break; }
        if (r.rx == null)
            for (String n : OTHER) if (found(tokens, n)) { r.scannedDrug = cap(n); break; }

        // 2) strengths printed on the pack
        List<Double> mgs = new ArrayList<>();
        java.util.regex.Matcher m = MG.matcher(text);
        while (m.find()) mgs.add(Double.parseDouble(m.group(1)));
        if (!mgs.isEmpty()) r.scannedMg = mgs.get(0);

        // 3) decide
        if (r.scannedDrug == null) { r.status = Status.UNSURE; return r; }          // low confidence -> rescan
        if (r.rx == null) { r.status = Status.NOT_PRESCRIBED; return r; }
        if (mgs.isEmpty()) { r.status = Status.UNSURE; return r; }                  // name alone is not enough
        for (double mg : mgs) if (Math.abs(mg - r.rx.strengthMg) < 0.01) { r.scannedMg = mg; r.status = Status.MATCH; return r; }
        r.status = Status.STRENGTH_MISMATCH;
        return r;
    }

    private static boolean found(String[] tokens, String name) {
        int tol = name.length() >= 7 ? 2 : 1;
        for (String t : tokens) if (t.length() >= 4 && lev(t, name) <= tol) return true;
        return false;
    }
    private static String cap(String s) { return Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    private static int lev(String a, String b) {
        int[] p = new int[b.length() + 1], c = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) p[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            c[0] = i;
            for (int j = 1; j <= b.length(); j++)
                c[j] = Math.min(Math.min(c[j - 1] + 1, p[j] + 1), p[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            int[] t = p; p = c; c = t;
        }
        return p[b.length()];
    }
}
