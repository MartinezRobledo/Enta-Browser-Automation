package com.automationanywhere.botcommand.utils;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchFrameException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class SwitchContext {

    private SwitchContext() {
        // Utility class: prevent instantiation.
    }

    /**
     * Switches the WebDriver context to an iframe or frame identified by:
     *
     * 1. ID
     * 2. Name
     * 3. Title
     *
     * The comparison is exact and case-sensitive.
     *
     * @param driver          active WebDriver instance
     * @param frameIdentifier iframe ID, Name or Title
     * @param timeoutSeconds  maximum wait time in seconds; 0 means no wait
     */
    public static void switchToIFrame(
            WebDriver driver,
            String frameIdentifier,
            int timeoutSeconds
    ) {
        if (driver == null) {
            throw new IllegalArgumentException(
                    "WebDriver cannot be null."
            );
        }

        if (frameIdentifier == null || frameIdentifier.isBlank()) {
            throw new IllegalArgumentException(
                    "iFrame ID, Name or Title cannot be empty."
            );
        }

        String normalizedIdentifier = frameIdentifier.trim();
        int normalizedTimeout = Math.max(timeoutSeconds, 0);

        // Always start from the main document.
        driver.switchTo().defaultContent();

        if (normalizedTimeout == 0) {
            switchImmediately(driver, normalizedIdentifier);
            return;
        }

        WebDriverWait wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(normalizedTimeout)
        );

        try {
            Boolean switched = wait.until(currentDriver -> {
                try {
                    WebElement frame = findFrame(
                            currentDriver,
                            normalizedIdentifier
                    );

                    if (frame == null) {
                        return false;
                    }

                    currentDriver.switchTo().frame(frame);
                    return true;

                } catch (
                        NoSuchFrameException |
                        StaleElementReferenceException exception
                ) {
                    /*
                     * The page may be rebuilding the iframe.
                     * Return false so WebDriverWait retries.
                     */
                    currentDriver.switchTo().defaultContent();
                    return false;
                }
            });

            if (!Boolean.TRUE.equals(switched)) {
                throw frameNotFound(
                        normalizedIdentifier,
                        normalizedTimeout
                );
            }

        } catch (org.openqa.selenium.TimeoutException exception) {
            throw frameNotFound(
                    normalizedIdentifier,
                    normalizedTimeout
            );
        }
    }

    /**
     * Searches the current document for a frame matching ID, Name or Title.
     */
    private static WebElement findFrame(
            WebDriver driver,
            String frameIdentifier
    ) {
        List<WebElement> frames = driver.findElements(
                By.cssSelector("iframe, frame")
        );

        for (WebElement frame : frames) {
            String id = frame.getAttribute("id");
            String name = frame.getAttribute("name");
            String title = frame.getAttribute("title");

            if (frameIdentifier.equals(id)
                    || frameIdentifier.equals(name)
                    || frameIdentifier.equals(title)) {

                return frame;
            }
        }

        return null;
    }

    /**
     * Performs a single lookup when timeout is zero.
     */
    private static void switchImmediately(
            WebDriver driver,
            String frameIdentifier
    ) {
        WebElement frame = findFrame(driver, frameIdentifier);

        if (frame == null) {
            throw frameNotFound(frameIdentifier, 0);
        }

        driver.switchTo().frame(frame);
    }

    private static NoSuchFrameException frameNotFound(
            String frameIdentifier,
            int timeoutSeconds
    ) {
        return new NoSuchFrameException(
                "No frame element found by ID, Name or Title '" +
                        frameIdentifier +
                        "' within " +
                        timeoutSeconds +
                        " second(s)."
        );
    }
}