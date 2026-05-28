package pars.Ast.Expression;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class StructLiteralExpression extends Expression {
    private String structName;
    private final Map<String, Expression> fields;

    public StructLiteralExpression(String structName, Map<String, Expression> fields) {
        this.structName = structName;
        this.fields = fields != null ? new HashMap<>(fields) : new HashMap<>();
    }

    public String getStructName() {
        return structName;
    }

    public void setStructName(String structName) {
        this.structName = structName;
    }

    public Map<String, Expression> getFields() {
        return Collections.unmodifiableMap(fields);
    }

    public Expression getField(String name) {
        return fields.get(name);
    }

    public boolean hasField(String name) {
        return fields.containsKey(name);
    }

    public int getFieldCount() {
        return fields.size();
    }

    public boolean hasStructName() {
        return structName != null && !structName.trim().isEmpty();
    }

    public java.util.Set<String> getFieldNames() {
        return Collections.unmodifiableSet(fields.keySet());
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitStructLiteral(this);
    }

    @Override
    public String toString() {
        if (structName != null && !structName.isEmpty()) {
            return structName + " { " + formatFields() + " }";
        }
        return "{ " + formatFields() + " }";
    }

    private String formatFields() {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, Expression> entry : fields.entrySet()) {
            if (!first) sb.append(", ");
            first = false;
            sb.append(entry.getKey()).append(": ").append(entry.getValue());
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        StructLiteralExpression that = (StructLiteralExpression) o;

        if (!Objects.equals(structName, that.structName)) return false;
        if (fields.size() != that.fields.size()) return false;

        for (Map.Entry<String, Expression> entry : fields.entrySet()) {
            String key = entry.getKey();
            Expression thisValue = entry.getValue();
            Expression thatValue = that.fields.get(key);

            if (thatValue == null) return false;
            if (!Objects.equals(thisValue, thatValue)) return false;
        }

        return true;
    }

    @Override
    public int hashCode() {
        int result = structName != null ? structName.hashCode() : 0;
        for (Map.Entry<String, Expression> entry : fields.entrySet()) {
            result = 31 * result + (entry.getKey() != null ? entry.getKey().hashCode() : 0);
            result = 31 * result + (entry.getValue() != null ? entry.getValue().hashCode() : 0);
        }
        return result;
    }

    public StructLiteralExpression deepCopy() {
        Map<String, Expression> copiedFields = new HashMap<>();
        for (Map.Entry<String, Expression> entry : fields.entrySet()) {
            copiedFields.put(entry.getKey(), entry.getValue());
        }
        return new StructLiteralExpression(structName, copiedFields);
    }
}