package semantic;

import pars.Ast.Statement.StructDeclaration;

import java.util.*;

public class SemanticEnvironment {

    private final SemanticEnvironment parent;
    private final Map<String, SymbolInfo> variables = new HashMap<>();
    private final Map<String, FunctionSymbol> functions = new HashMap<>();
    private final Map<String, StructDeclaration> structs = new HashMap<>();

    private final Map<String, Type> structTypes = new HashMap<>();
    private final Map<Type, Type> arrayTypes = new HashMap<>();
    private final Map<Type, Type> resolvedCache = new HashMap<>();

    public SemanticEnvironment() {
        this(null);
    }

    public SemanticEnvironment(SemanticEnvironment parent) {
        this.parent = parent;
    }

    public boolean defineVariable(String name, boolean initialized, Type type) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Variable name cannot be null or empty");
        }
        if (variables.containsKey(name)) return false;

        Type resolvedType = type != null ? resolveType(type) : Type.dynamic();
        variables.put(name, new SymbolInfo(name, initialized, resolvedType));
        return true;
    }

    public boolean isVariableDefined(String name) {
        if (name == null) return false;
        if (variables.containsKey(name)) return true;
        return parent != null && parent.isVariableDefined(name);
    }

    public SymbolInfo getVariable(String name) {
        if (name == null) return null;

        SymbolInfo s = variables.get(name);
        if (s != null) return s;
        return parent != null ? parent.getVariable(name) : null;
    }

    public void setInitialized(String name) {
        SymbolInfo s = getVariable(name);
        if (s != null) s.setInitialized(true);
    }

    public void setVariableType(String name, Type type) {
        SymbolInfo s = getVariable(name);
        if (s != null && s.getType().isDynamic() && type != null) {
            s.setType(resolveType(type));
        }
    }

    public Collection<SymbolInfo> getLocalVariables() {
        return Collections.unmodifiableCollection(variables.values());
    }

    public Map<String, SymbolInfo> getAllVisibleVariables() {
        Map<String, SymbolInfo> result = new LinkedHashMap<>();
        if (parent != null) {
            result.putAll(parent.getAllVisibleVariables());
        }
        result.putAll(variables);
        return Collections.unmodifiableMap(result);
    }

    public boolean defineFunction(String name, FunctionSymbol function) {
        if (name == null || name.trim().isEmpty()) return false;
        if (function == null) return false;
        if (functions.containsKey(name)) return false;

        functions.put(name, function);

        Type functionType = function.getFunctionType();
        defineVariable(name, true, functionType);

        return true;
    }

    public FunctionSymbol getFunction(String name) {
        if (name == null) return null;

        FunctionSymbol f = functions.get(name);
        if (f != null) return f;
        return parent != null ? parent.getFunction(name) : null;
    }

    public boolean isFunctionDefined(String name) {
        if (name == null) return false;
        if (functions.containsKey(name)) return true;
        return parent != null && parent.isFunctionDefined(name);
    }

    public Collection<FunctionSymbol> getAllFunctions() {
        Map<String, FunctionSymbol> result = new LinkedHashMap<>();
        if (parent != null) {
            for (FunctionSymbol f : parent.getAllFunctions()) {
                result.putIfAbsent(f.getName(), f);
            }
        }
        for (Map.Entry<String, FunctionSymbol> e : functions.entrySet()) {
            result.putIfAbsent(e.getKey(), e.getValue());
        }
        return Collections.unmodifiableCollection(result.values());
    }

    public boolean defineStruct(String name, StructDeclaration struct) {
        if (name == null || name.trim().isEmpty()) return false;
        if (struct == null) return false;
        if (structs.containsKey(name)) return false;

        structs.put(name, struct);

        Type canonicalStructType = structTypes.computeIfAbsent(name, k -> Type.struct(k));

        Map<String, Type> canonicalFields = new LinkedHashMap<>();
        Map<String, Type> originalFields = struct.getOriginalFields();

        for (Map.Entry<String, Type> e : originalFields.entrySet()) {
            Type fieldType = e.getValue();
            Type resolved = resolveForCache(fieldType);
            canonicalFields.put(e.getKey(), resolved != null ? resolved : Type.dynamic());
        }

        struct.setCanonicalFields(Collections.unmodifiableMap(canonicalFields));
        struct.setType(canonicalStructType);

        return true;
    }

    public StructDeclaration getStruct(String name) {
        if (name == null) return null;

        StructDeclaration s = structs.get(name);
        if (s != null) return s;
        return parent != null ? parent.getStruct(name) : null;
    }

    public boolean isStructDefined(String name) {
        if (name == null) return false;
        if (structs.containsKey(name)) return true;
        return parent != null && parent.isStructDefined(name);
    }

    public Collection<StructDeclaration> getAllStructs() {
        return Collections.unmodifiableCollection(structs.values());
    }

    public Collection<StructDeclaration> getAllStructsRecursive() {
        List<StructDeclaration> result = new ArrayList<>(structs.values());
        SemanticEnvironment p = parent;
        while (p != null) {
            result.addAll(p.structs.values());
            p = p.parent;
        }
        return Collections.unmodifiableList(result);
    }

    public SemanticEnvironment getParent() {
        return parent;
    }

    public boolean isVariableDefinedInCurrentScope(String name) {
        return variables.containsKey(name);
    }

    public boolean isFunctionDefinedInCurrentScope(String name) {
        return functions.containsKey(name);
    }

    public boolean isStructDefinedInCurrentScope(String name) {
        return structs.containsKey(name);
    }

    public Type getOrCreateStructType(String name) {
        if (name == null || name.trim().isEmpty()) {
            return Type.dynamic();
        }

        Type t = structTypes.get(name);
        if (t != null) return t;

        if (parent != null) {
            Type pt = parent.getStructType(name);
            if (pt != null) {
                structTypes.put(name, pt);
                return pt;
            }
        }

        if (isStructDefined(name)) {
            Type newType = Type.struct(name);
            structTypes.put(name, newType);
            return newType;
        }

        return Type.dynamic();
    }

    public Type getStructType(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }

        Type t = structTypes.get(name);
        if (t != null) return t;
        return parent != null ? parent.getStructType(name) : null;
    }

    public Type getOrCreateArrayType(Type elementType) {
        Type effectiveElement = elementType != null ? elementType : Type.dynamic();

        Type arr = arrayTypes.get(effectiveElement);
        if (arr != null) return arr;

        if (parent != null) {
            Type parr = parent.getArrayType(effectiveElement);
            if (parr != null) {
                arrayTypes.put(effectiveElement, parr);
                return parr;
            }
        }

        Type newArr = Type.arrayOf(effectiveElement);
        arrayTypes.put(effectiveElement, newArr);
        return newArr;
    }

    public Type getArrayType(Type elementType) {
        if (elementType == null) return null;

        Type arr = arrayTypes.get(elementType);
        if (arr != null) return arr;
        return parent != null ? parent.getArrayType(elementType) : null;
    }

    public Collection<Type> getAllStructTypesRecursive() {
        Map<String, Type> result = new LinkedHashMap<>();
        SemanticEnvironment env = this;
        while (env != null) {
            for (Map.Entry<String, Type> e : env.structTypes.entrySet()) {
                result.putIfAbsent(e.getKey(), e.getValue());
            }
            env = env.parent;
        }
        return Collections.unmodifiableCollection(result.values());
    }

    public Collection<Type> getAllArrayTypes() {
        Set<Type> result = new LinkedHashSet<>();
        SemanticEnvironment env = this;
        while (env != null) {
            result.addAll(env.arrayTypes.values());
            env = env.parent;
        }
        return Collections.unmodifiableCollection(result);
    }

    public Type resolveType(Type type) {
        if (type == null) return Type.dynamic();

        if (resolvedCache.containsKey(type)) {
            return resolvedCache.get(type);
        }

        Type resolved = resolveForCache(type);
        resolvedCache.put(type, resolved);
        return resolved;
    }

    private Type resolveForCache(Type t) {
        return resolveForCache(t, new HashSet<>());
    }

    private Type resolveForCache(Type t, Set<Type> resolving) {
        if (t == null) return Type.dynamic();

        if (resolving.contains(t)) {
            return Type.dynamic();
        }

        if (t.getKind() == TypeKind.ARRAY) {
            Type inner = resolveForCache(t.getElementType(), resolving);
            return getOrCreateArrayType(inner);
        }

        if (t.getKind() == TypeKind.STRUCT) {
            String structName = t.getStructName();
            if (structName == null || structName.trim().isEmpty()) {
                return Type.dynamic();
            }

            resolving.add(t);
            Type st = getOrCreateStructType(structName);
            resolving.remove(t);

            return st;
        }

        return t;
    }

    public void clearTypeCache() {
        structTypes.clear();
        arrayTypes.clear();
        resolvedCache.clear();
    }

    public boolean isStructTypeCached(String name) {
        return structTypes.containsKey(name);
    }

    public boolean isArrayTypeCached(Type elementType) {
        return arrayTypes.containsKey(elementType);
    }

    public SemanticEnvironment createChild() {
        return new SemanticEnvironment(this);
    }

    public String dump() {
        StringBuilder sb = new StringBuilder();
        sb.append("SemanticEnvironment {\n");

        if (!variables.isEmpty()) {
            sb.append("  Variables:\n");
            for (SymbolInfo s : variables.values()) {
                sb.append("    ").append(s).append("\n");
            }
        }

        if (!functions.isEmpty()) {
            sb.append("  Functions:\n");
            for (FunctionSymbol f : functions.values()) {
                sb.append("    ").append(f).append("\n");
            }
        }

        if (!structs.isEmpty()) {
            sb.append("  Structs:\n");
            for (StructDeclaration s : structs.values()) {
                sb.append("    ").append(s.getName()).append("\n");
            }
        }

        if (!structTypes.isEmpty()) {
            sb.append("  Cached Struct Types:\n");
            for (Map.Entry<String, Type> e : structTypes.entrySet()) {
                sb.append("    ").append(e.getKey()).append(" -> ").append(e.getValue()).append("\n");
            }
        }

        sb.append("}");
        return sb.toString();
    }
}