package net.github.nikistadnik.springRaspberryJavaServer.offlineVariables;

import org.springframework.stereotype.Service;
import java.util.Arrays;
import java.util.stream.Collectors;

import java.time.LocalTime;

@Service
public class AppVariablesService {

    private final AppVariablesRepository repo;

    public AppVariablesService(AppVariablesRepository repo) {
        this.repo = repo;
    }

    public String get(String key, String defaultValue) {
        return repo.findById(key)
                .map(AppVariables::getValue)
                .orElse(defaultValue);
    }

    public void set(String key, String value) {
        AppVariables setting = repo.findById(key)
                .orElse(new AppVariables(key, null));
        setting.setValue(value);
        repo.save(setting);
    }

    // typed helpers
    public int getInt(String key, int def)          { return Integer.parseInt(get(key, String.valueOf(def))); }
    public boolean getBoolean(String key, boolean def) { return Boolean.parseBoolean(get(key, String.valueOf(def))); }
    public String getString(String key, String def) { return get(key, def); }
    public LocalTime getLocalTime(String key, LocalTime defaultValue) {
        return get(key, null) != null
                ? LocalTime.parse(get(key, null))
                : defaultValue;
    }
    public int[] getIntArray(String key, int[] defaultValue) {
        String raw = get(key, null);
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .mapToInt(Integer::parseInt)
                .toArray();
    }
    public void setInt(String key, int v)           { set(key, String.valueOf(v)); }
    public void setBoolean(String key, boolean v)   { set(key, String.valueOf(v)); }
    public void setString(String key, String v)     { set(key, v); }
    public void setLocalTime(String key, LocalTime value) {
        set(key, value.toString());
    }
    public void setIntArray(String key, int[] values) {
        String serialized = Arrays.stream(values)
                .mapToObj(String::valueOf)
                .collect(Collectors.joining(","));
        set(key, serialized);
    }
}