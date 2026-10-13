package local.rustcraft.input;

/** Prevent a menu-closing hold becoming a world action, without swallowing future clicks. */
public final class MouseReleaseGate {
    private boolean waiting;
    public void requireRelease(){waiting=true;}
    public void sample(boolean left,boolean right){if(!left&&!right)waiting=false;}
    public boolean blocked(boolean screenOpen){return screenOpen||waiting;}
}
