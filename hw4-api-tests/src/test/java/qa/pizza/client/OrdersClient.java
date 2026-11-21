package qa.pizza.client;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import qa.pizza.config.ApiConfig;

import static io.restassured.RestAssured.given;

import io.restassured.http.ContentType;

public class OrdersClient {
    private RequestSpecification request() {
        return given().baseUri(ApiConfig.baseUrl());
    }

    public Response getOrders() {
        return request().get("/orders");
    }

    public Response createOrder(String requestBody) {
        return request()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/orders");
    }

    public Response getOrder(String orderId) {
        return request().get("/orders/{id}", orderId);
    }

    public Response removeOrder(String orderId, String reason) {
        return request()
                .queryParam("reason", reason)
                .delete("/orders/{id}/remove", orderId);
    }
}
