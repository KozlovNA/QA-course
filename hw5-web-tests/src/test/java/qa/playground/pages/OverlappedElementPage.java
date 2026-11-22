package qa.playground.pages;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.exactValue;
import static com.codeborne.selenide.Selenide.$;

public class OverlappedElementPage {
    private final SelenideElement nameField = $("#name");

    public void enterName(String name) {
        nameField.scrollIntoCenter().click();
        nameField.setValue(name);
    }

    public void verifyName(String expectedName) {
        nameField.shouldHave(exactValue(expectedName));
    }
}