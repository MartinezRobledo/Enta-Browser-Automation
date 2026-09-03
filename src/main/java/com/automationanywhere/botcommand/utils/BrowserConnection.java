package com.automationanywhere.botcommand.utils;

import com.automationanywhere.botcommand.exception.BotCommandException;
import com.automationanywhere.botcommand.utils.impl.ChromeWebDriverFactory;
import com.automationanywhere.botcommand.utils.impl.EdgeWebDriverFactory;
import com.automationanywhere.botcommand.utils.interfaces.WebDriverFactory;
import com.automationanywhere.toolchain.runtime.session.CloseableSessionObject;

import java.util.*;
import java.util.stream.Collectors;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

import static org.apache.logging.log4j.util.ProcessIdUtil.getProcessId;

public class BrowserConnection implements CloseableSessionObject {

  public static final String CHROME = "CHROME";
  public static final String EDGE = "EDGE";
  private final String library;
  // New fields to store constructor parameters
  private final String browserType;
  private final String profilePath;
  private final boolean headless;
  private final String driverPath;
  private final List<String> arguments;
  private WebDriver driver;
  private long browserPid = -1; // PID del navegador
  private Integer remoteDebuggingPort; // nullable, solo se usa para attach

    public long getBrowserPid() {
        return browserPid;
    }


    public BrowserConnection(
      String browserType,
      String profilePath,
      boolean headless,
      String library,
      String driverPath,
      List<String> arguments) {

    this.browserType = browserType;
    this.profilePath = profilePath;
    this.headless = headless;
    this.driverPath = driverPath;
    this.arguments = arguments;
    this.library = Optional.ofNullable(library).orElse("");

    initializeDriver();
  }

    // Nuevo constructor para attach a un navegador existente
    public BrowserConnection(String browserType, String profilePath, int remoteDebuggingPort) {
        this.browserType = browserType;
        this.profilePath = profilePath;
        this.headless = false;
        this.driverPath = null;
        this.arguments = List.of("--remote-debugging-port=" + remoteDebuggingPort);
        this.library = "";
        this.remoteDebuggingPort = remoteDebuggingPort; // <-- guardamos el puerto
        initializeDriver(true);
    }


    public BrowserConnection(String browserType, String profilePath, int remoteDebuggingPort, boolean createIfMissing) {
        this.browserType = browserType;
        this.profilePath = profilePath;
        this.headless = false;
        this.driverPath = null;
        this.arguments = List.of("--remote-debugging-port=" + remoteDebuggingPort);
        this.library = "";

        if (createIfMissing) {
            // lógica para crear el navegador en modo debug
            initializeDriver(false); // crea uno nuevo con args incluyendo --remote-debugging-port
        } else {
            // attach
            initializeDriver(true);
        }
    }

    public BrowserConnection(String browserType, String profilePath, int remoteDebuggingPort, boolean createIfMissing, List<String> arguments) {
        this.browserType = browserType;
        this.profilePath = profilePath;
        this.headless = false;
        this.driverPath = null;
        this.arguments = new ArrayList<>(arguments != null ? arguments : List.of("--remote-debugging-port=" + remoteDebuggingPort));
        this.library = "";
        this.remoteDebuggingPort = remoteDebuggingPort;

        if (createIfMissing) {
            initializeDriver(false);
        } else {
            initializeDriver(true);
        }
    }

    private static WebDriverFactory getWebDriverFactory(String browserType) {
    switch (browserType.toUpperCase()) {
      case CHROME:
        return new ChromeWebDriverFactory();
      case EDGE:
        return new EdgeWebDriverFactory();
      default:
        throw new BotCommandException("Unsupported browser type: " + browserType);
    }
  }

  private static Map<String, Object> prepareDriverPreferences() {
    return new HashMap<>() {{
      put(PreferenceKeys.CREDENTIALS_ENABLE_SERVICE.getKey(), false);
      put(PreferenceKeys.PASSWORD_MANAGER_ENABLED.getKey(), false);
      put(PreferenceKeys.AUTOFILL_PROFILE_ENABLED.getKey(), false);
      put(PreferenceKeys.AUTOFILL_CREDIT_CARD_ENABLED.getKey(), false);
      put(PreferenceKeys.EXIT_TYPE.getKey(), "Normal");
      put(PreferenceKeys.EXITED_CLEANLY.getKey(), true);

      put("download.prompt_for_download", true);
      put("download.directory_upgrade", true);

    }};
  }

    private static List<String> prepareDriverArguments(boolean headless, String profilePath, List<String> userArguments) {
        List<String> defaultArguments = Arrays.stream(DriverArguments.values())
                .map(DriverArguments::getArgument)
                .collect(Collectors.toList());

        // Inicia con userArguments (puede incluir cosas como --remote-debugging-port, --incognito, etc.)
        List<String> mergedArguments = new ArrayList<>(userArguments != null ? userArguments : new ArrayList<>());

        // Agrega los default si no están presentes
        for (String arg : defaultArguments) {
            if (mergedArguments.stream().noneMatch(a -> a.startsWith(arg))) {
                mergedArguments.add(arg);
            }
        }

        // Quitar argumentos duplicados y conflictivos
        mergedArguments.removeIf(a -> a.equals(DriverArguments.HEADLESS.getArgument()) ||
                a.startsWith(DriverArguments.USER_DATA_DIR.getArgument()));

        if (headless) {
            mergedArguments.add(DriverArguments.HEADLESS.getArgument());
        }

        if (profilePath != null && !profilePath.isEmpty()) {
            mergedArguments.add(DriverArguments.USER_DATA_DIR.getArgument() + profilePath);
        }

        return mergedArguments.stream().distinct().collect(Collectors.toList());
    }


