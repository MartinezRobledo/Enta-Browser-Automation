package com.automationanywhere.botcommand.webautomation;

import com.automationanywhere.botcommand.data.impl.SessionValue;
import com.automationanywhere.botcommand.utils.BrowserConnection;
import com.automationanywhere.commandsdk.annotations.*;
import com.automationanywhere.commandsdk.model.AttributeType;
import com.automationanywhere.commandsdk.model.DataType;
import com.automationanywhere.toolchain.runtime.session.CloseableSessionObject;
import java.util.List;
import java.util.Optional;

@BotCommand
@CommandPkg(
        label = "Open Browser Debug",
        name = "OpenBrowserDebug",
        description = "Open browser in remote debugging mode",
        icon = "pkg.svg",
        group_label = "Browser",
        node_label = "{{browser}}"
)
public class OpenBrowserDebug {

    @Execute
    public SessionValue open(
            @Idx(index = "1", type = AttributeType.SELECT, options = {
                    @Idx.Option(index = "1.1", pkg = @Pkg(label = "Chrome", value = "CHROME")),
                    @Idx.Option(index = "1.2", pkg = @Pkg(label = "Edge", value = "EDGE"))
            })
            @Pkg(label = "Browser", default_value = "CHROME", default_value_type = DataType.STRING)
            String browser,

            @Idx(index = "2", type = AttributeType.TEXT)
            @Pkg(label = "User Profile path", default_value_type = DataType.FILE)
            String profilepath,

            @Idx(index = "3", type = AttributeType.NUMBER)
            @Pkg(label = "Remote Debugging Port", default_value = "9222", default_value_type = DataType.NUMBER)
            Double port
    ) {
        try {
            int portNumber = port.intValue();

            // Usamos el constructor 3: abre navegador en modo debug si no existe
            BrowserConnection connection = new BrowserConnection(browser, profilepath, portNumber, true);

            return SessionValue.builder()
                    .withSessionObject(connection)
                    .build();
        } catch(Exception e){
            throw new RuntimeException("Failed to open browser debug: " + e.getMessage(), e);
        }
    }
}
