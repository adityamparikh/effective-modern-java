package com.acme.catalog;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import java.util.Map;

/** Catalog operations exposed to an AI assistant as tools. */
public final class CatalogTools {

  /** Marks a method as a tool; {@code description} is sent to the client verbatim. */
  @Retention(RetentionPolicy.RUNTIME)
  @Target(ElementType.METHOD)
  public @interface Tool {
    String name();

    String description();
  }

  /** A catalog entry. */
  public record Product(String sku, String name, List<String> tags) {
    public Product {
      tags = List.copyOf(tags);
    }
  }

  static final String NOT_FOUND_HINT =
      "No product with that SKU. Hint: call search to find the SKU, then"
          + " retry get-product with it.";

  /** Example request for the client docs; only ever parsed as JSON, never compared as text. */
  static final String SAMPLE_REQUEST =
      "{\"tool\":\"search\",\"arguments\":{\"keywords\":\"red shoe\",\"filters\":{\"tags\":[\"sale\",\"new\"],\"price\":{\"min\":10,\"max\":49.99}}}}";

  static final String USAGE =
      "Usage:\n" + "  search <keywords>\n" + "  get-product <sku>\n";

  private final Map<String, Product> products;

  public CatalogTools(Map<String, Product> products) {
    this.products = Map.copyOf(products);
  }

  @Tool(
      name = "search",
      description =
          "Search the catalog by keyword. Quote phrases such as \"red shoe\" to"
              + " match them exactly; at most 20 products come back, best match"
              + " first. Use get-product for the full record.")
  public List<Product> search(String keywords) {
    String needle = keywords.toLowerCase(java.util.Locale.ROOT);
    return products.values().stream()
        .filter(product -> product.name().toLowerCase(java.util.Locale.ROOT).contains(needle))
        .limit(20)
        .toList();
  }

  @Tool(
      name = "get-product",
      description =
          "Get one product by SKU. "
              + "Returns an error naming the SKU when it does not exist.")
  public Product getProduct(String sku) {
    Product product = products.get(sku);
    if (product == null) {
      throw new IllegalArgumentException(sku + ": " + NOT_FOUND_HINT);
    }
    return product;
  }

  /** Reads a field that a client may send as a single value or as a list of values. */
  public static String firstValue(Object value) {
    if (value instanceof List) {
      List<?> values = (List<?>) value;
      return values.isEmpty() ? "" : String.valueOf(values.getFirst());
    }
    return String.valueOf(value);
  }

  public static String usage() {
    return USAGE;
  }
}
