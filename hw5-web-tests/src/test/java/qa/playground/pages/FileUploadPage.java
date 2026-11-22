package qa.playground.pages;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.switchTo;

public class FileUploadPage {
    private final SelenideElement fileInput = $("#browse");
    private final SelenideElement selectedFileName = $(".file-info p");
    private final SelenideElement selectedFilesCount = $(".success-file p");

    FileUploadPage switchToUploadFrame() {
        switchTo().frame($("iframe[src='/static/upload.html']"));
        return this;
    }

    public void selectFile(String fileName) {
        fileInput.uploadFromClasspath("files/" + fileName);
    }

    public void verifySelectedFile(String expectedName, int expectedCount) {
        selectedFileName.shouldHave(exactText(expectedName));
        selectedFilesCount.shouldHave(exactText(expectedCount + " file(s) selected"));
    }
}