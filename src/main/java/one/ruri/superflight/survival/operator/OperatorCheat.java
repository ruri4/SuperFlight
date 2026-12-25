package one.ruri.superflight.survival.operator;

public enum OperatorCheat {
    FUEL("fuel", "Infinite fuel"),
    HEAT("heat", "No heat"),
    CRASH("crash", "No crash damage");

    private static final OperatorCheat[] ALL = values();
    private final String commandName;
    private final String title;

    OperatorCheat(String commandName, String title) {
        this.commandName = commandName;
        this.title = title;
    }

    public String commandName() {
        return this.commandName;
    }

    public String title() {
        return this.title;
    }

    // Ordinal is the bit index in the cheat bitmask.
    @SuppressWarnings("EnumOrdinal")
    public int mask() {
        return 1 << this.ordinal();
    }

    public static OperatorCheat byIndex(int index) {
        return index >= 0 && index < ALL.length ? ALL[index] : null;
    }
}
