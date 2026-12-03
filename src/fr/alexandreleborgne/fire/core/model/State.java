package fr.alexandreleborgne.fire.core.model;

/**
 * 
 * State 
 * 
 * Represents the possible states of forest cells.
 * TREE, ASH, CATCHING_FIRE, FIRE 
 */
public enum State {
    TREE(0), ASH(1), CATCHING_FIRE(2), FIRE(3);
    private final byte value;
    State(int value) { this.value = (byte)value; }
    public byte getValue() { return value; }
}
