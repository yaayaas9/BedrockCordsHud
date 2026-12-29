package yousef.cordshud;

/** What one player picked. Bedrock's own Position line is separate from this mod's. */
record Choice(boolean on, Place place, boolean bedrocks) {
    static final Choice DEFAULT = new Choice(true, Place.LEFT, false);

    Choice withOn(boolean on) {
        return new Choice(on, place, bedrocks);
    }

    Choice withBedrocks(boolean bedrocks) {
        return new Choice(on, place, bedrocks);
    }

    static Choice read(String on, String place, boolean bedrocks) {
        return new Choice(on.equals("on"), Place.read(place), bedrocks);
    }

    /** Bedrock's own coordinates are only written down when they are on, so older files stay readable. */
    @Override
    public String toString() {
        return (on ? "on " : "off ") + place + (bedrocks ? " bedrock" : "");
    }
}
