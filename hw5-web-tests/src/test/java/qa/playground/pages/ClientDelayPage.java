package qa.playground.pages;

import com.codeborne.selenide.SelenideElement;

import java.time.Duration;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;

public class ClientDelayPage {
    private final SelenideElement startButton = $("#ajaxButton");
    private final SelenideElement result = $("#content .bg-success");

    public void startCalculation() {
        startButton.click();
    }

    public void waitForResult(String expectedText) {
        result.shouldBe(visible, Duration.ofSeconds(25))
                .shouldHave(exactText(expectedText));
    }

    public void clickResult() {
        result.click();
    }
}