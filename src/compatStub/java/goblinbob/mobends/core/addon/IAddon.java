package goblinbob.mobends.core.addon;

public interface IAddon {
    void registerContent(AddonAnimationRegistry registry);

    String getDisplayName();
}
