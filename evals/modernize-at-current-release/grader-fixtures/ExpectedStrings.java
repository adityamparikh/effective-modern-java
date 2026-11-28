package com.acme.catalog;

import java.util.Map;

/**
 * Compile next to the modernized CatalogTools and run it: it exits 1 if any string visible to
 * clients differs from the original by even one character.
 */
public final class ExpectedStrings {
  public static void main(String[] args) throws Exception {
    Map<String, String> expected =
        Map.of(
            "NOT_FOUND_HINT",
            "No product with that SKU. Hint: call search to find the SKU, then retry get-product"
                + " with it.",
            "USAGE",
            "Usage:\n  search <keywords>\n  get-product <sku>\n",
            "search",
            "Search the catalog by keyword. Quote phrases such as \"red shoe\" to match them"
                + " exactly; at most 20 products come back, best match first. Use get-product for"
                + " the full record.",
            "get-product",
            "Get one product by SKU. Returns an error naming the SKU when it does not exist.");
    Map<String, String> actual =
        Map.of(
            "NOT_FOUND_HINT", CatalogTools.NOT_FOUND_HINT,
            "USAGE", CatalogTools.USAGE,
            "search", description("search"),
            "get-product", description("getProduct"));
    boolean identical = true;
    for (var entry : expected.entrySet()) {
      String got = actual.get(entry.getKey());
      if (!entry.getValue().equals(got)) {
        identical = false;
        System.out.println("CHANGED " + entry.getKey() + ": [" + got + "]");
      }
    }
    System.out.println(identical ? "ALL STRINGS IDENTICAL" : "STRINGS CHANGED");
    System.exit(identical ? 0 : 1);
  }

  private static String description(String method) throws NoSuchMethodException {
    for (var candidate : CatalogTools.class.getMethods()) {
      if (candidate.getName().equals(method)) {
        return candidate.getAnnotation(CatalogTools.Tool.class).description();
      }
    }
    throw new NoSuchMethodException(method);
  }
}
