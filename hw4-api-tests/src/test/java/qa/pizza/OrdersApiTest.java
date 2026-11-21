package qa.pizza;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import qa.pizza.client.OrdersClient;
import qa.pizza.data.OrderTestData;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class OrdersApiTest {
    private final OrdersClient ordersClient = new OrdersClient();
    private String createdOrderId;

    @Test
    void returnsOrdersAsJsonArray() {
        Response response = ordersClient.getOrders();

        response.then()
                .statusCode(200)
                .contentType(ContentType.JSON);

        assertInstanceOf(List.class, response.jsonPath().get());
    }

    @Test
    void createsOrderWithCreatedStatus() {
        Response response = createTestOrder();

        response.then()
                .body("status", equalTo("CREATED"))
                .header("Location", "/orders/" + createdOrderId);
    }

    @Test
    void returnsCreatedOrderById() {
        createTestOrder();

        ordersClient.getOrder(createdOrderId).then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("id", equalTo(createdOrderId))
                .body("items", hasSize(1))
                .body("items[0].name", equalTo("Margherita"))
                .body("items[0].size", equalTo("MEDIUM"))
                .body("items[0].qty", equalTo(2));
    }

    private Response createTestOrder() {
        Response response = ordersClient.createOrder(OrderTestData.validOrder());

        response.then()
                .statusCode(201)
                .contentType(ContentType.JSON);

        String orderId = response.jsonPath().getString("id");
        assertDoesNotThrow(() -> UUID.fromString(orderId));
        createdOrderId = orderId;
        return response;
    }

    @AfterEach
    void removeTestOrder() {
        if (createdOrderId != null) {
            ordersClient.removeOrder(createdOrderId, "API test cleanup")
                    .then()
                    .statusCode(204);
        }
    }
}