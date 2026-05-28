package pars.Ast.Statement;

import semantic.Type;
import semantic.TypeKind;
import java.util.*;

public class StructDeclaration extends Statement {
    private final String name;
    private final Map<String, Type> fields;

    private Map<String, Type> canonicalFields;
    private Type type;

    public StructDeclaration(String name, Map<String, Type> fields) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Struct name cannot be null or empty");
        }

        this.name = name;
        this.fields = fields != null
                ? Collections.unmodifiableMap(new LinkedHashMap<>(fields))
                : Collections.emptyMap();
    }

    public String getName() { return name; }
    public Map<String, Type> getFields() { return fields; }
    public Map<String, Type> getOriginalFields() { return fields; }
    public boolean hasField(String fieldName) { return fields.containsKey(fieldName); }
    public boolean hasCanonicalField(String fieldName) { return getCanonicalFields().containsKey(fieldName); }
    public Type getFieldType(String fieldName) { return fields.get(fieldName); }
    public Type getCanonicalFieldType(String fieldName) { return getCanonicalFields().get(fieldName); }
    public int getFieldCount() { return fields.size(); }
    public int getCanonicalFieldCount() { return getCanonicalFields().size(); }
    public boolean isEmpty() { return fields.isEmpty(); }
    public void setType(Type type) { this.type = type; }
    public Type getType() { return type; }

    public Type getOrCreateType() {
        if (type != null) return type;
        type = Type.struct(name);
        return type;
    }

    public void setCanonicalFields(Map<String, Type> canonicalFields) {
        if (canonicalFields != null) {
            this.canonicalFields = Collections.unmodifiableMap(new LinkedHashMap<>(canonicalFields));
        } else {
            this.canonicalFields = null;
        }
    }

    public Map<String, Type> getCanonicalFields() {
        if (canonicalFields != null) return canonicalFields;
        return fields;
    }

    public boolean hasCanonicalFields() { return canonicalFields != null; }

    public Map<String, Type> getDefaultFields() {
        Map<String, Type> defaults = new LinkedHashMap<>();
        Map<String, Type> source = getCanonicalFields();
        defaults.putAll(source);
        return defaults;
    }

    // полное сравнение по полям
    public boolean isCompatibleWith(StructDeclaration other) {
        if (other == null) return false;

        // Если имена одинаковые, проверяем идентичность полей
        if (this.name.equals(other.name)) {
            return haveSameFields(other);
        }

        // Структурная совместимость: все поля this должны быть в other
        Map<String, Type> thisFields = this.getCanonicalFields();
        Map<String, Type> otherFields = other.getCanonicalFields();

        for (Map.Entry<String, Type> entry : thisFields.entrySet()) {
            String fieldName = entry.getKey();
            Type thisType = entry.getValue();
            Type otherType = otherFields.get(fieldName);

            if (otherType == null) return false;
            if (!thisType.isAssignableTo(otherType)) return false;
        }

        return true;
    }

    private boolean haveSameFields(StructDeclaration other) {
        Map<String, Type> thisFields = this.getCanonicalFields();
        Map<String, Type> otherFields = other.getCanonicalFields();

        if (thisFields.size() != otherFields.size()) return false;

        for (Map.Entry<String, Type> entry : thisFields.entrySet()) {
            String fieldName = entry.getKey();
            Type thisType = entry.getValue();
            Type otherType = otherFields.get(fieldName);

            if (otherType == null) return false;
            if (!thisType.equals(otherType)) return false;
        }

        return true;
    }

    public boolean containsAllFields(Set<String> fieldNames) {
        Map<String, Type> canonical = getCanonicalFields();
        for (String fieldName : fieldNames) {
            if (!canonical.containsKey(fieldName)) return false;
        }
        return true;
    }

    public Set<String> getMissingFields(Set<String> fieldNames) {
        Map<String, Type> canonical = getCanonicalFields();
        Set<String> missing = new LinkedHashSet<>();
        for (String fieldName : fieldNames) {
            if (!canonical.containsKey(fieldName)) missing.add(fieldName);
        }
        return missing;
    }

    public Set<String> getExtraFields(Set<String> fieldNames) {
        Map<String, Type> canonical = getCanonicalFields();
        Set<String> extra = new LinkedHashSet<>();
        for (String fieldName : canonical.keySet()) {
            if (!fieldNames.contains(fieldName)) extra.add(fieldName);
        }
        return extra;
    }

    public String getDebugInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("StructDeclaration {\n");
        sb.append("  name: ").append(name).append("\n");
        sb.append("  fields: ").append(fields).append("\n");
        sb.append("  hasCanonicalFields: ").append(hasCanonicalFields()).append("\n");
        if (canonicalFields != null) sb.append("  canonicalFields: ").append(canonicalFields).append("\n");
        sb.append("  type: ").append(type).append("\n");
        sb.append("}");
        return sb.toString();
    }

    @Override
    public <R> R accept(StatementVisitor<R> visitor) {
        return visitor.visitStructDeclaration(this);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("struct ").append(name).append(" { ");
        if (!fields.isEmpty()) {
            for (Map.Entry<String, Type> entry : fields.entrySet()) {
                sb.append(entry.getKey()).append(": ").append(entry.getValue()).append("; ");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    public String toCanonicalString() {
        StringBuilder sb = new StringBuilder();
        sb.append("struct ").append(name).append(" { ");
        Map<String, Type> source = getCanonicalFields();
        if (!source.isEmpty()) {
            for (Map.Entry<String, Type> entry : source.entrySet()) {
                sb.append(entry.getKey()).append(": ").append(entry.getValue()).append("; ");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StructDeclaration that = (StructDeclaration) o;
        return Objects.equals(name, that.name) &&
                Objects.equals(fields, that.fields) &&
                Objects.equals(canonicalFields, that.canonicalFields) &&
                Objects.equals(type, that.type);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, fields, canonicalFields, type);
    }
}