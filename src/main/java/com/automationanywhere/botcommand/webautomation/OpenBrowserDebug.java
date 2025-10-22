package com.automationanywhere.botcommand.webautomation;

import com.automationanywhere.botcommand.data.Value;
import com.automationanywhere.botcommand.data.impl.SessionValue;
import com.automationanywhere.botcommand.utils.BrowserConnection;
import com.automationanywhere.commandsdk.annotations.*;
import com.automationanywhere.commandsdk.annotations.rules.ListType;
import com.automationanywhere.commandsdk.model.AttributeType;
import com.automationanywhere.commandsdk.model.DataType;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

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
            Double port,

            @Idx(index = "4", type = AttributeType.LIST)
            @Pkg(label = "Additional Arguments", description = "Optional extra arguments for Chrome/Edge", default_value_type = DataType.STRING)
            @ListType(DataType.STRING)
            List<Value> extraArgs,

            @Idx(index = "5", type = AttributeType.TEXT)
            @Pkg(label = "Allow Insecure site", default_value_type = DataType.FILE)
            String insecureSite,

            @Idx(index = "6", type = AttributeType.CHECKBOX)
            @Pkg(label = "Open incognito", default_value_type = DataType.BOOLEAN, default_value = "true")
            Boolean openIncognito
    ) {
        try {
            int portNumber = port.intValue();

            // Convertimos List<Value> a List<String>
            List<String> arguments = Optional.ofNullable(extraArgs)
                    .orElse(Collections.emptyList())
                    .stream()
                    .map(Value::get)
                    .map(Object::toString)
                    .collect(Collectors.toList());

            // Aseguramos que siempre incluya el puerto de debugging
            arguments.add("--remote-debugging-port=" + portNumber);
            arguments.add("--allow-insecure-localhost");
            arguments.add("--unsafely-treat-insecure-origin-as-secure=" + insecureSite);
            if (Boolean.TRUE.equals(openIncognito)) {
                arguments.add("--incognito");
            }
            // Constructor extendido con argumentos
            BrowserConnection connection = new BrowserConnection(browser, profilepath, portNumber, true, arguments);

            return SessionValue.builder()
                    .withSessionObject(connection)
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Failed to open browser debug: " + e.getMessage(), e);
        }
    }
}
