package com.automationanywhere.botcommand.webautomation;

import com.automationanywhere.botcommand.data.impl.SessionValue;
import com.automationanywhere.botcommand.utils.BrowserConnection;
import com.automationanywhere.commandsdk.annotations.*;
import com.automationanywhere.commandsdk.model.AttributeType;
import com.automationanywhere.commandsdk.model.DataType;

@BotCommand
@CommandPkg(
        label = "Attach Browser Session",
        name = "AttachBrowserSession",
        description = "Attach to existing browser for Automation Anywhere actions",
        group_label = "Browser",
        icon = "pkg.svg",
        return_label = "Browser Automation session",
        return_type = DataType.SESSION,
        return_name = "Default",
        return_required = true
)
public class AttachBrowserSession {

    @Execute
    public SessionValue attach(
            @Idx(index = "1", type = AttributeType.SELECT, options = {
                    @Idx.Option(index = "1.1", pkg = @Pkg(label = "Chrome", value = "CHROME")),
                    @Idx.Option(index = "1.2", pkg = @Pkg(label = "Edge", value = "EDGE"))
            })
            @Pkg(label = "Browser", default_value = "CHROME", default_value_type = DataType.STRING)
            String browser,

            @Idx(index = "2", type = AttributeType.NUMBER)
            @Pkg(label = "Remote Debugging Port", default_value = "9222", default_value_type = DataType.NUMBER)
            Double port
    ) {
        try {
            int portNumber = port.intValue();

            // Usamos el constructor de BrowserConnection para attach
            BrowserConnection connection = new BrowserConnection(browser, null, portNumber);

            return SessionValue.builder()
                    .withSessionObject(connection)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Failed to attach browser session: " + e.getMessage(), e);
        }
    }
}
