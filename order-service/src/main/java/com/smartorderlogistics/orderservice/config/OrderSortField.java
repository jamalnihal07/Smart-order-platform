package com.smartorderlogistics.orderservice.config;

public enum OrderSortField {

    CREATED_AT("createdAt"),
    UPDATED_AT("updatedAt"),
    TOTAL_AMOUNT("totalAmount"),
    STATUS("status");

    private final String property;

    OrderSortField(String property) {
        this.property = property;
    }

    public String getProperty() {
        return property;
    }

    public static boolean isSupported(String value) {
        if (value == null) {
            return false;
        }

        for (OrderSortField field : values()) {
            if (field.property.equals(value)) {
                return true;
            }
        }

        return false;
    }
}