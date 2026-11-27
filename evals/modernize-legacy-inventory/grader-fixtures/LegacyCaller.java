package com.acme.caller;

import com.acme.inventory.InventoryService;
import java.util.Date;
import java.util.List;

/** Written against the ORIGINAL public API; the modernized code should still compile against it. */
public class LegacyCaller {
    public static void main(String[] args) {
        InventoryService service = new InventoryService();
        service.load("inventory.csv");
        List low = service.getLowStock(5);
        double value = service.totalValue();
        InventoryService.Item item = new InventoryService.Item("SKU-1", "Milk", "PERISHABLE", 3, 1.25, new Date());
        double cost = service.storageCost(item);
        item.setQuantity(10);
        String sku = item.getSku();
        int qty = item.getQuantity();
        List<String> names = service.namesInCategory("FRAGILE");
        System.out.println(low + " " + value + " " + cost + " " + sku + " " + qty + " " + names);
    }
}
