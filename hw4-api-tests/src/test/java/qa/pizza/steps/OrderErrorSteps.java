package qa.pizza.steps;

import io.cucumber.java.ru.Когда;
import io.cucumber.java.ru.Тогда;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import qa.pizza.client.OrdersClient;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

public class OrderErrorSteps {
    private final OrdersClient ordersClient = new OrdersClient();
    private String orderId;
    private Response response;

    @Когда("клиент запрашивает заказ с ID {string}")
    public void requestOrder(String orderId) {
        this.orderId = orderId;
        response = ordersClient.getOrder(orderId);
    }

    @Тогда("код ответа {int}, ошибка {string}, сообщение начинается с {string}")
    public void verifyError(int status, String error, String messagePrefix) {
        response.then()
                .statusCode(status)
                .contentType(ContentType.JSON)
                .body("status", equalTo(status))
                .body("error", equalTo(error))
                .body("message", startsWith(messagePrefix))
                .body("path", equalTo("/orders/" + orderId));
    }
}