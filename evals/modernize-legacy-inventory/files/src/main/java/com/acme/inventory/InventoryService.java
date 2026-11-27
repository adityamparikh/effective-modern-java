package com.acme.inventory;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class InventoryService {

    private static final Logger LOG = Logger.getLogger("InventoryService");

    public static class Item {
        private String sku;
        private String name;
        private String category; // "PERISHABLE", "FRAGILE", "STANDARD"
        private int quantity;
        private double unitPrice;
        private Date lastRestocked;

        public Item(String sku, String name, String category, int quantity, double unitPrice, Date lastRestocked) {
            this.sku = sku;
            this.name = name;
            this.category = category;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.lastRestocked = lastRestocked;
        }

        public String getSku() { return sku; }
        public String getName() { return name; }
        public String getCategory() { return category; }
        public int getQuantity() { return quantity; }
        public double getUnitPrice() { return unitPrice; }
        public Date getLastRestocked() { return lastRestocked; }
        public void setQuantity(int quantity) { this.quantity = quantity; }

        public boolean equals(Object o) {
            if (!(o instanceof Item)) return false;
            Item other = (Item) o;
            return sku.equals(other.sku);
        }
    }

    private Map items = new HashMap();

    public void load(String path) {
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(path));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] p = line.split(",");
                Item item = new Item(p[0], p[1], p[2], Integer.parseInt(p[3]), Double.parseDouble(p[4]), new Date());
                items.put(item.getSku(), item);
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                if (reader != null) reader.close();
            } catch (IOException e) {
            }
        }
    }

    public List getLowStock(int threshold) {
        List result = new ArrayList();
        Iterator it = items.values().iterator();
        while (it.hasNext()) {
            Item item = (Item) it.next();
            if (item.getQuantity() < threshold) {
                result.add(item);
            }
        }
        if (result.size() == 0) {
            return null;
        }
        return result;
    }

    public double storageCost(Item item) {
        double cost;
        if (item.getCategory().equals("PERISHABLE")) {
            cost = item.getQuantity() * 0.75;
        } else if (item.getCategory().equals("FRAGILE")) {
            cost = item.getQuantity() * 0.5 + 10;
        } else if (item.getCategory().equals("STANDARD")) {
            cost = item.getQuantity() * 0.2;
        } else {
            throw new RuntimeException("bad category");
        }
        return cost;
    }

    public double totalValue() {
        double total = 0;
        for (Object o : items.values()) {
            Item i = (Item) o;
            total = total + i.getQuantity() * i.getUnitPrice();
        }
        return total;
    }

    public List<String> namesInCategory(String category) {
        List<String> names = (List<String>) items.values().stream()
                .filter(i -> ((Item) i).getCategory().equals(category))
                .map(i -> ((Item) i).getName())
                .collect(Collectors.toList());
        LOG.info("found " + names.size() + " items in " + category);
        return names;
    }
}
