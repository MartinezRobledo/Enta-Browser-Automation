package com.automationanywhere.botcommand.utils;

import com.automationanywhere.toolchain.runtime.session.CloseableSessionObject;
import org.openqa.selenium.WebDriver;

public class WebDriverSessionWrapper implements CloseableSessionObject {
    private final WebDriver driver;
    private boolean closed = false;

    public WebDriverSessionWrapper(WebDriver driver) {
        this.driver = driver;
    }

    @Override
    public void close() {
        if (!closed && driver != null) {
            driver.quit();
            closed = true;
        }
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    public WebDriver getDriver() {
        return driver;
    }
}
