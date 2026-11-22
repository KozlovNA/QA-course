package qa.playground.steps;

import io.cucumber.java.ru.Дано;
import io.cucumber.java.ru.И;
import io.cucumber.java.ru.Когда;
import io.cucumber.java.ru.Тогда;
import qa.playground.pages.ClientDelayPage;
import qa.playground.pages.HomePage;

public class ClientDelaySteps {
    private ClientDelayPage page;

    @Дано("я открываю Client Side Delay с главной страницы")
    public void openClientDelay() {
        page = new HomePage().openClientDelay();
    }

    @Когда("я запускаю вычисление")
    public void startCalculation() {
        page.startCalculation();
    }

    @Тогда("появляется надпись {string}")
    public void verifyResult(String expectedText) {
        page.waitForResult(expectedText);
    }

    @И("я нажимаю на надпись с результатом")
    public void clickResult() {
        page.clickResult();
    }
}