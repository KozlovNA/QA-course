package qa.playground.steps;

import io.cucumber.java.ru.Дано;
import io.cucumber.java.ru.Когда;
import io.cucumber.java.ru.Тогда;
import qa.playground.pages.FileUploadPage;
import qa.playground.pages.HomePage;

public class FileUploadSteps {
    private FileUploadPage page;

    @Дано("я открываю File Upload с главной страницы")
    public void openFileUpload() {
        page = new HomePage().openFileUpload();
    }

    @Когда("я выбираю файл {string}")
    public void selectFile(String fileName) {
        page.selectFile(fileName);
    }

    @Тогда("в списке отображается {string} и счётчик показывает {int}")
    public void verifySelectedFile(String expectedName, int expectedCount) {
        page.verifySelectedFile(expectedName, expectedCount);
    }
}