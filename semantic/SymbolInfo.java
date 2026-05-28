package semantic;

import java.util.Objects;

public class SymbolInfo {
    private final String name;
    private boolean initialized;
    private boolean used;
    private Type type;

    public SymbolInfo(String name, boolean initialized, Type type) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Variable name cannot be null or empty");
        }

        this.name = name;
        this.initialized = initialized;
        this.used = false;
        this.type = type != null ? type : Type.dynamic();
    }

    public String getName() {
        return name;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public void setInitialized(boolean initialized) {
        this.initialized = initialized;
    }

    public boolean isUsed() {
        return used;
    }

    public void setUsed(boolean used) {
        this.used = used;
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type != null ? type : Type.dynamic();
    }

    public boolean isMutable() {
        return type.isDynamic();
    }

    public void markAsUsed() {
        this.used = true;
    }

    public void markAsInitialized() {
        this.initialized = true;
    }

    @Override
    public String toString() {
        return name + ": " + type + (initialized ? " [initialized]" : " [uninitialized]") +
                (used ? " [used]" : " [unused]");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SymbolInfo that = (SymbolInfo) o;
        return initialized == that.initialized &&
                used == that.used &&
                Objects.equals(name, that.name) &&
                Objects.equals(type, that.type);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, initialized, used, type);
    }
}