package qa.pizza.data;

public final class OrderTestData {
    private OrderTestData() {
    }

    public static String validOrder() {
        return """
                {
                  "address": {
                    "city": "Amsterdam",
                    "street": "Damrak",
                    "house": "1",
                    "apartment": "12",
                    "postcode": "1012"
                  },
                  "items": [
                    {"name": "Margherita", "size": "MEDIUM", "qty": 2}
                  ]
                }
                """;
    }
}
