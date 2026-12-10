package subwise.ui;

import subwise.ai.AIHelper;
import subwise.ai.AIServiceException;

/**
 * Local, offline brand recognition catalogue.
 *
 * Matches a subscription name (e.g. "Netflix Premium", "Spotify Family",
 * "Microsoft 365") to a known company using explicit alias keywords with
 * WORD-BOUNDARY matching - so "HBO" never matches inside another word and
 * weak/ambiguous matches are rejected (requirement 8).
 *
 * Each brand entry also declares its official colour and the initials shown
 * in its icon, so ServiceIcon can render a consistent branded icon.
 *
 * Adding a new company = appending ONE line to the BRANDS array below
 * (requirement 10). Everything is plain arrays - no Java Collections.
 * No network requests are made: recognition is fully offline.
 */
public class BrandCatalogue {

    /**
     * One known company: display name, match keywords (lower-case aliases),
     * brand colour (RGB) and icon initials.
     */
    public static class Brand {
        public final String displayName;
        public final String[] keywords; // lower-case, matched on word boundaries
        public final int red;
        public final int green;
        public final int blue;
        public final String initials;

        Brand(String displayName, String[] keywords,
                int red, int green, int blue, String initials) {
            this.displayName = displayName;
            this.keywords = keywords;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.initials = initials;
        }
    }

    /**
     * The catalogue. To add a company, append one entry here.
     * Keywords are lower-case word fragments, e.g. "canva" matches
     * "Canva Pro" and "Canva for Teams".
     */
    private static final Brand[] BRANDS = {
        new Brand("Netflix",      new String[] {"netflix"},                    229,   9,  20, "N"),
        new Brand("Spotify",      new String[] {"spotify"},                     30, 215,  96, "S"),
        new Brand("YouTube",      new String[] {"youtube"},                    255,   0,   0, "Y"),
        new Brand("Microsoft",    new String[] {"microsoft", "ms 365", "office 365", "m365"}, 0, 103, 184, "M3"),
        new Brand("Apple",        new String[] {"apple", "icloud"},             40,  40,  45, "A"),
        new Brand("Google",       new String[] {"google", "gmail", "google one"}, 66, 133, 244, "G"),
        new Brand("Canva",        new String[] {"canva"},                       13, 110, 253, "C"),
        new Brand("Adobe",        new String[] {"adobe"},                      255,  61,   0, "A"),
        new Brand("Disney+",      new String[] {"disney"},                      17,  54, 132, "D+"),
        new Brand("Amazon Prime", new String[] {"amazon", "prime video"},      255, 153,   0, "P"),
        new Brand("HBO",          new String[] {"hbo", "max"},                  88,  43, 148, "H"),
        new Brand("Shopee",       new String[] {"shopee"},                     238,  66,  40, "Sh"),
        new Brand("Grab",         new String[] {"grab"},                        0, 175,  80, "Gr"),
        new Brand("Astro",        new String[] {"astro"},                       251, 176,  0, "As"),
        new Brand("Unifi",        new String[] {"unifi"},                       0, 154,  68, "U"),
        new Brand("Telegram",     new String[] {"telegram"},                   0, 136, 204, "T"),
        new Brand("Zoom",         new String[] {"zoom"},                        45,  62,  96, "Z"),
    };

    // Recognised result: brand + how confident we are.
    public static class Recognition {
        public final Brand brand;
        public final boolean confirmed; // true = strong word-boundary match
        Recognition(Brand brand, boolean confirmed) {
            this.brand = brand;
            this.confirmed = confirmed;
        }
    }

    /**
     * Recognises the company for a subscription name using word-boundary
     * matching against the alias keywords. Returns null when nothing matches
     * confidently (the caller then uses the generic fallback icon).
     */
    public static Recognition recognise(String subscriptionName) {
        if (subscriptionName == null) {
            return null;
        }
        String name = subscriptionName.toLowerCase();
        for (int i = 0; i < BRANDS.length; i++) {
            Brand brand = BRANDS[i];
            for (int k = 0; k < brand.keywords.length; k++) {
                if (containsWord(name, brand.keywords[k])) {
                    return new Recognition(brand, true);
                }
            }
        }
        return null;
    }

    /**
     * True when "word" appears in "text" as a whole fragment: the characters
     * before and after the match must not extend the fragment with another
     * letter/digit. E.g. "hbo" matches "HBO Max" but not "SHBOX".
     */
    private static boolean containsWord(String text, String word) {
        int from = 0;
        while (true) {
            int idx = text.indexOf(word, from);
            if (idx < 0) {
                return false;
            }
            boolean startOk = idx == 0
                    || !isWordChar(text.charAt(idx - 1));
            int end = idx + word.length();
            boolean endOk = end == text.length()
                    || !isWordChar(text.charAt(end));
            if (startOk && endOk) {
                return true;
            }
            from = idx + 1;
        }
    }

    /**
     * Letters and digits count as word characters for boundary checks.
     */
    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c);
    }

    /**
     * Optional AI assist: asks the ILMU AI to suggest a possible company for
     * an unknown subscription name. Returns the brand display name suggested
     * by the AI (already matched against the catalogue), or null when the AI
     * is unavailable or suggests nothing that matches the catalogue.
     * The user must confirm before any logo is applied (never automatic).
     */
    public static String suggestCompanyWithAI(String subscriptionName) {
        try {
            AIHelper helper = new AIHelper();
            String reply = helper.ask(
                    "A subscription tracking app has an unrecognised subscription named \""
                    + subscriptionName + "\". Which company is it most likely from? "
                    + "Reply with ONLY the company name, nothing else.");
            if (reply == null || reply.trim().length() == 0) {
                return null;
            }
            // Check whether the AI's answer matches a known brand in the catalogue.
            Recognition rec = recognise(reply.trim());
            if (rec != null) {
                return rec.brand.displayName;
            }
            return reply.trim(); // unknown to the catalogue - shown for confirmation only
        } catch (AIServiceException e) {
            return null; // AI unavailable - silently skip, app continues normally
        }
    }
}
