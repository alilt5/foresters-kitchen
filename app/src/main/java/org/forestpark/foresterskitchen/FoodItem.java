package org.forestpark.foresterskitchen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class FoodItem {
    private String title;
    private String ingredients;
    private String fromTime;
    private String toTime;
    private double price;

    // Static HashMap to hold lists of FoodItems for each date
    private static HashMap<String, List<FoodItem>> foodItemsByDate = new HashMap<>();

    public FoodItem() {
        // Firebase uses this constructor to instantiate the object
    }

    public FoodItem(String title, String ingredients, String fromTime, String toTime, double price) {
        this.title = title;
        this.ingredients = ingredients;
        this.fromTime = fromTime;
        this.toTime = toTime;
        this.price = price;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getIngredients() {
        return ingredients;
    }

    public void setIngredients(String ingredients) {
        this.ingredients = ingredients;
    }

    public String getFromTime() {
        return fromTime;
    }

    public void setFromTime(String fromTime) {
        this.fromTime = fromTime;
    }

    public String getToTime() {
        return toTime;
    }

    public void setToTime(String toTime) {
        this.toTime = toTime;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }


    @Override
    public String toString() {
        return "FoodItem{" +
                "title='" + title + '\'' +
                ", ingredients='" + ingredients + '\'' +
                ", fromTime='" + fromTime + '\'' +
                ", toTime='" + toTime + '\'' +
                ", price='" + price + '\'' +
                '}';
    }

    // Static method to add a FoodItem for a specific date (overwriting existing)
    public static void addFoodItem(String date, FoodItem foodItem) {
        if (!foodItemsByDate.containsKey(date)) {
            foodItemsByDate.put(date, new ArrayList<>());
        }
        foodItemsByDate.get(date).add(foodItem); // Add the new food item
    }

    // Static method to get all FoodItems for a specific date
    public static List<FoodItem> getFoodItemsForDate(String date) {
        return foodItemsByDate.getOrDefault(date, new ArrayList<>());
    }

    // Static method to clear all food items for a date
    public static void clearFoodItemsForDate(String date) {
        if (foodItemsByDate.containsKey(date)) {
            foodItemsByDate.get(date).clear();
        }
    }

    // Method to display the current static foodItemsByDate for debugging
    public static void printFoodItemsByDate() {
        for (String date : foodItemsByDate.keySet()) {
            List<FoodItem> foodItems = foodItemsByDate.get(date);
            for (FoodItem item : foodItems) {
                System.out.println(date + ": " + item);
            }
        }
    }
}
