package qa.playground.hooks;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.WebDriverRunner;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.qameta.allure.selenide.AllureSelenide;
import org.openqa.selenium.OutputType;

import static com.codeborne.selenide.Selenide.closeWebDriver;
import static com.codeborne.selenide.Selenide.screenshot;

public class BrowserHooks {
    private static final String ALLURE_LISTENER = "AllureSelenide";

    @Before
    public void configureBrowser() {
        Configuration.browser = "chrome";
        Configuration.headless = true;
        Configuration.browserSize = "1280x900";
        Configuration.baseUrl = "http://uitestingplayground.com";
        Configuration.reportsFolder = "target/selenide-reports";

        SelenideLogger.addListener(ALLURE_LISTENER, new AllureSelenide()
                .screenshots(false)
                .savePageSource(false));
    }

    @After
    public void closeBrowser(Scenario scenario) {
        try {
            if (scenario.isFailed() && WebDriverRunner.hasWebDriverStarted()) {
                byte[] image = screenshot(OutputType.BYTES);
                if (image != null) {
                    scenario.attach(image, "image/png", "Скриншот при падении");
                }
            }
        } finally {
            SelenideLogger.removeListener(ALLURE_LISTENER);
            closeWebDriver();
        }
    }
}