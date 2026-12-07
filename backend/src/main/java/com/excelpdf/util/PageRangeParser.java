package com.excelpdf.util;

import com.excelpdf.exception.BadRequestException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class PageRangeParser {

    private PageRangeParser() {
    }

    /**
     * Parses a 1-based page range string such as "1-3, 5" against totalPages.
     * Returns an ordered, deduplicated list of 1-based page numbers.
     */
    public static List<Integer> parse(String pageRange, int totalPages) {
        if (totalPages < 1) {
            throw new BadRequestException("Generated PDF contains no pages.");
        }
        if (pageRange == null || pageRange.isBlank()) {
            List<Integer> all = new ArrayList<>(totalPages);
            for (int i = 1; i <= totalPages; i++) {
                all.add(i);
            }
            return all;
        }

        Set<Integer> selected = new LinkedHashSet<>();
        String[] tokens = pageRange.split(",");
        for (String rawToken : tokens) {
            String token = rawToken.trim();
            if (token.isEmpty()) {
                continue;
            }
            if (token.contains("-")) {
                String[] bounds = token.split("-", -1);
                if (bounds.length != 2) {
                    throw new BadRequestException("Invalid page range syntax: '" + token + "'");
                }
                int start = parsePositiveInt(bounds[0].trim(), token);
                int end = parsePositiveInt(bounds[1].trim(), token);
                if (start > end) {
                    throw new BadRequestException("Invalid page range '" + token + "': start page exceeds end page.");
                }
                if (end > totalPages) {
                    throw new BadRequestException("Page range '" + token + "' exceeds total PDF pages (" + totalPages + ").");
                }
                for (int p = start; p <= end; p++) {
                    selected.add(p);
                }
            } else {
                int page = parsePositiveInt(token, token);
                if (page > totalPages) {
                    throw new BadRequestException("Requested page " + page + " exceeds total PDF pages (" + totalPages + ").");
                }
                selected.add(page);
            }
        }

        if (selected.isEmpty()) {
            throw new BadRequestException("Page range did not match any valid pages.");
        }
        return new ArrayList<>(selected);
    }

    private static int parsePositiveInt(String text, String tokenContext) {
        try {
            int val = Integer.parseInt(text);
            if (val < 1) {
                throw new BadRequestException("Page numbers must be >= 1 in range '" + tokenContext + "'.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid page number '" + text + "' in page range.");
        }
    }
}
