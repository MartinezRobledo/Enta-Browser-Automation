package com.automationanywhere.botcommand.webautomation;


import com.automationanywhere.botcommand.data.impl.BooleanValue;
import com.automationanywhere.botcommand.data.model.image.Image;
import com.automationanywhere.botcommand.exception.BotCommandException;
import com.automationanywhere.botcommand.utils.BrowserConnection;
import com.automationanywhere.botcommand.utils.BrowserUtils;
import com.automationanywhere.commandsdk.annotations.*;
import com.automationanywhere.commandsdk.annotations.rules.NotEmpty;
import com.automationanywhere.commandsdk.annotations.rules.SessionObject;
import com.automationanywhere.commandsdk.model.AttributeType;
import com.automationanywhere.commandsdk.model.DataType;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.NoSuchElementException;


@BotCommand
@CommandPkg(label = "Wait Element Loaded", name = "elementloaded",
    description = "Wait until Element is loaded",
    node_label = "{{search}} for session {{session}}", icon = "pkg.svg", comment = true, group_label = "Wait",
    text_color = "#2F4F4F", background_color = "#2F4F4F",
    return_type = DataType.BOOLEAN, return_label = "Status")

public class WaitLoadedElement {

  @Execute
  public static BooleanValue action(
      @Idx(index = "1", type = AttributeType.SESSION)
      @Pkg(label = "Browser Automation session", description = "Set valid Browser Automation session",
          default_value_type = DataType.SESSION, default_value = "Default")
      @NotEmpty
      @SessionObject
      BrowserConnection session,

      @Idx(index = "2", type = AttributeType.TEXTAREA)
      @Pkg(label = "Search", description = "Should match the type", default_value_type = DataType.STRING)
      @NotEmpty String search,

      @Idx(index = "3", type = AttributeType.SELECT, options = {
          @Idx.Option(index = "3.1", pkg = @Pkg(label = "Search by Element XPath", value =
              BrowserUtils.XPATH)),
          @Idx.Option(index = "3.2", pkg = @Pkg(label = "Search by Element Id", value = BrowserUtils.ID)),
          @Idx.Option(index = "3.3", pkg = @Pkg(label = "Search by Tag name", value = BrowserUtils.TAG)),
          @Idx.Option(index = "3.4", pkg = @Pkg(label = "Search by CSS Selector", value = BrowserUtils.CSS)),
          @Idx.Option(index = "3.5", pkg = @Pkg(label = "JavaScript", value = BrowserUtils.JS))})
      @Pkg(label = "Search Type", default_value = BrowserUtils.CSS, default_value_type = DataType.STRING)
      @NotEmpty String type,

      @Idx(index = "4", type = AttributeType.NUMBER)
      @Pkg(label = "Timeout (Seconds)", default_value_type = DataType.NUMBER, default_value = "10")
      @NotEmpty Number timeout,

      @Idx(index = "5", type = AttributeType.TEXT)
      @Pkg(label = "Wait for Attribute Value", default_value_type = DataType.STRING, default_value = "className")
      @NotEmpty String attribute,

      @Idx(index = "6", type = AttributeType.IMAGE)
      @Pkg(label = "Preview")
      @Inject
      Image sequenceImage,

      // 8) NUEVO: Checkbox (padre)
      @Idx(index = "7", type = AttributeType.CHECKBOX)
      @Pkg(
              label = "Switch to iFrame",
              description = "Check to switch into an iFrame (by ID/Name) before interacting",
              default_value = "false",
              default_value_type = DataType.BOOLEAN
      )
      Boolean switchToIFrame,

      // 8.1) NUEVO: Hijo (solo visible si 8 = true)
      @Idx(index = "7.1", type = AttributeType.TEXT)
      @Pkg(
              label = "iFrame ID/Name",
              description = "ID o Name del iFrame al que se desea cambiar el contexto",
              default_value_type = DataType.STRING
      )
      String iFrameIdOrName
  ) {

    try {
      if (session.isClosed()) {
        throw new BotCommandException("Valid browser automation session not found");
      }

      WebDriver driver = session.getDriver();

        // --- NUEVO: cambio de contexto a iFrame si corresponde ---
        if (Boolean.TRUE.equals(switchToIFrame)) {
            if (iFrameIdOrName == null || iFrameIdOrName.isBlank()) {
                throw new BotCommandException("iFrame ID/Name is required when 'Switch to iFrame' is checked.");
            }
            driver.switchTo().defaultContent();
            driver.switchTo().frame(iFrameIdOrName); // por id o name
        }
        // ---------------------------------------------------------

      WebElement element = BrowserUtils.waitForElementWithAttribute(driver, search, type, attribute,
          timeout.intValue());
      if (element == null) {
        return new BooleanValue(false);
      }
      return new BooleanValue(true);

    } catch (TimeoutException | NoSuchElementException e) {
        // Caso esperado: no apareció el elemento en el tiempo dado
        return new BooleanValue(false);

    } catch (Exception e) {
      throw new BotCommandException(
          "Wait element loaded failed" + search + " " + type + " : " + e.getMessage());
    }

  }

}