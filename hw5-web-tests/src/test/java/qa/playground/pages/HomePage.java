package qa.playground.pages;

import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.open;

public class HomePage {
    public ClientDelayPage openClientDelay() {
        openTask("/clientdelay");
        return new ClientDelayPage();
    }

    public OverlappedElementPage openOverlappedElement() {
        openTask("/overlapped");
        return new OverlappedElementPage();
    }

    public FileUploadPage openFileUpload() {
        openTask("/upload");
        return new FileUploadPage().switchToUploadFrame();
    }

    private void openTask(String path) {
        open("/home");
        $("a[href='" + path + "']").click();
    }
}