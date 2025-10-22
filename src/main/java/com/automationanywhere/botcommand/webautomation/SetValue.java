package com.automationanywhere.botcommand.webautomation;

import com.automationanywhere.botcommand.data.model.image.Image;
import com.automationanywhere.botcommand.exception.BotCommandException;
import com.automationanywhere.botcommand.utils.BrowserConnection;
import com.automationanywhere.botcommand.utils.BrowserUtils;
import com.automationanywhere.commandsdk.annotations.*;
import com.automationanywhere.commandsdk.annotations.rules.CredentialAllowPassword;
import com.automationanywhere.commandsdk.annotations.rules.NotEmpty;
import com.automationanywhere.commandsdk.annotations.rules.SessionObject;
import com.automationanywhere.commandsdk.model.AttributeType;
import com.automationanywhere.commandsdk.model.DataType;
import com.automationanywhere.core.security.SecureString;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

@BotCommand
@CommandPkg(
        label = "Set Value",
        name = "setvalueelement",
        description = "Set value of an element",
        node_label = "of element {{search}} for session {{session}}",
        icon = "pkg.svg",
        comment = true,
        group_label = "Set",
        text_color = "#2F4F4F",
        background_color = "#2F4F4F"
)
public class SetValue {

    @Execute
    public static void action(
            // 1) Sesión
            @Idx(index = "1", type = AttributeType.SESSION)
            @Pkg(label = "Browser Automation session",
                    description = "Set valid Browser Automation session",
                    default_value_type = DataType.SESSION, default_value = "Default")
            @NotEmpty
            @SessionObject
            BrowserConnection session,

            // 2) Selector / búsqueda
            @Idx(index = "2", type = AttributeType.TEXTAREA)
            @Pkg(label = "Search", description = "Should match the type",
                    default_value_type = DataType.STRING)
            @NotEmpty String search,

            // 3) Tipo de búsqueda
            @Idx(index = "3", type = AttributeType.SELECT, options = {
                    @Idx.Option(index = "3.1", pkg = @Pkg(label = "Search by Element XPath", value = BrowserUtils.XPATH)),
                    @Idx.Option(index = "3.2", pkg = @Pkg(label = "Search by Element Id", value = BrowserUtils.ID)),
                    @Idx.Option(index = "3.3", pkg = @Pkg(label = "Search by Tag name", value = BrowserUtils.TAG)),
                    @Idx.Option(index = "3.4", pkg = @Pkg(label = "Search by CSS Selector", value = BrowserUtils.CSS)),
                    @Idx.Option(index = "3.5", pkg = @Pkg(label = "JavaScript", value = BrowserUtils.JS))
            })
            @Pkg(label = "Search Type", default_value = BrowserUtils.CSS,
                    default_value_type = DataType.STRING)
            @NotEmpty String type,

            // 4) Valor a setear (credencial/securestring)
            @Idx(index = "4", type = AttributeType.CREDENTIAL)
            @Pkg(label = "Value", default_value_type = DataType.STRING)
            @CredentialAllowPassword
            @NotEmpty
            SecureString newvalue,

            // 5) Timeout
            @Idx(index = "5", type = AttributeType.NUMBER)
            @Pkg(label = "Timeout (Seconds)", description = "No wait if 0",
                    default_value_type = DataType.NUMBER, default_value = "0")
            @NotEmpty Number timeout,

            // 6) Atributo para “esperar”
            @Idx(index = "6", type = AttributeType.TEXT)
            @Pkg(label = "Wait for Attribute Value",
                    default_value_type = DataType.STRING, default_value = "className")
            @NotEmpty String attribute,

            // 7) Preview
            @Idx(index = "7", type = AttributeType.IMAGE)
            @Pkg(label = "Preview")
            @Inject
            Image sequenceImage,

            // 8) NUEVO: Checkbox (padre)
            @Idx(index = "8", type = AttributeType.CHECKBOX)
            @Pkg(
                    label = "Switch to iFrame",
                    description = "Check to switch into an iFrame (by ID/Name) before interacting",
                    default_value = "false",
                    default_value_type = DataType.BOOLEAN
            )
            Boolean switchToIFrame,

            // 8.1) NUEVO: Hijo (solo visible si 8 = true)
            @Idx(index = "8.1", type = AttributeType.TEXT)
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

            WebElement element = BrowserUtils.waitForElementWithAttribute(
                    driver, search, type, attribute, timeout.intValue());

            if (element == null) {
                throw new BotCommandException(
                        "Element did not load within timeout: Search by " + type
                                + ", selector: " + search + ", attribute: " + attribute);
            }

            // Seteo de valor + disparo de 'change'
            //((JavascriptExecutor) driver).executeScript(
            //        "var input = arguments[0];"
            //                + "input.value = arguments[1];"
            //                + "var event = new Event('change', {bubbles:true, cancelable:true});"
            //                + "input.dispatchEvent(event);",
            //        element, newvalue.getInsecureString()
            //);

            // Seteo del valor + eventos de cambio + pérdida de foco (blur)
            ((JavascriptExecutor) driver).executeScript(
                    "var el = arguments[0], val = arguments[1];" +
                            // Asegurar foco antes de escribir (algunos handlers dependen de focus->input->blur)
                            "el.focus();" +
                            // Setear valor
                            "el.value = val;" +
                            // Notificar cambio mientras el control tiene foco
                            "el.dispatchEvent(new Event('input',  { bubbles: true, cancelable: true }));" +
                            "el.dispatchEvent(new Event('change', { bubbles: true, cancelable: true }));" +
                            // Quitar foco para que JDE valide
                            "el.blur();" +
                            // Disparar eventos de foco explícitos (algunas pantallas escuchan estos)
                            "try { el.dispatchEvent(new FocusEvent('blur',     { bubbles: false, cancelable: true })); } catch(e) {}" +
                            "try { el.dispatchEvent(new FocusEvent('focusout', { bubbles: true,  cancelable: true })); } catch(e) {}" +
                            // Mover foco a un lugar neutro para evitar que el mismo input recupere el foco
                            "if (document.body) { document.body.focus(); }",
                    element, newvalue.getInsecureString()
            );

        } catch (Exception e) {
            throw new BotCommandException("Set value " + search + " " + type + " : " + e.getMessage());
        }
    }
}