  public WebDriver getDriver() {
    return this.driver;
  }

  public String getLibrary() {
    return this.library;
  }

  @Override
  public boolean isClosed() {
    return this.driver == null;
  }

    @Override
    public void close() {
        if(this.driver != null) {
            driver.quit();
            driver = null;
        }

        // asegurar que el navegador realmente se cerró
        if(!isClosed() && browserPid > 0) {
            forceKillBrowser();
        }
    }


    public void forceKillBrowser() {
        try {
            if(browserPid > 0) {
                Runtime.getRuntime().exec("taskkill /F /PID " + browserPid);
            }
        } catch (Exception e) {
            throw new BotCommandException("Failed to kill browser process: " + e.getMessage(), e);
        }
    }


    public void reinitializeDriver() {
    close();
    initializeDriver();
  }

    // Para compatibilidad: llama al initializeDriver(boolean) con attach = false
    private void initializeDriver() {
        initializeDriver(false);
    }

    private long findBrowserPidByPort(int port) {
        try {
            Process process = Runtime.getRuntime().exec(
                    "cmd /c wmic process where \"commandline like '%--remote-debugging-port=" + port + "%'\" get ProcessId"
            );
            try (Scanner sc = new Scanner(process.getInputStream())) {
                while(sc.hasNext()) {
                    String line = sc.nextLine().trim();
                    if(line.matches("\\d+")) {
                        return Long.parseLong(line);
                    }
                }
            }
        } catch (Exception e) {
            throw new BotCommandException("Cannot find browser PID by port: " + e.getMessage(), e);
        }
        return -1;
    }


    // Maneja ambos casos: attach = true -> se conecta a navegador existente
    private void initializeDriver(boolean attach) {
        try {
            if (attach) {
                int debugPort = Integer.parseInt(arguments.stream()
                        .filter(a -> a.startsWith("--remote-debugging-port="))
                        .findFirst()
                        .orElseThrow(() -> new BotCommandException("Remote debugging port not specified"))
                        .split("=")[1]);

                if (CHROME.equalsIgnoreCase(browserType)) {
                    ChromeOptions options = new ChromeOptions();
                    options.setExperimentalOption("debuggerAddress", "localhost:" + debugPort);
                    driver = new ChromeDriver(options);
                } else if (EDGE.equalsIgnoreCase(browserType)) {
                    EdgeOptions options = new EdgeOptions();
                    options.setExperimentalOption("debuggerAddress", "localhost:" + debugPort);
                    driver = new EdgeDriver(options);
                } else {
                    throw new BotCommandException("Unsupported browser type: " + browserType);
                }

                // Guardar PID usando el puerto de debugging
                browserPid = findBrowserPidByPort(debugPort);

            } else {
                List<String> driverArguments = prepareDriverArguments(headless, profilePath, arguments);
                Map<String, Object> driverPreferences = prepareDriverPreferences();
                WebDriverFactory factory = getWebDriverFactory(browserType);
                driver = factory.createDriver(driverArguments, driverPreferences, driverPath);
                if (driver == null) {
                    throw new BotCommandException("Unable to initialize the WebDriver.");
                }

                // Guardar PID usando método sin driver
                browserPid = Long.parseLong(getProcessId());
            }

        } catch (Exception e) {
            throw new BotCommandException("Failed to initialize browser session: " + e.getMessage(), e);
        }
    }


    private enum DriverArguments {
    NO_SANDBOX("--no-sandbox"),
    DISABLE_SESSION_CRASHED_BUBBLE("--disable-session-crashed-bubble"),
    DISABLE_INFOBARS("--disable-infobars"),
    DISABLE_RESTORE_SESSION_STATE("--disable-restore-session-state"),
    DISABLE_GPU("--disable-gpu"),
    IGNORE_CERTIFICATE_ERRORS("--ignore-certificate-errors"),
    DISABLE_BLINK_FEATURES("--disable-blink-features=AutomationControlled"),
    HEADLESS("--headless"),
    USER_DATA_DIR("--user-data-dir="),
    ALLOW_RUNNING_INSECURE_CONTENT("--allow-running-insecure-content");

        private final String argument;

    DriverArguments(String argument) {
      this.argument = argument;
    }

    public String getArgument() {
      return argument;
    }
  }

  private enum PreferenceKeys {
    CREDENTIALS_ENABLE_SERVICE("credentials_enable_service"),
    PASSWORD_MANAGER_ENABLED("profile.password_manager_enabled"),
    AUTOFILL_PROFILE_ENABLED("autofill.profile_enabled"),
    AUTOFILL_CREDIT_CARD_ENABLED("autofill.credit_card_enabled"),
    EXIT_TYPE("exit_type"),
    EXITED_CLEANLY("exited_cleanly");

    private final String key;

    PreferenceKeys(String key) {
      this.key = key;
    }

    public String getKey() {
      return key;
    }
  }
}