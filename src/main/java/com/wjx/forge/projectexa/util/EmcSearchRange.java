package com.wjx.forge.projectexa.util;

public record EmcSearchRange(long minimum, long maximum) {
    private static final EmcSearchRange EMPTY = new EmcSearchRange(1, 0);

    /** Returns null for a regular search, or an empty range for an invalid EMC search. */
    public static EmcSearchRange parse(String filter) {
        String query = filter.trim();
        if (!query.startsWith("%")) return null;

        long target;
        try {
            target = Long.parseLong(query, 1, query.length(), 10);
        } catch (NumberFormatException ignored) {
            return EMPTY;
        }
        if (target < 0) return EMPTY;

        long minimum = target - target / 5;

        // Keep the leading digit and fill the remaining places with nines.
        long place = 1;
        while (place <= target / 10) {
            place *= 10;
        }
        long upwardRange = place - 1 - target % place;
        long maximum = target + Math.min(upwardRange, Long.MAX_VALUE - target);
        return new EmcSearchRange(minimum, maximum);
    }

    public boolean contains(long emc) {
        return emc >= minimum && emc <= maximum;
    }
}
