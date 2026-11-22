package qa.playground.steps;

import io.cucumber.java.ru.Дано;
import io.cucumber.java.ru.Когда;
import io.cucumber.java.ru.Тогда;
import qa.playground.pages.HomePage;
import qa.playground.pages.OverlappedElementPage;

public class OverlappedElementSteps {
    private OverlappedElementPage page;

    @Дано("я открываю Overlapped Element с главной страницы")
    public void openOverlappedElement() {
        page = new HomePage().openOverlappedElement();
    }

    @Когда("я прокручиваю блок до поля Name и ввожу {string}")
    public void enterName(String name) {
        page.enterName(name);
    }

    @Тогда("в поле Name отображается {string}")
    public void verifyName(String expectedName) {
        page.verifyName(expectedName);
    }
}