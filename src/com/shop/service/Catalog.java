package com.shop.service;

import com.shop.exception.ItemNotFoundException;
import com.shop.model.Product;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The shop's product catalog. Uses an ArrayList to keep display order
 * and a HashMap for fast look-up by id.
 */
public class Catalog {
    private final List<Product> products = new ArrayList<>();
    private final Map<Integer, Product> byId = new HashMap<>();

    public void addProduct(Product p) {
        products.add(p);
        byId.put(p.getId(), p);
    }

    public Product findById(int id) throws ItemNotFoundException {
        Product p = byId.get(id);
        if (p == null) {
            throw new ItemNotFoundException("No product with id " + id);
        }
        return p;
    }

    public List<Product> search(String keyword) {
        List<Product> result = new ArrayList<>();
        String k = keyword.toLowerCase();
        for (Product p : products) {
            if (p.getName().toLowerCase().contains(k)
                    || p.getCategory().toLowerCase().contains(k)) {
                result.add(p);
            }
        }
        return result;
    }

    public List<Product> getAll() {
        return new ArrayList<>(products);
    }

    /** Classmates from the OOP class list (section 001). Every item costs $1. */
    private static final String[] CLASSMATES = {
            "Ahmed Alavee",
            "Iftekharul Haque Emon",
            "Pramisha Mishra",
            "Tamang Subash",
            "Shubham Babli",
            "Altynbek Maksat Uulu",
            "Hassan Zaman Awan",
            "Faiz Hattane",
            "Shafayet Islam Saif",
            "Jucheline Maclaren",
            "Tien Bao Lac",
            "Firdavs Nazarov",
            "Muhammad Ahmed Murtaza Khan",
            "Huu Duy Le",
            "Teferi Eadoniy",
            "Ramita Kumari Shahi",
            "Axel Valentino Tanujaya",
            "Dilnur Turatbekov",
            "Bhagwant Rai",
            "Alvin Kinyua Mureithi"
    };
    private static final double PRICE = 1.00;
    private static final int STOCK = 3;

    /** Creates a catalog with one product per classmate. */
    public static Catalog createDefault() {
        Catalog c = new Catalog();
        for (int i = 0; i < CLASSMATES.length; i++) {
            c.addProduct(new Product(i + 1, CLASSMATES[i], "Classmate", PRICE, STOCK));
        }
        return c;
    }
}
