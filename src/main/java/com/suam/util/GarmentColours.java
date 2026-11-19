package com.suam.util;

/** Picks an illustration colour from the colour word in a product name ("Hoodie (Olive)" → olive). */
public final class GarmentColours {

    private static final String[][] COLOURS = {
            {"navy", "#2E3A5C"}, {"charcoal", "#4A4A4A"}, {"black", "#2B2B2B"}, {"white", "#F4F1EA"},
            {"cream", "#EFE6D2"}, {"natural", "#E4D6BC"}, {"sand", "#D8C3A0"}, {"camel", "#B8875A"},
            {"walnut", "#6B4A35"}, {"olive", "#6B7445"}, {"red", "#A8443A"}, {"indigo", "#34477A"},
            {"light wash", "#8FA8C8"}, {"blue", "#4E6C9A"}, {"grey", "#8A8A88"}, {"gray", "#8A8A88"},
            {"green", "#5C7A4A"}, {"brown", "#6B4A35"}, {"beige", "#D8C3A0"}, {"pink", "#D9A3A8"}};

    public static final String DEFAULT = "#9A704C";

    private GarmentColours() {
    }

    public static String of(String productName) {
        if (productName == null) {
            return DEFAULT;
        }
        String n = productName.toLowerCase();
        for (String[] c : COLOURS) {
            if (n.contains(c[0])) {
                return c[1];
            }
        }
        return DEFAULT;
    }
}
