package bi.lv.pv.utils;

import java.util.HashMap;
import java.util.List;

public class TNetStringBuilder {
    private boolean complex;
    private String message;

    public TNetStringBuilder(boolean complex) {
        this.complex = complex;
    }

    public TNetStringBuilder encodeTNetString(Object... args) {
        var message = "";
        for (var arg : args) {
            if (arg instanceof String) {
                message += ((String) arg).length() + ":" + arg + ",";
            } else if (arg instanceof Integer || arg instanceof Long) {
                message += arg.toString().length() + ":" + arg + "#";
            } else if (arg instanceof Double || arg instanceof Float) {
                message += arg.toString().length() + ":" + arg + "^";
            } else if (arg instanceof Boolean) {
                message += arg.toString().length() + ":" + arg + "!";
            } else if (arg instanceof List<?>) {
                var result = "";
                for (var item : (List<?>) arg) {
                    result += encodeTNetString(item).toTNetString();
                }

                if (!result.isEmpty()) {
                    message += this.complex ? encodeTNetString(result.length() + ":" + result + "]").toTNetString() : result.length() + ":" + result + "]";
                }
            } else if (arg instanceof HashMap<?,?>) {
                var result = "";
                for (var item : ((HashMap<?,?>) arg).entrySet()) {
                    result += encodeTNetString(item.getKey(), item.getValue()).toTNetString();
                }

                if (!result.isEmpty()) {
                    message += this.complex ? encodeTNetString(result.length() + ":" + result + "}").toTNetString() : result.length() + ":" + result + "}";
                }
            } else if (arg == null) {
                message += "0:~";
            }
        }
        this.message = message;
        return this;
    }

    public String toTNetString() {
        return this.message;
    }

    public String toTNetArray() {
        return this.message.length() + ":" + this.message + "]";
    }

}
