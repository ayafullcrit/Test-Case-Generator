package com.testgen.config;

import java.io.*;
import java.util.Properties;

/**
 * Quản lý cấu hình ứng dụng (API key, DB settings...).
 * Lưu vào file config.properties trong thư mục người dùng.
 */
public class AppConfig {
    private static AppConfig instance;
    private final Properties props = new Properties();
    private static final String CONFIG_DIR = System.getProperty("user.home") + File.separator + ".testgen";
    private static final String CONFIG_FILE = CONFIG_DIR + File.separator + "config.properties";

    private AppConfig() {
        load();
    }

    public static AppConfig getInstance() {
        if (instance == null)
            instance = new AppConfig();
        return instance;
    }

    // ── AI Settings ──────────────────────────────────────────────
    public String getApiKey() {
        return props.getProperty("api.key", "");
    }

    public void setApiKey(String v) {
        props.setProperty("api.key", v);
    }

    public String getAiModel() {
        String provider = getAiProvider();
        String defaultModel = provider.equals("groq")
                ? "llama-3.3-70b-versatile"
                : "gemini-2.0-flash";
        return props.getProperty("ai.model", defaultModel);
    }

    public void setAiModel(String v) {
        props.setProperty("ai.model", v);
    }

    // ── AI Provider ──────────────────────────────────────────────
    public String getAiProvider() {
        return props.getProperty("ai.provider", "gemini"); // "gemini" hoặc "groq"
    }

    public void setAiProvider(String v) {
        props.setProperty("ai.provider", v);
    }

    // ── Database Settings ─────────────────────────────────────────
    public String getDbServer() {
        return props.getProperty("db.server", "localhost");
    }

    public void setDbServer(String v) {
        props.setProperty("db.server", v);
    }

    public String getDbPort() {
        return props.getProperty("db.port", "1433");
    }

    public void setDbPort(String v) {
        props.setProperty("db.port", v);
    }

    public String getDbName() {
        return props.getProperty("db.name", "TestCaseDB");
    }

    public void setDbName(String v) {
        props.setProperty("db.name", v);
    }

    public String getDbUser() {
        return props.getProperty("db.user", "sa");
    }

    public void setDbUser(String v) {
        props.setProperty("db.user", v);
    }

    public String getDbPassword() {
        return props.getProperty("db.password", "your_password");
    }

    public void setDbPassword(String v) {
        props.setProperty("db.password", v);
    }

    public boolean isDbWindowsAuth() {
        return Boolean.parseBoolean(props.getProperty("db.windows.auth", "true"));
    }

    public void setDbWindowsAuth(boolean v) {
        props.setProperty("db.windows.auth", String.valueOf(v));
    }

    // ── Compiler Settings ─────────────────────────────────────────
    public String getGppPath() {
        return props.getProperty("compiler.gpp", "g++");
    }

    public void setGppPath(String v) {
        props.setProperty("compiler.gpp", v);
    }

    public int getTimeLimitMs() {
        return Integer.parseInt(props.getProperty("run.timelimit", "5000"));
    }

    public void setTimeLimitMs(int v) {
        props.setProperty("run.timelimit", String.valueOf(v));
    }

    // ── Build JDBC URL ────────────────────────────────────────────
    public String getJdbcUrl() {
        if (isDbWindowsAuth()) {
            return String.format(
                    "jdbc:sqlserver://%s:%s;databaseName=%s;integratedSecurity=true;encrypt=false;trustServerCertificate=true",
                    getDbServer(), getDbPort(), getDbName());
        }
        return String.format(
                "jdbc:sqlserver://%s:%s;databaseName=%s;encrypt=false;trustServerCertificate=true",
                getDbServer(), getDbPort(), getDbName());
    }

    // ── Persist ───────────────────────────────────────────────────
    public void save() {
        try {
            new File(CONFIG_DIR).mkdirs();
            try (OutputStream out = new FileOutputStream(CONFIG_FILE)) {
                props.store(out, "TestCaseGenerator Config");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void load() {
        File f = new File(CONFIG_FILE);
        if (f.exists()) {
            try (InputStream in = new FileInputStream(f)) {
                props.load(in);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}
