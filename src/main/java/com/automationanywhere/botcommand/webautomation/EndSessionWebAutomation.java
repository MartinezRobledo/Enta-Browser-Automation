package com.automationanywhere.botcommand.webautomation;

import com.automationanywhere.botcommand.exception.BotCommandException;
import com.automationanywhere.botcommand.utils.BrowserConnection;
import com.automationanywhere.commandsdk.annotations.*;
import com.automationanywhere.commandsdk.annotations.rules.NotEmpty;
import com.automationanywhere.commandsdk.annotations.rules.SessionObject;
import com.automationanywhere.commandsdk.model.AttributeType;
import com.automationanywhere.commandsdk.model.DataType;

@BotCommand
@CommandPkg(
        label = "End session",
        name = "EndSessionWebAutomation",
        group_label = "Session",
        description = "Ends session and closes the browser",
        comment = true,
        text_color = "#2F4F4F",
        background_color = "#2F4F4F",
        icon = "pkg.svg",
        node_label = "{{session}}"
)
public class EndSessionWebAutomation {

    @Execute
    public void end(
            @Idx(index = "1", type = AttributeType.SESSION)
            @Pkg(label = "Browser Automation session",
                    description = "Set valid Browser Automation session",
                    default_value_type = DataType.SESSION,
                    default_value = "Default")
            @NotEmpty
            @SessionObject
            BrowserConnection session) {

        if (session.isClosed()) {
            throw new BotCommandException("Valid browser automation session not found");
        }

        long pid = session.getBrowserPid(); // ahora usamos el PID
        try {
            session.close(); // intenta cerrar normalmente
        } catch (Exception e) {
            // ignorar error
        }

        // Espera un poco y verifica si el proceso sigue vivo
        try {
            Thread.sleep(1500); // pequeña espera para asegurar cierre
        } catch (InterruptedException ignored) {}

        if (isProcessAlive(pid)) {
            // Forzar cierre si sigue vivo
            try {
                Runtime.getRuntime().exec("taskkill /F /PID " + pid);
            } catch (Exception ex) {
                throw new BotCommandException("Failed to forcefully close browser PID " + pid + ": " + ex.getMessage(), ex);
            }
        }
    }

    private boolean isProcessAlive(long pid) {
        try {
            Process process = Runtime.getRuntime().exec("tasklist /FI \"PID eq " + pid + "\"");
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains(String.valueOf(pid))) {
                    return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }
}
